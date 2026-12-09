package com.techcity.isp.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import bd.net.techcity.customer.BuildConfig
import com.techcity.isp.update.AppReleaseInfo
import com.techcity.isp.update.InAppUpdateManager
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

    private val updateManager = InAppUpdateManager(application.applicationContext)

    private val _updateUiState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateUiState: StateFlow<UpdateUiState> = _updateUiState.asStateFlow()

    init {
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
                _updateUiState.value = when {
                    release.isUpdateAvailable -> UpdateUiState.UpdateAvailable(release)
                    silentIfUpToDate -> UpdateUiState.Idle
                    else -> UpdateUiState.UpToDate
                }
            }.onFailure { error ->
                _updateUiState.value = UpdateUiState.Error(
                    error.message ?: "Could not fetch latest release from GitHub"
                )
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
            updateManager.downloadAndInstallApk(
                apkUrl = apkUrl,
                versionName = release.versionName,
                onProgress = { progress: Int ->
                    _updateUiState.update { current ->
                        if (current is UpdateUiState.Downloading) {
                            current.copy(progress = progress.coerceIn(0, 100))
                        } else {
                            current
                        }
                    }
                },
                onDownloaded = {
                    _updateUiState.value = UpdateUiState.ReadyToInstall(release)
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
