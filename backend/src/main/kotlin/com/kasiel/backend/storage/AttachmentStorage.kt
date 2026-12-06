package com.kasiel.backend.storage

data class StoredObject(
    val bytes: ByteArray,
    val contentType: String,
)

data class UploadTargets(
    val uploadUrl: String,
    val downloadUrl: String,
)

/**
 * Abstração de armazenamento de anexos.
 * Hoje o padrão é local (disco); S3 fica pronto atrás da mesma interface.
 */
interface AttachmentStorage {
    val mode: String

    suspend fun targets(key: String, contentType: String, origin: String): UploadTargets

    suspend fun put(key: String, bytes: ByteArray, contentType: String)

    suspend fun get(key: String): StoredObject?

    suspend fun delete(key: String)
}
