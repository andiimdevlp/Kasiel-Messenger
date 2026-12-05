package com.kasiel.messenger.core.network

import com.kasiel.messenger.core.network.dto.ContactsResponseDto
import com.kasiel.messenger.core.network.dto.OtpChallengeDto
import com.kasiel.messenger.core.network.dto.OtpRequest
import com.kasiel.messenger.core.network.dto.UpdateProfileRequest
import com.kasiel.messenger.core.network.dto.UserDto
import com.kasiel.messenger.core.network.dto.VerifyRequest
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class KasielApiTest {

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
    fun `verify envia o codigo e devolve tokens`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "accessToken": "mock.u_lucas",
                      "refreshToken": "mock.refresh.u_lucas",
                      "expiresIn": 900,
                      "user": {
                        "id": "u_lucas",
                        "name": "Lucas Silva",
                        "phone": "+55 11 98765-4321",
                        "bio": "Designer",
                        "color": "#FF9F6B",
                        "online": true
                      }
                    }
                    """.trimIndent(),
                ),
        )

        val response = api.verify(VerifyRequest("challenge-1", "428310"))

        assertEquals("mock.u_lucas", response.accessToken)
        assertEquals("Lucas Silva", response.user.name)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v1/auth/verify", request.path)
        assertTrue(request.body.readUtf8().contains("428310"))
    }

    @Test
    fun `contacts devolve a lista de usuarios`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "items": [
                        {"id": "u_ana", "name": "Ana Lima", "phone": "+55 11 98765-1234", "online": true},
                        {"id": "u_pedro", "name": "Pedro Costa", "phone": "+55 11 99999-0001", "online": false}
                      ]
                    }
                    """.trimIndent(),
                ),
        )

        val contacts = api.contacts()

        assertEquals(2, contacts.items.size)
        assertEquals("Ana Lima", contacts.items.first().name)
        assertEquals("/v1/contacts", server.takeRequest().path)
    }

    @Test
    fun `erro 401 do servidor vira HttpException`() = runTest {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"code":"invalid_code"}"""))

        val result = runCatching { api.verify(VerifyRequest("challenge-1", "000000")) }

        assertTrue(result.isFailure)
    }
}
