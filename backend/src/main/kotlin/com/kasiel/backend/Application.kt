package com.kasiel.backend

import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.contentType
import io.ktor.server.request.host
import io.ktor.server.request.port
import io.ktor.server.request.receive
import io.ktor.server.request.receiveChannel
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import io.ktor.utils.io.readRemaining
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.io.readByteArray
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put
import com.kasiel.backend.storage.AttachmentStorage
import com.kasiel.backend.storage.StorageFactory
import org.slf4j.LoggerFactory
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

private val log = LoggerFactory.getLogger("KasielBackend")

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8085
    val stateFile = File(
        System.getenv("STATE_FILE")?.takeIf { it.isNotBlank() } ?: "data/state.json",
    )
    embeddedServer(Netty, port = port, host = "0.0.0.0") {
        module(storage = StorageFactory.fromEnv(), store = Store(stateFile))
    }.start(wait = true)
}

fun Application.module(
    storage: AttachmentStorage = StorageFactory.fromEnv(),
    store: Store = Store(),
) {
    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }
    val sockets = ConcurrentHashMap<String, MutableSet<io.ktor.server.websocket.DefaultWebSocketServerSession>>()

    suspend fun broadcast(
        type: String,
        data: JsonElement,
        participants: List<String>,
        exceptUserId: String? = null,
    ) {
        val envelope = Envelope(
            type = type,
            eventId = UUID.randomUUID().toString(),
            ts = Store.now(),
            data = data,
        )
        val text = json.encodeToString(Envelope.serializer(), envelope)
        participants.forEach { userId ->
            if (userId == exceptUserId) return@forEach
            sockets[userId]?.toList()?.forEach { session ->
                runCatching { session.send(Frame.Text(text)) }
            }
        }
    }

    install(ContentNegotiation) { json(json) }
    install(WebSockets)
    install(CallLogging)
    install(StatusPages) {
        exception<Throwable> { call, cause ->
            log.error("Erro na requisição", cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                Problem(title = "Erro interno", status = 500, detail = "Tente novamente."),
            )
        }
    }

    routing {
        get("/health") {
            call.respond(
                buildJsonObject {
                    put("status", "ok")
                    put("service", "kasiel-backend")
                    put("storage", storage.mode)
                },
            )
        }

        post("/v1/auth/otp") {
            val request = call.receive<OtpRequest>()
            call.respond(HttpStatusCode.Created, store.requestOtp(request.phone))
        }

        post("/v1/auth/verify") {
            val request = call.receive<VerifyRequest>()
            val response = store.verify(request.challengeId, request.code)
            if (response == null) {
                call.respond(
                    HttpStatusCode.Unauthorized,
                    Problem(title = "Código inválido", status = 401, detail = "Verifique e tente de novo."),
                )
            } else {
                call.respond(response)
            }
        }

        route("/v1") {
            get("/me") {
                val me = call.requireUser(store) ?: return@get
                call.respond(me)
            }

            patch("/me") {
                val me = call.requireUser(store) ?: return@patch
                val request = call.receive<UpdateProfileRequest>()
                val updated = store.updateProfile(me.id, request)
                if (updated == null) {
                    call.respond(HttpStatusCode.NotFound, Problem(title = "Usuário não encontrado", status = 404))
                } else {
                    call.respond(updated)
                }
            }

            get("/contacts") {
                val me = call.requireUser(store) ?: return@get
                call.respond(ContactsResponse(store.contacts(me)))
            }

            get("/conversations") {
                val me = call.requireUser(store) ?: return@get
                call.respond(ConversationsResponse(store.conversations(me)))
            }

            post("/conversations") {
                val me = call.requireUser(store) ?: return@post
                val request = call.receive<CreateConversationRequest>()
                val conversation = store.createConversation(me, request)
                if (conversation == null) {
                    call.respond(
                        HttpStatusCode.UnprocessableEntity,
                        Problem(title = "Participantes obrigatórios", status = 422),
                    )
                } else {
                    call.respond(HttpStatusCode.Created, conversation)
                }
            }

            get("/conversations/{id}/messages") {
                val me = call.requireUser(store) ?: return@get
                val conversationId = call.parameters["id"] ?: return@get
                val after = call.request.queryParameters["after"]?.toLongOrNull() ?: 0
                val before = call.request.queryParameters["before"]?.toLongOrNull() ?: 0
                val limit = call.request.queryParameters["limit"]?.toIntOrNull() ?: 50
                val response = store.messages(me, conversationId, after, before, limit)
                if (response == null) {
                    call.respond(HttpStatusCode.Forbidden, Problem(title = "Sem acesso", status = 403))
                } else {
                    call.respond(response)
                }
            }

            post("/conversations/{id}/messages") {
                val me = call.requireUser(store) ?: return@post
                val conversationId = call.parameters["id"] ?: return@post
                val request = call.receive<SendMessageRequest>()
                val message = store.sendMessage(me, conversationId, request)
                if (message == null) {
                    call.respond(
                        HttpStatusCode.UnprocessableEntity,
                        Problem(title = "Mensagem inválida", status = 422),
                    )
                    return@post
                }
                val participants = store.participantIds(conversationId)
                broadcast(
                    type = "message.new",
                    data = json.encodeToJsonElement(Message.serializer(), message),
                    participants = participants,
                    exceptUserId = me.id,
                )
                call.respond(HttpStatusCode.Created, message)
            }

            post("/conversations/{id}/read") {
                val me = call.requireUser(store) ?: return@post
                val conversationId = call.parameters["id"] ?: return@post
                val request = call.receive<ReadRequest>()
                val seq = store.markRead(me, conversationId, request.seq)
                if (seq == null) {
                    call.respond(HttpStatusCode.NotFound, Problem(title = "Conversa não encontrada", status = 404))
                } else {
                    val participants = store.participantIds(conversationId)
                    broadcast(
                        type = "receipt.read",
                        data = buildJsonObject {
                            put("conversationId", conversationId)
                            put("userId", me.id)
                            put("seq", seq)
                            put("readAt", Store.now())
                        },
                        participants = participants,
                        exceptUserId = me.id,
                    )
                    call.respond(ReadResponse(seq = seq))
                }
            }

            post("/conversations/{id}/messages/{messageId}/vote") {
                val me = call.requireUser(store) ?: return@post
                val conversationId = call.parameters["id"] ?: return@post
                val messageId = call.parameters["messageId"] ?: return@post
                val request = call.receive<VoteRequest>()
                val updated = store.vote(me, conversationId, messageId, request.optionId)
                if (updated == null) {
                    call.respond(HttpStatusCode.UnprocessableEntity, Problem(title = "Enquete inválida", status = 422))
                } else {
                    broadcast(
                        type = "message.updated",
                        data = json.encodeToJsonElement(Message.serializer(), updated),
                        participants = store.participantIds(conversationId),
                    )
                    call.respond(updated)
                }
            }

            post("/conversations/{id}/typing") {
                val me = call.requireUser(store) ?: return@post
                val conversationId = call.parameters["id"] ?: return@post
                broadcast(
                    type = "typing",
                    data = buildJsonObject {
                        put("conversationId", conversationId)
                        put("userId", me.id)
                        put("name", me.name)
                        put("until", Store.now() + 5_000)
                    },
                    participants = store.participantIds(conversationId),
                    exceptUserId = me.id,
                )
                call.respond(mapOf("ok" to true))
            }

            post("/attachments") {
                val me = call.requireUser(store) ?: return@post
                val request = call.receive<CreateAttachmentRequest>()
                val origin = "http://${call.request.host()}:${call.request.port()}"
                val safeName = request.name.replace(Regex("[^\\w.\\-]"), "_")
                val key = "uploads/${UUID.randomUUID()}-$safeName"
                val targets = storage.targets(key, request.mimeType, origin)
                call.respond(
                    HttpStatusCode.Created,
                    AttachmentUpload(
                        key = key,
                        kind = request.kind,
                        name = request.name,
                        mimeType = request.mimeType,
                        size = request.size,
                        url = targets.downloadUrl,
                        uploadUrl = targets.uploadUrl,
                        downloadUrl = targets.downloadUrl,
                    ),
                )
            }

            post("/push/token") {
                val me = call.requireUser(store) ?: return@post
                val request = call.receive<PushTokenRequest>()
                store.registerPushToken(me, request)
                call.respond(HttpStatusCode.Accepted, PushTokenResponse())
            }
        }

        put("/mock-upload/{key...}") {
            val key = call.parameters.getAll("key")?.joinToString("/") ?: return@put
            val bytes = call.receiveChannel().readRemaining().readByteArray()
            storage.put(key, bytes, call.request.contentType().toString())
            call.respond(
                buildJsonObject {
                    put("ok", true)
                    put("bytes", bytes.size)
                },
            )
        }

        get("/mock-upload/{key...}") {
            val key = call.parameters.getAll("key")?.joinToString("/") ?: return@get
            val stored = storage.get(key)
            if (stored == null) {
                call.respond(HttpStatusCode.NotFound, Problem(title = "Anexo não encontrado", status = 404))
            } else {
                call.respondBytes(stored.bytes, ContentType.parse(stored.contentType))
            }
        }

        webSocket("/v1/ws") {
            val token = call.request.queryParameters["token"]
            val user = store.userFromToken(token)
            if (user == null) {
                close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "unauthorized"))
                return@webSocket
            }
            val sessions = sockets.getOrPut(user.id) { ConcurrentHashMap.newKeySet() }
            sessions += this
            try {
                send(
                    Frame.Text(
                        json.encodeToString(
                            Envelope.serializer(),
                            Envelope(
                                type = "hello",
                                eventId = UUID.randomUUID().toString(),
                                ts = Store.now(),
                                data = buildJsonObject {
                                    put("userId", user.id)
                                    put("serverTime", Store.now())
                                },
                            ),
                        ),
                    ),
                )
                for (frame in incoming) {
                    if (frame is Frame.Text) {
                        // O app não envia comandos por WS no MVP.
                        log.debug("WS {}: {}", user.id, frame.readText().take(120))
                    }
                }
            } finally {
                sessions -= this
                if (sessions.isEmpty()) sockets.remove(user.id)
            }
        }
    }
}

private fun ApplicationCall.bearerToken(): String? =
    request.headers[HttpHeaders.Authorization]
        ?.removePrefix("Bearer ")
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

private suspend fun ApplicationCall.requireUser(store: Store): User? {
    val user = store.userFromToken(bearerToken())
    if (user == null) {
        respond(
            HttpStatusCode.Unauthorized,
            Problem(title = "Não autenticado", status = 401, detail = "Token ausente ou inválido"),
        )
    }
    return user
}
