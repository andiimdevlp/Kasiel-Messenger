package com.kasiel.messenger.core.data.contacts

import com.kasiel.messenger.core.data.model.User
import com.kasiel.messenger.core.data.toDomain
import com.kasiel.messenger.core.data.toFriendlyError
import com.kasiel.messenger.core.network.KasielApi
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContactsRepository @Inject constructor(
    private val api: KasielApi,
) {
    suspend fun contacts(): Result<List<User>> = try {
        Result.success(api.contacts().items.map { it.toDomain() })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.toFriendlyError())
    }
}
