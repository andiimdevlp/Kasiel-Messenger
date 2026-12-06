package com.kasiel.backend.storage

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Armazenamento local em disco. Padrão atual: não depende de nuvem.
 * O conteúdo fica em STORAGE_DIR (default: data/uploads) e o content-type em um sidecar .meta.
 */
class LocalAttachmentStorage(
    private val root: File,
) : AttachmentStorage {

    override val mode: String = "local"

    init {
        root.mkdirs()
    }

    override suspend fun targets(key: String, contentType: String, origin: String): UploadTargets {
        val url = "$origin/mock-upload/$key"
        return UploadTargets(uploadUrl = url, downloadUrl = url)
    }

    override suspend fun put(key: String, bytes: ByteArray, contentType: String) = withContext(Dispatchers.IO) {
        val file = resolve(key)
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
        metaFile(file).writeText(contentType)
    }

    override suspend fun get(key: String): StoredObject? = withContext(Dispatchers.IO) {
        val file = resolve(key)
        if (!file.exists()) return@withContext null
        val type = metaFile(file).takeIf { it.exists() }?.readText()
            ?: "application/octet-stream"
        StoredObject(bytes = file.readBytes(), contentType = type)
    }

    override suspend fun delete(key: String) = withContext(Dispatchers.IO) {
        val file = resolve(key)
        file.delete()
        metaFile(file).delete()
        Unit
    }

    private fun resolve(key: String): File {
        val cleaned = key.replace("\\", "/").trimStart('/')
        require(!cleaned.contains("..")) { "Chave de anexo inválida." }
        val file = File(root, cleaned)
        val canonicalRoot = root.canonicalPath
        require(file.canonicalPath.startsWith(canonicalRoot)) { "Chave de anexo fora do diretório." }
        return file
    }

    private fun metaFile(file: File): File = File(file.path + ".meta")
}
