package bd.net.techcity.customer.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bd.net.techcity.customer.data.api.ApiResult
import bd.net.techcity.customer.data.api.LoginData
import bd.net.techcity.customer.data.repo.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(private val repo: AuthRepository, initialCode: String) : ViewModel() {

    data class Ui(
        val code: String = "",
        val password: String = "",
        val loading: Boolean = false,
        val error: ApiResult.Fail? = null,
    )

    private val _ui = MutableStateFlow(Ui(code = initialCode))
    val ui: StateFlow<Ui> = _ui.asStateFlow()

    fun onCode(v: String) = _ui.update { it.copy(code = v.take(32), error = null) }

    fun onPassword(v: String) = _ui.update { it.copy(password = v.take(100), error = null) }

    fun submit(onSuccess: (LoginData) -> Unit) {
        val s = _ui.value
        if (s.loading || s.code.isBlank() || s.password.isEmpty()) return
        _ui.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val r = repo.login(s.code, s.password)) {
                is ApiResult.Ok -> {
                    _ui.update { it.copy(loading = false, password = "") }
                    onSuccess(r.value)
                }
                is ApiResult.Fail -> _ui.update { it.copy(loading = false, error = r) }
            }
        }
    }
}
