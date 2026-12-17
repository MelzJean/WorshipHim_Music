package com.casipong.worshiphim.music.feature.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun ChevronDownIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val path = Path().apply {
            moveTo(6f * u, 9f * u)
            lineTo(12f * u, 15f * u)
            lineTo(18f * u, 9f * u)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun MoreDotsIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        listOf(6f, 12f, 18f).forEach { x ->
            drawCircle(color = tint, radius = 1.6f * u, center = Offset(x * u, 12f * u))
        }
    }
}

@Composable
fun SleepMoonIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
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
            style = Stroke(width = 1.9.dp.toPx(), join = StrokeJoin.Round)
        )
    }
}

@Composable
fun GraphicEqIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 14.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 2.2.dp.toPx()
        listOf(
            Triple(5f, 10f, 14f),
            Triple(9.5f, 6f, 18f),
            Triple(14.5f, 4f, 20f),
            Triple(19f, 8f, 16f)
        ).forEach { (x, y1, y2) ->
            drawLine(
                color = tint,
                start = Offset(x * u, y1 * u),
                end = Offset(x * u, y2 * u),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun HeartIcon(filled: Boolean, tint: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val path = Path().apply {
            moveTo(12f * u, 20.5f * u)
            cubicTo(4f * u, 14.5f * u, 2.5f * u, 9.5f * u, 5.5f * u, 6.2f * u)
            cubicTo(7.5f * u, 4f * u, 10.5f * u, 4.8f * u, 12f * u, 7f * u)
            cubicTo(13.5f * u, 4.8f * u, 16.5f * u, 4f * u, 18.5f * u, 6.2f * u)
            cubicTo(21.5f * u, 9.5f * u, 20f * u, 14.5f * u, 12f * u, 20.5f * u)
            close()
        }
        if (filled) {
            drawPath(path = path, color = tint)
        } else {
            drawPath(path = path, color = tint, style = Stroke(width = 1.9.dp.toPx(), join = StrokeJoin.Round))
        }
    }
}

@Composable
fun SkipTrackIcon(isNext: Boolean, tint: Color, modifier: Modifier = Modifier, size: Dp = 26.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        if (isNext) {
            val tri = Path().apply {
                moveTo(5f * u, 6f * u)
                lineTo(14.5f * u, 12f * u)
                lineTo(5f * u, 18f * u)
                close()
            }
            drawPath(path = tri, color = tint)
            drawLine(
                color = tint,
                start = Offset(18f * u, 6.5f * u),
                end = Offset(18f * u, 17.5f * u),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        } else {
            val tri = Path().apply {
                moveTo(19f * u, 6f * u)
                lineTo(9.5f * u, 12f * u)
                lineTo(19f * u, 18f * u)
                close()
            }
            drawPath(path = tri, color = tint)
            drawLine(
                color = tint,
                start = Offset(6f * u, 6.5f * u),
                end = Offset(6f * u, 17.5f * u),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun ShuffleIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.9.dp.toPx()
        val p1 = Path().apply {
            moveTo(4f * u, 17f * u)
            cubicTo(9f * u, 17f * u, 13f * u, 7f * u, 19f * u, 7f * u)
        }
        val p2 = Path().apply {
            moveTo(4f * u, 7f * u)
            cubicTo(9f * u, 7f * u, 13f * u, 17f * u, 19f * u, 17f * u)
        }
        drawPath(p1, tint, style = Stroke(stroke, cap = StrokeCap.Round))
        drawPath(p2, tint, style = Stroke(stroke, cap = StrokeCap.Round))
        drawLine(tint, Offset(17f * u, 5f * u), Offset(19.5f * u, 7f * u), stroke, StrokeCap.Round)
        drawLine(tint, Offset(17f * u, 19f * u), Offset(19.5f * u, 17f * u), stroke, StrokeCap.Round)
    }
}

@Composable
fun RepeatIcon(tint: Color, isRepeatOne: Boolean = false, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.9.dp.toPx()
        drawRoundRect(
            color = tint,
            topLeft = Offset(4f * u, 6.5f * u),
            size = Size(16f * u, 11f * u),
            cornerRadius = CornerRadius(4f * u, 4f * u),
            style = Stroke(width = stroke)
        )
        drawLine(tint, Offset(16f * u, 4f * u), Offset(18.5f * u, 6.5f * u), stroke, StrokeCap.Round)
        drawLine(tint, Offset(16f * u, 9f * u), Offset(18.5f * u, 6.5f * u), stroke, StrokeCap.Round)
        if (isRepeatOne) {
            val numStroke = 1.6.dp.toPx()
            drawLine(tint, Offset(12f * u, 9.5f * u), Offset(12f * u, 14.5f * u), numStroke, StrokeCap.Round)
            drawLine(tint, Offset(10.8f * u, 10.6f * u), Offset(12f * u, 9.5f * u), numStroke, StrokeCap.Round)
        }
    }
}

@Composable
fun KaraokeMicIcon(muted: Boolean, tint: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.9.dp.toPx()
        drawRoundRect(
            color = tint,
            topLeft = Offset(9f * u, 3f * u),
            size = Size(6f * u, 10f * u),
            cornerRadius = CornerRadius(3f * u, 3f * u),
            style = Stroke(width = stroke)
        )
        val cradle = Path().apply {
            moveTo(6f * u, 11f * u)
            cubicTo(6f * u, 15.5f * u, 18f * u, 15.5f * u, 18f * u, 11f * u)
        }
        drawPath(cradle, tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
        drawLine(tint, Offset(12f * u, 14.8f * u), Offset(12f * u, 19.5f * u), stroke, StrokeCap.Round)
        drawLine(tint, Offset(8.5f * u, 19.5f * u), Offset(15.5f * u, 19.5f * u), stroke, StrokeCap.Round)
        if (muted) {
            drawLine(tint, Offset(4f * u, 4f * u), Offset(20f * u, 20f * u), stroke, StrokeCap.Round)
        }
    }
}
