package com.jarvispro.stark.feature.settings


import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jarvispro.stark.JarvisApplication
import com.jarvispro.stark.core.data.VoiceConfig
import com.jarvispro.stark.core.data.VoiceConfigRepository
import com.jarvispro.stark.core.data.VoiceProvider
import com.jarvispro.stark.core.designsystem.JarvisButton
import com.jarvispro.stark.core.designsystem.JarvisColors
import com.jarvispro.stark.core.designsystem.JarvisGlassSurface
import com.jarvispro.stark.core.designsystem.JarvisSpacing
import com.jarvispro.stark.core.domain.toAiMessage
import com.jarvispro.stark.core.network.VoiceConnectionTester
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VoiceUiState(
    val provider: VoiceProvider = VoiceProvider.ELEVENLABS,
    val baseUrl: String = VoiceProvider.ELEVENLABS.defaultBaseUrl,
    val voiceId: String = "",
    val apiKeyInput: String = "",
    val keyConfigured: Boolean = false,
    val message: String? = null,
    val testing: Boolean = false,
)

/** Voice provider settings. The key is written through the repository and never returned to the UI. */
class VoiceSettingsViewModel(
    private val repository: VoiceConfigRepository,
    private val tester: VoiceConnectionTester,
) : ViewModel() {

    private val _state = MutableStateFlow(VoiceUiState())
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    init {
        val config = repository.load()
        viewModelScope.launch {
            val configured = repository.hasKey()
            _state.update {
                it.copy(
                    provider = config.provider,
                    baseUrl = config.baseUrl.ifBlank { config.provider.defaultBaseUrl },
                    voiceId = config.voiceId,
                    keyConfigured = configured,
                )
            }
        }
    }

    fun onBaseUrlChanged(value: String) = _state.update { it.copy(baseUrl = value, message = null) }

    fun onVoiceIdChanged(value: String) = _state.update { it.copy(voiceId = value, message = null) }

    fun onApiKeyChanged(value: String) = _state.update { it.copy(apiKeyInput = value, message = null) }

    fun onSave() {
        val s = _state.value
        val baseUrl = s.baseUrl.trim().ifBlank { s.provider.defaultBaseUrl }.trimEnd('/')
        if (!baseUrl.startsWith("https://")) {
            _state.update { it.copy(message = "Use an https:// base URL.") }
            return
        }
        viewModelScope.launch {
            val key = s.apiKeyInput.trim().ifEmpty { null }
            repository.save(VoiceConfig(s.provider, baseUrl, s.voiceId.trim()), key).fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            baseUrl = baseUrl,
                            apiKeyInput = "",
                            keyConfigured = it.keyConfigured || key != null,
                            message = "Voice settings saved on this device.",
                        )
                    }
                },
                onFailure = { _state.update { it.copy(message = "Could not save voice settings.") } },
            )
        }
    }

    fun onTest() {
        val s = _state.value
        viewModelScope.launch {
            _state.update { it.copy(testing = true, message = null) }
            try {
                val key = s.apiKeyInput.trim().ifEmpty { repository.readKey() }
                if (key == null) {
                    _state.update { it.copy(testing = false, message = "Paste an API key first.") }
                    return@launch
                }
                val outcome = tester.test(
                    baseUrl = s.baseUrl.trim().ifBlank { s.provider.defaultBaseUrl },
                    apiKey = key,
                    voiceId = s.voiceId.trim(),
                ).fold(
                    onSuccess = { it },
                    onFailure = { error -> error.toAiMessage() },
                )
                _state.update { it.copy(testing = false, message = outcome) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(testing = false, message = "Unexpected error during the voice test.") }
            }
        }
    }
}

@Composable
fun VoiceSettingsCard() {
    val container = (LocalContext.current.applicationContext as JarvisApplication).container
    val factory = remember(container) {
        viewModelFactory {
            initializer {
                VoiceSettingsViewModel(container.voiceConfigRepository, container.voiceConnectionTester)
            }
        }
    }
    val viewModel: VoiceSettingsViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsStateWithLifecycle()

    JarvisGlassSurface(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "${state.provider.displayName} · text-to-speech",
            style = MaterialTheme.typography.titleMedium,
            color = JarvisColors.TextPrimary,
        )
        Text(
            text = "Playback arrives in Milestone 3. Settings here are stored and tested now.",
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.TextSecondary,
        )
        Spacer(modifier = Modifier.height(JarvisSpacing.sm))
        OutlinedTextField(
            value = state.baseUrl,
            onValueChange = viewModel::onBaseUrlChanged,
            label = { Text("Base URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(JarvisSpacing.xs))
        OutlinedTextField(
            value = state.voiceId,
            onValueChange = viewModel::onVoiceIdChanged,
            label = { Text("Voice ID") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(JarvisSpacing.xs))
        OutlinedTextField(
            value = state.apiKeyInput,
            onValueChange = viewModel::onApiKeyChanged,
            label = { Text(if (state.keyConfigured) "API key (saved — leave blank to keep)" else "API key") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(JarvisSpacing.sm))
        JarvisButton(text = "Save voice", onClick = viewModel::onSave, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(JarvisSpacing.xs))
        JarvisButton(
            text = if (state.testing) "Testing…" else "Test voice connection",
            onClick = viewModel::onTest,
            enabled = !state.testing,
            modifier = Modifier.fillMaxWidth(),
        )
        state.message?.let { message ->
            Spacer(modifier = Modifier.height(JarvisSpacing.xs))
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = JarvisColors.TextSecondary)
        }
    }
}
