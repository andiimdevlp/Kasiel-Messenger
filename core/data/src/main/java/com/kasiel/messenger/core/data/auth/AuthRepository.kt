package com.kasiel.messenger.core.data.auth


import com.kasiel.messenger.core.data.ValidationException
import com.kasiel.messenger.core.data.model.User
import com.kasiel.messenger.core.data.toDomain
import com.kasiel.messenger.core.data.toFriendlyError
import com.kasiel.messenger.core.network.KasielApi
import com.kasiel.messenger.core.network.dto.OtpRequest
import com.kasiel.messenger.core.network.dto.UpdateProfileRequest
import com.kasiel.messenger.core.network.dto.VerifyRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val api: KasielApi,
    private val tokenStore: TokenStore,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _session = MutableStateFlow<SessionState>(SessionState.Loading)
    val session: StateFlow<SessionState> = _session.asStateFlow()

    init {
        scope.launch {
            restore()
        }
    }

    private suspend fun restore() {
        val tokens = try {
            tokenStore.load()
        } catch (_: Exception) {
            null
        }
        if (tokens == null) {
            _session.value = SessionState.SignedOut
            return
        }

        val user = try {
            api.me().toDomain()
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            if (e.code() == 401 || e.code() == 403) tokenStore.clear()
            null
        } catch (e: IOException) {
            null
        } catch (e: Exception) {
            null
        }

        _session.value = if (user == null) {
            SessionState.SignedOut
        } else {
            SessionState.SignedIn(user)
        }
    }

    suspend fun requestOtp(phone: String): Result<OtpChallenge> {
        val digits = phone.filter(Char::isDigit)
        if (digits.length < 10) {
            return Result.failure(ValidationException("Digite um número com DDD."))
        }
        return call { api.requestOtp(OtpRequest(phone)).toDomain() }
    }

    suspend fun verify(challengeId: String, code: String): Result<User> {
        if (code.length != 6) {
            return Result.failure(ValidationException("O código tem 6 dígitos."))
        }
        return call {
            val response = api.verify(VerifyRequest(challengeId, code))
            tokenStore.save(Tokens(response.accessToken, response.refreshToken))
            response.user.toDomain().also { user ->
                _session.value = SessionState.SignedIn(user)
            }
        }
    }

    suspend fun updateProfile(name: String, bio: String): Result<User> = call {
        val updated = api.updateMe(
            UpdateProfileRequest(
                name = name.trim().ifBlank { null },
                bio = bio.trim(),
            ),
        ).toDomain()
        _session.value = SessionState.SignedIn(updated)
        updated
    }

    suspend fun signOut() {
        tokenStore.clear()
        _session.value = SessionState.SignedOut
    }

    private suspend fun <T> call(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.toFriendlyError())
    }
}
