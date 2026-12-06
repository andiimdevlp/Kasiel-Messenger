package com.kasiel.messenger.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE messages ADD COLUMN type TEXT NOT NULL DEFAULT 'text'")
        db.execSQL("ALTER TABLE messages ADD COLUMN attachmentJson TEXT")
        db.execSQL("ALTER TABLE outbox ADD COLUMN type TEXT NOT NULL DEFAULT 'text'")
        db.execSQL("ALTER TABLE outbox ADD COLUMN attachmentJson TEXT")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE messages ADD COLUMN pollJson TEXT")
        db.execSQL("ALTER TABLE outbox ADD COLUMN pollJson TEXT")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE conversations ADD COLUMN muted INTEGER NOT NULL DEFAULT 0")
    }
}

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        OutboxEntity::class,
    ],
    version = 4,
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
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build()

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
