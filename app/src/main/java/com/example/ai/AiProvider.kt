package com.example.ai

import kotlinx.coroutines.flow.Flow

enum class AiProviderKind(val id: String) {
    LOCAL_RULE("local_rule"),
    GEMINI_CLOUD("gemini_cloud"),
    FUTURE_LOCAL_MODEL("future_local_model")
}

data class ConversationTurn(
    val isUser: Boolean,
    val text: String
)

data class AiRequest(
    val prompt: String,
    val languageCode: String,
    val responseStyleId: String,
    val assistantName: String,
    val history: List<ConversationTurn> = emptyList(),
    val memoryContext: List<String> = emptyList()
)

sealed interface AiStreamEvent {
    data class Delta(val accumulated: String) : AiStreamEvent
    data class Completed(val text: String, val providerLabel: String) : AiStreamEvent
    data class Failed(val message: String) : AiStreamEvent
}

interface AiProvider {
    val kind: AiProviderKind
    val displayName: String
    val isLocal: Boolean
    fun respondStream(request: AiRequest): Flow<AiStreamEvent>
}
