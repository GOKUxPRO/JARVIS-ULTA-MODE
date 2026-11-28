package com.jarvispro.stark.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarvispro.stark.core.data.formatBatteryPercent
import com.jarvispro.stark.core.data.formatBatteryTemperature
import com.jarvispro.stark.core.data.formatBatteryVoltage
import com.jarvispro.stark.core.data.formatChargingState
import com.jarvispro.stark.core.data.formatConnection
import com.jarvispro.stark.core.designsystem.JarvisButton
import com.jarvispro.stark.core.designsystem.JarvisColors
import com.jarvispro.stark.core.designsystem.JarvisGlassSurface
import com.jarvispro.stark.core.designsystem.JarvisSpacing
import com.jarvispro.stark.core.designsystem.JarvisStatusIndicator
import com.jarvispro.stark.core.designsystem.accentColor
import com.jarvispro.stark.feature.hud.ArcReactor

@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(state = state)
}

@Composable
private fun HomeContent(state: HomeUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = JarvisSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(JarvisSpacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "J.A.R.V.I.S. PRO 3.0",
                style = MaterialTheme.typography.labelSmall,
                color = JarvisColors.Cyan,
            )
            JarvisStatusIndicator(
                label = state.aiState.name,
                color = state.aiState.accentColor(),
            )
        }

        Spacer(modifier = Modifier.height(JarvisSpacing.md))

        Text(
            text = state.greeting,
            style = MaterialTheme.typography.headlineSmall,
            color = JarvisColors.TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = JarvisSpacing.sm),
            contentAlignment = Alignment.Center,
        ) {
            ArcReactor(
                aiState = state.aiState,
                batteryPercent = state.battery.percent,
                reduceMotion = state.reduceMotion,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (state.showTelemetry) {
            TelemetryGrid(state = state)
            Spacer(modifier = Modifier.height(JarvisSpacing.md))
        }

        JarvisButton(
            text = "Voice input · available in Milestone 3",
            onClick = {},
            enabled = false,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(JarvisSpacing.md))
    }
}

@Composable
private fun TelemetryGrid(state: HomeUiState) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(JarvisSpacing.sm),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(JarvisSpacing.sm)) {
            TelemetryTile(
                label = "Battery",
                value = formatBatteryPercent(state.battery.percent),
                modifier = Modifier.weight(1f),
            )
            TelemetryTile(
                label = "Power",
                value = formatChargingState(state.battery.isCharging),
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(JarvisSpacing.sm)) {
            TelemetryTile(
                label = "Temperature",
                value = formatBatteryTemperature(state.battery.temperatureCelsius),
                modifier = Modifier.weight(1f),
            )
            TelemetryTile(
                label = "Voltage",
                value = formatBatteryVoltage(state.battery.voltageMillivolts),
                modifier = Modifier.weight(1f),
            )
        }
        TelemetryTile(
            label = "Link",
            value = formatConnection(state.connection),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun TelemetryTile(
    label: String,
    value: String,
    modifier: Modifier,
) {
    JarvisGlassSurface(modifier = modifier) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = JarvisColors.TextSecondary,
        )
        Spacer(modifier = Modifier.height(JarvisSpacing.xs))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = JarvisColors.TextPrimary,
        )
    }
}
