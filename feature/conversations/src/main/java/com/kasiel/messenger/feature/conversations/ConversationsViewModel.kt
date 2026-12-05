package com.kasiel.messenger.feature.conversations

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class Conversation(
    val id: String,
    val name: String,
    val preview: String,
    val time: String,
    val unread: Int,
    val color: Color,
    val isGroup: Boolean = false,
    val muted: Boolean = false,
    val pinned: Boolean = false,
)

enum class ConversationFilter(val label: String) {
    ALL("Todas"),
    UNREAD("Não lidas"),
    GROUPS("Grupos"),
}

data class ConversationsUiState(
    val conversations: List<Conversation> = emptyList(),
    val filter: ConversationFilter = ConversationFilter.ALL,
) {
    val visible: List<Conversation>
        get() = when (filter) {
            ConversationFilter.ALL -> conversations
            ConversationFilter.UNREAD -> conversations.filter { it.unread > 0 }
            ConversationFilter.GROUPS -> conversations.filter { it.isGroup }
        }
}

@HiltViewModel
class ConversationsViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(
        ConversationsUiState(conversations = sampleConversations),
    )
    val uiState: StateFlow<ConversationsUiState> = _uiState.asStateFlow()

    fun selectFilter(filter: ConversationFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    private companion object {
        val sampleConversations = listOf(
            Conversation(
                id = "ana",
                name = "Ana Lima",
                preview = "Oi, tudo bem?",
                time = "14:32",
                unread = 2,
                color = Color(0xFFFF9F6B),
            ),
            Conversation(
                id = "pedro",
                name = "Pedro Costa",
                preview = "Enviou 2 fotos",
                time = "13:15",
                unread = 1,
                color = Color(0xFF5AA9FF),
            ),
            Conversation(
                id = "familia",
                name = "Grupo Família",
                preview = "Pedro: Bom dia! Como foi?",
                time = "20:08",
                unread = 0,
                color = Color(0xFF9B7BFF),
                isGroup = true,
                muted = true,
            ),
            Conversation(
                id = "marina",
                name = "Marina",
                preview = "Tudo certo!",
                time = "19:15",
                unread = 0,
                color = Color(0xFF4CC9A6),
            ),
            Conversation(
                id = "joao",
                name = "João Souza",
                preview = "Contrato.pdf",
                time = "Ontem",
                unread = 0,
                color = Color(0xFFE879A4),
            ),
        )
    }
}
