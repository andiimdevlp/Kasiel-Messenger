package com.kasiel.messenger.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.kasiel.messenger.core.database.dao.ConversationDao
import com.kasiel.messenger.core.database.dao.MessageDao
import com.kasiel.messenger.core.database.dao.OutboxDao
import com.kasiel.messenger.core.database.entity.ConversationEntity
import com.kasiel.messenger.core.database.entity.MessageEntity
import com.kasiel.messenger.core.database.entity.OutboxEntity
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        OutboxEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class KasielDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun outboxDao(): OutboxDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): KasielDatabase =
        Room.databaseBuilder(
            context,
            KasielDatabase::class.java,
            "kasiel.db",
        ).build()

    @Provides
    fun provideConversationDao(database: KasielDatabase): ConversationDao =
        database.conversationDao()

    @Provides
    fun provideMessageDao(database: KasielDatabase): MessageDao =
        database.messageDao()

    @Provides
    fun provideOutboxDao(database: KasielDatabase): OutboxDao =
        database.outboxDao()
}
