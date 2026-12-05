package com.kasiel.messenger.core.network

import com.kasiel.messenger.core.network.dto.AuthResponseDto
import com.kasiel.messenger.core.network.dto.ContactsResponseDto
import com.kasiel.messenger.core.network.dto.OtpChallengeDto
import com.kasiel.messenger.core.network.dto.OtpRequest
import com.kasiel.messenger.core.network.dto.UpdateProfileRequest
import com.kasiel.messenger.core.network.dto.UserDto
import com.kasiel.messenger.core.network.dto.VerifyRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST

interface KasielApi {

    @POST("v1/auth/otp")
    suspend fun requestOtp(@Body body: OtpRequest): OtpChallengeDto

    @POST("v1/auth/verify")
    suspend fun verify(@Body body: VerifyRequest): AuthResponseDto

    @GET("v1/me")
    suspend fun me(): UserDto

    @PATCH("v1/me")
    suspend fun updateMe(@Body body: UpdateProfileRequest): UserDto

    @GET("v1/contacts")
    suspend fun contacts(): ContactsResponseDto
}
