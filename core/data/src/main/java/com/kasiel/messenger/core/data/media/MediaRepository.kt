package com.kasiel.messenger.core.data.media

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.kasiel.messenger.core.data.model.Attachment
import com.kasiel.messenger.core.network.KasielApi
import com.kasiel.messenger.core.network.dto.CreateAttachmentRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: KasielApi,
    private val client: OkHttpClient,
) {

    suspend fun upload(
        uri: Uri,
        kind: String,
        onProgress: (Int) -> Unit = {},
    ): Result<Attachment> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mime = resolver.getType(uri)
                ?: if (kind == "image") "image/jpeg" else "application/octet-stream"
            val name = displayName(resolver, uri)
                ?: if (kind == "image") "imagem.jpg" else "arquivo-${System.currentTimeMillis()}"
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Não foi possível ler o arquivo.")
            uploadBytes(bytes, name, mime, kind, durationMs = 0, onProgress = onProgress)
        }
    }

    suspend fun uploadAudio(
        file: File,
        durationMs: Long,
        onProgress: (Int) -> Unit = {},
    ): Result<Attachment> = withContext(Dispatchers.IO) {
        runCatching {
            require(file.exists() && file.length() > 0) { "Áudio vazio." }
            uploadBytes(
                bytes = file.readBytes(),
                name = file.name,
                mime = "audio/mp4",
                kind = "audio",
                durationMs = durationMs,
                onProgress = onProgress,
            )
        }
    }

    private suspend fun uploadBytes(
        bytes: ByteArray,
        name: String,
        mime: String,
        kind: String,
        durationMs: Long,
        onProgress: (Int) -> Unit,
    ): Attachment {
        require(bytes.isNotEmpty()) { "Arquivo vazio." }

        val created = api.createAttachment(
            CreateAttachmentRequest(
                name = name,
                mimeType = mime,
                size = bytes.size.toLong(),
                kind = kind,
            ),
        )

        val request = Request.Builder()
            .url(created.uploadUrl)
            .put(ProgressRequestBody(bytes, mime.toMediaTypeOrNull(), onProgress))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Falha no upload (${response.code}).")
            }
        }

        return Attachment(
            key = created.key,
            kind = kind,
            name = name,
            mimeType = mime,
            size = bytes.size.toLong(),
            url = created.downloadUrl ?: created.url,
            durationMs = durationMs,
        )
    }

    private class ProgressRequestBody(
        private val bytes: ByteArray,
        private val mediaType: MediaType?,
        private val onProgress: (Int) -> Unit,
    ) : RequestBody() {
        override fun contentType(): MediaType? = mediaType
        override fun contentLength(): Long = bytes.size.toLong()

        override fun writeTo(sink: BufferedSink) {
            val chunkSize = 64 * 1024
            var written = 0
            while (written < bytes.size) {
                val count = minOf(chunkSize, bytes.size - written)
                sink.write(bytes, written, count)
                written += count
                onProgress((written * 100) / bytes.size)
            }
        }
    }

    private fun displayName(resolver: ContentResolver, uri: Uri): String? {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) {
                return cursor.getString(index)
            }
        }
        return null
    }
}
