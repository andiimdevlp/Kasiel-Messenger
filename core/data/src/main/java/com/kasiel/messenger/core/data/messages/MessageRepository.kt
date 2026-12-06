package com.kasiel.messenger.core.data.messages

import com.kasiel.messenger.core.data.ValidationException
import com.kasiel.messenger.core.data.auth.AuthRepository
import com.kasiel.messenger.core.data.auth.SessionState
import com.kasiel.messenger.core.data.auth.TokenStore
import com.kasiel.messenger.core.data.conversations.ConversationsRepository
import com.kasiel.messenger.core.data.mapping.decodeAttachment
import com.kasiel.messenger.core.data.mapping.decodePoll
import com.kasiel.messenger.core.data.mapping.encodePoll
import com.kasiel.messenger.core.data.mapping.encodeAttachment
import com.kasiel.messenger.core.data.mapping.toDomain
import com.kasiel.messenger.core.data.mapping.toEntity
import com.kasiel.messenger.core.data.model.Attachment
import com.kasiel.messenger.core.data.model.Message
import com.kasiel.messenger.core.data.model.MessageStatus
import com.kasiel.messenger.core.data.toFriendlyError
import com.kasiel.messenger.core.database.dao.ConversationDao
import com.kasiel.messenger.core.database.dao.MessageDao
import com.kasiel.messenger.core.database.dao.OutboxDao
import com.kasiel.messenger.core.database.entity.MessageEntity
import com.kasiel.messenger.core.database.entity.OutboxEntity
import com.kasiel.messenger.core.network.KasielApi
import com.kasiel.messenger.core.network.RealtimeEvent
import com.kasiel.messenger.core.network.RealtimeSource
import com.kasiel.messenger.core.network.dto.AttachmentDto
import com.kasiel.messenger.core.network.dto.MessageDto
import com.kasiel.messenger.core.network.dto.PollDto
import com.kasiel.messenger.core.network.dto.PollOptionDto
import com.kasiel.messenger.core.network.dto.VoteRequest
import com.kasiel.messenger.core.network.dto.ReadRequest
import com.kasiel.messenger.core.network.dto.SendMessageRequest
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Provider
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MessageRepository @Inject constructor(
    private val api: KasielApi,
    private val messageDao: MessageDao,
    private val outboxDao: OutboxDao,
    private val conversationDao: ConversationDao,
    private val conversationsRepository: ConversationsRepository,
    private val authRepository: AuthRepository,
    private val realtime: RealtimeSource,
    private val tokenStore: TokenStore,
    private val workManager: Provider<WorkManager>,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val processing = AtomicBoolean(false)
    private var realtimeJob: Job? = null

    fun observe(conversationId: String): Flow<List<Message>> =
        messageDao.observe(conversationId).map { messages ->
            val me = currentUserId()
            messages.map { it.toDomain(me) }
        }

    suspend fun load(conversationId: String, afterSeq: Long = 0): Result<Unit> = try {
        val items = api.messages(conversationId, after = afterSeq).items
        messageDao.upsertAll(items.map { it.toEntity() })
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.toFriendlyError())
    }

    suspend fun send(
        conversationId: String,
        text: String,
        type: String = "text",
        attachment: Attachment? = null,
        poll: PollDto? = null,
    ): Result<Unit> {
        val current = currentUser() ?: return Result.failure(ValidationException("Sessão expirada."))
        val body = text.trim()
        if (body.isEmpty() && attachment == null && poll == null) {
            return Result.failure(ValidationException("Mensagem vazia."))
        }

        val attachmentDto = attachment?.let {
            AttachmentDto(
                key = it.key,
                kind = it.kind,
                name = it.name,
                mimeType = it.mimeType,
                size = it.size,
                url = it.url,
                durationMs = it.durationMs,
            )
        }
        val attachmentJson = encodeAttachment(attachmentDto)
        val pollJson = encodePoll(poll)

        val clientId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        messageDao.upsert(
            MessageEntity(
                id = "local_$clientId",
                clientMessageId = clientId,
                conversationId = conversationId,
                senderId = current.id,
                senderName = current.name,
                body = body,
                type = type,
                attachmentJson = attachmentJson,
                pollJson = pollJson,
                seq = 0,
                status = MessageStatus.SENDING.name,
                createdAt = now,
            ),
        )
        outboxDao.enqueue(
            OutboxEntity(
                clientMessageId = clientId,
                conversationId = conversationId,
                body = body,
                type = type,
                attachmentJson = attachmentJson,
                pollJson = pollJson,
                createdAt = now,
            ),
        )
        scheduleOutbox()
        scope.launch { processOutbox() }
        return Result.success(Unit)
    }

    suspend fun sendPoll(
        conversationId: String,
        question: String,
        options: List<String>,
    ): Result<Unit> {
        val cleanQuestion = question.trim()
        val cleanOptions = options.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanQuestion.isEmpty() || cleanOptions.size < 2) {
            return Result.failure(ValidationException("Enquete precisa de pergunta e 2 opções."))
        }
        val poll = PollDto(
            question = cleanQuestion,
            options = cleanOptions.mapIndexed { index, text ->
                PollOptionDto(id = "opt_${index + 1}", text = text)
            },
        )
        return send(conversationId, "", type = "poll", poll = poll)
    }

    suspend fun votePoll(
        conversationId: String,
        messageId: String,
        optionId: String,
    ): Result<Unit> = try {
        val updated = api.votePoll(conversationId, messageId, VoteRequest(optionId))
        messageDao.upsert(updated.toEntity())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.toFriendlyError())
    }

    suspend fun retry(clientMessageId: String) {
        messageDao.setStatus(clientMessageId, MessageStatus.SENDING.name)
        outboxDao.makeReady(clientMessageId)
        scheduleOutbox()
        scope.launch { processOutbox() }
    }

    suspend fun markRead(conversationId: String) {
        val seq = conversationDao.lastSeq(conversationId) ?: return
        conversationDao.markRead(conversationId)
        if (seq > 0) {
            runCatching { api.markRead(conversationId, ReadRequest(seq)) }
        }
    }

    fun startRealtime() {
        if (realtimeJob?.isActive == true) return
        realtimeJob = scope.launch {
            realtime.events.collect { event ->
                when (event) {
                    RealtimeEvent.Connected -> {
                        conversationsRepository.refresh()
                        processOutbox()
                    }

                    is RealtimeEvent.MessageNew -> onIncoming(event.message)
                    is RealtimeEvent.MessageUpdated -> onUpdated(event.message)
                    is RealtimeEvent.Disconnected -> Unit
                }
            }
        }
    }

    fun stopRealtime() {
        realtimeJob?.cancel()
        realtimeJob = null
    }

    private suspend fun onUpdated(message: MessageDto) {
        messageDao.upsert(message.toEntity())
    }

    private suspend fun onIncoming(message: MessageDto) {
        message.clientMessageId?.let { messageDao.deleteByClientId(it) }
        messageDao.upsert(message.toEntity())
        val currentUserId = currentUserId()
        val rows = conversationDao.updateLastMessage(
            id = message.conversationId,
            preview = message.body,
            at = message.createdAt,
            seq = message.seq,
            unread = if (message.senderId == currentUserId) 0 else 1,
        )
        if (rows == 0) {
            conversationsRepository.refresh()
        }
    }

    suspend fun processPendingNow() = processOutbox()

    private fun scheduleOutbox() {
        val request = OneTimeWorkRequestBuilder<OutboxWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .build()
        workManager.get().enqueueUniqueWork(OUTBOX_WORK, ExistingWorkPolicy.KEEP, request)
    }

    private suspend fun processOutbox() {
        if (tokenStore.currentAccessToken() == null) tokenStore.load()
        if (!processing.compareAndSet(false, true)) return
        try {
            while (true) {
                val due = outboxDao.due(System.currentTimeMillis())
                if (due.isEmpty()) break
                for (item in due) {
                    sendItem(item)
                }
            }
        } finally {
            processing.set(false)
            if (outboxDao.due(System.currentTimeMillis()).isNotEmpty()) {
                scope.launch { processOutbox() }
            }
        }
    }

    private suspend fun sendItem(item: OutboxEntity) {
        try {
            val sent = api.sendMessage(
                item.conversationId,
                SendMessageRequest(
                    clientMessageId = item.clientMessageId,
                    type = item.type,
                    body = item.body,
                    attachment = decodeAttachment(item.attachmentJson),
                    poll = decodePoll(item.pollJson),
                ),
            )
            messageDao.deleteByClientId(item.clientMessageId)
            messageDao.upsert(sent.toEntity(currentUser()?.name))
            outboxDao.remove(item.clientMessageId)
            conversationDao.updateLastMessage(
                id = item.conversationId,
                preview = sent.body ?: item.body,
                at = sent.createdAt,
                seq = sent.seq,
                unread = 0,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val attempts = item.attempts + 1
            if (attempts >= MAX_ATTEMPTS) {
                messageDao.setStatus(item.clientMessageId, MessageStatus.FAILED.name)
                outboxDao.retryLater(item.clientMessageId, Long.MAX_VALUE)
            } else {
                val backoff = 1_000L shl (attempts - 1)
                outboxDao.retryLater(item.clientMessageId, System.currentTimeMillis() + backoff)
                scope.launch {
                    delay(backoff + 100)
                    processOutbox()
                }
            }
        }
    }

    private fun currentUser() =
        (authRepository.session.value as? SessionState.SignedIn)?.user

    private fun currentUserId(): String? = currentUser()?.id

    private companion object {
        const val MAX_ATTEMPTS = 5
        const val OUTBOX_WORK = "kasiel-outbox"
    }
}
