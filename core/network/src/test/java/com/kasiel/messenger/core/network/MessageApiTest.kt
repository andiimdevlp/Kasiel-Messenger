package com.kasiel.messenger.core.network

import com.kasiel.messenger.core.network.dto.AttachmentDto
import com.kasiel.messenger.core.network.dto.CreateAttachmentRequest
import com.kasiel.messenger.core.network.dto.CreateConversationRequest
import com.kasiel.messenger.core.network.dto.PollDto
import com.kasiel.messenger.core.network.dto.PollOptionDto
import com.kasiel.messenger.core.network.dto.PushTokenRequest
import com.kasiel.messenger.core.network.dto.VoteRequest
import com.kasiel.messenger.core.network.dto.SendMessageRequest
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MessageApiTest {

    private lateinit var server: MockWebServer
    private lateinit var api: KasielApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = NetworkFactory.create(server.url("/").toString(), OkHttpClient())
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `conversations devolve itens e participantes`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "items": [
                        {
                          "id": "c_ana",
                          "kind": "direct",
                          "title": null,
                          "participants": [
                            {"id": "u_lucas", "name": "Lucas Silva", "phone": "+55 11 98765-4321"},
                            {"id": "u_ana", "name": "Ana Lima", "phone": "+55 11 98765-1234", "online": true}
                          ],
                          "lastMessagePreview": "Oi, tudo bem?",
                          "lastMessageAt": 1765000000000,
                          "lastSeq": 5,
                          "unreadCount": 2
                        }
                      ]
                    }
                    """.trimIndent(),
                ),
        )

        val response = api.conversations()

        assertEquals(1, response.items.size)
        assertEquals("c_ana", response.items.first().id)
        assertEquals(2, response.items.first().participants.size)
        assertEquals(2, response.items.first().unreadCount)
    }

    @Test
    fun `mensagens usa after e limit na query`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"items":[{"id":"m1","conversationId":"c_ana","senderId":"u_ana","body":"Oi","seq":6,"createdAt":1765000000000}],"hasMore":false}"""),
        )

        val response = api.messages("c_ana", after = 5, limit = 30)

        assertEquals(1, response.items.size)
        val request = server.takeRequest()
        assertEquals("/v1/conversations/c_ana/messages?after=5&limit=30", request.path)
    }

    @Test
    fun `sendMessage envia clientMessageId e devolve seq`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "id": "m_c_ana_6",
                      "conversationId": "c_ana",
                      "senderId": "u_lucas",
                      "body": "Mensagem de teste",
                      "seq": 6,
                      "status": "SENT",
                      "createdAt": 1765000000000,
                      "clientMessageId": "client-1"
                    }
                    """.trimIndent(),
                ),
        )

        val message = api.sendMessage(
            "c_ana",
            SendMessageRequest(clientMessageId = "client-1", body = "Mensagem de teste"),
        )

        assertEquals(6, message.seq)
        assertEquals("client-1", message.clientMessageId)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v1/conversations/c_ana/messages", request.path)
        assertTrue(request.body.readUtf8().contains("client-1"))
    }

    @Test
    fun `createAttachment devolve url de upload`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "key": "uploads/a.png",
                      "kind": "image",
                      "name": "a.png",
                      "mimeType": "image/png",
                      "size": 10,
                      "uploadUrl": "http://localhost/mock-upload/uploads/a.png",
                      "downloadUrl": "http://localhost/mock-upload/uploads/a.png",
                      "method": "PUT",
                      "expiresIn": 900
                    }
                    """.trimIndent(),
                ),
        )

        val upload = api.createAttachment(
            CreateAttachmentRequest(name = "a.png", mimeType = "image/png", size = 10, kind = "image"),
        )

        assertEquals("uploads/a.png", upload.key)
        assertTrue(upload.uploadUrl.contains("/mock-upload/"))
        assertEquals("/v1/attachments", server.takeRequest().path)
    }

    @Test
    fun `sendMessage com attachment preserva key e kind`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "id": "m_c_ana_10",
                      "conversationId": "c_ana",
                      "senderId": "u_lucas",
                      "type": "image",
                      "body": "",
                      "seq": 10,
                      "status": "SENT",
                      "createdAt": 1765000000000,
                      "clientMessageId": "client-img",
                      "attachment": {
                        "key": "uploads/a.png",
                        "kind": "image",
                        "name": "a.png",
                        "mimeType": "image/png",
                        "size": 10,
                        "url": "http://localhost/mock-upload/uploads/a.png"
                      }
                    }
                    """.trimIndent(),
                ),
        )

        val message = api.sendMessage(
            "c_ana",
            SendMessageRequest(
                clientMessageId = "client-img",
                type = "image",
                body = "",
                attachment = AttachmentDto(
                    key = "uploads/a.png",
                    kind = "image",
                    name = "a.png",
                    mimeType = "image/png",
                    size = 10,
                    url = "http://localhost/mock-upload/uploads/a.png",
                ),
            ),
        )

        assertEquals("image", message.type)
        assertEquals("uploads/a.png", message.attachment?.key)
        assertTrue(server.takeRequest().body.readUtf8().contains("uploads/a.png"))
    }


    @Test
    fun `createConversation envia kind group`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """{"id":"c_novo","kind":"group","title":"Amigos","participants":[],"lastSeq":0}""",
                ),
        )

        val conversation = api.createConversation(
            CreateConversationRequest(
                kind = "group",
                title = "Amigos",
                participantIds = listOf("u_ana", "u_pedro"),
            ),
        )

        assertEquals("group", conversation.kind)
        val body = server.takeRequest().body.readUtf8()
        assertTrue(body.contains("\"kind\":\"group\""))
        assertTrue(body.contains("u_ana"))
    }

    @Test
    fun `votePoll envia optionId e devolve enquete atualizada`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "id": "m1",
                      "conversationId": "c_ana",
                      "senderId": "u_lucas",
                      "type": "poll",
                      "seq": 11,
                      "poll": {
                        "question": "Qual?",
                        "options": [
                          {"id": "opt_1", "text": "A", "votes": 2},
                          {"id": "opt_2", "text": "B", "votes": 1}
                        ]
                      }
                    }
                    """.trimIndent(),
                ),
        )

        val message = api.votePoll("c_ana", "m1", VoteRequest("opt_1"))

        assertEquals(2, message.poll?.options?.first()?.votes)
        val request = server.takeRequest()
        assertEquals("/v1/conversations/c_ana/messages/m1/vote", request.path)
        assertTrue(request.body.readUtf8().contains("opt_1"))
    }


    @Test
    fun `registerPushToken envia token e plataforma`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(202)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"ok":true}"""),
        )

        api.registerPushToken(PushTokenRequest(token = "fcm-123", platform = "android"))

        val request = server.takeRequest()
        assertEquals("/v1/push/token", request.path)
        val body = request.body.readUtf8()
        assertTrue(body.contains("fcm-123"))
        assertTrue(body.contains("android"))
    }

}
