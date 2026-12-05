package com.kasiel.messenger.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class OtpRequest(val phone: String)

@Serializable
data class OtpChallengeDto(
    val challengeId: String,
    val expiresAt: Long,
    val channel: String = "sms",
    val debugCode: String? = null,
)

@Serializable
data class VerifyRequest(val challengeId: String, val code: String)

@Serializable
data class AuthResponseDto(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Int,
    val user: UserDto,
)

@Serializable
data class UserDto(
    val id: String,
    val name: String,
    val phone: String,
    val bio: String? = null,
    val color: String? = null,
    val online: Boolean = false,
    val lastSeenAt: Long? = null,
)

@Serializable
data class UpdateProfileRequest(
    val name: String? = null,
    val bio: String? = null,
)

@Serializable
data class ContactsResponseDto(val items: List<UserDto>)

@Serializable
data class ProblemDto(
    val type: String? = null,
    val title: String? = null,
    val status: Int? = null,
    val detail: String? = null,
    val code: String? = null,
)
