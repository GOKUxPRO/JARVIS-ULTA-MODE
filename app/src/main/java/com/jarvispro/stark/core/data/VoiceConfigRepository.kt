package com.jarvispro.stark.core.data

import android.content.Context
import com.jarvispro.stark.core.security.SecureKeyStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class VoiceProvider(val displayName: String, val defaultBaseUrl: String) {
    ELEVENLABS(displayName = "ElevenLabs", defaultBaseUrl = "https://api.elevenlabs.io"),
    CUSTOM(displayName = "Custom voice API", defaultBaseUrl = ""),
}

data class VoiceConfig(
    val provider: VoiceProvider,
    val baseUrl: String,
    val voiceId: String,
)

/** Voice settings. The key is encrypted through [SecureKeyStore]; the rest is plain preferences. */
class VoiceConfigRepository(
    context: Context,
    private val keyStore: SecureKeyStore,
) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): VoiceConfig {
        val provider = VoiceProvider.entries
            .firstOrNull { it.name == prefs.getString(K_PROVIDER, null) }
            ?: VoiceProvider.ELEVENLABS
        return VoiceConfig(
            provider = provider,
            baseUrl = prefs.getString(K_BASE_URL, null) ?: provider.defaultBaseUrl,
            voiceId = prefs.getString(K_VOICE_ID, null).orEmpty(),
        )
    }

    /** A non-blank [apiKey] replaces the stored key. Null or blank keeps it. */
    suspend fun save(config: VoiceConfig, apiKey: String?): Result<Unit> = withContext(Dispatchers.IO) {
        val key = apiKey?.trim()
        if (!key.isNullOrEmpty()) {
            keyStore.save(SLOT, key).exceptionOrNull()?.let { return@withContext Result.failure(it) }
        }
        prefs.edit()
            .putString(K_PROVIDER, config.provider.name)
            .putString(K_BASE_URL, config.baseUrl.trim())
            .putString(K_VOICE_ID, config.voiceId.trim())
            .apply()
        Result.success(Unit)
    }

    /** Returns the decrypted key for immediate use only. Callers must not store or log it. */
    suspend fun readKey(): String? = withContext(Dispatchers.IO) { keyStore.read(SLOT) }

    suspend fun hasKey(): Boolean = readKey() != null

    private companion object {
        const val PREFS_NAME = "jarvis_voice"
        const val SLOT = "voice.active"
        const val K_PROVIDER = "provider"
        const val K_BASE_URL = "base_url"
        const val K_VOICE_ID = "voice_id"
    }
}
