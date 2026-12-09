package bd.net.techcity.customer

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bd.net.techcity.customer.core.InAppUpdateManager
import bd.net.techcity.customer.core.ReleaseInfo
import bd.net.techcity.customer.core.UpdateState
import bd.net.techcity.customer.core.fetchLatestGitHubRelease
import bd.net.techcity.customer.data.api.ApiResult
import bd.net.techcity.customer.data.api.AppConfigDto
import bd.net.techcity.customer.data.api.CustomerDto
import bd.net.techcity.customer.data.api.LoginData
import com.techcity.isp.update.AppReleaseInfo
import com.techcity.isp.update.UpdateNotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface Gate {
    data object Loading : Gate
    data class Maintenance(val message: String?) : Gate
    data class ForceUpdate(val url: String?) : Gate
    data class Failed(val code: String?, val message: String?) : Gate
    data object Locked : Gate
    data object LoggedOut : Gate
    data object ChangePassword : Gate
    data class Ready(val customer: CustomerDto) : Gate
}

/** App er "kon screen dekhabo" er shob decision ekhane. */
class MainViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.authRepo
    private val store = container.store

    private val _gate = MutableStateFlow<Gate>(Gate.Loading)
    val gate: StateFlow<Gate> = _gate.asStateFlow()

    private val _config = MutableStateFlow<AppConfigDto?>(null)
    val config: StateFlow<AppConfigDto?> = _config.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private var unlocked = false

    init {
        viewModelScope.launch { container.sessionExpired.collect { expire() } }
        boot()
    }

    private fun expire() {
        store.clearSession()
        unlocked = false
        _gate.value = Gate.LoggedOut
    }

    fun boot() {
        viewModelScope.launch {
            _gate.value = Gate.Loading

            val cfg = repo.config()
            if (cfg is ApiResult.Ok) {
                _config.value = cfg.value
                if (cfg.value.maintenance.enabled) {
                    _gate.value = Gate.Maintenance(cfg.value.maintenance.message)
                    return@launch
                }
                if (BuildConfig.VERSION_CODE < cfg.value.minVersionCode) {
                    _gate.value = Gate.ForceUpdate(cfg.value.updateUrl)
                    return@launch
                }
            }

            if (!store.hasSession()) {
                _gate.value = Gate.LoggedOut
                return@launch
            }
            if (store.lockEnabled && !unlocked) {
                _gate.value = Gate.Locked
                return@launch
            }
            loadMe()
        }
    }

    fun checkGitHubUpdateAndNotify(appContext: Context) {
        viewModelScope.launch {
            _updateState.value = UpdateState.Checking
            fetchLatestGitHubRelease(
                ownerRepo = "taukir161044-cmyk/techcity-customer-app"
            ).onSuccess { release ->
                if (release.versionCode > BuildConfig.VERSION_CODE) {
                    val notifRelease = AppReleaseInfo(
                        tagName = release.versionName,
                        versionCode = release.versionCode,
                        versionName = release.versionName,
                        apkDownloadUrl = release.apkUrl,
                        releaseNotes = release.notes.orEmpty(),
                        isUpdateAvailable = true,
                    )
                    UpdateNotificationHelper.showMandatoryUpdateNotification(appContext, notifRelease)
                    _updateState.value = UpdateState.Available(release.copy(forceUpdate = true))
                } else {
                    UpdateNotificationHelper.cancelNotification(appContext)
                    _updateState.value = UpdateState.Idle
                }
            }.onFailure { err ->
                _updateState.value = UpdateState.Error(err.message ?: "Update check failed")
            }
        }
    }

    fun runAutoUpdateFromRelease(appContext: Context, updateManager: InAppUpdateManager, info: ReleaseInfo) {
        viewModelScope.launch {
            val notifRelease = AppReleaseInfo(
                tagName = info.versionName,
                versionCode = info.versionCode,
                versionName = info.versionName,
                apkDownloadUrl = info.apkUrl,
                releaseNotes = info.notes.orEmpty(),
                isUpdateAvailable = true,
            )

            _updateState.value = UpdateState.Downloading(0)
            UpdateNotificationHelper.showDownloadProgressNotification(
                context = appContext,
                versionName = info.versionName,
                progress = 0,
            )

            updateManager.downloadAndVerify(info) { pct ->
                _updateState.value = UpdateState.Downloading(pct)
                UpdateNotificationHelper.showDownloadProgressNotification(
                    context = appContext,
                    versionName = info.versionName,
                    progress = pct,
                )
            }.onSuccess { apkFile ->
                _updateState.value = UpdateState.ReadyToInstall(apkFile)
                UpdateNotificationHelper.showReadyToInstallNotification(appContext, notifRelease)
                updateManager.launchInstaller(apkFile)
            }.onFailure { err ->
                _updateState.value = UpdateState.Error(err.message ?: "Download failed")
                UpdateNotificationHelper.showMandatoryUpdateNotification(appContext, notifRelease)
            }
        }
    }

    private suspend fun loadMe() {
        _gate.value = Gate.Loading
        when (val r = repo.me()) {
            is ApiResult.Ok -> {
                _gate.value = if (r.value.mustChangePassword) Gate.ChangePassword else Gate.Ready(r.value)
                if (!r.value.mustChangePassword) repo.refreshIfNeeded()
            }
            is ApiResult.Fail -> if (r.status == 401) expire() else _gate.value = Gate.Failed(r.code, r.message)
        }
    }

    fun refresh() {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            when (val r = repo.me()) {
                is ApiResult.Ok -> if (!r.value.mustChangePassword) _gate.value = Gate.Ready(r.value) else _gate.value = Gate.ChangePassword
                is ApiResult.Fail -> if (r.status == 401) expire()
            }
            _refreshing.value = false
        }
    }

    fun reload() {
        viewModelScope.launch { loadMe() }
    }

    fun onLoginSuccess(data: LoginData) {
        unlocked = true
        _gate.value = if (data.mustChangePassword) Gate.ChangePassword else Gate.Ready(data.customer)
    }

    fun onUnlocked() {
        unlocked = true
        viewModelScope.launch { loadMe() }
    }

    fun lockNow() {
        if (_gate.value is Gate.Ready && store.lockEnabled) {
            unlocked = false
            _gate.value = Gate.Locked
        }
    }

    fun logout() {
        viewModelScope.launch {
            repo.logout()
            unlocked = false
            _gate.value = Gate.LoggedOut
        }
    }
}
