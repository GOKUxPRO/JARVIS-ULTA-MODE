package com.jarvispro.stark.core.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class JarvisSettings(
    val reduceMotion: Boolean = false,
    val showTelemetry: Boolean = true,
)

/**
 * Milestone 1 keeps settings in memory only. They reset when the process restarts.
 * Persistence (DataStore) is planned for a later milestone and is recorded in PROJECT_STATUS.md.
 */
class SettingsRepository {

    private val _settings = MutableStateFlow(JarvisSettings())
    val settings: StateFlow<JarvisSettings> = _settings.asStateFlow()

    fun setReduceMotion(enabled: Boolean) {
        _settings.update { it.copy(reduceMotion = enabled) }
    }

    fun setShowTelemetry(enabled: Boolean) {
        _settings.update { it.copy(showTelemetry = enabled) }
    }
}
