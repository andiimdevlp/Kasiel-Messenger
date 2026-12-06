package com.kasiel.backend

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

private val storeLog = LoggerFactory.getLogger("KasielStore")

class ConversationRecord(
    val id: String,
    val kind: String,
    var title: String?,
    val participantIds: MutableList<String>,
    var lastMessagePreview: String? = null,
    var lastMessageAt: Long = 0,
    var lastSeq: Long = 0,
)

@Serializable
internal data class ConversationSnapshot(
    val id: String,
    val kind: String,
    val title: String? = null,
    val participantIds: List<String> = emptyList(),
    val lastMessagePreview: String? = null,
    val lastMessageAt: Long = 0,
    val lastSeq: Long = 0,
)

@Serializable
internal data class StoreSnapshot(
    val users: List<User> = emptyList(),
    val conversations: List<ConversationSnapshot> = emptyList(),
    val messages: List<Message> = emptyList(),
    val reads: Map<String, Long> = emptyMap(),
    val clientIds: Map<String, String> = emptyMap(),
    val pollVotes: Map<String, List<String>> = emptyMap(),
    val pushTokens: List<PushTokenRequest> = emptyList(),
)

private data class OtpRecord(val phone: String, val expiresAt: Long)

class Store(private val stateFile: File? = null) {

    private val snapshotJson = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    private val users = LinkedHashMap<String, User>()
    private val conversations = LinkedHashMap<String, ConversationRecord>()
    private val messagesByConversation = LinkedHashMap<String, MutableList<Message>>()
    private val messages = LinkedHashMap<String, Message>()
    private val clientIds = HashMap<String, String>()
    private val reads = HashMap<String, Long>()
    private val otps = HashMap<String, OtpRecord>()
    private val pollVotes = HashMap<String, MutableSet<String>>()
    private val pushTokens = LinkedHashMap<String, PushTokenRequest>()

    init {
        restoreOrSeed()
    }

    @Synchronized
    fun userFromToken(token: String?): User? {
        if (token == null) return null
        val id = token.removePrefix("mock.")
        return users[id]
    }

    @Synchronized
    fun requestOtp(phone: String): OtpChallenge {
        val challengeId = "ch-${UUID.randomUUID()}"
        val expiresAt = now() + 5 * 60_000
        otps[challengeId] = OtpRecord(phone, expiresAt)
        return OtpChallenge(
            challengeId = challengeId,
            expiresAt = expiresAt,
            debugCode = "428310",
        )
    }

    @Synchronized
    fun verify(challengeId: String, code: String): AuthResponse? {
        val challenge = otps[challengeId] ?: return null
        if (challenge.expiresAt < now()) return null
        if (code != "428310") return null
        val normalized = challenge.phone.filter(Char::isDigit)
        val user = users.values.firstOrNull {
            it.phone.filter(Char::isDigit) == normalized
        } ?: users.getValue("u_lucas")
        otps.remove(challengeId)
        return AuthResponse(
            accessToken = "mock.${user.id}",
            refreshToken = "refresh.${user.id}",
            user = user,
        )
    }

    @Synchronized
    fun findUser(id: String): User? = users[id]

    @Synchronized
    fun updateProfile(id: String, request: UpdateProfileRequest): User? {
        val current = users[id] ?: return null
        val updated = current.copy(
            name = request.name?.trim()?.takeIf { it.isNotEmpty() } ?: current.name,
            bio = request.bio ?: current.bio,
        )
        users[id] = updated
        persist()
        return updated
    }

    @Synchronized
    fun contacts(me: User): List<User> = users.values.filter { it.id != me.id }

    @Synchronized
    fun conversations(me: User): List<Conversation> =
        conversations.values
            .filter { me.id in it.participantIds }
            .sortedByDescending { it.lastMessageAt }
            .map { serializeConversation(it, me.id) }

    @Synchronized
    fun createConversation(me: User, request: CreateConversationRequest): Conversation? {
        if (request.participantIds.isEmpty()) return null
        val id = "c_${UUID.randomUUID().toString().take(8)}"
        val conv = ConversationRecord(
            id = id,
            kind = if (request.kind == "group") "group" else "direct",
            title = request.title,
            participantIds = (listOf(me.id) + request.participantIds).distinct().toMutableList(),
            lastMessageAt = now(),
        )
        conversations[id] = conv
        messagesByConversation[id] = mutableListOf()
        persist()
        return serializeConversation(conv, me.id)
    }

    @Synchronized
    fun messages(
        me: User,
        conversationId: String,
        after: Long,
        before: Long,
        limit: Int,
    ): MessagesResponse? {
        if (me.id !in conversations[conversationId]?.participantIds.orEmpty()) return null
        var items = messagesByConversation[conversationId].orEmpty()
        if (after > 0) items = items.filter { it.seq > after }
        if (before > 0) items = items.filter { it.seq < before }
        items = items.takeLast(limit.coerceIn(1, 100))
        return MessagesResponse(items = items, hasMore = false)
    }

    @Synchronized
    fun sendMessage(me: User, conversationId: String, request: SendMessageRequest): Message? {
        val conv = conversations[conversationId] ?: return null
        if (me.id !in conv.participantIds) return null
        if (request.body.isBlank() && request.attachment == null && request.poll == null) return null

        clientIds[request.clientMessageId]?.let { existingId -> return messages[existingId] }

        val seq = ++conv.lastSeq
        val message = Message(
            id = "m_${conv.id}_$seq",
            conversationId = conv.id,
            senderId = me.id,
            type = request.type,
            body = request.body.ifBlank { null },
            attachment = request.attachment,
            poll = request.poll?.let { poll ->
                poll.copy(options = poll.options.mapIndexed { index, option ->
                    option.copy(id = option.id.ifBlank { "opt_${index + 1}" })
                })
            },
            seq = seq,
            status = "SENT",
            createdAt = now(),
            clientMessageId = request.clientMessageId,
            replyToId = request.replyToId,
        )
        messages[message.id] = message
        clientIds[request.clientMessageId] = message.id
        messagesByConversation.getOrPut(conv.id) { mutableListOf() } += message
        conv.lastMessagePreview = message.body ?: "[${message.type}]"
        conv.lastMessageAt = message.createdAt
        reads["${me.id}:${conv.id}"] = seq
        persist()
        return message
    }

    @Synchronized
    fun markRead(me: User, conversationId: String, seq: Long): Long? {
        val conv = conversations[conversationId] ?: return null
        if (me.id !in conv.participantIds) return null
        val value = if (seq > 0) seq else conv.lastSeq
        reads["${me.id}:${conv.id}"] = value
        persist()
        return value
    }

    @Synchronized
    fun vote(me: User, conversationId: String, messageId: String, optionId: String): Message? {
        val conv = conversations[conversationId] ?: return null
        if (me.id !in conv.participantIds) return null
        val message = messages[messageId] ?: return null
        val poll = message.poll ?: return null
        val voters = pollVotes.getOrPut(messageId) { mutableSetOf() }
        if (voters.add(me.id)) {
            val updatedPoll = poll.copy(
                options = poll.options.map { option ->
                    if (option.id == optionId) option.copy(votes = option.votes + 1) else option
                },
            )
            val updated = message.copy(poll = updatedPoll)
            messages[message.id] = updated
            val list = messagesByConversation[conversationId]
            if (list != null) {
                val index = list.indexOfFirst { it.id == message.id }
                if (index >= 0) list[index] = updated
            }
            persist()
            return updated
        }
        return message
    }

    @Synchronized
    fun conversation(conversationId: String): ConversationRecord? = conversations[conversationId]

    @Synchronized
    fun participantIds(conversationId: String): List<String> =
        conversations[conversationId]?.participantIds.orEmpty()

    @Synchronized
    fun registerPushToken(me: User, request: PushTokenRequest) {
        pushTokens["${me.id}:${request.token}"] = request
        persist()
    }

    @Synchronized
    fun pushTokenCount(): Int = pushTokens.size

    private fun serializeConversation(conv: ConversationRecord, viewerId: String): Conversation {
        val read = reads["$viewerId:${conv.id}"] ?: 0
        val unread = messagesByConversation[conv.id].orEmpty()
            .count { it.seq > read && it.senderId != viewerId }
        return Conversation(
            id = conv.id,
            kind = conv.kind,
            title = conv.title,
            participants = conv.participantIds.mapNotNull { users[it] },
            lastMessagePreview = conv.lastMessagePreview,
            lastMessageAt = conv.lastMessageAt,
            lastSeq = conv.lastSeq,
            unreadCount = unread,
        )
    }

    private fun restoreOrSeed() {
        val file = stateFile
        if (file != null && file.exists()) {
            val restored = runCatching {
                val snapshot = snapshotJson.decodeFromString(StoreSnapshot.serializer(), file.readText())
                users.putAll(snapshot.users.associateBy { it.id })
                snapshot.conversations.forEach { item ->
                    conversations[item.id] = ConversationRecord(
                        id = item.id,
                        kind = item.kind,
                        title = item.title,
                        participantIds = item.participantIds.toMutableList(),
                        lastMessagePreview = item.lastMessagePreview,
                        lastMessageAt = item.lastMessageAt,
                        lastSeq = item.lastSeq,
                    )
                    messagesByConversation[item.id] = mutableListOf()
                }
                snapshot.messages.forEach { message ->
                    messages[message.id] = message
                    messagesByConversation.getOrPut(message.conversationId) { mutableListOf() } += message
                    message.clientMessageId?.let { clientIds[it] = message.id }
                }
                reads.putAll(snapshot.reads)
                snapshot.pollVotes.forEach { (id, voters) -> pollVotes[id] = voters.toMutableSet() }
                snapshot.pushTokens.forEach { pushTokens[it.token] = it }
                users.isNotEmpty()
            }.onFailure { error ->
                storeLog.warn("Falha ao ler ${file.path}; recriando seed.", error)
            }.getOrDefault(false)

            if (restored) {
                storeLog.info("Estado restaurado de ${file.path} (${users.size} usuários, ${messages.size} mensagens).")
                return
            }
        }
        seed()
        persist()
    }

    private fun persist() {
        val file = stateFile ?: return
        runCatching {
            file.parentFile?.mkdirs()
            val snapshot = StoreSnapshot(
                users = users.values.toList(),
                conversations = conversations.values.map { item ->
                    ConversationSnapshot(
                        id = item.id,
                        kind = item.kind,
                        title = item.title,
                        participantIds = item.participantIds.toList(),
                        lastMessagePreview = item.lastMessagePreview,
                        lastMessageAt = item.lastMessageAt,
                        lastSeq = item.lastSeq,
                    )
                },
                messages = messages.values.toList(),
                reads = reads.toMap(),
                clientIds = clientIds.toMap(),
                pollVotes = pollVotes.mapValues { it.value.toList() },
                pushTokens = pushTokens.values.toList(),
            )
            val temp = File(file.path + ".tmp")
            temp.writeText(snapshotJson.encodeToString(StoreSnapshot.serializer(), snapshot))
            runCatching {
                Files.move(
                    temp.toPath(),
                    file.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            }.onFailure {
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            Unit
        }.onFailure { error ->
            storeLog.error("Falha ao persistir estado em ${file.path}", error)
        }
    }

    private fun seed() {
        users["u_lucas"] = User(
            id = "u_lucas",
            name = "Lucas Silva",
            phone = "+55 11 98765-4321",
            bio = "Designer · São Paulo",
            color = "FF9F6B",
            online = true,
            lastSeenAt = now(),
        )
        users["u_ana"] = User(
            id = "u_ana",
            name = "Ana Lima",
            phone = "+55 11 98765-1234",
            bio = "Produtora",
            color = "5AA9FF",
            online = true,
            lastSeenAt = now(),
        )
        users["u_pedro"] = User(
            id = "u_pedro",
            name = "Pedro Costa",
            phone = "+55 11 99999-0001",
            bio = "Fotógrafo",
            color = "9B7BFF",
            online = false,
            lastSeenAt = now() - 3_600_000,
        )
        users["u_marina"] = User(
            id = "u_marina",
            name = "Marina",
            phone = "+55 11 99999-0002",
            bio = "Arquiteta",
            color = "4CC9A6",
            online = false,
            lastSeenAt = now() - 7_200_000,
        )

        users["u_anderson"] = User(
            id = "u_anderson",
            name = "Anderson",
            phone = "+55 62 98239-1269",
            bio = "Teste Kasiel",
            color = "07766F",
            online = true,
            lastSeenAt = now(),
        )
        users["u_kaua"] = User(
            id = "u_kaua",
            name = "Kauã",
            phone = "+55 62 92002-9776",
            bio = "Teste Kasiel",
            color = "FF9F6B",
            online = true,
            lastSeenAt = now(),
        )

        val ana = ConversationRecord(
            id = "c_ana",
            kind = "direct",
            title = null,
            participantIds = mutableListOf("u_lucas", "u_ana"),
            lastMessageAt = now() - 3_600_000,
        )
        conversations[ana.id] = ana
        messagesByConversation[ana.id] = mutableListOf()
        seedMessage(ana, "u_ana", "Oi, tudo bem?", 55)
        seedMessage(ana, "u_lucas", "Tudo ótimo! E você?", 52)
        seedMessage(ana, "u_ana", "Consegue revisar o contrato?", 49)
        seedMessage(ana, "u_lucas", "Consigo sim, mando até as 18h.", 46)
        seedMessage(ana, "u_ana", "Recebido, obrigada!", 30)
        reads["u_lucas:c_ana"] = 3

        val dois = ConversationRecord(
            id = "c_anderson_kaua",
            kind = "direct",
            title = null,
            participantIds = mutableListOf("u_anderson", "u_kaua"),
            lastMessageAt = now() - 900_000,
        )
        conversations[dois.id] = dois
        messagesByConversation[dois.id] = mutableListOf()
        seedMessage(dois, "u_anderson", "Oi, Kauã! Testando o Kasiel.", 25)
        seedMessage(dois, "u_kaua", "Oi, Anderson! Chegou certinho.", 23)

        val group = ConversationRecord(
            id = "c_familia",
            kind = "group",
            title = "Grupo Família",
            participantIds = mutableListOf("u_lucas", "u_ana", "u_pedro", "u_marina"),
            lastMessageAt = now() - 7_200_000,
        )
        conversations[group.id] = group
        messagesByConversation[group.id] = mutableListOf()
        seedMessage(group, "u_ana", "Bom dia a todos!", 120)
        seedMessage(group, "u_pedro", "Bom dia! Como foi?", 118)
        seedMessage(group, "u_marina", "Show, obrigada!", 110)
    }

    private fun seedMessage(
        conv: ConversationRecord,
        senderId: String,
        body: String,
        minutesAgo: Long,
    ) {
        val seq = ++conv.lastSeq
        val message = Message(
            id = "m_${conv.id}_$seq",
            conversationId = conv.id,
            senderId = senderId,
            body = body,
            seq = seq,
            createdAt = now() - minutesAgo * 60_000,
        )
        messages[message.id] = message
        messagesByConversation[conv.id]?.add(message)
        conv.lastMessagePreview = body
        conv.lastMessageAt = message.createdAt
    }

    companion object {
        fun now(): Long = System.currentTimeMillis()
    }
}
