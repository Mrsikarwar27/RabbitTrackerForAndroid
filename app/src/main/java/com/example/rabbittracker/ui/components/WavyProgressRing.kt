package com.example.rabbittracker.ui.components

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * A hand-drawn Material 3 Expressive wavy circular progress indicator.
 *
 * The progress arc's radius follows a sine wave, so the stroke is a travelling
 * wave around the ring; the remaining track stays a flat arc. This mirrors the
 * official [androidx.compose.material3.CircularWavyProgressIndicator]'s
 * behaviour without requiring a material3 version that ships it.
 */
@Composable
fun WavyProgressRing(
    progress: Float,
    trackColor: Color,
    progressColor: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 10.dp,
    amplitude: Dp = 2.5.dp,
    trackGap: Dp = 4.dp,
) {
    val fraction = progress.coerceIn(0f, 1f)

    // One wavelength per second around the ring: phase advances a full turn
    // linearly and restarts, which moves the wave one period every 1000ms.
    val phase by rememberInfiniteTransition(label = "wavy_progress").animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavy_progress_phase"
    )

    Canvas(modifier = modifier) {
        if (size.minDimension <= 0f) return@Canvas

        val strokePx = strokeWidth.toPx()
        val maxAmplitudePx = amplitude.toPx()
        val radius = (size.minDimension - strokePx) / 2f - maxAmplitudePx
        if (radius <= 0f) return@Canvas

        val center = Offset(size.width / 2f, size.height / 2f)
        val startAngle = -PI.toFloat() / 2f
        val fullTurn = 2f * PI.toFloat()
        val sweep = fraction * fullTurn

        // The wave should be flat at the very start and once the ring is
        // nearly complete, matching the official indicator's easing.
        val waveScale = when {
            fraction <= 0f -> 0f
            fraction < 0.10f -> fraction / 0.10f
            fraction > 0.95f -> ((1f - fraction) / 0.05f).coerceIn(0f, 1f)
            else -> 1f
        }
        val waveAmplitude = maxAmplitudePx * waveScale

        // The flat track starts after the wave's leading cap plus a small gap.
        val startDegrees = Math.toDegrees(startAngle.toDouble()).toFloat()
        if (fraction <= 0f) {
            drawArc(
                color = trackColor,
                startAngle = startDegrees,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            return@Canvas
        }

        val gapAngle = (trackGap.toPx() / radius).coerceAtMost(fullTurn / 4f)
        val remaining = (fullTurn - sweep - gapAngle).coerceAtLeast(0f)
        if (remaining > 0f) {
            drawArc(
                color = trackColor,
                startAngle = Math.toDegrees((startAngle + sweep + gapAngle).toDouble()).toFloat(),
                sweepAngle = Math.toDegrees(remaining.toDouble()).toFloat(),
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        if (sweep <= 0f) return@Canvas

        // Nine wave periods around the ring: the official 48dp indicator is
        // about 15dp per wavelength, or roughly this many turns, so scaling
        // the ring keeps the same period count rather than stretching waves.
        val periods = 9
        val steps = max(64, periods * 24)
        val path = Path()
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val angle = startAngle + t * sweep
            val r = radius + waveAmplitude * sin(angle * periods - phase)
            val x = center.x + r * cos(angle)
            val y = center.y + r * sin(angle)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = progressColor,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
    }
}
