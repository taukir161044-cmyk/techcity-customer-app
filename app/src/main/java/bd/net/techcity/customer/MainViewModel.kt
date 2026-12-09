package bd.net.techcity.customer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bd.net.techcity.customer.data.api.ApiResult
import bd.net.techcity.customer.data.api.AppConfigDto
import bd.net.techcity.customer.data.api.CustomerDto
import bd.net.techcity.customer.data.api.LoginData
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
