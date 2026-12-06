package com.kasiel.messenger.core.network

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
}
