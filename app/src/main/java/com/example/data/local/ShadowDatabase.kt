package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChatMessageEntity::class,
        ActionLogEntity::class,
        TaskEntity::class,
        NoteEntity::class,
        ReminderEntity::class,
        MemoryEntity::class,
        AliasEntity::class,
        FlashcardEntity::class,
        FocusSessionEntity::class,
        FileOpLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ShadowDatabase : RoomDatabase() {
    abstract fun shadowDao(): ShadowDao

    companion object {
        @Volatile
        private var instance: ShadowDatabase? = null

        fun getInstance(context: Context): ShadowDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ShadowDatabase::class.java,
                    "shadow_assistant.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also {
                    instance = it
                }
            }
        }
    }
}
