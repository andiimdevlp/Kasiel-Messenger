package com.kasiel.messenger.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class PushTokenRequest(
    val token: String,
    val platform: String,
)

@Serializable
data class PushTokenResponse(val ok: Boolean = true)
