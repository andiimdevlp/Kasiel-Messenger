package com.kasiel.messenger.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.kasiel.messenger.core.data.push.PushTokenRepository
import com.kasiel.messenger.notifications.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class KasielMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var pushTokenRepository: PushTokenRepository

    @Inject
    lateinit var notificationHelper: NotificationHelper

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        scope.launch {
            pushTokenRepository.register(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val conversationId = data["conversationId"] ?: return
        val title = data["title"] ?: message.notification?.title ?: "Nova mensagem"
        val body = data["body"] ?: message.notification?.body ?: ""
        notificationHelper.notifyMessage(conversationId, title, body)
    }
}
