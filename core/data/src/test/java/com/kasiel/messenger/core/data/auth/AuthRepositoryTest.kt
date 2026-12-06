package com.kasiel.messenger.core.data.auth

import com.kasiel.messenger.core.data.contacts.ContactsRepository
import com.kasiel.messenger.core.network.KasielApi
import com.kasiel.messenger.core.network.dto.AuthResponseDto
import com.kasiel.messenger.core.network.dto.AttachmentUploadDto
import com.kasiel.messenger.core.network.dto.ContactsResponseDto
import com.kasiel.messenger.core.network.dto.CreateAttachmentRequest
import com.kasiel.messenger.core.network.dto.ConversationDto
import com.kasiel.messenger.core.network.dto.ConversationsResponseDto
import com.kasiel.messenger.core.network.dto.CreateConversationRequest
import com.kasiel.messenger.core.network.dto.PollDto
import com.kasiel.messenger.core.network.dto.PollOptionDto
import com.kasiel.messenger.core.network.dto.PushTokenRequest
import com.kasiel.messenger.core.network.dto.PushTokenResponse
import com.kasiel.messenger.core.network.dto.VoteRequest
import com.kasiel.messenger.core.network.dto.MessageDto
import com.kasiel.messenger.core.network.dto.MessagesResponseDto
import com.kasiel.messenger.core.network.dto.ReadRequest
import com.kasiel.messenger.core.network.dto.ReadResponse
import com.kasiel.messenger.core.network.dto.SendMessageRequest
import com.kasiel.messenger.core.network.dto.OtpChallengeDto
import com.kasiel.messenger.core.network.dto.OtpRequest
import com.kasiel.messenger.core.network.dto.UpdateProfileRequest
import com.kasiel.messenger.core.network.dto.UserDto
import com.kasiel.messenger.core.network.dto.VerifyRequest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthRepositoryTest {

    @Test
    fun `verify guarda tokens e entra na sessao`() = runBlocking {
        val store = FakeTokenStore()
        val api = FakeApi()
        val repository = AuthRepository(api, store)

        assertEquals(
            SessionState.SignedOut,
            withTimeout(10_000) { repository.session.first { it !is SessionState.Loading } },
        )

        val challenge = repository.requestOtp("+55 11 98765-4321").getOrThrow()
        assertEquals("ch-1", challenge.challengeId)

        val user = repository.verify("ch-1", "428310").getOrThrow()
        assertEquals("Lucas Silva", user.name)
        assertTrue(repository.session.value is SessionState.SignedIn)
        assertEquals("mock.u_lucas", store.tokens?.access)
    }

    @Test
    fun `signOut limpa tokens e volta para SignedOut`() = runBlocking {
        val store = FakeTokenStore()
        val repository = AuthRepository(FakeApi(), store)
        withTimeout(10_000) { repository.session.first { it !is SessionState.Loading } }

        repository.verify("ch-1", "428310").getOrThrow()
        repository.signOut()

        assertNull(store.tokens)
        assertEquals(SessionState.SignedOut, repository.session.value)
    }

    @Test
    fun `telefone curto nao chama a API`() = runBlocking {
        val api = FakeApi()
        val repository = AuthRepository(api, FakeTokenStore())
        withTimeout(10_000) { repository.session.first { it !is SessionState.Loading } }

        val result = repository.requestOtp("123")

        assertTrue(result.isFailure)
        assertEquals(0, api.otpCalls)
    }

    @Test
    fun `contacts mapeia a resposta para o dominio`() = runBlocking {
        val contacts = ContactsRepository(FakeApi()).contacts().getOrThrow()

        assertEquals(2, contacts.size)
        assertEquals("Ana Lima", contacts.first().name)
        assertTrue(contacts.first().online)
    }

    private class FakeTokenStore : TokenStore {
        var tokens: Tokens? = null
            private set
        private var access: String? = null

        override fun currentAccessToken() = access

        override suspend fun load(): Tokens? = tokens

        override suspend fun save(tokens: Tokens) {
            this.tokens = tokens
            access = tokens.access
        }

        override suspend fun clear() {
            tokens = null
            access = null
        }
    }

    private class FakeApi : KasielApi {
        var otpCalls = 0

        override suspend fun requestOtp(body: OtpRequest): OtpChallengeDto {
            otpCalls++
            return OtpChallengeDto(
                challengeId = "ch-1",
                expiresAt = 1_800_000_000_000,
                debugCode = "428310",
            )
        }

        override suspend fun verify(body: VerifyRequest): AuthResponseDto = AuthResponseDto(
            accessToken = "mock.u_lucas",
            refreshToken = "mock.refresh.u_lucas",
            expiresIn = 900,
            user = UserDto(
                id = "u_lucas",
                name = "Lucas Silva",
                phone = "+55 11 98765-4321",
                bio = "Designer",
                color = "#FF9F6B",
                online = true,
            ),
        )

        override suspend fun me(): UserDto = UserDto(
            id = "u_lucas",
            name = "Lucas Silva",
            phone = "+55 11 98765-4321",
        )

        override suspend fun updateMe(body: UpdateProfileRequest): UserDto = UserDto(
            id = "u_lucas",
            name = body.name ?: "Lucas Silva",
            phone = "+55 11 98765-4321",
            bio = body.bio,
        )

        override suspend fun contacts(): ContactsResponseDto = ContactsResponseDto(
            items = listOf(
                UserDto(id = "u_ana", name = "Ana Lima", phone = "+55 11 98765-1234", online = true),
                UserDto(id = "u_pedro", name = "Pedro Costa", phone = "+55 11 99999-0001", online = false),
            ),
        )
        override suspend fun createAttachment(body: CreateAttachmentRequest): AttachmentUploadDto =
            AttachmentUploadDto(
                key = "uploads/test.png",
                name = body.name,
                mimeType = body.mimeType,
                size = body.size,
                uploadUrl = "http://localhost/upload",
                downloadUrl = "http://localhost/mock-upload/uploads/test.png",
            )

        override suspend fun registerPushToken(body: PushTokenRequest): PushTokenResponse = PushTokenResponse()

        override suspend fun conversations(): ConversationsResponseDto = ConversationsResponseDto()

        override suspend fun createConversation(body: CreateConversationRequest): ConversationDto =
            ConversationDto(
                id = "c_novo",
                kind = body.kind,
                title = body.title,
                participants = listOf(UserDto(id = "u_lucas", name = "Lucas Silva", phone = "+55 11 98765-4321")),
            )

        override suspend fun votePoll(
            conversationId: String,
            messageId: String,
            body: VoteRequest,
        ): MessageDto = MessageDto(
            id = messageId,
            conversationId = conversationId,
            senderId = "u_lucas",
            type = "poll",
            poll = PollDto(
                question = "Qual?",
                options = listOf(PollOptionDto(id = body.optionId, text = "A", votes = 2)),
            ),
        )

        override suspend fun messages(
            conversationId: String,
            after: Long,
            limit: Int,
        ): MessagesResponseDto = MessagesResponseDto()

        override suspend fun sendMessage(
            conversationId: String,
            body: SendMessageRequest,
        ): MessageDto = MessageDto(
            id = "m1",
            conversationId = conversationId,
            senderId = "u_lucas",
            body = body.body,
            seq = 6,
            clientMessageId = body.clientMessageId,
        )

        override suspend fun markRead(
            conversationId: String,
            body: ReadRequest,
        ): ReadResponse = ReadResponse(seq = body.seq)
    }
}
