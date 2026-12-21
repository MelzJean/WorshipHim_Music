package com.casipong.worshiphim.music.feature.recap

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun RecapCloseIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 2.dp.toPx()
        drawLine(tint, Offset(6f * u, 6f * u), Offset(18f * u, 18f * u), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(18f * u, 6f * u), Offset(6f * u, 18f * u), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
internal fun RecapPlayIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val path = Path().apply {
            moveTo(8f * u, 5.5f * u)
            lineTo(19f * u, 12f * u)
            lineTo(8f * u, 18.5f * u)
            close()
        }
        drawPath(path, color = tint)
    }
}

@Composable
internal fun RecapTwilightIcon(tint: Color, size: Dp = 14.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.8.dp.toPx()
        drawLine(tint, Offset(3f * u, 17f * u), Offset(21f * u, 17f * u), strokeWidth = stroke, cap = StrokeCap.Round)
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(7f * u, 9f * u),
            size = androidx.compose.ui.geometry.Size(10f * u, 10f * u),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawLine(tint, Offset(12f * u, 4f * u), Offset(12f * u, 6.5f * u), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
internal fun RecapFlameIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val path = Path().apply {
            moveTo(12.5f * u, 2.5f * u)
            cubicTo(12.5f * u, 2.5f * u, 18.5f * u, 7.5f * u, 18.5f * u, 13.5f * u)
            cubicTo(18.5f * u, 17.5f * u, 15.6f * u, 20.5f * u, 12f * u, 20.5f * u)
            cubicTo(8.4f * u, 20.5f * u, 5.5f * u, 17.5f * u, 5.5f * u, 13.5f * u)
            cubicTo(5.5f * u, 10.5f * u, 7.5f * u, 8.2f * u, 8.8f * u, 7.2f * u)
            cubicTo(8.6f * u, 9.2f * u, 9.8f * u, 10.3f * u, 10.8f * u, 10.3f * u)
            cubicTo(10.8f * u, 7.8f * u, 12.5f * u, 2.5f * u, 12.5f * u, 2.5f * u)
            close()
        }
        drawPath(path, color = tint)
    }
}

@Composable
internal fun RecapGlobeIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.7.dp.toPx()
        drawCircle(tint, radius = 8.5f * u, center = Offset(12f * u, 12f * u), style = Stroke(width = stroke))
        drawOval(
            color = tint,
            topLeft = Offset(8.5f * u, 3.5f * u),
            size = androidx.compose.ui.geometry.Size(7f * u, 17f * u),
            style = Stroke(width = stroke)
        )
        drawLine(tint, Offset(4f * u, 12f * u), Offset(20f * u, 12f * u), strokeWidth = stroke)
    }
}

@Composable
internal fun RecapMoodIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.8.dp.toPx()
        val star = Path().apply {
            moveTo(12f * u, 3f * u)
            lineTo(14.3f * u, 9.7f * u)
            lineTo(21f * u, 12f * u)
            lineTo(14.3f * u, 14.3f * u)
            lineTo(12f * u, 21f * u)
            lineTo(9.7f * u, 14.3f * u)
            lineTo(3f * u, 12f * u)
            lineTo(9.7f * u, 9.7f * u)
            close()
        }
        drawPath(star, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
internal fun RecapAudioIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.8.dp.toPx()
        drawCircle(tint, radius = 7.5f * u, center = Offset(12f * u, 12f * u), style = Stroke(width = stroke))
        drawLine(tint, Offset(12f * u, 4.5f * u), Offset(12f * u, 12f * u), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(12f * u, 12f * u), Offset(16.2f * u, 15f * u), strokeWidth = stroke, cap = StrokeCap.Round)
        drawCircle(tint, radius = 1.2f * u, center = Offset(12f * u, 12f * u))
    }
}

@Composable
internal fun RecapLyricsIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.7.dp.toPx()
        drawRoundRect(
            color = tint,
            topLeft = Offset(4f * u, 4f * u),
            size = androidx.compose.ui.geometry.Size(16f * u, 16f * u),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * u, 3f * u),
            style = Stroke(width = stroke)
        )
        drawLine(tint, Offset(8f * u, 9f * u), Offset(16f * u, 9f * u), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(8f * u, 13f * u), Offset(14f * u, 13f * u), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
internal fun RecapQuoteIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.7.dp.toPx()
        drawRoundRect(tint, topLeft = Offset(3.5f * u, 6f * u), size = androidx.compose.ui.geometry.Size(7f * u, 7f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5f * u, 1.5f * u), style = Stroke(width = stroke))
        drawRoundRect(tint, topLeft = Offset(13.5f * u, 6f * u), size = androidx.compose.ui.geometry.Size(7f * u, 7f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5f * u, 1.5f * u), style = Stroke(width = stroke))
        drawLine(tint, Offset(7f * u, 13f * u), Offset(5.5f * u, 17f * u), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(17f * u, 13f * u), Offset(15.5f * u, 17f * u), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
internal fun RecapPrepIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.7.dp.toPx()
        drawRoundRect(tint, topLeft = Offset(4f * u, 3.5f * u), size = androidx.compose.ui.geometry.Size(12f * u, 16f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * u, 2f * u), style = Stroke(width = stroke))
        drawLine(tint, Offset(8f * u, 8f * u), Offset(13f * u, 8f * u), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(8f * u, 12f * u), Offset(12f * u, 12f * u), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(17f * u, 14f * u), Offset(17f * u, 20f * u), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(14f * u, 17f * u), Offset(20f * u, 17f * u), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
internal fun RecapCalendarWeekIcon(tint: Color, size: Dp = 14.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.8.dp.toPx()
        drawRoundRect(
            color = tint,
            topLeft = Offset(3.5f * u, 5f * u),
            size = androidx.compose.ui.geometry.Size(17f * u, 15.5f * u),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5f * u, 2.5f * u),
            style = Stroke(width = stroke)
        )
        drawLine(tint, Offset(3.5f * u, 10f * u), Offset(20.5f * u, 10f * u), strokeWidth = stroke)
        drawLine(tint, Offset(8f * u, 3f * u), Offset(8f * u, 6.5f * u), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(16f * u, 3f * u), Offset(16f * u, 6.5f * u), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}
