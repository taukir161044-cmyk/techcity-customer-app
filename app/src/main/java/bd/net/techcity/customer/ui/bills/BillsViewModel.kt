package bd.net.techcity.customer.ui.bills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bd.net.techcity.customer.data.api.ApiResult
import bd.net.techcity.customer.data.api.InvoiceDto
import bd.net.techcity.customer.data.api.PaymentRowDto
import bd.net.techcity.customer.data.repo.ServiceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BillsViewModel(private val repo: ServiceRepository) : ViewModel() {

    data class Ui(
        val invoices: List<InvoiceDto> = emptyList(),
        val invPage: Int = 0,
        val invLast: Int = 1,
        val totalDue: Double = 0.0,
        val payments: List<PaymentRowDto> = emptyList(),
        val payPage: Int = 0,
        val payLast: Int = 1,
        val loading: Boolean = true,
        val error: ApiResult.Fail? = null,
    )

    private val _ui = MutableStateFlow(Ui())
    val ui: StateFlow<Ui> = _ui.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, error = null) }
            val inv = repo.invoices(1)
            val pay = repo.payments(1)
            _ui.update { s ->
                var n = s.copy(loading = false)
                if (inv is ApiResult.Ok) {
                    n = n.copy(invoices = inv.value.data, invPage = inv.value.meta.page, invLast = inv.value.meta.lastPage, totalDue = inv.value.meta.totalDue)
                } else if (inv is ApiResult.Fail) {
                    n = n.copy(error = inv)
                }
                if (pay is ApiResult.Ok) {
                    n = n.copy(payments = pay.value.data, payPage = pay.value.meta.page, payLast = pay.value.meta.lastPage)
                }
                n
            }
        }
    }

    fun moreInvoices() {
        val s = _ui.value
        if (s.loading || s.invPage >= s.invLast) return
        viewModelScope.launch {
            when (val r = repo.invoices(s.invPage + 1)) {
                is ApiResult.Ok -> _ui.update {
                    it.copy(invoices = it.invoices + r.value.data, invPage = r.value.meta.page, invLast = r.value.meta.lastPage)
                }
                is ApiResult.Fail -> _ui.update { it.copy(error = r) }
            }
        }
    }

    fun morePayments() {
        val s = _ui.value
        if (s.loading || s.payPage >= s.payLast) return
        viewModelScope.launch {
            when (val r = repo.payments(s.payPage + 1)) {
                is ApiResult.Ok -> _ui.update {
                    it.copy(payments = it.payments + r.value.data, payPage = r.value.meta.page, payLast = r.value.meta.lastPage)
                }
                is ApiResult.Fail -> _ui.update { it.copy(error = r) }
            }
        }
    }
}
