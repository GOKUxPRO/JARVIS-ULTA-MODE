package com.jarvispro.stark.core.designsystem

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import com.jarvispro.stark.core.domain.AiState

object JarvisColors {
    val OledBlack = Color(0xFF000000)
    val DeepNavy = Color(0xFF050A14)
    val Surface = Color(0xFF0B1424)
    val SurfaceRaised = Color(0xFF111D33)
    val Cyan = Color(0xFF00E5FF)
    val Green = Color(0xFF00E676)
    val Purple = Color(0xFFBA68C8)
    val Gold = Color(0xFFFFB300)
    val Red = Color(0xFFFF1744)
    val TextPrimary = Color(0xFFE6F7FF)
    val TextSecondary = Color(0xFF7E9BB5)
    val Outline = Color(0x3300E5FF)
}

val JarvisColorScheme = darkColorScheme(
    primary = JarvisColors.Cyan,
    onPrimary = JarvisColors.OledBlack,
    secondary = JarvisColors.Purple,
    onSecondary = JarvisColors.OledBlack,
    tertiary = JarvisColors.Gold,
    onTertiary = JarvisColors.OledBlack,
    background = JarvisColors.OledBlack,
    onBackground = JarvisColors.TextPrimary,
    surface = JarvisColors.Surface,
    onSurface = JarvisColors.TextPrimary,
    surfaceVariant = JarvisColors.SurfaceRaised,
    onSurfaceVariant = JarvisColors.TextSecondary,
    outline = JarvisColors.Outline,
    error = JarvisColors.Red,
)

/** Accent colour for each assistant state, per the master spec. */
fun AiState.accentColor(): Color = when (this) {
    AiState.STANDBY -> JarvisColors.Cyan
    AiState.LISTENING -> JarvisColors.Green
    AiState.THINKING -> JarvisColors.Purple
    AiState.SPEAKING -> JarvisColors.Gold
    AiState.ALERT -> JarvisColors.Red
}
