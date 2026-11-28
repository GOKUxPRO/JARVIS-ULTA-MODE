package com.jarvispro.stark.feature.model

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarvispro.stark.core.designsystem.JarvisButton
import com.jarvispro.stark.core.designsystem.JarvisColors
import com.jarvispro.stark.core.designsystem.JarvisGlassSurface
import com.jarvispro.stark.core.designsystem.JarvisSpacing

private const val MAX_LISTED_MODELS = 40

@Composable
fun AccountFormScreen(
    viewModel: AccountFormViewModel,
    onFinished: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = JarvisSpacing.md, vertical = JarvisSpacing.md),
        verticalArrangement = Arrangement.spacedBy(JarvisSpacing.sm),
    ) {
        item {
            FormHeader(
                title = if (state.editing) "Edit account" else "Add ${state.type.displayName}",
                onBack = onFinished,
            )
        }
        item {
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::onNameChanged,
                label = { Text("Account name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            OutlinedTextField(
                value = state.apiKeyInput,
                onValueChange = viewModel::onKeyChanged,
                label = { Text("API key") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = if (state.showKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = viewModel::onToggleShowKey) {
                        Icon(
                            imageVector = if (state.showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (state.showKey) "Hide key" else "Show key",
                            tint = JarvisColors.Cyan,
                        )
                    }
                },
                supportingText = {
                    Text(
                        if (state.keyStored) "A key is saved. Leave blank to keep it."
                        else "Encrypted with the Android Keystore before it is saved.",
                    )
                },
            )
        }
        item {
            OutlinedTextField(
                value = state.baseUrl,
                onValueChange = viewModel::onBaseUrlChanged,
                label = { Text("Base URL (OpenAI-compatible)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                supportingText = { Text("Default is filled in. Change it for a custom or proxy endpoint.") },
            )
        }
        item {
            OutlinedTextField(
                value = state.modelId,
                onValueChange = viewModel::onModelIdChanged,
                label = { Text("Model ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                supportingText = { Text("Type it exactly, or pick one after Test connection.") },
            )
        }
        item {
            JarvisButton(
                text = "Test connection",
                onClick = viewModel::onTestConnection,
                enabled = state.test !is AccountTest.Testing,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            TestResultCard(test = state.test, onPick = viewModel::onModelPicked)
        }
        state.error?.let { message ->
            item {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisColors.Red,
                )
            }
        }
        item {
            JarvisButton(
                text = if (state.saving) "Saving…" else "Save account",
                onClick = { viewModel.onSave(onFinished) },
                enabled = !state.saving,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item { Spacer(modifier = Modifier.height(JarvisSpacing.lg)) }
    }
}

@Composable
private fun FormHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = JarvisSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = JarvisColors.Cyan,
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = JarvisColors.TextPrimary,
        )
    }
}

@Composable
private fun TestResultCard(test: AccountTest, onPick: (String) -> Unit) {
    JarvisGlassSurface(modifier = Modifier.fillMaxWidth()) {
        when (test) {
            AccountTest.Idle -> Text(
                text = "Not tested yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisColors.TextSecondary,
            )
            AccountTest.Testing -> Row(verticalAlignment = Alignment.CenterVertically) {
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
            is AccountTest.Failure -> Text(
                text = test.message,
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisColors.Red,
            )
            is AccountTest.Success -> {
                Text(
                    text = "Connected. ${test.models.size} models available. Tap one to use it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisColors.Green,
                )
                Spacer(modifier = Modifier.height(JarvisSpacing.sm))
                test.models.take(MAX_LISTED_MODELS).forEach { modelId ->
                    Text(
                        text = modelId,
                        style = MaterialTheme.typography.bodyMedium,
                        color = JarvisColors.TextPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(modelId) }
                            .padding(vertical = JarvisSpacing.xs),
                    )
                }
            }
        }
    }
}