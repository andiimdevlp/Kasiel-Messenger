package com.kasiel.messenger.core.data.model

enum class MessageStatus {
    SENDING,
    SENT,
    FAILED,
}

data class Message(
    val id: String,
    val clientMessageId: String?,
    val conversationId: String,
    val senderId: String,
    val senderName: String?,
    val body: String,
    val seq: Long,
    val status: MessageStatus,
    val createdAt: Long,
    val isMine: Boolean,
    val type: String = "text",
    val attachment: Attachment? = null,
    val poll: Poll? = null,
)
