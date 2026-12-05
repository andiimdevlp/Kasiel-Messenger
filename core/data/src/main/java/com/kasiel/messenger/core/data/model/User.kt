package com.kasiel.messenger.core.data.model

data class User(
    val id: String,
    val name: String,
    val phone: String,
    val bio: String? = null,
    val colorHex: String? = null,
    val online: Boolean = false,
) {
    val initial: String
        get() = name.trim().take(1).uppercase().ifEmpty { "?" }
}
