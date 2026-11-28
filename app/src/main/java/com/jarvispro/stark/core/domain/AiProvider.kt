package com.jarvispro.stark.core.domain

import kotlinx.coroutines.flow.Flow

enum class ChatRole(val wireName: String) {
    SYSTEM("system"),
    USER("user"),
    ASSISTANT("assistant"),
}

data class ChatMessage(
    val role: ChatRole,
    val content: String,
)

data class ChatRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val temperature: Double = 0.7,
)

/**
 * User-facing failure categories. Messages never contain credentials,
 * request bodies or raw provider responses.
 */
sealed class AiFailure(val userMessage: String) {
    data object NoApiKey : AiFailure("No API key is saved. Add one in Settings.")
    data object NoModelId : AiFailure("No model ID is set. Choose or enter one in Settings.")
    data object InvalidApiKey : AiFailure("The provider rejected the API key. Check it and save it again.")
    data object RateLimited : AiFailure("The provider rate limit was reached. Wait a moment and try again.")
    data object Timeout : AiFailure("The request timed out. Check your connection and try again.")
    data object NetworkUnavailable : AiFailure("Could not reach the provider. Check your internet connection.")
    data class RequestRejected(val code: Int) : AiFailure("The provider rejected the request (HTTP $code). Check the model ID.")
    data class ServerError(val code: Int) : AiFailure("The provider returned an error (HTTP $code). Try again later.")
    data object BadResponse : AiFailure("The provider response could not be understood.")
}

class AiException(val failure: AiFailure) : Exception(failure.userMessage)

/** Converts any failure to a message that is safe to display. */
fun Throwable.toAiMessage(): String =
    (this as? AiException)?.failure?.userMessage ?: "Unexpected error. Try again."

/**
 * A chat provider. Implementations must:
 * - never place the API key in exception messages or logs,
 * - respect coroutine cancellation,
 * - run network work off the main thread.
 */
interface AiProvider {
    val id: String
    val displayName: String

    /** Lists model IDs the key can access. Used for connection tests and model selection. */
    suspend fun listModels(apiKey: String): Result<List<String>>

    suspend fun testConnection(apiKey: String): Result<Unit> = listModels(apiKey).map { }

    /** Single response, no streaming. */
    suspend fun complete(apiKey: String, request: ChatRequest): Result<String>

    /** Emits text fragments as they arrive. The flow fails with [AiException] on error. */
    fun stream(apiKey: String, request: ChatRequest): Flow<String>
}