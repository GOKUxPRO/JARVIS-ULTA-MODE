package com.jarvispro.stark.feature.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarvispro.stark.core.data.SystemStatus
import com.jarvispro.stark.core.data.readSystemStatus
import com.jarvispro.stark.core.designsystem.JarvisButton
import com.jarvispro.stark.core.designsystem.JarvisColors
import com.jarvispro.stark.core.designsystem.JarvisGlassSurface
import com.jarvispro.stark.core.designsystem.JarvisSectionHeader
import com.jarvispro.stark.core.designsystem.JarvisSpacing

private data class PlannedFeature(val title: String, val milestone: String)

private val PlannedFeatures = listOf(
    PlannedFeature("Voice engine and speech output", "MILESTONE 3"),
    PlannedFeature("Wake word", "MILESTONE 3"),
    PlannedFeature("Agent mode (Accessibility service)", "MILESTONE 4"),
    PlannedFeature("Memory: SOUL, USER and AGENT files", "MILESTONE 5"),
    PlannedFeature("Stark superpowers and Sentry Mode", "MILESTONE 6"),
    PlannedFeature("Telegram integration", "MILESTONE 6"),
    PlannedFeature("Settings saved across restarts", "PLANNED"),
)

private const val MAX_LISTED_MODELS = 20

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val groq by viewModel.groq.collectAsStateWithLifecycle()
    val status = rememberSystemStatus()
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = JarvisSpacing.md, vertical = JarvisSpacing.md),
        verticalArrangement = Arrangement.spacedBy(JarvisSpacing.sm),
    ) {
        item { SettingsHeader() }

        item { JarvisSectionHeader(title = "General") }
        item {
            SettingsCard(
                title = "Reduce motion",
                description = "Freezes ring rotation and core breathing on the Home HUD. Resets when the app restarts.",
                trailing = {
                    Switch(
                        checked = settings.reduceMotion,
                        onCheckedChange = viewModel::onReduceMotionChanged,
                    )
                },
            )
        }
        item {
            SettingsCard(
                title = "Show telemetry",
                description = "Shows battery and network link readings on the Home screen. Resets when the app restarts.",
                trailing = {
                    Switch(
                        checked = settings.showTelemetry,
                        onCheckedChange = viewModel::onShowTelemetryChanged,
                    )
                },
            )
        }
        item {
            SettingsCard(
                title = "Appearance",
                description = "OLED dark is the only theme in this build.",
                trailing = { StatusPill(label = "OLED DARK", positive = true) },
            )
        }

        item { JarvisSectionHeader(title = "AI provider · Groq") }
        item {
            GroqKeyCard(
                state = groq,
                onSave = viewModel::onGroqKeySave,
                onDelete = viewModel::onGroqKeyDelete,
            )
        }
        item {
            GroqModelCard(
                state = groq,
                onModelIdChanged = viewModel::onModelIdChanged,
                onModelIdSave = viewModel::onModelIdSave,
                onTest = viewModel::onTestConnection,
            )
        }
        val connection = groq.connection
        if (connection is ConnectionState.Success) {
            item {
                Text(
                    text = "AVAILABLE MODELS · TAP TO USE",
                    style = MaterialTheme.typography.labelSmall,
                    color = JarvisColors.TextSecondary,
                    modifier = Modifier.padding(top = JarvisSpacing.sm),
                )
            }
            items(connection.models.take(MAX_LISTED_MODELS)) { modelId ->
                ModelRow(
                    modelId = modelId,
                    selected = modelId == groq.savedModelId,
                    onClick = { viewModel.onModelSelected(modelId) },
                )
            }
        }

        item { JarvisSectionHeader(title = "Voice provider") }
        item { VoiceSettingsCard() }

        item { JarvisSectionHeader(title = "Voice and permissions") }
        item {
            SettingsCard(
                title = "Microphone",
                description = "Needed for voice input. The permission request is added with voice in Milestone 3.",
                trailing = {
                    StatusPill(
                        label = if (status.microphoneGranted) "GRANTED" else "NOT GRANTED",
                        positive = status.microphoneGranted,
                    )
                },
            )
        }
        item {
            SettingsCard(
                title = "Notifications",
                description = "The assistant's status notification will use this in later milestones.",
                trailing = {
                    StatusPill(
                        label = if (status.notificationsEnabled) "ENABLED" else "DISABLED",
                        positive = status.notificationsEnabled,
                    )
                },
                action = {
                    JarvisButton(
                        text = "Open notification settings",
                        onClick = {
                            openSystemScreen(
                                context,
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
            )
        }

        item { JarvisSectionHeader(title = "System") }
        item {
            SettingsCard(
                title = "Battery optimization",
                description = "Android can pause background work while optimization applies. Background listening will need an exemption in later milestones.",
                trailing = {
                    StatusPill(
                        label = if (status.batteryOptimizationIgnored) "UNRESTRICTED" else "OPTIMIZED",
                        positive = status.batteryOptimizationIgnored,
                    )
                },
                action = {
                    JarvisButton(
                        text = "Open battery settings",
                        onClick = {
                            openSystemScreen(
                                context,
                                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
            )
        }

        item { JarvisSectionHeader(title = "Coming in later milestones") }
        items(PlannedFeatures) { feature ->
            SettingsCard(
                title = feature.title,
                description = "Not built yet.",
                trailing = { StatusPill(label = feature.milestone, positive = false) },
            )
        }

        item { JarvisSectionHeader(title = "About") }
        item {
            SettingsCard(
                title = "JARVIS PRO 3.0",
                description = "Stark Edition. Milestone 2 build.",
                trailing = {
                    Text(
                        text = "v${status.versionName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisColors.TextSecondary,
                    )
                },
            )
        }

        item { Spacer(modifier = Modifier.height(JarvisSpacing.lg)) }
    }
}

@Composable
private fun SettingsHeader() {
    Column(modifier = Modifier.padding(top = JarvisSpacing.sm)) {
        Text(
            text = "SETTINGS",
            style = MaterialTheme.typography.headlineSmall,
            color = JarvisColors.TextPrimary,
        )
        Spacer(modifier = Modifier.height(JarvisSpacing.xs))
        Text(
            text = "Preferences, AI provider, permissions and system status for this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.TextSecondary,
        )
    }
}

@Composable
private fun GroqKeyCard(
    state: GroqSettingsUiState,
    onSave: (String) -> Unit,
    onDelete: () -> Unit,
) {
    // Kept in plain remember, not rememberSaveable, so the key is not written into saved instance state.
    var input by remember { mutableStateOf("") }
    LaunchedEffect(state.keyConfigured) { input = "" }

    JarvisGlassSurface(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Groq API key",
                    style = MaterialTheme.typography.titleMedium,
                    color = JarvisColors.TextPrimary,
                )
                Spacer(modifier = Modifier.height(JarvisSpacing.xs))
                Text(
                    text = "Encrypted with the Android Keystore. Never shown again after saving.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisColors.TextSecondary,
                )
            }
            Spacer(modifier = Modifier.width(JarvisSpacing.sm))
            StatusPill(
                label = if (state.keyConfigured) "SAVED" else "NOT SET",
                positive = state.keyConfigured,
            )
        }

        Spacer(modifier = Modifier.height(JarvisSpacing.sm))

        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Paste API key") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )

        state.keyMessage?.let { message ->
            Spacer(modifier = Modifier.height(JarvisSpacing.xs))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisColors.TextSecondary,
            )
        }

        Spacer(modifier = Modifier.height(JarvisSpacing.sm))

        Row(horizontalArrangement = Arrangement.spacedBy(JarvisSpacing.sm)) {
            JarvisButton(
                text = "Save key",
                onClick = { onSave(input) },
                enabled = input.isNotBlank(),
                modifier = Modifier.weight(1f),
            )
            if (state.keyConfigured) {
                JarvisButton(
                    text = "Delete key",
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun GroqModelCard(
    state: GroqSettingsUiState,
    onModelIdChanged: (String) -> Unit,
    onModelIdSave: () -> Unit,
    onTest: () -> Unit,
) {
    val testing = state.connection is ConnectionState.Testing
    val dirty = state.modelId.trim() != state.savedModelId

    JarvisGlassSurface(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Model ID",
            style = MaterialTheme.typography.titleMedium,
            color = JarvisColors.TextPrimary,
        )
        Spacer(modifier = Modifier.height(JarvisSpacing.xs))
        Text(
            text = "No model is hardcoded. Test the connection to load the IDs your key can use, or type an ID exactly as Groq lists it.",
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.TextSecondary,
        )

        Spacer(modifier = Modifier.height(JarvisSpacing.sm))

        OutlinedTextField(
            value = state.modelId,
            onValueChange = onModelIdChanged,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Model ID") },
        )

        Spacer(modifier = Modifier.height(JarvisSpacing.sm))

        Row(horizontalArrangement = Arrangement.spacedBy(JarvisSpacing.sm)) {
            JarvisButton(
                text = if (dirty) "Save model" else "Model saved",
                onClick = onModelIdSave,
                enabled = dirty && state.modelId.isNotBlank(),
                modifier = Modifier.weight(1f),
            )
            JarvisButton(
                text = "Test connection",
                onClick = onTest,
                enabled = !testing,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(JarvisSpacing.sm))

        ConnectionStatusLine(connection = state.connection)
    }
}

@Composable
private fun ConnectionStatusLine(connection: ConnectionState) {
    when (connection) {
        ConnectionState.Idle -> Text(
            text = "Connection not tested.",
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.TextSecondary,
        )
        ConnectionState.Testing -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = JarvisColors.Cyan,
            )
            Spacer(modifier = Modifier.width(JarvisSpacing.sm))
            Text(
                text = "Testing connection…",
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisColors.TextSecondary,
            )
        }
        is ConnectionState.Success -> Text(
            text = "Connected. ${connection.models.size} models available.",
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.Green,
        )
        is ConnectionState.Failure -> Text(
            text = connection.message,
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.Red,
        )
    }
}

@Composable
private fun ModelRow(
    modelId: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = JarvisSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = modelId,
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.TextPrimary,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            StatusPill(label = "IN USE", positive = true)
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    description: String,
    trailing: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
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
                Spacer(modifier = Modifier.height(JarvisSpacing.xs))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisColors.TextSecondary,
                )
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(JarvisSpacing.sm))
                trailing()
            }
        }
        if (action != null) {
            Spacer(modifier = Modifier.height(JarvisSpacing.sm))
            action()
        }
    }
}

@Composable
private fun StatusPill(label: String, positive: Boolean) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = if (positive) JarvisColors.Green else JarvisColors.Gold,
    )
}

/** Re-reads system status each time the screen resumes, so changes made in Android settings show up. */
@Composable
private fun rememberSystemStatus(): SystemStatus {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var status by remember { mutableStateOf(readSystemStatus(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                status = readSystemStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return status
}

private fun openSystemScreen(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // This device has no handler for the screen. The button does nothing.
    }
}