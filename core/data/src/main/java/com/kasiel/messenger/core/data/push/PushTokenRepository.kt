package com.kasiel.messenger.core.data.push

import com.kasiel.messenger.core.data.auth.TokenStore
import com.kasiel.messenger.core.network.KasielApi
import com.kasiel.messenger.core.network.dto.PushTokenRequest
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PushTokenRepository @Inject constructor(
    private val api: KasielApi,
    private val tokenStore: TokenStore,
) {
    suspend fun register(token: String): Result<Unit> = try {
        if (tokenStore.currentAccessToken() == null) {
            tokenStore.load()
        }
        api.registerPushToken(PushTokenRequest(token = token, platform = "android"))
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
