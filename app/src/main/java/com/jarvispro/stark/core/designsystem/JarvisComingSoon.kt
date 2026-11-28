package com.jarvispro.stark.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Honest placeholder for a screen whose feature is not built yet.
 * It states the milestone that delivers the feature and does not imitate working behaviour.
 */
@Composable
fun JarvisComingSoonPanel(
    icon: ImageVector,
    title: String,
    description: String,
    milestoneLabel: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(JarvisSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = JarvisColors.Cyan,
            modifier = Modifier.size(56.dp),
        )
        Spacer(modifier = Modifier.height(JarvisSpacing.md))
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.titleMedium,
            color = JarvisColors.TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(JarvisSpacing.sm))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(JarvisSpacing.md))
        JarvisStatusIndicator(
            label = milestoneLabel,
            color = JarvisColors.Gold,
        )
    }
}