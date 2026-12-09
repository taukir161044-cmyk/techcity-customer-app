package bd.net.techcity.customer.ui.bills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bd.net.techcity.customer.data.api.ApiResult
import bd.net.techcity.customer.data.api.InvoiceDto
import bd.net.techcity.customer.data.api.PayMethodsDto
import bd.net.techcity.customer.data.api.PayStatusDto
import bd.net.techcity.customer.data.repo.ServiceRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface PayUi {
    data object Idle : PayUi
    data object Starting : PayUi
    data class InBrowser(val opId: Int) : PayUi
    data class Checking(val opId: Int) : PayUi
    data class Result(val opId: Int, val status: String, val trxId: String?, val amount: Double) : PayUi
    data class Error(val fail: ApiResult.Fail) : PayUi
}

/**
 * Payment flow: server theke gateway URL nao -> browser (Custom Tab) e kholo -> phirle server e status poll koro.
 * Payment sofol hoyeche ki na, shei decision shudhu server er; app kokhono nijer-nijer sofol dhore na.
 */
class InvoiceDetailViewModel(private val repo: ServiceRepository, private val id: Int) : ViewModel() {

    data class Ui(
        val invoice: InvoiceDto? = null,
        val methods: PayMethodsDto = PayMethodsDto(),
        val loading: Boolean = true,
        val error: ApiResult.Fail? = null,
        val pay: PayUi = PayUi.Idle,
    )

    private val _ui = MutableStateFlow(Ui())
    val ui: StateFlow<Ui> = _ui.asStateFlow()

    private val _openUrl = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val openUrl: SharedFlow<String> = _openUrl.asSharedFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, error = null) }
            val inv = repo.invoice(id)
            val m = repo.payMethods()
            _ui.update {
                it.copy(
                    loading = false,
                    invoice = (inv as? ApiResult.Ok)?.value ?: it.invoice,
                    methods = (m as? ApiResult.Ok)?.value ?: it.methods,
                    error = inv as? ApiResult.Fail,
                )
            }
        }
    }

    fun pay(gateway: String) {
        if (_ui.value.pay is PayUi.Starting) return
        _ui.update { it.copy(pay = PayUi.Starting) }
        viewModelScope.launch {
            when (val r = repo.startPay(id, gateway)) {
                is ApiResult.Ok -> {
                    _ui.update { it.copy(pay = PayUi.InBrowser(r.value.onlinePaymentId)) }
                    _openUrl.emit(r.value.url)
                }
                is ApiResult.Fail -> _ui.update { it.copy(pay = PayUi.Error(r)) }
            }
        }
    }

    /** Browser theke app e fire ashle (ON_RESUME) call hoy. */
    fun onResume() {
        val st = _ui.value.pay
        if (st is PayUi.InBrowser) check(st.opId)
    }

    fun recheck(opId: Int) = check(opId)

    fun dismissPay() = _ui.update { it.copy(pay = PayUi.Idle) }

    private fun check(opId: Int) {
        _ui.update { it.copy(pay = PayUi.Checking(opId)) }
        viewModelScope.launch {
            var last: PayStatusDto? = null
            for (i in 0 until 10) {
                val r = repo.payStatus(opId)
                if (r is ApiResult.Ok) {
                    last = r.value
                    if (r.value.isFinal) break
                }
                delay(3000)
            }
            val st = last
            _ui.update { it.copy(pay = PayUi.Result(opId, st?.status ?: "initiated", st?.trxId, st?.amount ?: 0.0)) }
            if (st?.status == "completed") load()
        }
    }
}
