package com.jarvispro.stark.core.network

import com.jarvispro.stark.core.domain.AiException
import com.jarvispro.stark.core.domain.AiFailure
import java.io.IOException
import java.net.SocketTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONException
import org.json.JSONObject

/**
 * Checks a voice provider key with GET {base}/v1/voices and confirms the voice ID exists.
 * The key is sent only in the xi-api-key header and is never included in messages.
 */
class VoiceConnectionTester(
    private val client: OkHttpClient = defaultProviderClient(),
) {

    suspend fun test(baseUrl: String, apiKey: String, voiceId: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val root = baseUrl.trim().trimEnd('/')
                requireBaseUrl(root)
                val request = Request.Builder()
                    .url("$root/v1/voices")
                    .header("xi-api-key", apiKey)
                    .get()
                    .build()
                client.newCall(request).execute().use { response ->
                    failureForStatus(response.code)?.let {
                        return@withContext Result.failure(AiException(it))
                    }
                    val voices = JSONObject(response.body?.string().orEmpty())
                        .optJSONArray("voices")
                        ?: return@withContext Result.failure(AiException(AiFailure.BadResponse))
                    val ids = (0 until voices.length()).mapNotNull { index ->
                        voices.optJSONObject(index)?.optString("voice_id")?.takeIf { it.isNotBlank() }
                    }
                    when {
                        voiceId.isBlank() -> Result.success("Connected. ${ids.size} voices available. Enter a voice ID.")
                        voiceId in ids -> Result.success("Connected. This voice ID is available.")
                        else -> Result.failure(IllegalStateException("Connected, but this voice ID is not on this account."))
                    }
                }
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
            } catch (e: IllegalArgumentException) {
                Result.failure(AiException(AiFailure.InvalidBaseUrl))
            }
        }
}
