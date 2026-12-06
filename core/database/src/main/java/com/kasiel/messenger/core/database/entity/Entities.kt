package com.kasiel.messenger.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val title: String,
    val lastMessagePreview: String?,
    val lastMessageAt: Long,
    val lastSeq: Long,
    val unreadCount: Int,
    val muted: Boolean = false,
)

@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["conversationId", "createdAt"]),
        Index(value = ["clientMessageId"], unique = true),
    ],
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val clientMessageId: String?,
    val conversationId: String,
    val senderId: String,
    val senderName: String?,
    val body: String?,
    val type: String = "text",
    val attachmentJson: String? = null,
    val pollJson: String? = null,
    val seq: Long,
    val status: String,
    val createdAt: Long,
)

@Entity(tableName = "outbox")
data class OutboxEntity(
    @PrimaryKey val clientMessageId: String,
    val conversationId: String,
    val body: String,
    val type: String = "text",
    val attachmentJson: String? = null,
    val pollJson: String? = null,
    val createdAt: Long,
    val attempts: Int = 0,
    val nextAttemptAt: Long = 0,
)
