package com.kasiel.messenger.core.network

import com.kasiel.messenger.core.network.dto.MessageDto
import kotlinx.coroutines.flow.Flow

sealed interface RealtimeEvent {
    data object Connected : RealtimeEvent
    data class MessageNew(val message: MessageDto) : RealtimeEvent
    data class MessageUpdated(val message: MessageDto) : RealtimeEvent
    data class Disconnected(val reason: String?) : RealtimeEvent
}

interface RealtimeSource {
    val events: Flow<RealtimeEvent>
    fun connect()
    fun disconnect()
}
