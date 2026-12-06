package com.kasiel.messenger.core.network

import com.kasiel.messenger.core.network.dto.MessageDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.net.URLEncoder
import kotlin.math.min

@Serializable
private data class SocketEnvelope(
    val v: Int = 1,
    val type: String,
    val eventId: String? = null,
    val ts: Long = 0,
    val data: JsonElement? = null,
)

class KasielSocket(
    private val client: OkHttpClient,
    private val json: Json,
    private val baseUrl: String,
    private val tokenProvider: () -> String?,
) : RealtimeSource {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _events = MutableSharedFlow<RealtimeEvent>(
        extraBufferCapacity = 64,
    )
    override val events: Flow<RealtimeEvent> = _events.asSharedFlow()

    @Volatile
    private var shouldConnect = false

    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var attempts = 0

    override fun connect() {
        shouldConnect = true
        if (webSocket == null) open()
    }

    override fun disconnect() {
        shouldConnect = false
        reconnectJob?.cancel()
        reconnectJob = null
        webSocket?.close(1000, "bye")
        webSocket = null
    }

    private fun open() {
        if (!shouldConnect) return
        val token = tokenProvider() ?: return
        val wsUrl = baseUrl
            .replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://")
            .trimEnd('/') + "/v1/ws?token=" + URLEncoder.encode(token, Charsets.UTF_8.name())

        val request = Request.Builder().url(wsUrl).build()
        webSocket = client.newWebSocket(request, listener)
    }

    private fun scheduleReconnect() {
        if (!shouldConnect) return
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            val delayMs = min(30_000L, 1_000L shl attempts.coerceAtMost(5))
            attempts++
            delay(delayMs)
            if (shouldConnect) open()
        }
    }

    private val listener = object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            attempts = 0
            _events.tryEmit(RealtimeEvent.Connected)
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            val envelope = runCatching {
                json.decodeFromString<SocketEnvelope>(text)
            }.getOrNull() ?: return

            val data = envelope.data ?: return
            val message = runCatching {
                json.decodeFromJsonElement<MessageDto>(data)
            }.getOrNull() ?: return
            when (envelope.type) {
                "message.new" -> _events.tryEmit(RealtimeEvent.MessageNew(message))
                "message.updated" -> _events.tryEmit(RealtimeEvent.MessageUpdated(message))
            }
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(1000, null)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            this@KasielSocket.webSocket = null
            _events.tryEmit(RealtimeEvent.Disconnected(reason))
            scheduleReconnect()
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            this@KasielSocket.webSocket = null
            _events.tryEmit(RealtimeEvent.Disconnected(t.message))
            scheduleReconnect()
        }
    }
}
