package com.jarvispro.stark.feature.chat

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.runtime.Composable
import com.jarvispro.stark.core.designsystem.JarvisComingSoonPanel

/**
 * Placeholder until Milestone 2. No chat messages, provider calls or AI responses exist yet.
 */
@Composable
fun ChatScreen() {
    JarvisComingSoonPanel(
        icon = Icons.AutoMirrored.Filled.Chat,
        title = "Chat",
        description = "Conversations with your AI provider will appear here. Configure a provider in Model first.",
        milestoneLabel = "Available in Milestone 2",
    )
}