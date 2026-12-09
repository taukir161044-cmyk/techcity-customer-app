package com.techcity.isp.ui.main

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import bd.net.techcity.customer.BuildConfig
import com.techcity.isp.update.AppReleaseInfo
import com.techcity.isp.update.InAppUpdateManager
import com.techcity.isp.update.UpdateNotificationHelper
import com.techcity.isp.update.UpdateUiState
import com.techcity.isp.update.fetchLatestGitHubRelease
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val updateManager = InAppUpdateManager(appContext)

    private val _updateUiState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateUiState: StateFlow<UpdateUiState> = _updateUiState.asStateFlow()

    init {
        UpdateNotificationHelper.ensureChannel(appContext)
        checkForUpdate(silentIfUpToDate = true)
    }

    fun checkForUpdate(silentIfUpToDate: Boolean = false) {
        viewModelScope.launch {
            _updateUiState.value = UpdateUiState.Checking
            fetchLatestGitHubRelease(
                currentVersionCode = BuildConfig.VERSION_CODE,
                owner = "taukir161044-cmyk",
                repo = "techcity-customer-app"
            ).onSuccess { release ->
                if (release.isUpdateAvailable) {
                    UpdateNotificationHelper.showMandatoryUpdateNotification(appContext, release)
                    _updateUiState.value = UpdateUiState.UpdateAvailable(release)
                } else {
                    UpdateNotificationHelper.cancelNotification(appContext)
                    _updateUiState.value = if (silentIfUpToDate) {
                        UpdateUiState.Idle
                    } else {
                        UpdateUiState.UpToDate
                    }
                }
            }.onFailure { error ->
                _updateUiState.value = UpdateUiState.Error(
                    error.message ?: "Could not fetch latest release from GitHub"
                )
            }
        }
    }

    fun handleUpdateIntent(intent: Intent?) {
        if (intent?.action != UpdateNotificationHelper.ACTION_START_AUTO_UPDATE) return

        val apkUrl = intent.getStringExtra(UpdateNotificationHelper.EXTRA_APK_URL)
        val versionName = intent.getStringExtra(UpdateNotificationHelper.EXTRA_VERSION_NAME).orEmpty()
        val versionCode = intent.getIntExtra(UpdateNotificationHelper.EXTRA_VERSION_CODE, 0)
        val tagName = intent.getStringExtra(UpdateNotificationHelper.EXTRA_TAG_NAME).orEmpty()
        val releaseNotes = intent.getStringExtra(UpdateNotificationHelper.EXTRA_RELEASE_NOTES).orEmpty()

        if (!apkUrl.isNullOrBlank()) {
            val release = AppReleaseInfo(
                tagName = tagName,
                versionCode = versionCode,
                versionName = versionName.ifBlank { tagName },
                apkDownloadUrl = apkUrl,
                releaseNotes = releaseNotes,
                isUpdateAvailable = true
            )
            startApkDownload(release)
        } else {
            viewModelScope.launch {
                fetchLatestGitHubRelease(
                    currentVersionCode = BuildConfig.VERSION_CODE,
                    owner = "taukir161044-cmyk",
                    repo = "techcity-customer-app"
                ).onSuccess { latest ->
                    if (latest.isUpdateAvailable) {
                        startApkDownload(latest)
                    } else {
                        _updateUiState.value = UpdateUiState.UpToDate
                    }
                }.onFailure { err ->
                    _updateUiState.value = UpdateUiState.Error(err.message ?: "Failed to start update")
                }
            }
        }
    }

    fun startApkDownload(release: AppReleaseInfo) {
        val apkUrl = release.apkDownloadUrl
        if (apkUrl.isNullOrBlank()) {
            _updateUiState.value = UpdateUiState.Error("Release APK asset not found")
            return
        }

        viewModelScope.launch {
            _updateUiState.value = UpdateUiState.Downloading(progress = 0, release = release)
            UpdateNotificationHelper.showDownloadProgressNotification(
                context = appContext,
                versionName = release.versionName,
                progress = 0
            )

            updateManager.downloadAndInstallApk(
                apkUrl = apkUrl,
                versionName = release.versionName,
                onProgress = { progress: Int ->
                    val safeProgress = progress.coerceIn(0, 100)
                    _updateUiState.update { current ->
                        if (current is UpdateUiState.Downloading) {
                            current.copy(progress = safeProgress)
                        } else {
                            current
                        }
                    }
                    UpdateNotificationHelper.showDownloadProgressNotification(
                        context = appContext,
                        versionName = release.versionName,
                        progress = safeProgress
                    )
                },
                onDownloaded = {
                    _updateUiState.value = UpdateUiState.ReadyToInstall(release)
                    UpdateNotificationHelper.showReadyToInstallNotification(appContext, release)
                    updateManager.launchPackageInstaller()
                },
                onError = { message: String ->
                    _updateUiState.value = UpdateUiState.Error(message)
                }
            )
        }
    }

    fun installDownloadedApk() {
        updateManager.launchPackageInstaller()
    }

    fun dismissUpdatePrompt() {
        _updateUiState.value = UpdateUiState.Idle
    }
}
