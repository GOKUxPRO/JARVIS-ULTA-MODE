package com.jarvispro.stark.feature.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jarvispro.stark.core.data.ProviderAccountRepository
import com.jarvispro.stark.core.domain.ProviderAccount
import com.jarvispro.stark.core.domain.ProviderType
import com.jarvispro.stark.core.domain.toAiMessage
import com.jarvispro.stark.core.network.ProviderFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AccountTest {
    data object Idle : AccountTest
    data object Testing : AccountTest
    data class Connected(val models: List<String>) : AccountTest
    data class Failed(val message: String) : AccountTest
}

data class AccountFormState(
    val id: String,
    val isNew: Boolean,
    val type: ProviderType,
    val name: String,
    val baseUrl: String,
    val modelId: String = "",
    val apiKeyInput: String = "",
    val keyConfigured: Boolean = false,
    val test: AccountTest = AccountTest.Idle,
    val message: String? = null,
)

/** Add or edit one account. The key typed here is never kept in state after saving. */
class AccountFormViewModel(
    private val accounts: ProviderAccountRepository,
    private val providers: ProviderFactory,
    accountId: String?,
    presetType: ProviderType?,
) : ViewModel() {

    private val existing = accountId?.let { id -> accounts.accounts.value.firstOrNull { it.id == id } }

    private val _state = MutableStateFlow(
        if (existing != null) {
            AccountFormState(
                id = existing.id,
                isNew = false,
                type = existing.type,
                name = existing.name,
                baseUrl = existing.baseUrl,
                modelId = existing.modelId,
            )
        } else {
            val type = presetType ?: ProviderType.CUSTOM
            AccountFormState(
                id = accounts.newAccountId(),
                isNew = true,
                type = type,
                name = if (type == ProviderType.CUSTOM) "Custom model" else type.displayName,
                baseUrl = type.defaultBaseUrl,
            )
        },
    )
    val state: StateFlow<AccountFormState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val configured = accounts.hasKey(_state.value.id)
            _state.update { it.copy(keyConfigured = configured) }
        }
    }

    fun onNameChanged(value: String) = _state.update { it.copy(name = value, message = null) }

    fun onBaseUrlChanged(value: String) = _state.update { it.copy(baseUrl = value, message = null) }

    fun onModelIdChanged(value: String) = _state.update { it.copy(modelId = value, message = null) }

    fun onApiKeyChanged(value: String) = _state.update { it.copy(apiKeyInput = value, message = null) }

    fun onModelPicked(modelId: String) = _state.update { it.copy(modelId = modelId) }

    fun onSave(onSaved: () -> Unit) {
        val s = _state.value
        val problem = validate(s)
        if (problem != null) {
            _state.update { it.copy(message = problem) }
            return
        }
        viewModelScope.launch {
            val account = s.toAccount()
            val key = s.apiKeyInput.trim().ifEmpty { null }
            accounts.save(account, key).fold(
                onSuccess = {
                    _state.update { it.copy(apiKeyInput = "", isNew = false, keyConfigured = it.keyConfigured || key != null) }
                    onSaved()
                },
                onFailure = {
                    _state.update { it.copy(message = "Could not save this model. Try again.") }
                },
            )
        }
    }

    fun onTestConnection() {
        val s = _state.value
        val problem = validate(s, requireModel = false)
        if (problem != null) {
            _state.update { it.copy(test = AccountTest.Failed(problem)) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(test = AccountTest.Testing) }
            try {
                val key = s.apiKeyInput.trim().ifEmpty { accounts.readKey(s.id) }
                if (key == null) {
                    _state.update { it.copy(test = AccountTest.Failed("Paste an API key first.")) }
                    return@launch
                }
                val outcome = providers.create(s.toAccount()).listModels(key).fold(
                    onSuccess = { models -> AccountTest.Connected(models) },
                    onFailure = { error -> AccountTest.Failed(error.toAiMessage()) },
                )
                _state.update { it.copy(test = outcome) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(test = AccountTest.Failed("Unexpected error during the test. Try again.")) }
            }
        }
    }

    private fun validate(s: AccountFormState, requireModel: Boolean = true): String? = when {
        s.name.isBlank() -> "Give this model a name."
        s.baseUrl.isBlank() -> "Enter the endpoint URL."
        !s.baseUrl.trim().startsWith("https://") -> "Use an https:// endpoint URL."
        requireModel && s.modelId.isBlank() -> "Enter a model ID, or pick one after testing the connection."
        else -> null
    }

    private fun AccountFormState.toAccount() = ProviderAccount(
        id = id,
        type = type,
        name = name.trim(),
        baseUrl = baseUrl.trim().trimEnd('/'),
        modelId = modelId.trim(),
    )
}
