package com.jarvispro.stark.feature.model

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.MaterialTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarvispro.stark.core.designsystem.JarvisButton
import com.jarvispro.stark.core.designsystem.JarvisColors
import com.jarvispro.stark.core.designsystem.JarvisGlassSurface
import com.jarvispro.stark.core.designsystem.JarvisSpacing

@Composable
fun AccountFormScreen(
    viewModel: AccountFormViewModel,
    onDone: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = JarvisSpacing.md, vertical = JarvisSpacing.sm)
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(JarvisSpacing.sm),
    ) {
        Text(text = "ACCOUNT · ${state.type.displayName.uppercase()}", style = MaterialTheme.typography.labelSmall, color = JarvisColors.Cyan)
        Text(
            text = if (state.isNew) "Add API key" else "Edit model",
            style = MaterialTheme.typography.headlineSmall,
            color = JarvisColors.TextPrimary,
        )

        OutlinedTextField(
            value = state.name,
            onValueChange = viewModel::onNameChanged,
            label = { Text("Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.baseUrl,
            onValueChange = viewModel::onBaseUrlChanged,
            label = { Text("Endpoint URL (https://…/v1)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.apiKeyInput,
            onValueChange = viewModel::onApiKeyChanged,
            label = { Text(if (state.keyConfigured) "API key (saved — leave blank to keep)" else "API key") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = "Keys are encrypted with the Android Keystore on this device and are never shown again.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisColors.TextSecondary,
        )
        OutlinedTextField(
            value = state.modelId,
            onValueChange = viewModel::onModelIdChanged,
            label = { Text("Model ID") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        JarvisButton(
            text = "Test connection",
            onClick = viewModel::onTestConnection,
            enabled = state.test !is AccountTest.Testing,
            modifier = Modifier.fillMaxWidth(),
        )
        TestResult(test = state.test, onPick = viewModel::onModelPicked)

        state.message?.let { Text(text = it, style = MaterialTheme.typography.bodyMedium, color = JarvisColors.Red) }

        Spacer(modifier = Modifier.height(JarvisSpacing.sm))
        JarvisButton(
            text = "Save",
            onClick = { viewModel.onSave(onSaved = onDone) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(JarvisSpacing.xl))
    }
}

@Composable
private fun TestResult(test: AccountTest, onPick: (String) -> Unit) {
    when (test) {
        AccountTest.Idle -> Unit
        AccountTest.Testing -> CircularProgressIndicator(color = JarvisColors.Cyan)
        is AccountTest.Failed -> Text(text = test.message, style = MaterialTheme.typography.bodyMedium, color = JarvisColors.Red)
        is AccountTest.Connected -> JarvisGlassSurface(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Connected. ${test.models.size} models found. Tap one to use it.",
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisColors.Green,
            )
            test.models.take(MAX_LISTED).forEach { id ->
                Text(
                    text = id,
                    style = MaterialTheme.typography.bodyLarge,
                    color = JarvisColors.TextPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(id) }
                        .padding(vertical = JarvisSpacing.xs),
                )
            }
        }
    }
}

private const val MAX_LISTED = 50
