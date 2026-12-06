package com.kasiel.messenger.core.data.media

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class AudioClip(
    val file: File,
    val durationMs: Long,
)

@Singleton
class AudioRecorder @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private var recorder: MediaRecorder? = null
    private var output: File? = null
    private var startedAt = 0L

    fun start(): Result<Unit> = runCatching {
        if (recorder != null) return@runCatching
        val file = File(context.cacheDir, "audio_${System.currentTimeMillis()}.m4a")
        val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mediaRecorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(64_000)
            setAudioSamplingRate(44_100)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = mediaRecorder
        output = file
        startedAt = System.currentTimeMillis()
    }

    fun stop(): Result<AudioClip> = runCatching {
        val mediaRecorder = recorder ?: error("Nenhuma gravação em andamento.")
        val file = output ?: error("Arquivo de áudio ausente.")
        val duration = System.currentTimeMillis() - startedAt
        try {
            mediaRecorder.stop()
        } finally {
            mediaRecorder.release()
            recorder = null
            output = null
        }
        require(file.exists() && file.length() > 0) { "Gravação muito curta." }
        AudioClip(file = file, durationMs = duration)
    }

    fun cancel() {
        runCatching {
            recorder?.stop()
        }
        runCatching {
            recorder?.release()
        }
        recorder = null
        output?.delete()
        output = null
    }
}
