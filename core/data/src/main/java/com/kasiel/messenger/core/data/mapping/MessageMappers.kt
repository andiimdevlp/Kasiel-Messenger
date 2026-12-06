package com.kasiel.messenger.core.data.mapping

import com.kasiel.messenger.core.data.model.Conversation
import com.kasiel.messenger.core.data.model.Message
import com.kasiel.messenger.core.data.model.MessageStatus
import com.kasiel.messenger.core.database.entity.ConversationEntity
import com.kasiel.messenger.core.database.entity.MessageEntity
import com.kasiel.messenger.core.network.dto.ConversationDto
import com.kasiel.messenger.core.network.dto.MessageDto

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
    )
}

internal fun ConversationEntity.toDomain(): Conversation = Conversation(
    id = id,
    title = title,
    kind = kind,
    lastMessagePreview = lastMessagePreview,
    lastMessageAt = lastMessageAt,
    unreadCount = unreadCount,
)

internal fun MessageDto.toEntity(senderName: String? = null): MessageEntity = MessageEntity(
    id = id,
    clientMessageId = clientMessageId,
    conversationId = conversationId,
    senderId = senderId,
    senderName = senderName,
    body = body.orEmpty(),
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
)
