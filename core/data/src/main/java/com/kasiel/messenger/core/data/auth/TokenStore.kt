package com.kasiel.messenger.core.data.auth

data class Tokens(
    val access: String,
    val refresh: String,
)

interface TokenStore {
    fun currentAccessToken(): String?
    suspend fun load(): Tokens?
    suspend fun save(tokens: Tokens)
    suspend fun clear()
}
