package com.casipong.worshiphim.music.feature.home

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
fun HomeGlyphIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val homePath = Path().apply {
            moveTo(12f * u, 3.5f * u)
            lineTo(4f * u, 10f * u)
            lineTo(4f * u, 20f * u)
            lineTo(9.5f * u, 20f * u)
            lineTo(9.5f * u, 14f * u)
            lineTo(14.5f * u, 14f * u)
            lineTo(14.5f * u, 20f * u)
            lineTo(20f * u, 20f * u)
            lineTo(20f * u, 10f * u)
            close()
        }
        drawPath(path = homePath, color = tint)
    }
}

@Composable
fun ExploreCompassIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.8.dp.toPx()
        drawCircle(
            color = tint,
            radius = 8.5f * u,
            center = Offset(12f * u, 12f * u),
            style = Stroke(width = stroke)
        )
        val needle = Path().apply {
            moveTo(15.6f * u, 8.4f * u)
            lineTo(13.6f * u, 13.6f * u)
            lineTo(8.4f * u, 15.6f * u)
            lineTo(10.4f * u, 10.4f * u)
            close()
        }
        drawPath(
            path = needle,
            color = tint,
            style = Stroke(width = stroke * 0.85f, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun LibraryMusicIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.8.dp.toPx()
        drawRoundRect(
            color = tint,
            topLeft = Offset(7f * u, 4f * u),
            size = Size(13f * u, 13f * u),
            cornerRadius = CornerRadius(2.5f * u, 2.5f * u),
            style = Stroke(width = stroke)
        )
        val tray = Path().apply {
            moveTo(4f * u, 8f * u)
            lineTo(4f * u, 19f * u)
            lineTo(16f * u, 19f * u)
        }
        drawPath(
            path = tray,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(
            color = tint,
            radius = 1.7f * u,
            center = Offset(12.5f * u, 12.5f * u)
        )
        drawLine(
            color = tint,
            start = Offset(14.2f * u, 12.5f * u),
            end = Offset(14.2f * u, 7.8f * u),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}
