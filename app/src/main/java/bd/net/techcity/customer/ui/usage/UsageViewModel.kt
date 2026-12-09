package bd.net.techcity.customer.ui.usage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bd.net.techcity.customer.data.api.ApiResult
import bd.net.techcity.customer.data.api.UsageDto
import bd.net.techcity.customer.data.repo.ServiceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class UsageViewModel(private val repo: ServiceRepository) : ViewModel() {

    data class Ui(val data: UsageDto? = null, val loading: Boolean = true, val error: ApiResult.Fail? = null)

    private val _ui = MutableStateFlow(Ui())
    val ui: StateFlow<Ui> = _ui.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, error = null) }
            when (val r = repo.usage(30)) {
                is ApiResult.Ok -> _ui.update { it.copy(data = r.value, loading = false) }
                is ApiResult.Fail -> _ui.update { it.copy(loading = false, error = r) }
            }
        }
    }
}
