package com.kasiel.messenger.core.network

import com.kasiel.messenger.core.network.dto.AttachmentUploadDto
import com.kasiel.messenger.core.network.dto.AuthResponseDto
import com.kasiel.messenger.core.network.dto.CreateAttachmentRequest
import com.kasiel.messenger.core.network.dto.CreateConversationRequest
import com.kasiel.messenger.core.network.dto.ContactsResponseDto
import com.kasiel.messenger.core.network.dto.ConversationDto
import com.kasiel.messenger.core.network.dto.ConversationsResponseDto
import com.kasiel.messenger.core.network.dto.MessageDto
import com.kasiel.messenger.core.network.dto.MessagesResponseDto
import com.kasiel.messenger.core.network.dto.OtpChallengeDto
import com.kasiel.messenger.core.network.dto.OtpRequest
import com.kasiel.messenger.core.network.dto.ReadRequest
import com.kasiel.messenger.core.network.dto.ReadResponse
import com.kasiel.messenger.core.network.dto.SendMessageRequest
import com.kasiel.messenger.core.network.dto.PushTokenRequest
import com.kasiel.messenger.core.network.dto.PushTokenResponse
import com.kasiel.messenger.core.network.dto.UpdateProfileRequest
import com.kasiel.messenger.core.network.dto.VoteRequest
import com.kasiel.messenger.core.network.dto.UserDto
import com.kasiel.messenger.core.network.dto.VerifyRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface KasielApi {

    @POST("v1/auth/otp")
    suspend fun requestOtp(@Body body: OtpRequest): OtpChallengeDto

    @POST("v1/auth/verify")
    suspend fun verify(@Body body: VerifyRequest): AuthResponseDto

    @POST("v1/push/token")
    suspend fun registerPushToken(@Body body: PushTokenRequest): PushTokenResponse

    @GET("v1/me")
    suspend fun me(): UserDto

    @PATCH("v1/me")
    suspend fun updateMe(@Body body: UpdateProfileRequest): UserDto

    @GET("v1/contacts")
    suspend fun contacts(): ContactsResponseDto

    @POST("v1/attachments")
    suspend fun createAttachment(@Body body: CreateAttachmentRequest): AttachmentUploadDto

    @GET("v1/conversations")
    suspend fun conversations(): ConversationsResponseDto

    @POST("v1/conversations")
    suspend fun createConversation(@Body body: CreateConversationRequest): ConversationDto

    @GET("v1/conversations/{id}/messages")
    suspend fun messages(
        @Path("id") conversationId: String,
        @Query("after") after: Long = 0,
        @Query("limit") limit: Int = 50,
    ): MessagesResponseDto

    @POST("v1/conversations/{id}/messages")
    suspend fun sendMessage(
        @Path("id") conversationId: String,
        @Body body: SendMessageRequest,
    ): MessageDto

    @POST("v1/conversations/{id}/messages/{messageId}/vote")
    suspend fun votePoll(
        @Path("id") conversationId: String,
        @Path("messageId") messageId: String,
        @Body body: VoteRequest,
    ): MessageDto

    @POST("v1/conversations/{id}/read")
    suspend fun markRead(
        @Path("id") conversationId: String,
        @Body body: ReadRequest,
    ): ReadResponse
}
