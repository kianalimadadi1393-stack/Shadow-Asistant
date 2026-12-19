package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ShadowDao {
    // Chat
    @Query("SELECT * FROM chat_messages ORDER BY timestampMs ASC, id ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestampMs DESC, id DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(msg: ChatMessageEntity): Long

    @Query("UPDATE chat_messages SET feedback = :feedback WHERE id = :id")
    suspend fun updateMessageFeedback(id: Long, feedback: String)

    @Query("DELETE FROM chat_messages")
    suspend fun clearMessages()

    // Action logs
    @Query("SELECT * FROM action_logs ORDER BY timestampMs DESC, id DESC LIMIT 300")
    fun observeActionLogs(): Flow<List<ActionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActionLog(log: ActionLogEntity): Long

    @Query("DELETE FROM action_logs")
    suspend fun clearActionLogs()

    // Tasks
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, createdAtMs DESC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    // Notes
    @Query("SELECT * FROM notes ORDER BY updatedAtMs DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Delete
    suspend fun deleteNote(note: NoteEntity)

    // Reminders
    @Query("SELECT * FROM reminders ORDER BY isActive DESC, triggerAtMs ASC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Update
    suspend fun updateReminder(reminder: ReminderEntity)

    @Delete
    suspend fun deleteReminder(reminder: ReminderEntity)

    // Memories
    @Query("SELECT * FROM memories ORDER BY updatedAtMs DESC")
    fun observeMemories(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE isApproved = 1 ORDER BY updatedAtMs DESC")
    suspend fun getApprovedMemories(): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: MemoryEntity): Long

    @Update
    suspend fun updateMemory(memory: MemoryEntity)

    @Delete
    suspend fun deleteMemory(memory: MemoryEntity)

    @Query("DELETE FROM memories")
    suspend fun clearMemories()

    // Aliases
    @Query("SELECT * FROM custom_aliases ORDER BY triggerPhrase ASC")
    fun observeAliases(): Flow<List<AliasEntity>>

    @Query("SELECT * FROM custom_aliases")
    suspend fun getAllAliases(): List<AliasEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlias(alias: AliasEntity): Long

    @Update
    suspend fun updateAlias(alias: AliasEntity)

    @Delete
    suspend fun deleteAlias(alias: AliasEntity)

    // Flashcards
    @Query("SELECT * FROM flashcards ORDER BY mastered ASC, id DESC")
    fun observeFlashcards(): Flow<List<FlashcardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcard(card: FlashcardEntity): Long

    @Update
    suspend fun updateFlashcard(card: FlashcardEntity)

    @Delete
    suspend fun deleteFlashcard(card: FlashcardEntity)

    // Focus sessions
    @Query("SELECT * FROM focus_sessions ORDER BY timestampMs DESC LIMIT 100")
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity): Long

    // File operation logs
    @Query("SELECT * FROM file_operation_logs ORDER BY timestampMs DESC LIMIT 100")
    fun observeFileOpLogs(): Flow<List<FileOpLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFileOpLog(log: FileOpLogEntity): Long

    @Query("DELETE FROM file_operation_logs")
    suspend fun clearFileOpLogs()
}
