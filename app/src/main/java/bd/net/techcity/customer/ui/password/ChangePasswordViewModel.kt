package bd.net.techcity.customer.ui.password

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bd.net.techcity.customer.data.api.ApiResult
import bd.net.techcity.customer.data.repo.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChangePasswordViewModel(private val repo: AuthRepository) : ViewModel() {

    data class Ui(
        val current: String = "",
        val new: String = "",
        val confirm: String = "",
        val loading: Boolean = false,
        val error: ApiResult.Fail? = null,
        val currentWrong: Boolean = false,
        val weak: Boolean = false,
    )

    private val _ui = MutableStateFlow(Ui())
    val ui: StateFlow<Ui> = _ui.asStateFlow()

    fun onCurrent(v: String) = _ui.update { it.copy(current = v.take(100), error = null, currentWrong = false) }

    fun onNew(v: String) = _ui.update { it.copy(new = v.take(100), error = null, weak = false) }

    fun onConfirm(v: String) = _ui.update { it.copy(confirm = v.take(100), error = null) }

    fun rulesOk(p: String): Boolean = p.length >= 8 && p.any { it.isLetter() } && p.any { it.isDigit() }

    fun canSubmit(s: Ui): Boolean = !s.loading && s.current.isNotEmpty() && rulesOk(s.new) && s.new == s.confirm

    fun submit(onDone: () -> Unit) {
        val s = _ui.value
        if (!canSubmit(s)) return
        _ui.update { it.copy(loading = true, error = null, currentWrong = false, weak = false) }
        viewModelScope.launch {
            when (val r = repo.changePassword(s.current, s.new)) {
                is ApiResult.Ok -> {
                    _ui.value = Ui()
                    onDone()
                }
                is ApiResult.Fail -> _ui.update {
                    it.copy(
                        loading = false,
                        currentWrong = r.fieldErrors.containsKey("current_password"),
                        weak = r.fieldErrors.containsKey("new_password"),
                        error = if (r.fieldErrors.isEmpty()) r else null,
                    )
                }
            }
        }
    }
}
