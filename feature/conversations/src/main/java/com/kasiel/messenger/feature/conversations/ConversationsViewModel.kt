package com.kasiel.messenger.feature.conversations

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kasiel.messenger.core.data.conversations.ConversationsRepository
import com.kasiel.messenger.core.data.model.Conversation as DomainConversation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs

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
    val loading: Boolean = true,
    val error: String? = null,
) {
    val visible: List<Conversation>
        get() = when (filter) {
            ConversationFilter.ALL -> conversations
            ConversationFilter.UNREAD -> conversations.filter { it.unread > 0 }
            ConversationFilter.GROUPS -> conversations.filter { it.isGroup }
        }
}

@HiltViewModel
class ConversationsViewModel @Inject constructor(
    private val repository: ConversationsRepository,
) : ViewModel() {

    private data class LocalState(
        val filter: ConversationFilter = ConversationFilter.ALL,
        val loading: Boolean = true,
        val error: String? = null,
    )

    private val local = MutableStateFlow(LocalState())

    val uiState: StateFlow<ConversationsUiState> = combine(
        repository.observe(),
        local,
    ) { conversations, state ->
        ConversationsUiState(
            conversations = conversations.map { it.toUi() },
            filter = state.filter,
            loading = state.loading,
            error = state.error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ConversationsUiState(),
    )

    init {
        refresh()
    }

    fun refresh() {
        if (local.value.loading && uiState.value.conversations.isNotEmpty()) return
        local.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val result = repository.refresh()
            local.update {
                it.copy(loading = false, error = result.exceptionOrNull()?.message)
            }
        }
    }

    fun selectFilter(filter: ConversationFilter) {
        local.update { it.copy(filter = filter) }
    }

    private fun DomainConversation.toUi(): Conversation = Conversation(
        id = id,
        name = title,
        preview = lastMessagePreview.orEmpty(),
        time = formatTime(lastMessageAt),
        unread = unreadCount,
        color = colorFor(id),
        isGroup = isGroup,
    )

    private companion object {
        val avatarColors = listOf(
            Color(0xFFFF9F6B),
            Color(0xFF5AA9FF),
            Color(0xFF9B7BFF),
            Color(0xFF4CC9A6),
            Color(0xFFE879A4),
        )

        val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        val weekdayFormatter: DateTimeFormatter =
            DateTimeFormatter.ofPattern("EEE", Locale("pt", "BR"))
        val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

        fun colorFor(id: String): Color = avatarColors[abs(id.hashCode()) % avatarColors.size]

        fun formatTime(epochMillis: Long): String {
            if (epochMillis <= 0) return ""
            val zone = ZoneId.systemDefault()
            val dateTime = Instant.ofEpochMilli(epochMillis).atZone(zone)
            val today = LocalDate.now(zone)
            return when {
                dateTime.toLocalDate() == today -> timeFormatter.format(dateTime)
                dateTime.toLocalDate() == today.minusDays(1) -> "Ontem"
                dateTime.toLocalDate().isAfter(today.minusDays(7)) ->
                    weekdayFormatter.format(dateTime).replaceFirstChar { it.uppercase() }

                else -> dateFormatter.format(dateTime)
            }
        }
    }
}
