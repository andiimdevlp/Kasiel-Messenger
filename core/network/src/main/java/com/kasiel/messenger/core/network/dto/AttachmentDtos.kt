package com.kasiel.messenger.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class AttachmentDto(
    val key: String,
    val kind: String = "file",
    val name: String? = null,
    val mimeType: String? = null,
    val size: Long = 0,
    val url: String? = null,
    val durationMs: Long = 0,
)

@Serializable
data class CreateAttachmentRequest(
    val name: String,
    val mimeType: String,
    val size: Long,
    val kind: String = "file",
)

@Serializable
data class AttachmentUploadDto(
    val key: String,
    val kind: String = "file",
    val name: String? = null,
    val mimeType: String? = null,
    val size: Long = 0,
    val url: String? = null,
    val uploadUrl: String,
    val downloadUrl: String? = null,
    val durationMs: Long = 0,
    val method: String = "PUT",
    val expiresIn: Int = 900,
)
