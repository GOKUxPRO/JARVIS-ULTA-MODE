
package com.jarvispro.stark.feature.model

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarvispro.stark.core.designsystem.JarvisButton
import com.jarvispro.stark.core.designsystem.JarvisColors
import com.jarvispro.stark.core.designsystem.JarvisGlassSurface
import com.jarvispro.stark.core.designsystem.JarvisSectionHeader
import com.jarvispro.stark.core.designsystem.JarvisSpacing
import com.jarvispro.stark.core.domain.ModelRole
import com.jarvispro.stark.core.domain.ProviderAccount
import com.jarvispro.stark.core.domain.ProviderType

@Composable
fun ModelScreen(
    viewModel: ModelViewModel,
    onAddProvider: (ProviderType) -> Unit,
    onEditAccount: (ProviderAccount) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDelete by remember {
        mutableStateOf<ProviderAccount?>(null)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = JarvisSpacing.md,
            vertical = JarvisSpacing.md
        ),
        verticalArrangement = Arrangement.spacedBy(JarvisSpacing.sm),
    ) {
        item {
            ModelHeader()
        }

        item {
            JarvisSectionHeader(title = "Providers")
        }

        items(ProviderType.entries) { type ->
            ProviderCard(
                type = type,
                configuredCount = state.accounts.count {
                    it.type == type
                },
                onAdd = { onAddProvider(type) },
            )
        }

        item {
            JarvisSectionHeader(title = "Configured models")
        }

        if (state.accounts.isEmpty()) {
            item {
                EmptyAccounts()
            }
        } else {
            items(
                state.accounts,
                key = { it.id }
            ) { account ->

                val role = when (account.id) {
                    state.routing.primaryId -> ModelRole.PRIMARY
                    state.routing.backupId -> ModelRole.BACKUP
                    else -> null
                }

                AccountCard(
                    account = account,
                    role = role,
                    onPrimary = {
                        viewModel.setRole(
                            ModelRole.PRIMARY,
                            account.id
                        )
                    },
                    onBackup = {
                        viewModel.setRole(
                            ModelRole.BACKUP,
                            account.id
                        )
                    },
                    onEdit = {
                        onEditAccount(account)
                    },
                    onDelete = {
                        pendingDelete = account
                    },
                )
            }
        }

        item {
            Spacer(
                modifier = Modifier.height(
                    JarvisSpacing.lg
                )
            )
        }
    }

    pendingDelete?.let { account ->
        AlertDialog(
            onDismissRequest = {
                pendingDelete = null
            },
            containerColor = JarvisColors.Surface,
            title = {
                Text(
                    text = "Delete ${account.name}?",
                    color = JarvisColors.TextPrimary
                )
            },
            text = {
                Text(
                    text = "The API key is removed from this device. This cannot be undone.",
                    color = JarvisColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(account.id)
                        pendingDelete = null
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = JarvisColors.Red
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                    }
                ) {
                    Text(
                        text = "Cancel",
                        color = JarvisColors.TextSecondary
                    )
                }
            },
        )
    }
}

@Composable
private fun ModelHeader() {
    Column(
        modifier = Modifier.padding(
            top = JarvisSpacing.sm
        )
    ) {
        Text(
            text = "Models",
            style = MaterialTheme.typography.headlineSmall,
            color = JarvisColors.TextPrimary,
        )

        Spacer(
            modifier = Modifier.height(
                JarvisSpacing.xs
            )
        )

        Text(
            text = "Connect an AI provider. Keys stay on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.TextSecondary,
        )
    }
}

@Composable
private fun ProviderCard(
    type: ProviderType,
    configuredCount: Int,
    onAdd: () -> Unit,
) {
    JarvisGlassSurface(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = type.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = JarvisColors.TextPrimary,
                )

                Spacer(
                    modifier = Modifier.height(
                        JarvisSpacing.xs
                    )
                )

                Text(
                    text = type.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisColors.TextSecondary,
                )
            }

            Spacer(
                modifier = Modifier.width(
                    JarvisSpacing.sm
                )
            )

            StatusPill(
                label = if (configuredCount > 0) {
                    "$configuredCount SAVED"
                } else {
                    "NOT CONFIGURED"
                },
                positive = configuredCount > 0,
            )
        }

        Spacer(
            modifier = Modifier.height(
                JarvisSpacing.sm
            )
        )

        JarvisButton(
            text = "Add API key",
            onClick = onAdd,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AccountCard(
    account: ProviderAccount,
    role: ModelRole?,
    onPrimary: () -> Unit,
    onBackup: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    JarvisGlassSurface(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = JarvisColors.TextPrimary,
                )

                Spacer(
                    modifier = Modifier.height(
                        JarvisSpacing.xs
                    )
                )

                Text(
                    text = "${account.type.displayName} · ${
                        account.modelId.ifBlank {
                            "no model set"
                        }
                    }",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisColors.TextSecondary,
                )
            }

            if (role != null) {
                Spacer(
                    modifier = Modifier.width(
                        JarvisSpacing.sm
                    )
                )

                StatusPill(
                    label = if (role == ModelRole.PRIMARY) {
                        "PRIMARY"
                    } else {
                        "BACKUP"
                    },
                    positive = true,
                )
            }
        }

        Spacer(
            modifier = Modifier.height(
                JarvisSpacing.sm
            )
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(
                JarvisSpacing.sm
            )
        ) {
            JarvisButton(
                text = "Make primary",
                onClick = onPrimary,
                enabled = role != ModelRole.PRIMARY,
                modifier = Modifier.weight(1f),
            )

            JarvisButton(
                text = "Make backup",
                onClick = onBackup,
                enabled = role != ModelRole.BACKUP,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(
            modifier = Modifier.height(
                JarvisSpacing.sm
            )
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(
                JarvisSpacing.sm
            )
        ) {
            JarvisButton(
                text = "Edit",
                onClick = onEdit,
                modifier = Modifier.weight(1f),
            )

            JarvisButton(
                text = "Delete",
                onClick = onDelete,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun EmptyAccounts() {
    JarvisGlassSurface(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "No models configured yet",
            style = MaterialTheme.typography.titleMedium,
            color = JarvisColors.TextPrimary,
        )

        Spacer(
            modifier = Modifier.height(
                JarvisSpacing.xs
            )
        )

        Text(
            text = "Add an API key to a provider above. Then set one account as primary.",
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.TextSecondary,
        )
    }
}

@Composable
private fun StatusPill(
    label: String,
    positive: Boolean
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = if (positive) {
            JarvisColors.Green
        } else {
            JarvisColors.Gold
        },
    )
}