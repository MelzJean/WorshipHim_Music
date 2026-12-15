package com.casipong.worshiphim.music.feature.player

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
fun SineWaveScrubber(
    positionMs: Long,
    durationMs: Long,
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
            val activeX = size.width * displayFraction
            drawLine(colorScheme.outlineVariant.copy(alpha = 0.60f), Offset(0f, midY), Offset(size.width, midY), 3.dp.toPx(), StrokeCap.Round)
            if (activeX > 1f) {
                val wavePath = Path().apply {
                    moveTo(0f, midY)
                    val wavelength = 24.dp.toPx()
                    val amplitude = 4.5.dp.toPx()
                    var x = 0f
                    while (x <= activeX) {
                        val y = midY + sin((x / wavelength) * 2f * PI.toFloat()) * amplitude
                        lineTo(x, y)
                        x += 3f
                    }
                    lineTo(activeX, midY + sin((activeX / wavelength) * 2f * PI.toFloat()) * amplitude)
                }
                drawPath(wavePath, colorScheme.primary, style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round))
            }
            drawCircle(colorScheme.secondary, radius = 7.dp.toPx(), center = Offset(activeX, midY))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDurationMs(displayPositionMs), style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            Text(formatDurationMs(safeDuration), style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
        }
    }
}

private fun formatDurationMs(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L).toInt()
    return "%02d:%02d".format(total / 60, total % 60)
}
