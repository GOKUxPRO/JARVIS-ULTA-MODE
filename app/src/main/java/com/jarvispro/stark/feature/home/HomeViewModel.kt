package com.jarvispro.stark.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jarvispro.stark.core.data.BatteryRepository
import com.jarvispro.stark.core.data.BatteryStatus
import com.jarvispro.stark.core.data.ConnectionType
import com.jarvispro.stark.core.data.ConnectivityRepository
import com.jarvispro.stark.core.data.SettingsRepository
import com.jarvispro.stark.core.domain.AiState
import java.util.Calendar
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val greeting: String = "",
    // Milestone 1: no voice, provider, or agent pipeline exists yet, so the state is always STANDBY.
    val aiState: AiState = AiState.STANDBY,
    val battery: BatteryStatus = BatteryStatus(),
    val connection: ConnectionType = ConnectionType.NONE,
    val reduceMotion: Boolean = false,
    val showTelemetry: Boolean = true,
)

class HomeViewModel(
    batteryRepository: BatteryRepository,
    connectivityRepository: ConnectivityRepository,
    settingsRepository: SettingsRepository,
    private val hourProvider: () -> Int = { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) },
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        batteryRepository.observe(),
        connectivityRepository.observe(),
        settingsRepository.settings,
    ) { battery, connection, settings ->
        HomeUiState(
            greeting = greetingFor(hourProvider()),
            battery = battery,
            connection = connection,
            reduceMotion = settings.reduceMotion,
            showTelemetry = settings.showTelemetry,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(greeting = greetingFor(hourProvider())),
    )
}

internal fun greetingFor(hour: Int): String = when (hour) {
    in 5..11 -> "Good morning, sir."
    in 12..16 -> "Good afternoon, sir."
    else -> "Good evening, sir."
}
