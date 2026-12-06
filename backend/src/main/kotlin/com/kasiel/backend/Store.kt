package com.kasiel.backend

import java.util.UUID

class ConversationRecord(
    val id: String,
    val kind: String,
    var title: String?,
    val participantIds: MutableList<String>,
    var lastMessagePreview: String? = null,
    var lastMessageAt: Long = 0,
    var lastSeq: Long = 0,
)

private data class OtpRecord(val phone: String, val expiresAt: Long)
private data class AttachmentRecord(val bytes: ByteArray?, val mimeType: String)

class Store {

    private val users = LinkedHashMap<String, User>()
    private val conversations = LinkedHashMap<String, ConversationRecord>()
    private val messagesByConversation = LinkedHashMap<String, MutableList<Message>>()
    private val messages = LinkedHashMap<String, Message>()
    private val clientIds = HashMap<String, String>()
    private val reads = HashMap<String, Long>()
    private val otps = HashMap<String, OtpRecord>()
    private val pollVotes = HashMap<String, MutableSet<String>>()
    private val attachments = HashMap<String, AttachmentRecord>()
    private val pushTokens = LinkedHashMap<String, PushTokenRequest>()

    init {
        seed()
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
        return message
    }

    @Synchronized
    fun markRead(me: User, conversationId: String, seq: Long): Long? {
        val conv = conversations[conversationId] ?: return null
        if (me.id !in conv.participantIds) return null
        val value = if (seq > 0) seq else conv.lastSeq
        reads["${me.id}:${conv.id}"] = value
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
    fun createAttachment(request: CreateAttachmentRequest, origin: String): AttachmentUpload {
        val safeName = request.name.replace(Regex("[^\\w.\\-]"), "_")
        val key = "uploads/${UUID.randomUUID()}-$safeName"
        val url = "$origin/mock-upload/$key"
        attachments[key] = AttachmentRecord(null, request.mimeType)
        return AttachmentUpload(
            key = key,
            kind = request.kind,
            name = request.name,
            mimeType = request.mimeType,
            size = request.size,
            url = url,
            uploadUrl = url,
            downloadUrl = url,
        )
    }

    @Synchronized
    fun storeAttachment(key: String, bytes: ByteArray, mimeType: String?) {
        attachments[key] = AttachmentRecord(bytes, mimeType ?: "application/octet-stream")
    }

    @Synchronized
    fun attachment(key: String): Pair<ByteArray, String>? {
        val record = attachments[key] ?: return null
        val bytes = record.bytes ?: return null
        return bytes to record.mimeType
    }

    @Synchronized
    fun registerPushToken(me: User, request: PushTokenRequest) {
        pushTokens["${me.id}:${request.token}"] = request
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
