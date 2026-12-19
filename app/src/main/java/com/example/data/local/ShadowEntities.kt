package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "assistant"
    val content: String,
    val engineLabel: String, // "SHADOW Local", "Gemini Cloud", "Action Core"
    val languageCode: String = "fa",
    val feedback: String? = null, // "helpful", "incorrect", "incomplete", "too_long", "too_short"
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "action_logs")
data class ActionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actionId: String,
    val userRequest: String,
    val toolName: String,
    val status: String, // "SUCCESS", "FAILED", "CANCELLED", "DENIED", "PENDING"
    val confirmationStatus: String, // "AUTO", "APPROVED", "REJECTED"
    val resultSummary: String,
    val errorDetails: String? = null,
    val durationMs: Long = 0L,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val priority: String = "MEDIUM", // "HIGH", "MEDIUM", "LOW"
    val isCompleted: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val category: String = "general",
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val message: String = "",
    val triggerAtMs: Long,
    val isActive: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // "preference", "fact", "project", "decision", "workflow", "summary"
    val content: String,
    val isApproved: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_aliases")
data class AliasEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val triggerPhrase: String,
    val description: String,
    val commandsCsv: String, // pipe-separated commands
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "flashcards")
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val front: String,
    val back: String,
    val mastered: Boolean = false,
    val reviewCount: Int = 0
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val durationMinutes: Int,
    val completed: Boolean = true,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "file_operation_logs")
data class FileOpLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val operation: String, // "CREATE_FOLDER", "CREATE_FILE", "COPY", "MOVE", "RENAME", "DELETE", "ANALYZE"
    val targetName: String,
    val details: String,
    val succeeded: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
)
