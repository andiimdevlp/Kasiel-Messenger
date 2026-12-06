package com.kasiel.messenger.core.data.mapping

import com.kasiel.messenger.core.data.model.Attachment
import com.kasiel.messenger.core.data.model.Conversation
import com.kasiel.messenger.core.data.model.Message
import com.kasiel.messenger.core.data.model.MessageStatus
import com.kasiel.messenger.core.data.model.Poll
import com.kasiel.messenger.core.data.model.PollOption
import com.kasiel.messenger.core.database.entity.ConversationEntity
import com.kasiel.messenger.core.database.entity.MessageEntity
import com.kasiel.messenger.core.network.dto.AttachmentDto
import com.kasiel.messenger.core.network.dto.ConversationDto
import com.kasiel.messenger.core.network.dto.MessageDto
import com.kasiel.messenger.core.network.dto.PollDto
import kotlinx.serialization.json.Json

private val attachmentJson = Json { ignoreUnknownKeys = true }

internal fun AttachmentDto.toDomain(): Attachment = Attachment(
    key = key,
    kind = kind,
    name = name,
    mimeType = mimeType,
    size = size,
    url = url,
    durationMs = durationMs,
)

internal fun encodeAttachment(dto: AttachmentDto?): String? =
    dto?.let { attachmentJson.encodeToString(AttachmentDto.serializer(), it) }

internal fun decodeAttachment(raw: String?): AttachmentDto? =
    raw?.let {
        runCatching { attachmentJson.decodeFromString(AttachmentDto.serializer(), it) }.getOrNull()
    }

internal fun encodePoll(dto: PollDto?): String? =
    dto?.let { attachmentJson.encodeToString(PollDto.serializer(), it) }

internal fun decodePoll(raw: String?): PollDto? =
    raw?.let { runCatching { attachmentJson.decodeFromString(PollDto.serializer(), it) }.getOrNull() }

internal fun PollDto.toDomain(): Poll = Poll(
    question = question,
    options = options.map { PollOption(id = it.id, text = it.text, votes = it.votes) },
)

internal fun ConversationDto.toEntity(currentUserId: String?): ConversationEntity {
    val other = participants.firstOrNull { it.id != currentUserId }
    return ConversationEntity(
        id = id,
        kind = kind,
        title = title ?: other?.name ?: "Conversa",
        lastMessagePreview = lastMessagePreview,
        lastMessageAt = lastMessageAt,
        lastSeq = lastSeq,
        unreadCount = unreadCount,
        muted = false,
    )
}

internal fun ConversationEntity.toDomain(): Conversation = Conversation(
    id = id,
    title = title,
    kind = kind,
    lastMessagePreview = lastMessagePreview,
    lastMessageAt = lastMessageAt,
    unreadCount = unreadCount,
    muted = muted,
)

internal fun MessageDto.toEntity(senderName: String? = null): MessageEntity = MessageEntity(
    id = id,
    clientMessageId = clientMessageId,
    conversationId = conversationId,
    senderId = senderId,
    senderName = senderName,
    body = body.orEmpty(),
    type = type,
    attachmentJson = encodeAttachment(attachment),
    pollJson = encodePoll(poll),
    seq = seq,
    status = MessageStatus.SENT.name,
    createdAt = createdAt,
)

internal fun MessageEntity.toDomain(currentUserId: String?): Message = Message(
    id = id,
    clientMessageId = clientMessageId,
    conversationId = conversationId,
    senderId = senderId,
    senderName = senderName,
    body = body.orEmpty(),
    seq = seq,
    status = runCatching { MessageStatus.valueOf(status) }.getOrDefault(MessageStatus.SENT),
    createdAt = createdAt,
    isMine = senderId == currentUserId,
    type = type,
    attachment = decodeAttachment(attachmentJson)?.toDomain(),
    poll = decodePoll(pollJson)?.toDomain(),
)
