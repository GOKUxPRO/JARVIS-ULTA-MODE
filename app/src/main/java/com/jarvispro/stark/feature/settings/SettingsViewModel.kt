package com.jarvispro.stark.feature.settings

import androidx.lifecycle.ViewModel
import com.jarvispro.stark.core.data.JarvisSettings
import com.jarvispro.stark.core.data.SettingsRepository
import kotlinx.coroutines.flow.StateFlow

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    val settings: StateFlow<JarvisSettings> = settingsRepository.settings

    fun onReduceMotionChanged(enabled: Boolean) {
        settingsRepository.setReduceMotion(enabled)
    }

    fun onShowTelemetryChanged(enabled: Boolean) {
        settingsRepository.setShowTelemetry(enabled)
    }
}
