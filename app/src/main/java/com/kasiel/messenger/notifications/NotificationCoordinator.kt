package com.kasiel.messenger.notifications

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.kasiel.messenger.core.data.auth.AuthRepository
import com.kasiel.messenger.core.data.auth.SessionState
import com.kasiel.messenger.core.data.conversations.ConversationsRepository
import com.kasiel.messenger.core.data.settings.NotificationPreferences
import com.kasiel.messenger.core.network.RealtimeEvent
import com.kasiel.messenger.core.network.RealtimeSource
import com.kasiel.messenger.core.network.dto.MessageDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationCoordinator @Inject constructor(
    private val realtime: RealtimeSource,
    private val conversationsRepository: ConversationsRepository,
    private val authRepository: AuthRepository,
    private val helper: NotificationHelper,
    private val preferences: NotificationPreferences,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val started = AtomicBoolean(false)

    fun start() {
        if (!started.compareAndSet(false, true)) return
        scope.launch {
            realtime.events.collect { event ->
                if (event is RealtimeEvent.MessageNew) {
                    handle(event.message)
                }
            }
        }
    }

    private suspend fun handle(message: MessageDto) {
        if (!preferences.enabled.first()) return
        val me = (authRepository.session.value as? SessionState.SignedIn)?.user?.id
        if (message.senderId == me) return
        if (ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            return
        }

        val conversation = conversationsRepository.observeConversation(message.conversationId).first()
        if (conversation?.muted == true) return
        val title = conversation?.title ?: "Nova mensagem"
        val body = message.body?.takeIf { it.isNotBlank() } ?: when (message.type) {
            "image" -> "Foto"
            "file" -> "Documento"
            "poll" -> "Enquete"
            "audio" -> "Áudio"
            else -> "Nova mensagem"
        }
        helper.notifyMessage(message.conversationId, title, body)
    }
}
