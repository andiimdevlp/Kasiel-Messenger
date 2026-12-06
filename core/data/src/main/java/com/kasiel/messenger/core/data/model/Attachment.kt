package com.kasiel.messenger.core.data.model

data class Attachment(
    val key: String,
    val kind: String,
    val name: String?,
    val mimeType: String?,
    val size: Long,
    val url: String?,
    val durationMs: Long = 0,
)
