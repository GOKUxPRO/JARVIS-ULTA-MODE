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
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONException

private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

/**
 * Any provider that speaks the OpenAI chat format:
 * GET {base}/models and POST {base}/chat/completions.
 * The API key is sent only in the Authorization header. It is never logged
 * and never included in failure messages.
 */
open class OpenAiCompatibleProvider(
    override val id: String,
    override val displayName: String,
    baseUrl: String,
    private val client: OkHttpClient = defaultProviderClient(),
) : AiProvider {

    private val root: String = baseUrl.trim().trimEnd('/')

    override suspend fun listModels(apiKey: String): Result<List<String>> = guard {
        requireApiKey(apiKey)
        requireBaseUrl(root)
        val request = Request.Builder()
            .url("$root/models")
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
        requireBaseUrl(root)
        client.newCall(chatRequest(apiKey, request, stream = false)).executeCancellable { response ->
            failureForStatus(response.code)?.let { throw AiException(it) }
            parseCompletion(response.body?.string().orEmpty())
        }
    }

    override fun stream(apiKey: String, request: ChatRequest): Flow<String> = flow {
        requireApiKey(apiKey)
        requireModel(request.model)
        requireBaseUrl(root)

        val call = client.newCall(chatRequest(apiKey, request, stream = true))
        // If the collector cancels while the socket is blocked on read, cancel the call to unblock it.
        val handle = currentCoroutineContext().job.invokeOnCompletion { call.cancel() }
        try {
            call.execute().use { response ->
                failureForStatus(response.code)?.let { throw AiException(it) }
                val source = response.body?.source() ?: throw AiException(AiFailure.BadResponse)
                loop@ while (true) {
                    val line = source.readUtf8Line() ?: break@loop
                    when (val event = parseStreamLine(line)) {
                        is StreamEvent.Text -> emit(event.delta)
                        StreamEvent.Done -> break@loop
                        StreamEvent.Skip -> Unit
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SocketTimeoutException) {
            throw AiException(AiFailure.Timeout)
        } catch (e: IOException) {
            // A cancelled coroutine produces an IOException from our own cancel(); rethrow cancellation.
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
            .url("$root/chat/completions")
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

internal fun requireBaseUrl(url: String) {
    if (url.isBlank()) throw AiException(AiFailure.NoBaseUrl)
    val parsed = url.toHttpUrlOrNull() ?: throw AiException(AiFailure.InvalidBaseUrl)
    if (parsed.scheme != "https" && parsed.scheme != "http") throw AiException(AiFailure.InvalidBaseUrl)
}

/** Converts exceptions to [Result] without swallowing cancellation. Unknown errors never crash the app. */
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
    Result.failure(AiException(AiFailure.UnexpectedResponse("JSON parse error")))
} catch (e: Exception) {
    Result.failure(AiException(AiFailure.UnexpectedResponse(e::class.java.simpleName)))
}

internal fun defaultProviderClient(): OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .writeTimeout(15, TimeUnit.SECONDS)
    .retryOnConnectionFailure(false)
    .build()
