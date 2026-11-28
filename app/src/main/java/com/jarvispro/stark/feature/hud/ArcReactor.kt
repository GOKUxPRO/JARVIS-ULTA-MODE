package com.jarvispro.stark.feature.hud

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.jarvispro.stark.core.designsystem.accentColor
import com.jarvispro.stark.core.domain.AiState
import kotlin.math.cos
import kotlin.math.sin

/**
 * HUD A: Arc Reactor core.
 *
 * - [batteryPercent] drives the outer telemetry arc. A null value draws an empty track, not a guess.
 * - [aiState] drives accent colour and ring speed. It must reflect real application state.
 * - [reduceMotion] freezes rotation and breathing. The animation clock still runs in this
 *   milestone; see BUILD_LIMITATIONS.md.
 */
@Composable
fun ArcReactor(
    aiState: AiState,
    batteryPercent: Int?,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val accent = aiState.accentColor()
    val spinMillis = if (aiState == AiState.THINKING) 4_000 else 14_000

    val transition = rememberInfiniteTransition(label = "arc-reactor")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = spinMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "spin",
    )
    val breathe by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathe",
    )

    val angle = if (reduceMotion) 0f else spin
    val glow = if (reduceMotion) 1f else breathe
    val batteryFraction = (batteryPercent ?: 0).coerceIn(0, 100) / 100f

    Canvas(modifier = modifier) {
        drawArcReactor(
            accent = accent,
            angleDeg = angle,
            glow = glow,
            batteryFraction = batteryFraction,
            hasBatteryReading = batteryPercent != null,
        )
    }
}

private fun DrawScope.drawArcReactor(
    accent: Color,
    angleDeg: Float,
    glow: Float,
    batteryFraction: Float,
    hasBatteryReading: Boolean,
) {
    val center = this.center
    val outerRadius = size.minDimension / 2f
    val strokeMajor = 2.dp.toPx()
    val strokeMinor = 1.dp.toPx()

    // Ambient halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.22f * glow), Color.Transparent),
            center = center,
            radius = outerRadius,
        ),
        radius = outerRadius,
        center = center,
    )

    // Static radial tick marks
    for (i in 0 until 60) {
        val isMajor = i % 5 == 0
        val angle = i * 6f
        val inner = outerRadius * (if (isMajor) 0.86f else 0.91f)
        val outer = outerRadius * 0.96f
        drawLine(
            color = accent.copy(alpha = if (isMajor) 0.8f else 0.35f),
            start = polar(center, inner, angle),
            end = polar(center, outer, angle),
            strokeWidth = if (isMajor) strokeMajor else strokeMinor,
        )
    }

    // Battery telemetry arc (real data only)
    val telemetryRadius = outerRadius * 0.80f
    drawArcRing(
        center = center,
        radius = telemetryRadius,
        startAngle = -90f,
        sweepAngle = 360f,
        color = accent.copy(alpha = 0.12f),
        width = strokeMajor,
    )
    if (hasBatteryReading && batteryFraction > 0f) {
        drawArcRing(
            center = center,
            radius = telemetryRadius,
            startAngle = -90f,
            sweepAngle = 360f * batteryFraction,
            color = accent,
            width = strokeMajor * 1.5f,
        )
    }

    // Three rotating segmented rings at different speeds
    drawSegmentedRing(
        center = center,
        radius = outerRadius * 0.70f,
        rotation = angleDeg,
        segments = 3,
        sweep = 70f,
        color = accent.copy(alpha = 0.7f),
        width = strokeMajor,
    )
    drawSegmentedRing(
        center = center,
        radius = outerRadius * 0.62f,
        rotation = -angleDeg * 1.5f,
        segments = 2,
        sweep = 120f,
        color = accent.copy(alpha = 0.5f),
        width = strokeMinor,
    )
    drawSegmentedRing(
        center = center,
        radius = outerRadius * 0.54f,
        rotation = angleDeg * 2f,
        segments = 6,
        sweep = 25f,
        color = accent,
        width = strokeMajor,
    )

    // Orbiting particles
    for (i in 0 until 16) {
        val orbit = outerRadius * (0.46f + 0.04f * sin(i.toFloat()))
        val direction = if (i % 2 == 0) 1f else -1f
        drawCircle(
            color = accent.copy(alpha = 0.8f * glow),
            radius = 2.dp.toPx(),
            center = polar(center, orbit, i * 22.5f + angleDeg * 0.5f * direction),
        )
    }

    // Central energy core
    val coreRadius = outerRadius * 0.28f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.95f),
                accent.copy(alpha = 0.9f * glow),
                Color.Transparent,
            ),
            center = center,
            radius = coreRadius,
        ),
        radius = coreRadius,
        center = center,
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.9f),
        radius = outerRadius * 0.06f,
        center = center,
    )
}

private fun DrawScope.drawArcRing(
    center: Offset,
    radius: Float,
    startAngle: Float,
    sweepAngle: Float,
    color: Color,
    width: Float,
) {
    drawArc(
        color = color,
        startAngle = startAngle,
        sweepAngle = sweepAngle,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = width, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawSegmentedRing(
    center: Offset,
    radius: Float,
    rotation: Float,
    segments: Int,
    sweep: Float,
    color: Color,
    width: Float,
) {
    val step = 360f / segments
    for (i in 0 until segments) {
        drawArcRing(
            center = center,
            radius = radius,
            startAngle = rotation + i * step,
            sweepAngle = sweep,
            color = color,
            width = width,
        )
    }
}

private fun polar(center: Offset, radius: Float, degrees: Float): Offset {
    val radians = Math.toRadians(degrees.toDouble())
    return Offset(
        x = center.x + radius * cos(radians).toFloat(),
        y = center.y + radius * sin(radians).toFloat(),
    )
}
