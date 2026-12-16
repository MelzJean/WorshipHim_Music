package com.casipong.worshiphim.music.feature.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun WavyProgressSlider(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val safeDuration = durationMs.takeIf { it > 0L } ?: 0L
    val actualFraction = if (safeDuration > 0L) (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f) else 0f
    val displayFraction = if (isDragging) dragFraction else actualFraction
    val displayPositionMs = if (isDragging && safeDuration > 0L) (dragFraction * safeDuration).toLong() else positionMs

    val animatedAmplitude by animateDpAsState(
        targetValue = if (isPlaying) 3.dp else 0.dp,
        animationSpec = tween(durationMillis = 300),
        label = "waveAmplitude"
    )
    val phaseTransition = rememberInfiniteTransition(label = "wavePhase")
    val phase by phaseTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhaseShift"
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .pointerInput(safeDuration) {
                    detectTapGestures { offset ->
                        if (size.width > 0 && safeDuration > 0L) {
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            dragFraction = frac
                            onSeekTo((frac * safeDuration).toLong())
                        }
                    }
                }
                .pointerInput(safeDuration) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            if (size.width > 0) {
                                isDragging = true
                                dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            }
                        },
                        onDragEnd = {
                            if (safeDuration > 0L) onSeekTo((dragFraction * safeDuration).toLong())
                            isDragging = false
                        },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            if (size.width > 0) {
                                dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            }
                        }
                    )
                }
        ) {
            val midY = size.height / 2f
            val activeX = (size.width * displayFraction).coerceIn(0f, size.width)
            val strokePx = 3.dp.toPx()
            val wavelengthPx = 24.dp.toPx()
            val amplitudePx = animatedAmplitude.toPx()
            val activePhase = if (isPlaying) phase else 0f

            // Unplayed portion (progress..1f) as a clean straight track
            if (activeX < size.width) {
                drawLine(
                    color = colorScheme.onSurface.copy(alpha = 0.25f),
                    start = Offset(activeX, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            // Played portion (0f..progress) as an animated horizontal sine wave
            if (activeX > 1f) {
                val twoPi = (2.0 * PI).toFloat()
                val wavePath = Path().apply {
                    val startY = midY + sin(-activePhase) * amplitudePx
                    moveTo(0f, startY)
                    var x = 0f
                    while (x <= activeX) {
                        val y = midY + sin((x / wavelengthPx) * twoPi - activePhase) * amplitudePx
                        lineTo(x, y)
                        x += 3f
                    }
                    val endY = midY + sin((activeX / wavelengthPx) * twoPi - activePhase) * amplitudePx
                    lineTo(activeX, endY)
                }
                drawPath(
                    path = wavePath,
                    color = colorScheme.primary,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Circular thumb at the active position
            drawCircle(
                color = colorScheme.primary,
                radius = 6.5.dp.toPx(),
                center = Offset(activeX, midY)
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatWavyDuration(displayPositionMs), style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            Text(formatWavyDuration(safeDuration), style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
        }
    }
}

private fun formatWavyDuration(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L).toInt()
    return "%02d:%02d".format(total / 60, total % 60)
}
