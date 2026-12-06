package com.kasiel.messenger.core.data.model

data class Conversation(
    val id: String,
    val title: String,
    val kind: String,
    val lastMessagePreview: String?,
    val lastMessageAt: Long,
    val unreadCount: Int,
    val muted: Boolean = false,
) {
    val isGroup: Boolean get() = kind == "group"
}
