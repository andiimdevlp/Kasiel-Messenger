package com.kasiel.messenger.feature.chat

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kasiel.messenger.core.data.conversations.ConversationsRepository
import com.kasiel.messenger.core.data.media.AudioRecorder
import com.kasiel.messenger.core.data.media.MediaRepository
import com.kasiel.messenger.core.data.messages.MessageRepository
import com.kasiel.messenger.core.data.model.Message
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatUiState(
    val conversationId: String = "",
    val title: String = "Conversa",
    val isGroup: Boolean = false,
    val muted: Boolean = false,
    val messages: List<Message> = emptyList(),
    val loading: Boolean = true,
    val uploading: Boolean = false,
    val uploadProgress: Int = 0,
    val recording: Boolean = false,
    val recordSeconds: Int = 0,
    val error: String? = null,
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val conversationsRepository: ConversationsRepository,
    private val messageRepository: MessageRepository,
    private val mediaRepository: MediaRepository,
    private val audioRecorder: AudioRecorder,
) : ViewModel() {

    private val conversationId: String = checkNotNull(savedStateHandle["conversationId"])

    private data class LocalState(
        val loading: Boolean = true,
        val uploading: Boolean = false,
        val uploadProgress: Int = 0,
        val recording: Boolean = false,
        val recordSeconds: Int = 0,
        val error: String? = null,
    )

    private val local = MutableStateFlow(LocalState())
    private var recordTimer: Job? = null

    val uiState: StateFlow<ChatUiState> = combine(
        conversationsRepository.observeConversation(conversationId),
        messageRepository.observe(conversationId),
        local,
    ) { conversation, messages, state ->
        ChatUiState(
            conversationId = conversationId,
            title = conversation?.title ?: "Conversa",
            isGroup = conversation?.isGroup == true,
            muted = conversation?.muted == true,
            messages = messages,
            loading = state.loading,
            uploading = state.uploading,
            uploadProgress = state.uploadProgress,
            recording = state.recording,
            recordSeconds = state.recordSeconds,
            error = state.error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatUiState(),
    )

    init {
        load()
    }

    fun toggleMute() {
        val muted = !uiState.value.muted
        viewModelScope.launch {
            conversationsRepository.setMuted(conversationId, muted)
        }
    }

    fun load() {
        viewModelScope.launch {
            local.update { it.copy(loading = true, error = null) }
            val result = messageRepository.load(conversationId)
            messageRepository.markRead(conversationId)
            local.update {
                it.copy(loading = false, error = result.exceptionOrNull()?.message)
            }
        }
    }

    fun send(text: String) {
        if (text.isBlank()) return
        local.update { it.copy(error = null) }
        viewModelScope.launch {
            val result = messageRepository.send(conversationId, text)
            result.exceptionOrNull()?.let { error ->
                local.update { it.copy(error = error.message) }
            }
        }
    }

    fun sendPoll(question: String, options: List<String>) {
        local.update { it.copy(error = null) }
        viewModelScope.launch {
            val result = messageRepository.sendPoll(conversationId, question, options)
            result.exceptionOrNull()?.let { error ->
                local.update { it.copy(error = error.message) }
            }
        }
    }

    fun vote(messageId: String, optionId: String) {
        viewModelScope.launch {
            val result = messageRepository.votePoll(conversationId, messageId, optionId)
            result.exceptionOrNull()?.let { error ->
                local.update { it.copy(error = error.message) }
            }
        }
    }

    fun startRecording() {
        if (local.value.recording) return
        audioRecorder.start()
            .onSuccess {
                local.update { it.copy(recording = true, recordSeconds = 0, error = null) }
                recordTimer?.cancel()
                recordTimer = viewModelScope.launch {
                    while (isActive) {
                        delay(1_000)
                        local.update { it.copy(recordSeconds = it.recordSeconds + 1) }
                    }
                }
            }
            .onFailure { error ->
                local.update { it.copy(error = error.message ?: "Falha ao gravar áudio.") }
            }
    }

    fun stopRecording() {
        if (!local.value.recording) return
        recordTimer?.cancel()
        recordTimer = null
        val clip = audioRecorder.stop().getOrElse { error ->
            local.update {
                it.copy(recording = false, recordSeconds = 0, error = error.message ?: "Falha ao gravar.")
            }
            return
        }
        local.update { it.copy(recording = false, uploading = true, uploadProgress = 0) }
        viewModelScope.launch {
            mediaRepository.uploadAudio(clip.file, clip.durationMs) { progress ->
                local.update { it.copy(uploadProgress = progress) }
            }.onSuccess { attachment ->
                val result = messageRepository.send(
                    conversationId = conversationId,
                    text = "",
                    type = "audio",
                    attachment = attachment,
                )
                local.update {
                    it.copy(
                        uploading = false,
                        uploadProgress = 0,
                        recordSeconds = 0,
                        error = result.exceptionOrNull()?.message,
                    )
                }
            }.onFailure { error ->
                local.update {
                    it.copy(
                        uploading = false,
                        uploadProgress = 0,
                        error = error.message ?: "Falha no upload do áudio.",
                    )
                }
            }
        }
    }

    fun cancelRecording() {
        recordTimer?.cancel()
        recordTimer = null
        audioRecorder.cancel()
        local.update { it.copy(recording = false, recordSeconds = 0) }
    }

    fun sendImage(uri: Uri) = sendMedia(uri, kind = "image")

    fun sendFile(uri: Uri) = sendMedia(uri, kind = "file")

    private fun sendMedia(uri: Uri, kind: String) {
        local.update { it.copy(uploading = true, uploadProgress = 0, error = null) }
        viewModelScope.launch {
            mediaRepository.upload(uri, kind) { progress ->
                local.update { it.copy(uploadProgress = progress) }
            }
                .onSuccess { attachment ->
                    val result = messageRepository.send(
                        conversationId = conversationId,
                        text = "",
                        type = kind,
                        attachment = attachment,
                    )
                    local.update {
                        it.copy(uploading = false, uploadProgress = 0, error = result.exceptionOrNull()?.message)
                    }
                }
                .onFailure { error ->
                    local.update {
                        it.copy(uploading = false, uploadProgress = 0, error = error.message ?: "Falha no upload.")
                    }
                }
        }
    }

    fun retry(clientMessageId: String) {
        local.update { it.copy(error = null) }
        viewModelScope.launch {
            messageRepository.retry(clientMessageId)
        }
    }

    fun dismissError() {
        local.update { it.copy(error = null) }
    }
}
