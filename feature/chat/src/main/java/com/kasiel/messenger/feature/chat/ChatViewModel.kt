package com.kasiel.messenger.feature.chat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kasiel.messenger.core.data.conversations.ConversationsRepository
import com.kasiel.messenger.core.data.messages.MessageRepository
import com.kasiel.messenger.core.data.model.Message
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatUiState(
    val conversationId: String = "",
    val title: String = "Conversa",
    val isGroup: Boolean = false,
    val messages: List<Message> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val conversationsRepository: ConversationsRepository,
    private val messageRepository: MessageRepository,
) : ViewModel() {

    private val conversationId: String = checkNotNull(savedStateHandle["conversationId"])

    private data class LocalState(
        val loading: Boolean = true,
        val error: String? = null,
    )

    private val local = MutableStateFlow(LocalState())

    val uiState: StateFlow<ChatUiState> = combine(
        conversationsRepository.observeConversation(conversationId),
        messageRepository.observe(conversationId),
        local,
    ) { conversation, messages, state ->
        ChatUiState(
            conversationId = conversationId,
            title = conversation?.title ?: "Conversa",
            isGroup = conversation?.isGroup == true,
            messages = messages,
            loading = state.loading,
            error = state.error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatUiState(),
    )

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            local.update { it.copy(loading = true, error = null) }
            val result = messageRepository.load(conversationId)
            messageRepository.markRead(conversationId)
            local.update {
                it.copy(loading = false, error = result.exceptionOrNull()?.message)
            }
        }
    }

    fun send(text: String) {
        if (text.isBlank()) return
        local.update { it.copy(error = null) }
        viewModelScope.launch {
            val result = messageRepository.send(conversationId, text)
            result.exceptionOrNull()?.let { error ->
                local.update { it.copy(error = error.message) }
            }
        }
    }

    fun retry(clientMessageId: String) {
        local.update { it.copy(error = null) }
        viewModelScope.launch {
            messageRepository.retry(clientMessageId)
        }
    }

    fun dismissError() {
        local.update { it.copy(error = null) }
    }
}
