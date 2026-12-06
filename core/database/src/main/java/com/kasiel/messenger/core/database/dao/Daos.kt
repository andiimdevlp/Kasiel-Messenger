package com.kasiel.messenger.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.kasiel.messenger.core.database.entity.ConversationEntity
import com.kasiel.messenger.core.database.entity.MessageEntity
import com.kasiel.messenger.core.database.entity.OutboxEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {

    @Query("SELECT * FROM conversations ORDER BY lastMessageAt DESC")
    fun observeAll(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id")
    fun observe(id: String): Flow<ConversationEntity?>

    @Upsert
    suspend fun upsertAll(items: List<ConversationEntity>)

    @Upsert
    suspend fun upsert(item: ConversationEntity)

    @Query(
        "UPDATE conversations SET lastMessagePreview = :preview, lastMessageAt = :at, " +
            "lastSeq = MAX(lastSeq, :seq), unreadCount = unreadCount + :unread WHERE id = :id",
    )
    suspend fun updateLastMessage(
        id: String,
        preview: String?,
        at: Long,
        seq: Long,
        unread: Int,
    ): Int

    @Query("SELECT lastSeq FROM conversations WHERE id = :id")
    suspend fun lastSeq(id: String): Long?

    @Query("UPDATE conversations SET muted = :muted WHERE id = :id")
    suspend fun setMuted(id: String, muted: Boolean)

    @Query("UPDATE conversations SET unreadCount = 0 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("DELETE FROM conversations")
    suspend fun clear()
}

@Dao
interface MessageDao {

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, seq ASC")
    fun observe(conversationId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE clientMessageId = :clientMessageId LIMIT 1")
    suspend fun byClientId(clientMessageId: String): MessageEntity?

    @Upsert
    suspend fun upsert(item: MessageEntity)

    @Upsert
    suspend fun upsertAll(items: List<MessageEntity>)

    @Query("DELETE FROM messages WHERE clientMessageId = :clientMessageId")
    suspend fun deleteByClientId(clientMessageId: String)

    @Query("UPDATE messages SET status = :status WHERE clientMessageId = :clientMessageId")
    suspend fun setStatus(clientMessageId: String, status: String)

    @Query("DELETE FROM messages")
    suspend fun clear()
}

@Dao
interface OutboxDao {

    @Query("SELECT * FROM outbox WHERE nextAttemptAt <= :now ORDER BY createdAt ASC")
    suspend fun due(now: Long): List<OutboxEntity>

    @Query("SELECT * FROM outbox ORDER BY createdAt ASC")
    suspend fun all(): List<OutboxEntity>

    @Upsert
    suspend fun enqueue(item: OutboxEntity)

    @Query("UPDATE outbox SET nextAttemptAt = 0 WHERE clientMessageId = :clientMessageId")
    suspend fun makeReady(clientMessageId: String)

    @Query("DELETE FROM outbox WHERE clientMessageId = :clientMessageId")
    suspend fun remove(clientMessageId: String)

    @Query("UPDATE outbox SET attempts = attempts + 1, nextAttemptAt = :nextAttemptAt WHERE clientMessageId = :clientMessageId")
    suspend fun retryLater(clientMessageId: String, nextAttemptAt: Long)

    @Query("DELETE FROM outbox")
    suspend fun clear()
}
