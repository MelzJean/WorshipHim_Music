package com.casipong.worshiphim.music.feature.artist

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
fun ArrowBackIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 2.dp.toPx()
        drawLine(tint, Offset(19f * u, 12f * u), Offset(5f * u, 12f * u), stroke, StrokeCap.Round)
        val chevron = Path().apply {
            moveTo(11f * u, 6f * u)
            lineTo(5f * u, 12f * u)
            lineTo(11f * u, 18f * u)
        }
        drawPath(chevron, tint, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun VerifiedBadgeIcon(tint: Color, checkTint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        drawCircle(color = tint, radius = 9.5f * u, center = Offset(12f * u, 12f * u))
        val check = Path().apply {
            moveTo(8f * u, 12.3f * u)
            lineTo(10.8f * u, 15f * u)
            lineTo(16.2f * u, 9.2f * u)
        }
        drawPath(
            path = check,
            color = checkTint,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun MoreVertDotsIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        listOf(6f, 12f, 18f).forEach { y ->
            drawCircle(color = tint, radius = 1.6f * u, center = Offset(12f * u, y * u))
        }
    }
}
