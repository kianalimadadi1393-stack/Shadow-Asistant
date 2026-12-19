package com.example.data.repository

import com.example.data.local.ActionLogEntity
import com.example.data.local.AliasEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.FileOpLogEntity
import com.example.data.local.FlashcardEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.ShadowDao
import com.example.data.local.TaskEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

class ShadowRepository(private val dao: ShadowDao) {
    val messages: Flow<List<ChatMessageEntity>> = dao.observeMessages()
    val actionLogs: Flow<List<ActionLogEntity>> = dao.observeActionLogs()
    val tasks: Flow<List<TaskEntity>> = dao.observeTasks()
    val notes: Flow<List<NoteEntity>> = dao.observeNotes()
    val reminders: Flow<List<ReminderEntity>> = dao.observeReminders()
    val memories: Flow<List<MemoryEntity>> = dao.observeMemories()
    val aliases: Flow<List<AliasEntity>> = dao.observeAliases()
    val flashcards: Flow<List<FlashcardEntity>> = dao.observeFlashcards()
    val focusSessions: Flow<List<FocusSessionEntity>> = dao.observeFocusSessions()
    val fileOpLogs: Flow<List<FileOpLogEntity>> = dao.observeFileOpLogs()

    suspend fun addMessage(
        role: String,
        content: String,
        engineLabel: String,
        languageCode: String
    ): Long = dao.insertMessage(
        ChatMessageEntity(
            role = role,
            content = content,
            engineLabel = engineLabel,
            languageCode = languageCode
        )
    )

    suspend fun getRecentMessages(limit: Int = 12): List<ChatMessageEntity> =
        dao.getRecentMessages(limit).reversed()

    suspend fun setFeedback(messageId: Long, feedback: String) =
        dao.updateMessageFeedback(messageId, feedback)

    suspend fun clearMessages() = dao.clearMessages()

    suspend fun logAction(
        actionId: String,
        userRequest: String,
        toolName: String,
        status: String,
        confirmationStatus: String,
        resultSummary: String,
        errorDetails: String? = null,
        durationMs: Long = 0L
    ): Long = dao.insertActionLog(
        ActionLogEntity(
            actionId = actionId,
            userRequest = userRequest,
            toolName = toolName,
            status = status,
            confirmationStatus = confirmationStatus,
            resultSummary = resultSummary,
            errorDetails = errorDetails,
            durationMs = durationMs
        )
    )

    suspend fun clearActionLogs() = dao.clearActionLogs()

    suspend fun addTask(title: String, notes: String = "", priority: String = "MEDIUM"): Long =
        dao.insertTask(TaskEntity(title = title.trim(), notes = notes.trim(), priority = priority))

    suspend fun updateTask(task: TaskEntity) = dao.updateTask(task)
    suspend fun deleteTask(task: TaskEntity) = dao.deleteTask(task)

    suspend fun addNote(title: String, content: String, category: String = "general"): Long =
        dao.insertNote(NoteEntity(title = title.trim(), content = content.trim(), category = category))

    suspend fun updateNote(note: NoteEntity) = dao.updateNote(note.copy(updatedAtMs = System.currentTimeMillis()))
    suspend fun deleteNote(note: NoteEntity) = dao.deleteNote(note)

    suspend fun addReminder(title: String, message: String, triggerAtMs: Long): Long =
        dao.insertReminder(ReminderEntity(title = title.trim(), message = message.trim(), triggerAtMs = triggerAtMs))

    suspend fun updateReminder(reminder: ReminderEntity) = dao.updateReminder(reminder)
    suspend fun deleteReminder(reminder: ReminderEntity) = dao.deleteReminder(reminder)

    suspend fun addMemory(category: String, content: String, isApproved: Boolean = true): Long =
        dao.insertMemory(MemoryEntity(category = category, content = content.trim(), isApproved = isApproved))

    suspend fun getRelevantMemories(query: String, limit: Int = 5): List<MemoryEntity> {
        val tokens = query.lowercase().split(Regex("\\s+")).filter { it.length >= 2 }
        if (tokens.isEmpty()) return emptyList()
        return dao.getApprovedMemories()
            .map { mem ->
                val text = "${mem.category} ${mem.content}".lowercase()
                val score = tokens.count { text.contains(it) }
                mem to score
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    suspend fun updateMemory(memory: MemoryEntity) = dao.updateMemory(memory.copy(updatedAtMs = System.currentTimeMillis()))
    suspend fun deleteMemory(memory: MemoryEntity) = dao.deleteMemory(memory)
    suspend fun clearMemories() = dao.clearMemories()

    suspend fun addAlias(trigger: String, description: String, commands: List<String>): Long =
        dao.insertAlias(
            AliasEntity(
                triggerPhrase = trigger.trim(),
                description = description.trim(),
                commandsCsv = commands.map { it.trim() }.filter { it.isNotBlank() }.joinToString("|")
            )
        )

    suspend fun findAlias(input: String): AliasEntity? {
        val clean = input.trim().lowercase()
        return dao.getAllAliases().firstOrNull { it.triggerPhrase.trim().lowercase() == clean }
    }

    suspend fun getAllAliases(): List<AliasEntity> = dao.getAllAliases()
    suspend fun updateAlias(alias: AliasEntity) = dao.updateAlias(alias)
    suspend fun deleteAlias(alias: AliasEntity) = dao.deleteAlias(alias)

    suspend fun addFlashcard(subject: String, front: String, back: String): Long =
        dao.insertFlashcard(FlashcardEntity(subject = subject.trim(), front = front.trim(), back = back.trim()))

    suspend fun updateFlashcard(card: FlashcardEntity) = dao.updateFlashcard(card)
    suspend fun deleteFlashcard(card: FlashcardEntity) = dao.deleteFlashcard(card)

    suspend fun addFocusSession(label: String, durationMinutes: Int): Long =
        dao.insertFocusSession(FocusSessionEntity(label = label, durationMinutes = durationMinutes))

    suspend fun logFileOp(operation: String, targetName: String, details: String, succeeded: Boolean): Long =
        dao.insertFileOpLog(FileOpLogEntity(operation = operation, targetName = targetName, details = details, succeeded = succeeded))

    suspend fun clearFileOpLogs() = dao.clearFileOpLogs()

    suspend fun exportAllLocalDataAsJson(): String {
        val root = JSONObject()
        val notesArr = JSONArray()
        notes.first().forEach {
            notesArr.put(JSONObject().put("title", it.title).put("content", it.content).put("category", it.category))
        }
        val tasksArr = JSONArray()
        tasks.first().forEach {
            tasksArr.put(JSONObject().put("title", it.title).put("completed", it.isCompleted).put("priority", it.priority))
        }
        val memArr = JSONArray()
        memories.first().forEach {
            memArr.put(JSONObject().put("category", it.category).put("content", it.content).put("approved", it.isApproved))
        }
        val remArr = JSONArray()
        reminders.first().forEach {
            remArr.put(JSONObject().put("title", it.title).put("triggerAtMs", it.triggerAtMs).put("active", it.isActive))
        }
        val aliasArr = JSONArray()
        aliases.first().forEach {
            aliasArr.put(JSONObject().put("trigger", it.triggerPhrase).put("commands", it.commandsCsv))
        }
        root.put("app", "Shadow Assistant")
        root.put("exportedAtMs", System.currentTimeMillis())
        root.put("notes", notesArr)
        root.put("tasks", tasksArr)
        root.put("memories", memArr)
        root.put("reminders", remArr)
        root.put("aliases", aliasArr)
        return root.toString(2)
    }
}
