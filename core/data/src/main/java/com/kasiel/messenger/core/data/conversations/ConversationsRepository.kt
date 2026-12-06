package com.kasiel.messenger.core.data.conversations

import com.kasiel.messenger.core.data.auth.AuthRepository
import com.kasiel.messenger.core.data.auth.SessionState
import com.kasiel.messenger.core.data.mapping.toDomain
import com.kasiel.messenger.core.data.mapping.toEntity
import com.kasiel.messenger.core.data.model.Conversation
import com.kasiel.messenger.core.data.toFriendlyError
import com.kasiel.messenger.core.database.dao.ConversationDao
import com.kasiel.messenger.core.network.KasielApi
import com.kasiel.messenger.core.network.dto.CreateConversationRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConversationsRepository @Inject constructor(
    private val api: KasielApi,
    private val conversationDao: ConversationDao,
    private val authRepository: AuthRepository,
) {

    fun observe(): Flow<List<Conversation>> =
        conversationDao.observeAll().map { items -> items.map { it.toDomain() } }

    fun observeConversation(id: String): Flow<Conversation?> =
        conversationDao.observe(id).map { it?.toDomain() }

    suspend fun refresh(): Result<Unit> = try {
        val currentUserId = currentUserId()
        val items = api.conversations().items
        conversationDao.upsertAll(items.map { it.toEntity(currentUserId) })
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.toFriendlyError())
    }

    suspend fun setMuted(id: String, muted: Boolean) {
        conversationDao.setMuted(id, muted)
    }

    suspend fun createGroup(title: String, participantIds: List<String>): Result<Conversation> = try {
        val currentUserId = currentUserId()
        val dto = api.createConversation(
            CreateConversationRequest(
                kind = "group",
                title = title.trim(),
                participantIds = participantIds,
            ),
        )
        val entity = dto.toEntity(currentUserId)
        conversationDao.upsert(entity)
        Result.success(entity.toDomain())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.toFriendlyError())
    }

    private fun currentUserId(): String? =
        (authRepository.session.value as? SessionState.SignedIn)?.user?.id
}
