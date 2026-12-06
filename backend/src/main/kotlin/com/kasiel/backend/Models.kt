package com.kasiel.backend

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class User(
    val id: String,
    val name: String,
    val phone: String,
    val bio: String? = null,
    val color: String? = null,
    val online: Boolean = false,
    val lastSeenAt: Long? = null,
)

@Serializable
data class OtpRequest(val phone: String)

@Serializable
data class OtpChallenge(
    val challengeId: String,
    val expiresAt: Long,
    val channel: String = "sms",
    val debugCode: String? = null,
)

@Serializable
data class VerifyRequest(val challengeId: String, val code: String)

@Serializable
data class AuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Int = 3600,
    val user: User,
)

@Serializable
data class UpdateProfileRequest(val name: String? = null, val bio: String? = null)

@Serializable
data class ContactsResponse(val items: List<User>)

@Serializable
data class Conversation(
    val id: String,
    val kind: String,
    val title: String? = null,
    val participants: List<User>,
    val lastMessagePreview: String? = null,
    val lastMessageAt: Long = 0,
    val lastSeq: Long = 0,
    val unreadCount: Int = 0,
)

@Serializable
data class ConversationsResponse(val items: List<Conversation>)

@Serializable
data class CreateConversationRequest(
    val kind: String,
    val title: String? = null,
    val participantIds: List<String> = emptyList(),
)

@Serializable
data class Attachment(
    val key: String,
    val kind: String = "file",
    val name: String? = null,
    val mimeType: String? = null,
    val size: Long = 0,
    val url: String? = null,
    val durationMs: Long = 0,
)

@Serializable
data class PollOption(val id: String, val text: String, val votes: Int = 0)

@Serializable
data class Poll(val question: String, val options: List<PollOption>)

@Serializable
data class Message(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val type: String = "text",
    val body: String? = null,
    val attachment: Attachment? = null,
    val poll: Poll? = null,
    val seq: Long = 0,
    val status: String = "SENT",
    val createdAt: Long = 0,
    val clientMessageId: String? = null,
    val replyToId: String? = null,
)

@Serializable
data class MessagesResponse(val items: List<Message>, val hasMore: Boolean = false)

@Serializable
data class SendMessageRequest(
    val clientMessageId: String,
    val type: String = "text",
    val body: String = "",
    val replyToId: String? = null,
    val attachment: Attachment? = null,
    val poll: Poll? = null,
)

@Serializable
data class ReadRequest(val seq: Long = 0)

@Serializable
data class ReadResponse(val ok: Boolean = true, val seq: Long)

@Serializable
data class VoteRequest(val optionId: String)

@Serializable
data class CreateAttachmentRequest(
    val name: String,
    val mimeType: String,
    val size: Long,
    val kind: String = "file",
)

@Serializable
data class AttachmentUpload(
    val key: String,
    val kind: String,
    val name: String?,
    val mimeType: String?,
    val size: Long,
    val url: String,
    val uploadUrl: String,
    val downloadUrl: String,
    val method: String = "PUT",
    val expiresIn: Int = 900,
)

@Serializable
data class PushTokenRequest(val token: String, val platform: String)

@Serializable
data class PushTokenResponse(val ok: Boolean = true)

@Serializable
data class Problem(
    val type: String = "about:blank",
    val title: String,
    val status: Int,
    val detail: String = "",
)

@Serializable
data class Envelope(
    val v: Int = 1,
    val type: String,
    val eventId: String,
    val ts: Long,
    val data: JsonElement,
)
