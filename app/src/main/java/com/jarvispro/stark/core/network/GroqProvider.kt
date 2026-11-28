package com.jarvispro.stark.core.network

import com.jarvispro.stark.core.domain.AiException
import com.jarvispro.stark.core.domain.AiFailure
import com.jarvispro.stark.core.domain.AiProvider
import com.jarvispro.stark.core.domain.ChatRequest
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONException

private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

/**
 * Groq chat provider over OkHttp. The API key is sent only in the Authorization header.
 * It is never logged and never included in failure messages.
 */
class GroqProvider(
    private val client: OkHttpClient = defaultGroqClient(),
) : AiProvider {

    override val id: String = "groq"
    override val displayName: String = "Groq"

    override suspend fun listModels(apiKey: String): Result<List<String>> = guard {
        requireApiKey(apiKey)
        val request = Request.Builder()
            .url("$GROQ_BASE_URL/models")
            .header("Authorization", "Bearer $apiKey")
            .get()
            .build()
        client.newCall(request).executeCancellable { response ->
            failureForStatus(response.code)?.let { throw AiException(it) }
            parseModelIds(response.body?.string().orEmpty())
        }
    }

    override suspend fun complete(apiKey: String, request: ChatRequest): Result<String> = guard {
        requireApiKey(apiKey)
        requireModel(request.model)
        client.newCall(chatRequest(apiKey, request, stream = false)).executeCancellable { response ->
            failureForStatus(response.code)?.let { throw AiException(it) }
            parseCompletion(response.body?.string().orEmpty())
        }
    }

    override fun stream(apiKey: String, request: ChatRequest): Flow<String> = flow {
        requireApiKey(apiKey)
        requireModel(request.model)

        val call = client.newCall(chatRequest(apiKey, request, stream = true))
        // If the collector cancels while the socket is blocked on read, cancel the call to unblock it.
        val handle = currentCoroutineContext().job.invokeOnCompletion { call.cancel() }
        try {
            call.execute().use { response ->
                failureForStatus(response.code)?.let { throw AiException(it) }
                val source = response.body?.source() ?: throw AiException(AiFailure.BadResponse)
                streamLoop@ while (true) {
                    val line = source.readUtf8Line() ?: break@streamLoop
                    when (val event = parseStreamLine(line)) {
                        is StreamEvent.Text -> emit(event.delta)
                        StreamEvent.Done -> break@streamLoop
                        StreamEvent.Skip -> Unit
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SocketTimeoutException) {
            throw AiException(AiFailure.Timeout)
        } catch (e: IOException) {
            // If the coroutine was cancelled, the IOException came from our own cancel(); rethrow cancellation.
            currentCoroutineContext().ensureActive()
            throw AiException(AiFailure.NetworkUnavailable)
        } catch (e: JSONException) {
            throw AiException(AiFailure.BadResponse)
        } finally {
            handle.dispose()
            call.cancel()
        }
    }.flowOn(Dispatchers.IO)

    private fun chatRequest(apiKey: String, request: ChatRequest, stream: Boolean): Request =
        Request.Builder()
            .url("$GROQ_BASE_URL/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", if (stream) "text/event-stream" else "application/json")
            .post(buildChatBody(request, stream).toRequestBody(JSON_MEDIA_TYPE))
            .build()

    /** Runs a blocking OkHttp call on IO and cancels it if the coroutine is cancelled. */
    private suspend fun <T> Call.executeCancellable(block: (Response) -> T): T =
        withContext(Dispatchers.IO) {
            val handle = currentCoroutineContext().job.invokeOnCompletion {
                this@executeCancellable.cancel()
            }
            try {
                execute().use(block)
            } finally {
                handle.dispose()
            }
        }
}

/** Converts exceptions to [Result] without swallowing cancellation. */
private inline fun <T> guard(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: AiException) {
    Result.failure(e)
} catch (e: SocketTimeoutException) {
    Result.failure(AiException(AiFailure.Timeout))
} catch (e: IOException) {
    Result.failure(AiException(AiFailure.NetworkUnavailable))
} catch (e: JSONException) {
    Result.failure(AiException(AiFailure.BadResponse))
}

internal fun defaultGroqClient(): OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .writeTimeout(15, TimeUnit.SECONDS)
    .retryOnConnectionFailure(false)
    .build()