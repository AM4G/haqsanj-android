package ir.hsai.app.ui.screens.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import ir.hsai.app.AppContainer
import ir.hsai.app.AppSessionStore
import ir.hsai.app.ConsultationItem
import ir.hsai.app.HsaiApiClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ConversationsUiState(
    val isLoggedIn: Boolean = false,
    val query: String = "",
    val items: List<ConsultationItem> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val openingId: String? = null,
    val deletingId: String? = null,
    val pendingDeleteItem: ConsultationItem? = null
) {
    val filteredItems: List<ConsultationItem>
        get() {
            val q = query.trim()
            if (q.isEmpty()) return items
            return items.filter { item ->
                item.title.contains(q, ignoreCase = true) ||
                    item.category.contains(q, ignoreCase = true)
            }
        }
}

sealed class ConversationsEvent {
    data class Notify(val message: String) : ConversationsEvent()
    data class OpenChat(val consultationId: String) : ConversationsEvent()
}

class ConversationsViewModel(
    private val appState: AppSessionStore,
    private val apiClient: HsaiApiClient
) : ViewModel() {

    constructor(container: AppContainer) : this(
        appState = container.appState,
        apiClient = container.apiClient
    )

    private val _uiState = MutableStateFlow(
        ConversationsUiState(isLoggedIn = appState.isLoggedIn.value)
    )
    val uiState: StateFlow<ConversationsUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ConversationsEvent>(
        replay = 0,
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val events: SharedFlow<ConversationsEvent> = _events.asSharedFlow()

    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            appState.isLoggedIn.collect { loggedIn ->
                _uiState.update { it.copy(isLoggedIn = loggedIn) }
                if (loggedIn) {
                    refresh(isPullToRefresh = false)
                } else {
                    loadJob?.cancel()
                    _uiState.update {
                        it.copy(
                            items = emptyList(),
                            isLoading = false,
                            isRefreshing = false,
                            error = null,
                            openingId = null,
                            deletingId = null,
                            pendingDeleteItem = null
                        )
                    }
                }
            }
        }
    }

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    fun refresh(isPullToRefresh: Boolean = false) {
        if (!appState.isLoggedIn.value) {
            _uiState.update {
                it.copy(
                    isLoggedIn = false,
                    isLoading = false,
                    isRefreshing = false,
                    items = emptyList(),
                    error = null
                )
            }
            return
        }

        loadJob?.cancel()
        _uiState.update {
            it.copy(
                isLoading = !isPullToRefresh && it.items.isEmpty(),
                isRefreshing = isPullToRefresh,
                error = null
            )
        }

        loadJob = viewModelScope.launch {
            val res = apiClient.fetchConsultations()
            if (res.ok && res.data != null) {
                _uiState.update {
                    it.copy(
                        items = res.data,
                        isLoading = false,
                        isRefreshing = false,
                        error = null
                    )
                }
            } else {
                val err = res.error ?: "خطا در دریافت گفتگوها"
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = err
                    )
                }
            }
        }
    }

    fun openConversation(item: ConsultationItem) {
        if (_uiState.value.openingId != null || _uiState.value.deletingId != null) return
        _uiState.update { it.copy(openingId = item.id) }
        _events.tryEmit(ConversationsEvent.OpenChat(item.id))
        viewModelScope.launch {
            delay(500L)
            _uiState.update { state ->
                if (state.openingId == item.id) state.copy(openingId = null) else state
            }
        }
    }

    fun requestDelete(item: ConsultationItem) {
        if (_uiState.value.deletingId != null || _uiState.value.openingId != null) return
        _uiState.update { it.copy(pendingDeleteItem = item) }
    }

    fun dismissDelete() {
        _uiState.update { it.copy(pendingDeleteItem = null) }
    }

    fun confirmDelete() {
        val target = _uiState.value.pendingDeleteItem ?: return
        if (_uiState.value.deletingId != null) return

        _uiState.update { it.copy(pendingDeleteItem = null, deletingId = target.id) }
        viewModelScope.launch {
            val res = apiClient.deleteConsultation(target.id)
            if (res.ok || res.statusCode == 404) {
                _uiState.update { state ->
                    state.copy(
                        items = state.items.filterNot { it.id == target.id },
                        deletingId = null
                    )
                }
                if (appState.activeConsultationId.value == target.id) {
                    appState.triggerNewChat()
                }
                val msg = if (res.ok) "گفتگو حذف شد" else "این گفتگو پیش‌تر حذف شده است"
                _events.tryEmit(ConversationsEvent.Notify(msg))
            } else {
                _uiState.update { it.copy(deletingId = null) }
                val err = when (res.statusCode) {
                    403, 405 -> "امکان حذف این گفتگو روی سرور فعال نیست"
                    else -> res.error ?: "خطا در حذف گفتگو"
                }
                _events.tryEmit(ConversationsEvent.Notify(err))
            }
        }
    }

    override fun onCleared() {
        loadJob?.cancel()
        super.onCleared()
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                    return ConversationsViewModel(container) as T
                }
            }
    }
}
