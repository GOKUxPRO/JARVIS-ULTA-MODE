package com.jarvispro.stark.feature.model

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarvispro.stark.core.designsystem.JarvisButton
import com.jarvispro.stark.core.designsystem.JarvisColors
import com.jarvispro.stark.core.designsystem.JarvisGlassSurface
import com.jarvispro.stark.core.designsystem.JarvisSectionHeader
import com.jarvispro.stark.core.designsystem.JarvisSpacing
import com.jarvispro.stark.core.domain.ProviderType

@Composable
fun ModelScreen(
    viewModel: ModelViewModel,
    onAddProvider: (ProviderType) -> Unit,
    onEditAccount: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Key presence can change on the form screen, so re-check when this screen resumes.
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshKeyPresence()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = JarvisSpacing.md, vertical = JarvisSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(JarvisSpacing.sm),
    ) {
        item {
            Text(text = "AI MODELS", style = MaterialTheme.typography.labelSmall, color = JarvisColors.Cyan)
            Text(text = "Models & keys", style = MaterialTheme.typography.headlineSmall, color = JarvisColors.TextPrimary)
            Spacer(modifier = Modifier.height(JarvisSpacing.xs))
            Text(
                text = "Add several models. The primary answers first; if it cannot, the backup replies.",
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisColors.TextSecondary,
            )
        }

        item { JarvisSectionHeader(title = "Configured models") }
        if (state.rows.isEmpty()) {
            item {
                Text(
                    text = "No models yet. Add a provider below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisColors.TextSecondary,
                )
            }
        }
        items(state.rows, key = { it.account.id }) { row ->
            AccountCard(
                row = row,
                onEdit = { onEditAccount(row.account.id) },
                onSetPrimary = { viewModel.setPrimary(row.account.id) },
                onSetBackup = { viewModel.setBackup(row.account.id) },
                onDelete = { viewModel.delete(row.account.id) },
            )
        }

        item { JarvisSectionHeader(title = "Add a provider") }
        items(ProviderType.entries, key = { it.name }) { type ->
            JarvisGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Text(text = type.displayName, style = MaterialTheme.typography.titleMedium, color = JarvisColors.TextPrimary)
                Text(text = type.description, style = MaterialTheme.typography.bodyMedium, color = JarvisColors.TextSecondary)
                Spacer(modifier = Modifier.height(JarvisSpacing.sm))
                JarvisButton(
                    text = "Add API key",
                    onClick = { onAddProvider(type) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun AccountCard(
    row: AccountRow,
    onEdit: () -> Unit,
    onSetPrimary: () -> Unit,
    onSetBackup: () -> Unit,
    onDelete: () -> Unit,
) {
    val account = row.account
    JarvisGlassSurface(modifier = Modifier.fillMaxWidth()) {
        Text(text = account.name, style = MaterialTheme.typography.titleMedium, color = JarvisColors.TextPrimary)
        Text(
            text = "${account.type.displayName} · ${account.modelId.ifBlank { "No model ID" }}",
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.TextSecondary,
        )
        Text(text = account.baseUrl, style = MaterialTheme.typography.labelSmall, color = JarvisColors.TextSecondary)
        Spacer(modifier = Modifier.height(JarvisSpacing.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(JarvisSpacing.xs)) {
            StatusPill(label = if (row.hasKey) "Key saved" else "No key", color = if (row.hasKey) JarvisColors.Green else JarvisColors.Red)
            if (row.isPrimary) StatusPill(label = "Primary", color = JarvisColors.Cyan)
            if (row.isBackup) StatusPill(label = "Backup", color = JarvisColors.Gold)
        }
        Spacer(modifier = Modifier.height(JarvisSpacing.sm))
        JarvisButton(text = if (row.hasKey) "Edit" else "Add API key", onClick = onEdit, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(JarvisSpacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(JarvisSpacing.xs)) {
            JarvisButton(text = "Set primary", onClick = onSetPrimary, enabled = !row.isPrimary, modifier = Modifier.weight(1f))
            JarvisButton(text = "Set backup", onClick = onSetBackup, enabled = !row.isBackup, modifier = Modifier.weight(1f))
            JarvisButton(text = "Delete", onClick = onDelete, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatusPill(label: String, color: Color) {
    Text(
        text = label.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = Modifier
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}
