package com.kasiel.messenger.feature.conversations

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class ConversationsUiStateTest {

    private val sample = listOf(
        Conversation(
            id = "ana",
            name = "Ana Lima",
            preview = "Oi",
            time = "14:32",
            unread = 2,
            color = Color(0xFFFF9F6B),
        ),
        Conversation(
            id = "familia",
            name = "Grupo Família",
            preview = "Bom dia",
            time = "20:08",
            unread = 0,
            color = Color(0xFF9B7BFF),
            isGroup = true,
        ),
    )

    @Test
    fun `filtro de grupos mantem apenas grupos`() {
        val state = ConversationsUiState(sample, ConversationFilter.GROUPS)
        assertEquals(1, state.visible.size)
        assertEquals("Grupo Família", state.visible.first().name)
    }

    @Test
    fun `filtro de nao lidas mantem apenas com badge`() {
        val state = ConversationsUiState(sample, ConversationFilter.UNREAD)
        assertEquals(1, state.visible.size)
        assertEquals("Ana Lima", state.visible.first().name)
    }

    @Test
    fun `filtro todas mantem a ordem original`() {
        val state = ConversationsUiState(sample, ConversationFilter.ALL)
        assertEquals(listOf("ana", "familia"), state.visible.map { it.id })
    }
}
