package com.kasiel.messenger.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class ConversationDto(
    val id: String,
    val kind: String = "direct",
    val title: String? = null,
    val participants: List<UserDto> = emptyList(),
    val lastMessagePreview: String? = null,
    val lastMessageAt: Long = 0,
    val lastSeq: Long = 0,
    val unreadCount: Int = 0,
)

@Serializable
data class ConversationsResponseDto(val items: List<ConversationDto> = emptyList())

@Serializable
data class MessageDto(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val type: String = "text",
    val body: String? = null,
    val seq: Long = 0,
    val status: String = "SENT",
    val createdAt: Long = 0,
    val clientMessageId: String? = null,
    val replyToId: String? = null,
    val attachment: AttachmentDto? = null,
)

@Serializable
data class MessagesResponseDto(
    val items: List<MessageDto> = emptyList(),
    val hasMore: Boolean = false,
)

@Serializable
data class SendMessageRequest(
    val clientMessageId: String,
    val type: String = "text",
    val body: String,
    val replyToId: String? = null,
    val attachment: AttachmentDto? = null,
)

@Serializable
data class ReadRequest(val seq: Long)

@Serializable
data class ReadResponse(val ok: Boolean = true, val seq: Long = 0)
