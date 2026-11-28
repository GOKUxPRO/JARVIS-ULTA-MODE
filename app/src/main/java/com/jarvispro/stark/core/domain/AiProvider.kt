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
    data object NoApiKey : AiFailure("No API key is saved for this account.")
    data object NoModelId : AiFailure("No model ID is set for this account.")
    data object NoBaseUrl : AiFailure("No endpoint URL is set for this account.")
    data object InvalidBaseUrl : AiFailure("The endpoint URL is not valid. Use an https:// address.")
    data object InvalidApiKey : AiFailure("The provider rejected the API key.")
    data object RateLimited : AiFailure("The provider rate limit was reached. Try again shortly.")
    data object Timeout : AiFailure("The request timed out.")
    data object NetworkUnavailable : AiFailure("Could not reach the provider. Check your internet connection.")
    data class RequestRejected(val code: Int) : AiFailure("The provider rejected the request (HTTP $code). Check the model ID.")
    data class ServerError(val code: Int) : AiFailure("The provider returned an error (HTTP $code).")
    data object BadResponse : AiFailure("The provider response could not be understood.")
    data object NoUsableModel : AiFailure("No usable model. Add an API key and model ID in Models, then choose a primary.")
    /** Carries only a short, non-secret reason such as a body type or exception name. */
    data class UnexpectedResponse(val detail: String) : AiFailure("Unexpected provider response: $detail.")
}

/** Only transient failures may move a request to the backup model. Key and request errors never do. */
fun AiFailure.isRecoverable(): Boolean = when (this) {
    AiFailure.RateLimited,
    AiFailure.Timeout,
    AiFailure.NetworkUnavailable -> true
    is AiFailure.ServerError -> true
    else -> false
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
