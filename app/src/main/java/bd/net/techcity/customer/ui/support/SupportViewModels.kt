package bd.net.techcity.customer.ui.support

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bd.net.techcity.customer.data.api.ApiResult
import bd.net.techcity.customer.data.api.TicketCategoryDto
import bd.net.techcity.customer.data.api.TicketDto
import bd.net.techcity.customer.data.repo.ServiceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class SupportUiState(
    val loading: Boolean = false,
    val tickets: List<TicketDto> = emptyList(),
    val error: String? = null,
)

class SupportViewModel(private val repo: ServiceRepository) : ViewModel() {
    private val _state = MutableStateFlow(SupportUiState())
    val state: StateFlow<SupportUiState> = _state

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            when (val r = repo.tickets()) {
                is ApiResult.Ok -> _state.value = SupportUiState(loading = false, tickets = r.value)
                is ApiResult.Fail -> _state.value = _state.value.copy(loading = false, error = r.message ?: r.code)
            }
        }
    }
}

data class NewTicketUiState(
    val categories: List<TicketCategoryDto> = emptyList(),
    val submitting: Boolean = false,
    val error: String? = null,
    val createdId: Int? = null,
)

class NewTicketViewModel(private val repo: ServiceRepository) : ViewModel() {
    private val _state = MutableStateFlow(NewTicketUiState())
    val state: StateFlow<NewTicketUiState> = _state

    init {
        viewModelScope.launch {
            when (val r = repo.ticketCategories()) {
                is ApiResult.Ok -> _state.value = _state.value.copy(categories = r.value)
                else -> Unit
            }
        }
    }

    fun submit(categoryId: Int?, subject: String, description: String?) {
        if (subject.isBlank()) return
        viewModelScope.launch {
            _state.value = _state.value.copy(submitting = true, error = null)
            when (val r = repo.createTicket(categoryId, subject, description)) {
                is ApiResult.Ok -> _state.value = _state.value.copy(submitting = false, createdId = r.value.id)
                is ApiResult.Fail -> _state.value = _state.value.copy(submitting = false, error = r.message ?: r.code)
            }
        }
    }
}

data class TicketDetailUiState(
    val loading: Boolean = false,
    val ticket: TicketDto? = null,
    val sending: Boolean = false,
    val submittingFeedback: Boolean = false,
    val feedbackStatus: String? = null,
    val error: String? = null,
)

class TicketDetailViewModel(
    private val repo: ServiceRepository,
    private val ticketId: Int,
) : ViewModel() {
    private val _state = MutableStateFlow(TicketDetailUiState())
    val state: StateFlow<TicketDetailUiState> = _state

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            when (val r = repo.ticket(ticketId)) {
                is ApiResult.Ok -> _state.value = _state.value.copy(loading = false, ticket = r.value)
                is ApiResult.Fail -> _state.value = _state.value.copy(loading = false, error = r.message ?: r.code)
            }
        }
    }

    fun sendReply(body: String) {
        if (body.isBlank()) return
        viewModelScope.launch {
            _state.value = _state.value.copy(sending = true)
            when (val r = repo.reply(ticketId, body)) {
                is ApiResult.Ok -> {
                    _state.value = _state.value.copy(sending = false)
                    refresh()
                }
                is ApiResult.Fail -> _state.value = _state.value.copy(sending = false, error = r.message ?: r.code)
            }
        }
    }

    fun submitTicketFeedback(rating: Int, comment: String) {
        val currentTicket = _state.value.ticket ?: return
        val techId = currentTicket.assignedTechnician?.id ?: currentTicket.technicianId
        viewModelScope.launch {
            _state.value = _state.value.copy(submittingFeedback = true, feedbackStatus = null)
            when (val r = repo.submitTechnicianFeedback(rating, comment, techId, currentTicket.id)) {
                is ApiResult.Ok -> {
                    _state.value = _state.value.copy(
                        submittingFeedback = false,
                        feedbackStatus = r.value.message ?: "Rating saved",
                    )
                    refresh()
                }
                is ApiResult.Fail -> {
                    _state.value = _state.value.copy(
                        submittingFeedback = false,
                        feedbackStatus = r.message ?: r.code,
                    )
                }
            }
        }
    }
}
