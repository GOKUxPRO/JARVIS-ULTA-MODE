package com.jarvispro.stark.feature.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.runtime.Composable
import com.jarvispro.stark.core.designsystem.JarvisComingSoonPanel

/**
 * Placeholder until Milestone 2. No provider, API key or model selection is implemented yet.
 */
@Composable
fun ModelScreen() {
    JarvisComingSoonPanel(
        icon = Icons.Filled.Memory,
        title = "Model",
        description = "Choose an AI provider, store its API key securely, and test the connection.",
        milestoneLabel = "Available in Milestone 2",
    )
}