package com.kasiel.backend

import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import com.kasiel.backend.storage.LocalAttachmentStorage
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ApplicationTest {

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    @Test
    fun `login, listar conversas e enviar mensagem`() = testApplication {
        val storage = LocalAttachmentStorage(Files.createTempDirectory("kasiel-test").toFile())
        application { module(storage) }
        val client = createClient {
            install(ContentNegotiation) { json(json) }
        }

        val otp = client.post("/v1/auth/otp") {
            contentType(ContentType.Application.Json)
            setBody(OtpRequest("+55 11 98765-4321"))
        }.body<OtpChallenge>()
        assertEquals("428310", otp.debugCode)

        val auth = client.post("/v1/auth/verify") {
            contentType(ContentType.Application.Json)
            setBody(VerifyRequest(otp.challengeId, "428310"))
        }.body<AuthResponse>()
        assertEquals("mock.u_lucas", auth.accessToken)

        val conversations = client.get("/v1/conversations") {
            header(HttpHeaders.Authorization, "Bearer ${auth.accessToken}")
        }.body<ConversationsResponse>()
        assertTrue(conversations.items.any { it.id == "c_ana" })

        val sent = client.post("/v1/conversations/c_ana/messages") {
            header(HttpHeaders.Authorization, "Bearer ${auth.accessToken}")
            contentType(ContentType.Application.Json)
            setBody(
                SendMessageRequest(
                    clientMessageId = "teste-1",
                    body = "Mensagem do teste",
                ),
            )
        }.body<Message>()
        assertEquals("Mensagem do teste", sent.body)
        assertEquals(6, sent.seq)

        val messages = client.get("/v1/conversations/c_ana/messages?after=5") {
            header(HttpHeaders.Authorization, "Bearer ${auth.accessToken}")
        }.body<MessagesResponse>()
        assertTrue(messages.items.any { it.body == "Mensagem do teste" })
    }

    @Test
    fun `upload de anexo e voto em enquete`() = testApplication {
        val storage = LocalAttachmentStorage(Files.createTempDirectory("kasiel-test").toFile())
        application { module(storage) }
        val client = createClient {
            install(ContentNegotiation) { json(json) }
        }

        val auth = login(client)
        val token = "Bearer ${auth.accessToken}"

        val upload = client.post("/v1/attachments") {
            header(HttpHeaders.Authorization, token)
            contentType(ContentType.Application.Json)
            setBody(CreateAttachmentRequest(name = "a.png", mimeType = "image/png", size = 4, kind = "image"))
        }.body<AttachmentUpload>()
        assertTrue(upload.key.startsWith("uploads/"))

        val put = client.put("/mock-upload/${upload.key}") {
            contentType(ContentType.Image.PNG)
            setBody(byteArrayOf(1, 2, 3, 4))
        }
        assertEquals(HttpStatusCode.OK, put.status)

        val get = client.get("/mock-upload/${upload.key}")
        assertEquals(HttpStatusCode.OK, get.status)
        assertTrue(get.bodyAsText().isNotEmpty() || get.headers[HttpHeaders.ContentLength] == "4")

        val poll = Poll(
            question = "Qual?",
            options = listOf(PollOption("opt_1", "A"), PollOption("opt_2", "B")),
        )
        val sent = client.post("/v1/conversations/c_ana/messages") {
            header(HttpHeaders.Authorization, token)
            contentType(ContentType.Application.Json)
            setBody(
                SendMessageRequest(
                    clientMessageId = "poll-1",
                    type = "poll",
                    body = "",
                    poll = poll,
                ),
            )
        }.body<Message>()

        val voted = client.post("/v1/conversations/c_ana/messages/${sent.id}/vote") {
            header(HttpHeaders.Authorization, token)
            contentType(ContentType.Application.Json)
            setBody(VoteRequest("opt_1"))
        }.body<Message>()

        assertEquals(1, voted.poll?.options?.first()?.votes)
    }

    @Test
    fun `perfil e contatos exigem autenticacao`() = testApplication {
        val storage = LocalAttachmentStorage(Files.createTempDirectory("kasiel-test").toFile())
        application { module(storage) }
        val client = createClient { install(ContentNegotiation) { json(json) } }

        val unauthorized = client.get("/v1/me")
        assertEquals(HttpStatusCode.Unauthorized, unauthorized.status)

        val auth = login(client)
        val me = client.get("/v1/me") {
            header(HttpHeaders.Authorization, "Bearer ${auth.accessToken}")
        }.body<User>()
        assertEquals("Lucas Silva", me.name)

        val updated = client.patch("/v1/me") {
            header(HttpHeaders.Authorization, "Bearer ${auth.accessToken}")
            contentType(ContentType.Application.Json)
            setBody(UpdateProfileRequest(name = "Lucas Teste"))
        }.body<User>()
        assertEquals("Lucas Teste", updated.name)

        val contacts = client.get("/v1/contacts") {
            header(HttpHeaders.Authorization, "Bearer ${auth.accessToken}")
        }.body<ContactsResponse>()
        assertEquals(5, contacts.items.size)
        assertTrue(contacts.items.none { it.id == "u_lucas" })
    }

    @Test
    fun `dois cadastros fixos conversam entre si`() = testApplication {
        val storage = LocalAttachmentStorage(Files.createTempDirectory("kasiel-test").toFile())
        application { module(storage) }
        val client = createClient { install(ContentNegotiation) { json(json) } }

        val anderson = login(client, "5562982391269")
        assertEquals("u_anderson", anderson.user.id)
        assertEquals("Anderson", anderson.user.name)
        val andersonToken = "Bearer ${anderson.accessToken}"

        val conversations = client.get("/v1/conversations") {
            header(HttpHeaders.Authorization, andersonToken)
        }.body<ConversationsResponse>()
        assertTrue(conversations.items.any { it.id == "c_anderson_kaua" })

        val sent = client.post("/v1/conversations/c_anderson_kaua/messages") {
            header(HttpHeaders.Authorization, andersonToken)
            contentType(ContentType.Application.Json)
            setBody(SendMessageRequest(clientMessageId = "anderson-1", body = "Mensagem do Anderson"))
        }.body<Message>()
        assertEquals("Mensagem do Anderson", sent.body)

        val kaua = login(client, "5562920029776")
        assertEquals("u_kaua", kaua.user.id)
        assertEquals("Kauã", kaua.user.name)
        val kauaToken = "Bearer ${kaua.accessToken}"

        val kauaConversations = client.get("/v1/conversations") {
            header(HttpHeaders.Authorization, kauaToken)
        }.body<ConversationsResponse>()
        assertTrue(kauaConversations.items.any { it.id == "c_anderson_kaua" })

        val messages = client.get("/v1/conversations/c_anderson_kaua/messages") {
            header(HttpHeaders.Authorization, kauaToken)
        }.body<MessagesResponse>()
        assertTrue(messages.items.any { it.body == "Mensagem do Anderson" })
    }

    private suspend fun login(
        client: io.ktor.client.HttpClient,
        phone: String = "+55 11 98765-4321",
    ): AuthResponse {
        val otp = client.post("/v1/auth/otp") {
            contentType(ContentType.Application.Json)
            setBody(OtpRequest(phone))
        }.body<OtpChallenge>()
        return client.post("/v1/auth/verify") {
            contentType(ContentType.Application.Json)
            setBody(VerifyRequest(otp.challengeId, "428310"))
        }.body()
    }
}
