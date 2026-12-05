package ir.hsai.app.ui.screens.chat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import ir.hsai.app.AppContainer
import ir.hsai.app.AppSessionStore
import ir.hsai.app.ChatMessage
import ir.hsai.app.CitationItem
import ir.hsai.app.HsaiApiClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ChatUiMessage(
    val id: String = UUID.randomUUID().toString(),
    val message: ChatMessage,
    val canRetry: Boolean = false,
    val retryPrompt: String? = null
)

data class ChatUiState(
    val messages: List<ChatUiMessage> = emptyList(),
    val isStreaming: Boolean = false,
    val loadingHistory: Boolean = false,
    val historyError: String? = null,
    val activeConsultationId: String? = null,
    val draftInput: String = "",
    val isLoggedIn: Boolean = false
)

sealed class ChatEvent {
    data class Notify(val message: String) : ChatEvent()
}

class ChatViewModel(
    private val appState: AppSessionStore,
    private val apiClient: HsaiApiClient,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    constructor(container: AppContainer, savedStateHandle: SavedStateHandle) : this(
        appState = container.appState,
        apiClient = container.apiClient,
        savedStateHandle = savedStateHandle
    )

    private val _uiState = MutableStateFlow(
        ChatUiState(
            activeConsultationId = savedStateHandle.get<String>(KEY_ACTIVE_CONSULTATION_ID),
            draftInput = savedStateHandle.get<String>(KEY_DRAFT_INPUT).orEmpty(),
            isLoggedIn = appState.isLoggedIn.value
        )
    )
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ChatEvent>(
        replay = 0,
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val events: SharedFlow<ChatEvent> = _events.asSharedFlow()

    private var activeStreamJob: Job? = null
    private var historyLoadJob: Job? = null
    private var activeAssistantMessageId: String? = null
    private var currentLoadedConsultationId: String? = null
    private var lastObservedResetEpoch: Int = appState.chatResetEpoch.value

    init {
        viewModelScope.launch {
            appState.isLoggedIn.collect { loggedIn ->
                _uiState.update { it.copy(isLoggedIn = loggedIn) }
            }
        }
        viewModelScope.launch {
            appState.chatResetEpoch.collect { epoch ->
                if (epoch != lastObservedResetEpoch) {
                    lastObservedResetEpoch = epoch
                    resetChatState()
                }
            }
        }
        val restoredCid = savedStateHandle.get<String>(KEY_ACTIVE_CONSULTATION_ID)
            ?.takeIf { it.isNotBlank() }
        if (restoredCid != null) {
            loadConsultation(restoredCid)
        }
    }

    fun initializeArgs(consultationIdArg: String?, promptArg: String?) {
        val targetCid = consultationIdArg?.takeIf { it.isNotBlank() }
        if (targetCid != null) {
            val alreadyLoaded = currentLoadedConsultationId == targetCid &&
                (_uiState.value.messages.isNotEmpty() || _uiState.value.loadingHistory)
            if (!alreadyLoaded) {
                loadConsultation(targetCid)
            }
        }

        val prompt = promptArg?.takeIf { it.isNotBlank() }
        if (prompt != null && savedStateHandle.get<String>(KEY_HANDLED_PROMPT) != prompt) {
            savedStateHandle[KEY_HANDLED_PROMPT] = prompt
            sendChat(prompt)
        }
    }

    fun onDraftChange(text: String) {
        savedStateHandle[KEY_DRAFT_INPUT] = text
        _uiState.update { it.copy(draftInput = text) }
    }

    fun appendSpeechResult(recognizedText: String) {
        val clean = recognizedText.trim()
        if (clean.isEmpty()) return
        val existing = _uiState.value.draftInput
        val next = if (existing.isBlank()) clean else "${existing.trimEnd()} $clean"
        onDraftChange(next)
    }

    fun loadConsultation(consultationId: String) {
        val cleanId = consultationId.trim()
        if (cleanId.isEmpty()) return

        activeStreamJob?.cancel()
        activeStreamJob = null
        activeAssistantMessageId = null
        historyLoadJob?.cancel()

        savedStateHandle[KEY_ACTIVE_CONSULTATION_ID] = cleanId
        appState.setActiveConsultationId(cleanId)
        _uiState.update {
            it.copy(
                activeConsultationId = cleanId,
                isStreaming = false,
                loadingHistory = true,
                historyError = null
            )
        }

        historyLoadJob = viewModelScope.launch {
            val res = apiClient.fetchConsultationMessages(cleanId)
            if (res.ok && res.data != null) {
                currentLoadedConsultationId = cleanId
                val uiMessages = res.data.map { msg -> ChatUiMessage(message = msg) }
                _uiState.update {
                    it.copy(
                        messages = uiMessages,
                        loadingHistory = false,
                        historyError = null,
                        activeConsultationId = cleanId
                    )
                }
            } else {
                val err = res.error ?: "خطا در بارگذاری گفتگو"
                _uiState.update {
                    it.copy(
                        loadingHistory = false,
                        historyError = err
                    )
                }
                _events.tryEmit(ChatEvent.Notify(err))
            }
        }
    }

    fun retryLoadHistory() {
        val cid = _uiState.value.activeConsultationId ?: return
        loadConsultation(cid)
    }

    fun sendChat(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank() || _uiState.value.isStreaming) return

        val userBubble = ChatUiMessage(
            message = ChatMessage(fromUser = true, text = trimmed)
        )
        _uiState.update {
            it.copy(
                messages = it.messages + userBubble,
                historyError = null
            )
        }
        streamAssistantResponse(prompt = trimmed)
    }

    fun retryLastMessage(errorMessageId: String? = null) {
        if (_uiState.value.isStreaming) return
        val currentMessages = _uiState.value.messages
        val targetIndex = if (errorMessageId != null) {
            currentMessages.indexOfFirst { it.id == errorMessageId }
        } else {
            currentMessages.indexOfLast { it.message.isError || it.canRetry }
        }
        if (targetIndex < 0) return

        val target = currentMessages[targetIndex]
        val prompt = target.retryPrompt
            ?: currentMessages.subList(0, targetIndex).lastOrNull { it.message.fromUser }?.message?.text
        if (prompt.isNullOrBlank()) return

        _uiState.update { state ->
            state.copy(
                messages = state.messages.filterNot { it.id == target.id },
                historyError = null
            )
        }
        streamAssistantResponse(prompt = prompt)
    }

    fun stopStreaming() {
        val targetId = activeAssistantMessageId
        activeAssistantMessageId = null
        activeStreamJob?.cancel()
        activeStreamJob = null

        _uiState.update { state ->
            val updatedMessages = if (targetId != null) {
                state.messages.mapNotNull { item ->
                    if (item.id != targetId) {
                        item
                    } else if (item.message.text.isNotEmpty()) {
                        item.copy(
                            message = item.message.copy(
                                text = item.message.text + STOPPED_SUFFIX,
                                stage = null
                            )
                        )
                    } else {
                        null
                    }
                }
            } else {
                state.messages
            }
            state.copy(
                messages = updatedMessages,
                isStreaming = false
            )
        }
    }

    private fun streamAssistantResponse(prompt: String) {
        activeStreamJob?.cancel()
        val assistantBubble = ChatUiMessage(
            message = ChatMessage(
                fromUser = false,
                text = "",
                stage = "در حال اتصال به دستیار حق‌سنج..."
            )
        )
        val assistantId = assistantBubble.id
        activeAssistantMessageId = assistantId

        _uiState.update {
            it.copy(
                messages = it.messages + assistantBubble,
                isStreaming = true
            )
        }

        val consultationIdSnapshot = _uiState.value.activeConsultationId
        activeStreamJob = viewModelScope.launch {
            val acc = StringBuilder()
            var currentCitations = emptyList<String>()
            var currentStructuredCitations = emptyList<CitationItem>()
            var latestConsultationId: String? = null
            var terminalHandled = false

            try {
                apiClient.streamChat(
                    message = prompt,
                    consultationId = consultationIdSnapshot,
                    onStage = { stage ->
                        if (activeAssistantMessageId != assistantId) return@streamChat
                        updateAssistantBubble(assistantId) { msg ->
                            msg.copy(message = msg.message.copy(stage = stage))
                        }
                    },
                    onDelta = { delta ->
                        if (activeAssistantMessageId != assistantId) return@streamChat
                        acc.append(delta)
                        val snapshot = acc.toString()
                        updateAssistantBubble(assistantId) { msg ->
                            msg.copy(
                                message = msg.message.copy(
                                    text = snapshot,
                                    stage = null
                                )
                            )
                        }
                    },
                    onCitations = { cites ->
                        if (activeAssistantMessageId != assistantId) return@streamChat
                        currentCitations = cites
                        updateAssistantBubble(assistantId) { msg ->
                            msg.copy(message = msg.message.copy(citations = currentCitations))
                        }
                    },
                    onStructuredCitations = { structured ->
                        if (activeAssistantMessageId != assistantId) return@streamChat
                        currentStructuredCitations = structured
                        updateAssistantBubble(assistantId) { msg ->
                            msg.copy(
                                message = msg.message.copy(
                                    structuredCitations = currentStructuredCitations
                                )
                            )
                        }
                    },
                    onConsultationId = { cid ->
                        if (activeAssistantMessageId != assistantId) return@streamChat
                        latestConsultationId = cid
                        currentLoadedConsultationId = cid
                        savedStateHandle[KEY_ACTIVE_CONSULTATION_ID] = cid
                        appState.setActiveConsultationId(cid)
                        _uiState.update { it.copy(activeConsultationId = cid) }
                    },
                    onError = { err ->
                        if (activeAssistantMessageId == assistantId) {
                            terminalHandled = true
                            activeAssistantMessageId = null
                            val needsAuth = err.contains("وارد حساب") ||
                                err.contains("احراز هویت") ||
                                err.contains("UNAUTHORIZED", ignoreCase = true) ||
                                err.contains("401")
                            val partial = acc.toString()
                            val displayText = if (partial.isNotEmpty()) partial else err
                            updateAssistantBubble(assistantId) { msg ->
                                msg.copy(
                                    message = msg.message.copy(
                                        text = displayText,
                                        stage = null,
                                        isError = partial.isEmpty(),
                                        requiresAuth = needsAuth
                                    ),
                                    canRetry = partial.isEmpty() && !needsAuth,
                                    retryPrompt = prompt
                                )
                            }
                            _uiState.update { it.copy(isStreaming = false) }
                            _events.tryEmit(ChatEvent.Notify(err))
                        }
                    },
                    onDone = {
                        if (activeAssistantMessageId == assistantId) {
                            terminalHandled = true
                            activeAssistantMessageId = null
                            val finalText = acc.toString().ifBlank { "پاسخی دریافت نشد." }
                            updateAssistantBubble(assistantId) { msg ->
                                msg.copy(
                                    message = msg.message.copy(
                                        text = finalText,
                                        citations = currentCitations,
                                        structuredCitations = currentStructuredCitations,
                                        stage = null,
                                        isError = false
                                    ),
                                    canRetry = false,
                                    retryPrompt = null
                                )
                            }
                            _uiState.update { it.copy(isStreaming = false) }
                        }
                    }
                )

                if (terminalHandled && appState.isLoggedIn.value && _uiState.value.messages.none {
                        it.id == assistantId && it.message.isError
                    }
                ) {
                    appState.refreshMe()
                }
            } catch (_: CancellationException) {
                if (activeAssistantMessageId == assistantId) {
                    activeAssistantMessageId = null
                    val partial = acc.toString()
                    _uiState.update { state ->
                        val updated = state.messages.mapNotNull { item ->
                            if (item.id != assistantId) {
                                item
                            } else if (partial.isNotEmpty()) {
                                item.copy(
                                    message = item.message.copy(
                                        text = partial + STOPPED_SUFFIX,
                                        stage = null
                                    )
                                )
                            } else {
                                null
                            }
                        }
                        state.copy(messages = updated, isStreaming = false)
                    }
                }
            } finally {
                val resolvedCid = latestConsultationId
                if (resolvedCid != null && appState.activeConsultationId.value == resolvedCid) {
                    savedStateHandle[KEY_ACTIVE_CONSULTATION_ID] = resolvedCid
                }
                if (activeAssistantMessageId == assistantId) {
                    activeAssistantMessageId = null
                    _uiState.update { it.copy(isStreaming = false) }
                }
            }
        }
    }

    private fun updateAssistantBubble(
        assistantId: String,
        transform: (ChatUiMessage) -> ChatUiMessage
    ) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { item ->
                    if (item.id == assistantId) transform(item) else item
                }
            )
        }
    }

    private fun resetChatState() {
        activeAssistantMessageId = null
        activeStreamJob?.cancel()
        activeStreamJob = null
        historyLoadJob?.cancel()
        historyLoadJob = null
        currentLoadedConsultationId = null
        savedStateHandle[KEY_ACTIVE_CONSULTATION_ID] = null
        savedStateHandle[KEY_HANDLED_PROMPT] = null
        _uiState.update {
            it.copy(
                messages = emptyList(),
                isStreaming = false,
                loadingHistory = false,
                historyError = null,
                activeConsultationId = null
            )
        }
    }

    override fun onCleared() {
        activeStreamJob?.cancel()
        historyLoadJob?.cancel()
        super.onCleared()
    }

    companion object {
        internal const val KEY_ACTIVE_CONSULTATION_ID = "activeConsultationId"
        internal const val KEY_DRAFT_INPUT = "draftInput"
        internal const val KEY_HANDLED_PROMPT = "handledPrompt"
        internal const val STOPPED_SUFFIX = "\n\n*(توقف توسط کاربر)*"

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                    return ChatViewModel(container, extras.createSavedStateHandle()) as T
                }
            }
    }
}
