package com.jarvispro.stark.core.data

import android.content.Context
import com.jarvispro.stark.core.domain.ModelRole
import com.jarvispro.stark.core.domain.ProviderAccount
import com.jarvispro.stark.core.domain.ProviderType
import com.jarvispro.stark.core.security.SecureKeyStore
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class RoutingState(
    val primaryId: String? = null,
    val backupId: String? = null,
)

/**
 * Stores provider accounts and routing choices.
 * - Account metadata (name, type, base URL, model ID) is plain preferences. It is not secret.
 * - API keys are encrypted through [SecureKeyStore], one slot per account.
 */
class ProviderAccountRepository(
    context: Context,
    private val keyStore: SecureKeyStore,
) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _accounts = MutableStateFlow(loadAccounts())
    val accounts: StateFlow<List<ProviderAccount>> = _accounts.asStateFlow()

    private val _routing = MutableStateFlow(
        RoutingState(
            primaryId = prefs.getString(KEY_PRIMARY, null),
            backupId = prefs.getString(KEY_BACKUP, null),
        ),
    )
    val routing: StateFlow<RoutingState> = _routing.asStateFlow()

    fun newAccountId(): String = UUID.randomUUID().toString()

    /**
     * Saves account details. A non-blank [apiKey] is encrypted and replaces the stored key.
     * Null or blank keeps the existing key.
     */
    suspend fun save(account: ProviderAccount, apiKey: String?): Result<Unit> = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey?.trim()
        if (!trimmedKey.isNullOrEmpty()) {
            keyStore.save(keySlot(account.id), trimmedKey)
                .exceptionOrNull()
                ?.let { return@withContext Result.failure(it) }
        }
        val current = _accounts.value
        val updated = if (current.any { it.id == account.id }) {
            current.map { if (it.id == account.id) account else it }
        } else {
            current + account
        }
        persistAccounts(updated)
        Result.success(Unit)
    }

    /** Removes the account, its key, and any role it held. */
    suspend fun delete(accountId: String) = withContext(Dispatchers.IO) {
        keyStore.delete(keySlot(accountId))
        persistAccounts(_accounts.value.filterNot { it.id == accountId })
        val current = _routing.value
        writeRouting(
            primaryId = current.primaryId.takeIf { it != accountId },
            backupId = current.backupId.takeIf { it != accountId },
        )
    }

    /** Returns the decrypted key for immediate use. Callers must not store or log it. */
    suspend fun readKey(accountId: String): String? = withContext(Dispatchers.IO) {
        keyStore.read(keySlot(accountId))
    }

    suspend fun hasKey(accountId: String): Boolean = readKey(accountId) != null

    /** Assigns [accountId] to a role. An account can hold only one role at a time. */
    fun setRole(role: ModelRole, accountId: String) {
        val current = _routing.value
        val next = when (role) {
            ModelRole.PRIMARY -> RoutingState(
                primaryId = accountId,
                backupId = current.backupId.takeIf { it != accountId },
            )
            ModelRole.BACKUP -> RoutingState(
                primaryId = current.primaryId.takeIf { it != accountId },
                backupId = accountId,
            )
        }
        writeRouting(next.primaryId, next.backupId)
    }

    private fun writeRouting(primaryId: String?, backupId: String?) {
        val editor = prefs.edit()
        if (primaryId == null) editor.remove(KEY_PRIMARY) else editor.putString(KEY_PRIMARY, primaryId)
        if (backupId == null) editor.remove(KEY_BACKUP) else editor.putString(KEY_BACKUP, backupId)
        editor.apply()
        _routing.value = RoutingState(primaryId, backupId)
    }

    private fun persistAccounts(list: List<ProviderAccount>) {
        val array = JSONArray()
        list.forEach { account ->
            array.put(
                JSONObject()
                    .put("id", account.id)
                    .put("type", account.type.name)
                    .put("name", account.name)
                    .put("baseUrl", account.baseUrl)
                    .put("modelId", account.modelId),
            )
        }
        prefs.edit().putString(KEY_ACCOUNTS, array.toString()).apply()
        _accounts.value = list
    }

    private fun loadAccounts(): List<ProviderAccount> {
        val raw = prefs.getString(KEY_ACCOUNTS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                val type = runCatching { ProviderType.valueOf(obj.optString("type")) }
                    .getOrNull() ?: return@mapNotNull null
                ProviderAccount(
                    id = obj.optString("id"),
                    type = type,
                    name = obj.optString("name"),
                    baseUrl = obj.optString("baseUrl"),
                    modelId = obj.optString("modelId"),
                )
            }
        } catch (e: JSONException) {
            emptyList()
        }
    }

    private companion object {
        const val PREFS_NAME = "jarvis_provider_accounts"
        const val KEY_ACCOUNTS = "accounts"
        const val KEY_PRIMARY = "routing.primary"
        const val KEY_BACKUP = "routing.backup"
    }
}

private fun keySlot(accountId: String): String = "account.$accountId"
