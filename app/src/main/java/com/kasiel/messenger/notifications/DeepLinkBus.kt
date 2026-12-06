package com.kasiel.messenger.notifications

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Ponte entre o intent da Activity/notificação e o NavHost.
 * Guarda a conversa pendente até a sessão estar pronta.
 */
object DeepLinkBus {

    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending.asStateFlow()

    fun publish(data: Uri?) {
        if (data == null) return
        val conversationId = when {
            data.scheme == "kasiel" && data.host == "chat" -> data.lastPathSegment
            data.host == "kasiel.app" && data.pathSegments.firstOrNull() == "chat" ->
                data.pathSegments.getOrNull(1)

            else -> null
        }
        if (!conversationId.isNullOrBlank()) {
            _pending.value = conversationId
        }
    }

    fun consume() {
        _pending.value = null
    }
}
