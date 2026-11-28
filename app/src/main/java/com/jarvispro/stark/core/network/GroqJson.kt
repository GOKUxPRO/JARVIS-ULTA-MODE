package com.jarvispro.stark.core.network

import com.jarvispro.stark.core.domain.AiException
import com.jarvispro.stark.core.domain.AiFailure
import com.jarvispro.stark.core.domain.ChatRequest
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Groq's OpenAI-compatible base URL. Endpoints and SSE format are not verified against live docs in this build. */
internal const val GROQ_BASE_URL = "https://api.groq.com/openai/v1"

internal fun requireApiKey(apiKey: String) {
    if (apiKey.isBlank()) throw AiException(AiFailure.NoApiKey)
}

internal fun requireModel(model: String) {
    if (model.isBlank()) throw AiException(AiFailure.NoModelId)
}

internal fun buildChatBody(request: ChatRequest, stream: Boolean): String {
    val messages = JSONArray()
    request.messages.forEach { message ->
        messages.put(
            JSONObject()
                .put("role", message.role.wireName)
                .put("content", message.content),
        )
    }
    return JSONObject()
        .put("model", request.model)
        .put("messages", messages)
        .put("temperature", request.temperature)
        .put("stream", stream)
        .toString()
}

/** Maps an HTTP status to a failure. Returns null for 2xx. The response body is never included. */
internal fun failureForStatus(code: Int): AiFailure? = when (code) {
    in 200..299 -> null
    401, 403 -> AiFailure.InvalidApiKey
    429 -> AiFailure.RateLimited
    400, 404, 422 -> AiFailure.RequestRejected(code)
    else -> AiFailure.ServerError(code)
}

internal fun parseModelIds(body: String): List<String> {
    val text = body.trimStart()
    if (text.startsWith("<")) {
        throw AiException(AiFailure.UnexpectedResponse("HTML page instead of JSON, check the endpoint URL or network"))
    }
    val root = try {
        JSONObject(text)
    } catch (e: JSONException) {
        throw AiException(AiFailure.UnexpectedResponse("body is not JSON"))
    }
    val data = root.optJSONArray("data")
        ?: throw AiException(AiFailure.UnexpectedResponse("JSON has no data list, top-level keys: ${root.keys().asSequence().take(5).toList()}"))
    return (0 until data.length())
        .mapNotNull { index -> data.optJSONObject(index)?.optString("id")?.takeIf { it.isNotBlank() } }
        .sorted()
}

internal fun parseCompletion(body: String): String {
    val message = JSONObject(body)
        .optJSONArray("choices")
        ?.optJSONObject(0)
        ?.optJSONObject("message")
        ?: throw AiException(AiFailure.BadResponse)
    if (message.isNull("content")) throw AiException(AiFailure.BadResponse)
    val content = message.optString("content")
    if (content.isEmpty()) throw AiException(AiFailure.BadResponse)
    return content
}

internal sealed interface StreamEvent {
    data class Text(val delta: String) : StreamEvent
    data object Done : StreamEvent
    data object Skip : StreamEvent
}

/**
 * Parses one line of an SSE stream. Content lines look like:
 *   data: {"choices":[{"delta":{"content":"Hel"}}]}
 * The stream ends with:
 *   data: [DONE]
 */
internal fun parseStreamLine(line: String): StreamEvent {
    val trimmed = line.trim()
    if (!trimmed.startsWith("data:")) return StreamEvent.Skip

    val payload = trimmed.removePrefix("data:").trim()
    if (payload == "[DONE]") return StreamEvent.Done
    if (payload.isEmpty()) return StreamEvent.Skip

    val json = JSONObject(payload)
    if (json.has("error")) throw AiException(AiFailure.BadResponse)

    val delta = json.optJSONArray("choices")
        ?.optJSONObject(0)
        ?.optJSONObject("delta")
        ?: return StreamEvent.Skip
    if (delta.isNull("content")) return StreamEvent.Skip

    val text = delta.optString("content")
    return if (text.isEmpty()) StreamEvent.Skip else StreamEvent.Text(text)
}