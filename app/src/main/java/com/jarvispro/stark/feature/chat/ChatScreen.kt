package com.jarvispro.stark.feature.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarvispro.stark.core.designsystem.JarvisButton
import com.jarvispro.stark.core.designsystem.JarvisColors
import com.jarvispro.stark.core.designsystem.JarvisIconButton
import com.jarvispro.stark.core.designsystem.JarvisSpacing
import com.jarvispro.stark.core.domain.ChatRole

@Composable
fun ChatScreen(viewModel: ChatViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val lastLength = state.messages.lastOrNull()?.let { (it.text.length + (it.errorText?.length ?: 0)) } ?: 0

    LaunchedEffect(state.messages.size, lastLength) {
        if (state.messages.isNotEmpty()) listState.animateScrollToItem(state.messages.lastIndex)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = JarvisSpacing.md)
            .imePadding(),
    ) {
        Spacer(modifier = Modifier.height(JarvisSpacing.sm))
        Text(
            text = "CHAT",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisColors.Cyan,
        )
        Text(
            text = "Talk to Jarvis",
            style = MaterialTheme.typography.headlineSmall,
            color = JarvisColors.TextPrimary,
        )
        Spacer(modifier = Modifier.height(JarvisSpacing.md))

        if (state.messages.isEmpty()) {
            EmptyChat(modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(JarvisSpacing.sm),
            ) {
                items(state.messages, key = { it.id }) { bubble ->
                    MessageBubble(bubble = bubble)
                }
            }
        }

        if (state.canRetry) {
            Spacer(modifier = Modifier.height(JarvisSpacing.sm))
            JarvisButton(
                text = "Retry",
                onClick = viewModel::retry,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(modifier = Modifier.height(JarvisSpacing.sm))
        Composer(
            input = state.input,
            sending = state.sending,
            onInputChanged = viewModel::onInputChanged,
            onSend = viewModel::send,
            onStop = viewModel::stop,
        )
        Spacer(modifier = Modifier.height(JarvisSpacing.md))
    }
}

@Composable
private fun EmptyChat(modifier: Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Ready when you are, sir.",
            style = MaterialTheme.typography.titleMedium,
            color = JarvisColors.TextPrimary,
        )
        Spacer(modifier = Modifier.height(JarvisSpacing.xs))
        Text(
            text = "Add an API key in Models and choose a primary model. " +
                "If it cannot answer, the backup model replies. The reply always shows who answered.",
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.TextSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun MessageBubble(bubble: ChatBubble) {
    val isUser = bubble.role == ChatRole.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .background(
                    color = if (isUser) JarvisColors.SurfaceRaised else JarvisColors.Surface,
                    shape = RoundedCornerShape(16.dp),
                )
                .padding(horizontal = JarvisSpacing.md, vertical = JarvisSpacing.sm),
        ) {
            if (bubble.text.isNotEmpty()) {
                Text(
                    text = bubble.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = JarvisColors.TextPrimary,
                )
            } else if (bubble.errorText == null) {
                Text(
                    text = "Waiting for reply…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisColors.TextSecondary,
                )
            }
            bubble.errorText?.let { message ->
                if (bubble.text.isNotEmpty()) Spacer(modifier = Modifier.height(JarvisSpacing.xs))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisColors.Red,
                )
            }
            bubble.repliedBy?.let { name ->
                Spacer(modifier = Modifier.height(JarvisSpacing.xs))
                Text(
                    text = "REPLIED BY ${name.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = JarvisColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun Composer(
    input: String,
    sending: Boolean,
    onInputChanged: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(JarvisSpacing.sm),
    ) {
        OutlinedTextField(
            value = input,
            onValueChange = onInputChanged,
            modifier = Modifier.weight(1f),
            placeholder = { Text("Message Jarvis") },
            maxLines = 4,
        )
        if (sending) {
            JarvisIconButton(
                icon = Icons.Filled.Stop,
                contentDescription = "Stop",
                onClick = onStop,
            )
        } else {
            JarvisIconButton(
                icon = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Send",
                onClick = onSend,
            )
        }
    }
}