package com.casipong.worshiphim.music.feature.updates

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
import com.casipong.worshiphim.music.core.domain.model.ReleaseHighlightIcon

@Composable
internal fun DynamicReleaseIcon(icon: ReleaseHighlightIcon, tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.10f
        when (icon) {
            ReleaseHighlightIcon.ALBUM -> {
                drawCircle(tint, radius = w * 0.40f, style = Stroke(stroke))
                drawCircle(tint, radius = w * 0.12f, style = Stroke(stroke))
            }
            ReleaseHighlightIcon.EQUALIZER -> {
                listOf(0.24f to 0.34f, 0.50f to 0.18f, 0.76f to 0.42f).forEach { (x, top) ->
                    drawLine(tint, Offset(w * x, h * top), Offset(w * x, h * 0.82f), stroke, StrokeCap.Round)
                }
            }
            ReleaseHighlightIcon.LYRICS -> {
                listOf(0.30f, 0.52f, 0.74f).forEachIndexed { idx, y ->
                    val endX = if (idx == 2) 0.58f else 0.82f
                    drawLine(tint, Offset(w * 0.18f, h * y), Offset(w * endX, h * y), stroke, StrokeCap.Round)
                }
            }
            ReleaseHighlightIcon.GROUPS -> {
                drawCircle(tint, radius = w * 0.14f, center = Offset(w * 0.38f, h * 0.34f), style = Stroke(stroke))
                drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.68f, h * 0.38f), style = Stroke(stroke))
                val arc = Path().apply {
                    moveTo(w * 0.16f, h * 0.78f)
                    quadraticTo(w * 0.38f, h * 0.54f, w * 0.60f, h * 0.78f)
                }
                drawPath(arc, tint, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            ReleaseHighlightIcon.DOWNLOAD -> {
                drawLine(tint, Offset(w * 0.50f, h * 0.18f), Offset(w * 0.50f, h * 0.64f), stroke, StrokeCap.Round)
                val arrow = Path().apply {
                    moveTo(w * 0.30f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.66f)
                    lineTo(w * 0.70f, h * 0.46f)
                }
                drawPath(arrow, tint, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawLine(tint, Offset(w * 0.22f, h * 0.82f), Offset(w * 0.78f, h * 0.82f), stroke, StrokeCap.Round)
            }
            ReleaseHighlightIcon.INSIGHTS -> {
                val trend = Path().apply {
                    moveTo(w * 0.16f, h * 0.72f)
                    lineTo(w * 0.38f, h * 0.48f)
                    lineTo(w * 0.56f, h * 0.60f)
                    lineTo(w * 0.84f, h * 0.26f)
                }
                drawPath(trend, tint, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(tint, radius = w * 0.07f, center = Offset(w * 0.84f, h * 0.26f))
            }
            ReleaseHighlightIcon.RADIO -> {
                drawCircle(tint, radius = w * 0.10f, center = Offset(w * 0.50f, h * 0.56f))
                val innerArc = Path().apply {
                    moveTo(w * 0.32f, h * 0.38f)
                    quadraticTo(w * 0.50f, h * 0.22f, w * 0.68f, h * 0.38f)
                }
                val outerArc = Path().apply {
                    moveTo(w * 0.20f, h * 0.26f)
                    quadraticTo(w * 0.50f, h * 0.04f, w * 0.80f, h * 0.26f)
                }
                drawPath(innerArc, tint, style = Stroke(stroke, cap = StrokeCap.Round))
                drawPath(outerArc, tint, style = Stroke(stroke, cap = StrokeCap.Round))
                drawLine(tint, Offset(w * 0.50f, h * 0.66f), Offset(w * 0.50f, h * 0.84f), stroke, StrokeCap.Round)
            }
            ReleaseHighlightIcon.PERFORMANCE -> {
                val bolt = Path().apply {
                    moveTo(w * 0.56f, h * 0.14f)
                    lineTo(w * 0.26f, h * 0.54f)
                    lineTo(w * 0.50f, h * 0.54f)
                    lineTo(w * 0.44f, h * 0.86f)
                    lineTo(w * 0.74f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.46f)
                    close()
                }
                drawPath(bolt, tint, style = Stroke(stroke, join = StrokeJoin.Round))
            }
            ReleaseHighlightIcon.NEW_RELEASES -> {
                drawCircle(tint, radius = w * 0.38f, style = Stroke(stroke))
                drawLine(tint, Offset(w * 0.50f, h * 0.30f), Offset(w * 0.50f, h * 0.54f), stroke, StrokeCap.Round)
                drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.68f))
            }
            ReleaseHighlightIcon.SPARKLE -> {
                val star = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.60f, h * 0.40f)
                    lineTo(w * 0.88f, h * 0.50f)
                    lineTo(w * 0.60f, h * 0.60f)
                    lineTo(w * 0.50f, h * 0.88f)
                    lineTo(w * 0.40f, h * 0.60f)
                    lineTo(w * 0.12f, h * 0.50f)
                    lineTo(w * 0.40f, h * 0.40f)
                    close()
                }
                drawPath(star, tint, style = Stroke(stroke, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
internal fun ForwardArrowIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.11f
        drawLine(tint, Offset(w * 0.20f, h * 0.50f), Offset(w * 0.78f, h * 0.50f), stroke, StrokeCap.Round)
        val head = Path().apply {
            moveTo(w * 0.56f, h * 0.26f)
            lineTo(w * 0.80f, h * 0.50f)
            lineTo(w * 0.56f, h * 0.74f)
        }
        drawPath(head, tint, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
