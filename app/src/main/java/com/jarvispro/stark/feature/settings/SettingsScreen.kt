package com.jarvispro.stark.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarvispro.stark.core.designsystem.JarvisColors
import com.jarvispro.stark.core.designsystem.JarvisGlassSurface
import com.jarvispro.stark.core.designsystem.JarvisSectionHeader
import com.jarvispro.stark.core.designsystem.JarvisSpacing

/** Categories from the master spec that are not implemented yet. Shown as labelled unavailable rows. */
private val UnavailableSettingsCategories = listOf(
    "AI Providers",
    "Models",
    "Voice Engine",
    "Wake Word",
    "Permissions",
    "Agent Mode",
    "Automation",
    "Memory",
    "Hermes",
    "Privacy & Security",
    "Notifications",
    "Floating Assistant",
    "Advanced",
)

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = JarvisSpacing.md, vertical = JarvisSpacing.md),
        verticalArrangement = Arrangement.spacedBy(JarvisSpacing.sm),
    ) {
        item {
            Text(
                text = "SETTINGS",
                style = MaterialTheme.typography.headlineSmall,
                color = JarvisColors.TextPrimary,
            )
        }

        item {
            JarvisSectionHeader(title = "General")
        }

        item {
            ToggleRow(
                title = "Reduce motion",
                description = "Freezes ring rotation and core breathing on the Home HUD. Session only; not saved yet.",
                checked = settings.reduceMotion,
                onCheckedChange = viewModel::onReduceMotionChanged,
            )
        }

        item {
            ToggleRow(
                title = "Show telemetry",
                description = "Shows battery and network link readings on the Home screen. Session only; not saved yet.",
                checked = settings.showTelemetry,
                onCheckedChange = viewModel::onShowTelemetryChanged,
            )
        }

        item {
            JarvisSectionHeader(title = "Not yet available")
        }

        items(UnavailableSettingsCategories) { category ->
            UnavailableRow(name = category)
        }

        item {
            Spacer(modifier = Modifier.height(JarvisSpacing.lg))
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    JarvisGlassSurface(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = JarvisColors.TextPrimary,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisColors.TextSecondary,
                )
            }
            Spacer(modifier = Modifier.width(JarvisSpacing.sm))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        }
    }
}

@Composable
private fun UnavailableRow(name: String) {
    JarvisGlassSurface(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                color = JarvisColors.TextSecondary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "NOT YET AVAILABLE",
                style = MaterialTheme.typography.labelSmall,
                color = JarvisColors.Gold,
            )
        }
    }
}
