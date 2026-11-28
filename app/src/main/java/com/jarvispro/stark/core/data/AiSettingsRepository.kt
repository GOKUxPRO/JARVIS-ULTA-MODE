package com.jarvispro.stark.core.data

import android.content.Context
import android.content.SharedPreferences
import com.jarvispro.stark.core.security.SecretSlots
import com.jarvispro.stark.core.security.SecureKeyStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Groq configuration.
 * - API key: encrypted through [SecureKeyStore].
 * - Model ID: not secret, kept in plain preferences. It is never hardcoded.
 */
class AiSettingsRepository(
    context: Context,
    private val keyStore: SecureKeyStore,
) {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    suspend fun isGroqKeyConfigured(): Boolean = readGroqKey() != null

    /** Returns the decrypted key for immediate use. Callers must not store or log it. */
    suspend fun readGroqKey(): String? = withContext(Dispatchers.IO) {
        keyStore.read(SecretSlots.GROQ_API_KEY)
    }

    suspend fun saveGroqKey(apiKey: String): Result<Unit> = withContext(Dispatchers.IO) {
        keyStore.save(SecretSlots.GROQ_API_KEY, apiKey)
    }

    suspend fun deleteGroqKey() = withContext(Dispatchers.IO) {
        keyStore.delete(SecretSlots.GROQ_API_KEY)
    }

    suspend fun groqModelId(): String = withContext(Dispatchers.IO) {
        prefs.getString(KEY_GROQ_MODEL, "").orEmpty()
    }

    suspend fun setGroqModelId(modelId: String) = withContext(Dispatchers.IO) {
        prefs.edit().putString(KEY_GROQ_MODEL, modelId.trim()).apply()
    }

    private companion object {
        const val PREFS_NAME = "jarvis_ai_settings"
        const val KEY_GROQ_MODEL = "groq.model_id"
    }
}