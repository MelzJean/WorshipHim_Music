package com.casipong.worshiphim.music.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun WaveformEmblemIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = 2.2.dp.toPx()
        val unitX = this.size.width / 24f
        val unitY = this.size.height / 24f
        val bars = listOf(
            Triple(4f, 10f, 14f),
            Triple(8f, 6f, 18f),
            Triple(12f, 4f, 20f),
            Triple(16f, 7f, 17f),
            Triple(20f, 10f, 14f)
        )
        bars.forEach { (x, y1, y2) ->
            drawLine(
                color = tint,
                start = Offset(x * unitX, y1 * unitY),
                end = Offset(x * unitX, y2 * unitY),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun ThemeModeIcon(
    isDark: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.9.dp.toPx()
        if (isDark) {
            drawCircle(
                color = tint,
                radius = 4.2f * u,
                center = Offset(12f * u, 12f * u),
                style = Stroke(width = stroke)
            )
            val rays = listOf(
                Offset(12f, 2.5f) to Offset(12f, 5f),
                Offset(12f, 19f) to Offset(12f, 21.5f),
                Offset(2.5f, 12f) to Offset(5f, 12f),
                Offset(19f, 12f) to Offset(21.5f, 12f),
                Offset(5.2f, 5.2f) to Offset(7f, 7f),
                Offset(17f, 17f) to Offset(18.8f, 18.8f),
                Offset(18.8f, 5.2f) to Offset(17f, 7f),
                Offset(7f, 17f) to Offset(5.2f, 18.8f)
            )
            rays.forEach { (start, end) ->
                drawLine(
                    color = tint,
                    start = Offset(start.x * u, start.y * u),
                    end = Offset(end.x * u, end.y * u),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        } else {
            val moonPath = Path().apply {
                moveTo(19.5f * u, 14.5f * u)
                cubicTo(17.8f * u, 15.3f * u, 15.6f * u, 15.1f * u, 13.8f * u, 13.6f * u)
                cubicTo(11.6f * u, 11.8f * u, 10.9f * u, 8.7f * u, 12.1f * u, 6.2f * u)
                cubicTo(12.4f * u, 5.5f * u, 12.8f * u, 4.9f * u, 13.4f * u, 4.4f * u)
                cubicTo(9.1f * u, 4.8f * u, 5.8f * u, 8.4f * u, 5.8f * u, 12.8f * u)
                cubicTo(5.8f * u, 17.5f * u, 9.6f * u, 21.2f * u, 14.3f * u, 21.2f * u)
                cubicTo(17.1f * u, 21.2f * u, 19.6f * u, 19.8f * u, 21.0f * u, 17.5f * u)
                cubicTo(20.5f * u, 16.4f * u, 20.0f * u, 15.4f * u, 19.5f * u, 14.5f * u)
                close()
            }
            drawPath(
                path = moonPath,
                color = tint,
                style = Stroke(width = stroke, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
fun PlayPauseGlyph(
    isPlaying: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        if (isPlaying) {
            drawLine(
                color = tint,
                start = Offset(9f * u, 6.5f * u),
                end = Offset(9f * u, 17.5f * u),
                strokeWidth = 3.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint,
                start = Offset(15f * u, 6.5f * u),
                end = Offset(15f * u, 17.5f * u),
                strokeWidth = 3.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        } else {
            val playPath = Path().apply {
                moveTo(8f * u, 5.5f * u)
                lineTo(19f * u, 12f * u)
                lineTo(8f * u, 18.5f * u)
                close()
            }
            drawPath(path = playPath, color = tint)
        }
    }
}

@Composable
fun SearchGlyphIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 2.dp.toPx()
        drawCircle(
            color = tint,
            radius = 6.5f * u,
            center = Offset(10.5f * u, 10.5f * u),
            style = Stroke(width = stroke)
        )
        drawLine(
            color = tint,
            start = Offset(15.4f * u, 15.4f * u),
            end = Offset(20f * u, 20f * u),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun NotificationBellIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.9.dp.toPx()
        val bell = Path().apply {
            moveTo(6.5f * u, 16f * u)
            lineTo(6.5f * u, 10.5f * u)
            cubicTo(6.5f * u, 7.2f * u, 8.9f * u, 5f * u, 12f * u, 5f * u)
            cubicTo(15.1f * u, 5f * u, 17.5f * u, 7.2f * u, 17.5f * u, 10.5f * u)
            lineTo(17.5f * u, 16f * u)
            lineTo(19.5f * u, 17.5f * u)
            lineTo(4.5f * u, 17.5f * u)
            close()
        }
        drawPath(bell, tint, style = Stroke(width = stroke, join = StrokeJoin.Round))
        drawCircle(tint, radius = 1.4f * u, center = Offset(12f * u, 20f * u))
    }
}
