package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "CloudGeminiProvider"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class CloudGeminiProvider : AiProvider {
    override val kind: AiProviderKind = AiProviderKind.GEMINI_CLOUD
    override val displayName: String = "Gemini Cloud (Firebase AI Logic)"
    override val isLocal: Boolean = false

    private fun buildModel(modelName: String, level: ThinkingLevel, systemPrompt: String): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemPrompt) }
        )
    }

    private fun systemInstructionFor(request: AiRequest): String {
        val styleNote = when (request.responseStyleId) {
            "short" -> "Be concise and direct."
            "steps" -> "Format answers as clear numbered steps."
            "technical" -> "Use accurate engineering terminology."
            "educational" -> "Explain clearly for learning with examples."
            else -> "Give a thorough, structured explanation."
        }
        val langNote = if (request.languageCode == "fa") {
            "Reply in natural Persian unless the user writes in English."
        } else {
            "Reply in clear English unless the user writes in Persian."
        }
        val memNote = if (request.memoryContext.isNotEmpty()) {
            "\nApproved user context:\n" + request.memoryContext.joinToString("\n") { "- $it" }
        } else ""
        return """
            You are ${request.assistantName}, the intelligence engine inside Shadow Assistant for Android.
            $langNote $styleNote
            Be honest about limitations. Never claim you executed an Android device action unless an execution tool actually verified it.
            Avoid repeating the user's question or unnecessary filler.$memNote
        """.trimIndent()
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    override fun respondStream(request: AiRequest): Flow<AiStreamEvent> = flow {
        val sys = systemInstructionFor(request)
        val primary = buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, sys)
        val fallback = buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sys)

        val chatHistory = request.history.takeLast(12).map { turn ->
            content(if (turn.isUser) "user" else "model") { text(turn.text) }
        }

        try {
            val fullText = runWithFallback(primary, fallback) { model ->
                val chat = model.startChat(history = chatHistory)
                val acc = StringBuilder()
                chat.sendMessageStream(request.prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        emit(AiStreamEvent.Delta(acc.toString()))
                    }
                }
                acc.toString()
            }
            if (fullText.isNotBlank()) {
                emit(AiStreamEvent.Completed(fullText, "Gemini Cloud"))
            } else {
                emit(AiStreamEvent.Failed("Model returned an empty response."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini streaming timed out", e)
            emit(
                AiStreamEvent.Failed(
                    if (request.languageCode == "fa") "زمان پاسخ از سرور Gemini به پایان رسید."
                    else "Gemini request timed out. Please try again."
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini request failed", e)
            emit(AiStreamEvent.Failed(e.localizedMessage ?: "Cloud AI request failed."))
        }
    }
}
