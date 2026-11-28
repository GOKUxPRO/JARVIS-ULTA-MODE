
package com.jarvispro.stark.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jarvispro.stark.core.data.AiSettingsRepository
import com.jarvispro.stark.core.data.JarvisSettings
import com.jarvispro.stark.core.data.SettingsRepository
import com.jarvispro.stark.core.domain.AiProvider
import com.jarvispro.stark.core.domain.toAiMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ConnectionState {
    data object Idle : ConnectionState
    data object Testing : ConnectionState
    data class Success(val models: List<String>) : ConnectionState
    data class Failure(val message: String) : ConnectionState
}

/** UI state for the Groq section. It never contains the API key itself. */
data class GroqSettingsUiState(
    val keyConfigured: Boolean = false,
    val keyMessage: String? = null,
    val modelId: String = "",
    val savedModelId: String = "",
    val connection: ConnectionState = ConnectionState.Idle,
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val aiSettingsRepository: AiSettingsRepository,
    private val groqProvider: AiProvider,
) : ViewModel() {

    val settings: StateFlow<JarvisSettings> = settingsRepository.settings

    private val _groq = MutableStateFlow(GroqSettingsUiState())
    val groq: StateFlow<GroqSettingsUiState> = _groq.asStateFlow()

    init {
        viewModelScope.launch {
            val configured = aiSettingsRepository.isGroqKeyConfigured()
            val model = aiSettingsRepository.groqModelId()
            _groq.update {
                it.copy(keyConfigured = configured, modelId = model, savedModelId = model)
            }
        }
    }

    fun onReduceMotionChanged(enabled: Boolean) {
        settingsRepository.setReduceMotion(enabled)
    }

    fun onShowTelemetryChanged(enabled: Boolean) {
        settingsRepository.setShowTelemetry(enabled)
    }

    fun onGroqKeySave(rawInput: String) {
        val key = rawInput.trim()
        if (!key.isPlausibleApiKey()) {
            _groq.update {
                it.copy(keyMessage = "That does not look like an API key. Paste the full key without spaces.")
            }
            return
        }
        viewModelScope.launch {
            aiSettingsRepository.saveGroqKey(key).fold(
                onSuccess = {
                    _groq.update {
                        it.copy(
                            keyConfigured = true,
                            keyMessage = "Key saved on this device.",
                            connection = ConnectionState.Idle,
                        )
                    }
                },
                onFailure = { error ->
                    _groq.update {
                        it.copy(keyMessage = error.message ?: "Could not save the key.")
                    }
                },
            )
        }
    }

    fun onGroqKeyDelete() {
        viewModelScope.launch {
            aiSettingsRepository.deleteGroqKey()
            _groq.update {
                it.copy(
                    keyConfigured = false,
                    keyMessage = "Key removed from this device.",
                    connection = ConnectionState.Idle,
                )
            }
        }
    }

    fun onModelIdChanged(value: String) {
        _groq.update { it.copy(modelId = value) }
    }

    fun onModelIdSave() {
        val model = _groq.value.modelId.trim()
        viewModelScope.launch {
            aiSettingsRepository.setGroqModelId(model)
            _groq.update { it.copy(modelId = model, savedModelId = model) }
        }
    }

    fun onModelSelected(modelId: String) {
        _groq.update { it.copy(modelId = modelId) }
        onModelIdSave()
    }

    fun onTestConnection() {
        viewModelScope.launch {
            try {
                val key = aiSettingsRepository.readGroqKey()
                if (key == null) {
                    _groq.update {
                        it.copy(connection = ConnectionState.Failure(NO_KEY_MESSAGE))
                    }
                    return@launch
                }
                _groq.update { it.copy(connection = ConnectionState.Testing) }
                val outcome = groqProvider.listModels(key).fold(
                    onSuccess = { models -> ConnectionState.Success(models) },
                    onFailure = { error -> ConnectionState.Failure(error.toAiMessage()) },
                )
                _groq.update { it.copy(connection = outcome) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _groq.update {
                    it.copy(connection = ConnectionState.Failure("Unexpected error during the test. Try saving the key again."))
                }
            }
        }
    }

    private companion object {
        const val NO_KEY_MESSAGE = "No API key saved. Save a key first."
    }
}

/** Length and whitespace check only. The format of real Groq keys is not assumed. */
private fun String.isPlausibleApiKey(): Boolean =
    length in 8..512 && none { it.isWhitespace() }