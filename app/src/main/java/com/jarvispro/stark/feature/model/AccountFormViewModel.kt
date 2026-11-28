package com.jarvispro.stark.feature.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jarvispro.stark.core.data.ProviderAccountRepository
import com.jarvispro.stark.core.domain.ProviderAccount
import com.jarvispro.stark.core.domain.ProviderType
import com.jarvispro.stark.core.domain.toAiMessage
import com.jarvispro.stark.core.network.ProviderFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AccountTest {
    data object Idle : AccountTest
    data object Testing : AccountTest
    data class Success(val models: List<String>) : AccountTest
    data class Failure(val message: String) : AccountTest
}

data class AccountFormState(
    val editing: Boolean = false,
    val type: ProviderType = ProviderType.CUSTOM,
    val name: String = "",
    /** Typed by the user in this session only. Never filled from storage. */
    val apiKeyInput: String = "",
    val keyStored: Boolean = false,
    val showKey: Boolean = false,
    val baseUrl: String = "",
    val modelId: String = "",
    val test: AccountTest = AccountTest.Idle,
    val saving: Boolean = false,
    val error: String? = null,
)

class AccountFormViewModel(
    private val repository: ProviderAccountRepository,
    private val providers: ProviderFactory,
    accountId: String?,
    initialType: ProviderType,
) : ViewModel() {

    private val existing: ProviderAccount? =
        accountId?.let { id -> repository.accounts.value.firstOrNull { it.id == id } }

    private val editingId: String = existing?.id ?: repository.newAccountId()

    private val _state = MutableStateFlow(
        AccountFormState(
            editing = accountId != null,
            type = existing?.type ?: initialType,
            name = existing?.name ?: initialType.displayName,
            baseUrl = existing?.baseUrl ?: initialType.defaultBaseUrl,
            modelId = existing?.modelId.orEmpty(),
        ),
    )
    val state: StateFlow<AccountFormState> = _state.asStateFlow()

    init {
        if (accountId != null) {
            viewModelScope.launch {
                val stored = repository.hasKey(accountId)
                _state.update { it.copy(keyStored = stored) }
            }
        }
    }

    fun onNameChanged(value: String) {
        _state.update { it.copy(name = value, error = null) }
    }

    fun onKeyChanged(value: String) {
        _state.update { it.copy(apiKeyInput = value, error = null, test = AccountTest.Idle) }
    }

    fun onToggleShowKey() {
        _state.update { it.copy(showKey = !it.showKey) }
    }

    fun onBaseUrlChanged(value: String) {
        _state.update { it.copy(baseUrl = value, error = null, test = AccountTest.Idle) }
    }

    fun onModelIdChanged(value: String) {
        _state.update { it.copy(modelId = value, error = null) }
    }

    fun onModelPicked(modelId: String) {
        _state.update { it.copy(modelId = modelId, error = null) }
    }

    /** Uses the typed key if present, otherwise the stored key. Makes one real /models call. */
    fun onTestConnection() {
        val snapshot = _state.value
        viewModelScope.launch {
            val typed = snapshot.apiKeyInput.trim()
            val key = if (typed.isNotEmpty()) typed else repository.readKey(editingId)
            if (key.isNullOrBlank()) {
                _state.update { it.copy(test = AccountTest.Failure("Enter an API key first.")) }
                return@launch
            }
            _state.update { it.copy(test = AccountTest.Testing) }
            val outcome: AccountTest = providers.create(draft(snapshot)).listModels(key).fold(
                onSuccess = { models -> AccountTest.Success(models) },
                onFailure = { error -> AccountTest.Failure(error.toAiMessage()) },
            )
            _state.update { it.copy(test = outcome) }
        }
    }

    fun onSave(onSaved: () -> Unit) {
        val s = _state.value
        val problem = when {
            s.name.isBlank() -> "Give this account a name."
            s.baseUrl.isBlank() -> "Enter the endpoint URL."
            s.modelId.isBlank() -> "Enter a model ID, or pick one after Test connection."
            !s.keyStored && s.apiKeyInput.isBlank() -> "Enter an API key."
            else -> null
        }
        if (problem != null) {
            _state.update { it.copy(error = problem) }
            return
        }
        _state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            repository.save(draft(s), s.apiKeyInput)
                .onSuccess { onSaved() }
                .onFailure { error ->
                    _state.update { it.copy(saving = false, error = error.message ?: "Could not save.") }
                }
        }
    }

    private fun draft(s: AccountFormState): ProviderAccount = ProviderAccount(
        id = editingId,
        type = s.type,
        name = s.name.trim(),
        baseUrl = s.baseUrl.trim(),
        modelId = s.modelId.trim(),
    )
}