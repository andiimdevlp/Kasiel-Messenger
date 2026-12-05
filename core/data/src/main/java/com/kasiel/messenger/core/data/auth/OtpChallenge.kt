package com.kasiel.messenger.core.data.auth

data class OtpChallenge(
    val challengeId: String,
    val expiresAt: Long,
    val debugCode: String? = null,
)
