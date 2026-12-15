package com.casipong.worshiphim.music.feature.explore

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
import com.casipong.worshiphim.music.core.domain.model.ExploreCategoryIcon

@Composable
fun ExploreCategoryGlyph(
    icon: ExploreCategoryIcon,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.9.dp.toPx()
        when (icon) {
            ExploreCategoryIcon.CELEBRATION -> {
                val cone = Path().apply {
                    moveTo(4f * u, 20f * u)
                    lineTo(8.5f * u, 9.5f * u)
                    lineTo(14.5f * u, 15.5f * u)
                    close()
                }
                drawPath(
                    path = cone,
                    color = tint,
                    style = Stroke(width = stroke, join = StrokeJoin.Round)
                )
                drawCircle(color = tint, radius = 1.4f * u, center = Offset(16f * u, 6f * u))
                drawCircle(color = tint, radius = 1.2f * u, center = Offset(19.5f * u, 10.5f * u))
                drawLine(
                    color = tint,
                    start = Offset(12f * u, 7f * u),
                    end = Offset(13.5f * u, 4.5f * u),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }

            ExploreCategoryIcon.GROUPS -> {
                drawCircle(
                    color = tint,
                    radius = 2.6f * u,
                    center = Offset(12f * u, 8f * u),
                    style = Stroke(width = stroke)
                )
                drawCircle(
                    color = tint,
                    radius = 2f * u,
                    center = Offset(6f * u, 9.5f * u),
                    style = Stroke(width = stroke)
                )
                drawCircle(
                    color = tint,
                    radius = 2f * u,
                    center = Offset(18f * u, 9.5f * u),
                    style = Stroke(width = stroke)
                )
                val arc = Path().apply {
                    moveTo(7.5f * u, 18f * u)
                    cubicTo(7.5f * u, 14.5f * u, 16.5f * u, 14.5f * u, 16.5f * u, 18f * u)
                }
                drawPath(path = arc, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
            }

            ExploreCategoryIcon.SUNNY -> {
                drawCircle(
                    color = tint,
                    radius = 4.2f * u,
                    center = Offset(12f * u, 12f * u),
                    style = Stroke(width = stroke)
                )
                listOf(
                    Offset(12f, 3f) to Offset(12f, 5.2f),
                    Offset(12f, 18.8f) to Offset(12f, 21f),
                    Offset(3f, 12f) to Offset(5.2f, 12f),
                    Offset(18.8f, 12f) to Offset(21f, 12f),
                    Offset(5.6f, 5.6f) to Offset(7.2f, 7.2f),
                    Offset(16.8f, 16.8f) to Offset(18.4f, 18.4f),
                    Offset(18.4f, 5.6f) to Offset(16.8f, 7.2f),
                    Offset(7.2f, 16.8f) to Offset(5.6f, 18.4f)
                ).forEach { (s, e) ->
                    drawLine(
                        color = tint,
                        start = Offset(s.x * u, s.y * u),
                        end = Offset(e.x * u, e.y * u),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }

            ExploreCategoryIcon.BOOK -> {
                val book = Path().apply {
                    moveTo(4f * u, 6f * u)
                    cubicTo(7f * u, 5f * u, 10f * u, 5.5f * u, 12f * u, 7f * u)
                    cubicTo(14f * u, 5.5f * u, 17f * u, 5f * u, 20f * u, 6f * u)
                    lineTo(20f * u, 18.5f * u)
                    cubicTo(17f * u, 17.5f * u, 14f * u, 18f * u, 12f * u, 19.5f * u)
                    cubicTo(10f * u, 18f * u, 7f * u, 17.5f * u, 4f * u, 18.5f * u)
                    close()
                }
                drawPath(path = book, color = tint, style = Stroke(width = stroke, join = StrokeJoin.Round))
                drawLine(
                    color = tint,
                    start = Offset(12f * u, 7f * u),
                    end = Offset(12f * u, 19.5f * u),
                    strokeWidth = stroke
                )
            }

            ExploreCategoryIcon.MUSIC_NOTE -> {
                drawCircle(
                    color = tint,
                    radius = 3f * u,
                    center = Offset(9f * u, 17f * u),
                    style = Stroke(width = stroke)
                )
                val stem = Path().apply {
                    moveTo(12f * u, 17f * u)
                    lineTo(12f * u, 5f * u)
                    lineTo(18f * u, 6.5f * u)
                }
                drawPath(
                    path = stem,
                    color = tint,
                    style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            ExploreCategoryIcon.PIANO -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(3.5f * u, 5f * u),
                    size = Size(17f * u, 14f * u),
                    cornerRadius = CornerRadius(2.5f * u, 2.5f * u),
                    style = Stroke(width = stroke)
                )
                listOf(9f, 15f).forEach { x ->
                    drawLine(
                        color = tint,
                        start = Offset(x * u, 5f * u),
                        end = Offset(x * u, 19f * u),
                        strokeWidth = stroke * 0.75f
                    )
                }
                listOf(8.5f, 14.5f).forEach { x ->
                    drawLine(
                        color = tint,
                        start = Offset(x * u, 5f * u),
                        end = Offset(x * u, 13f * u),
                        strokeWidth = stroke * 1.4f
                    )
                }
            }

            ExploreCategoryIcon.HEADPHONES -> {
                drawArc(
                    color = tint,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(4.5f * u, 5f * u),
                    size = Size(15f * u, 14f * u),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(4f * u, 12.5f * u),
                    size = Size(3.5f * u, 6.5f * u),
                    cornerRadius = CornerRadius(1.5f * u, 1.5f * u),
                    style = Stroke(width = stroke)
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(16.5f * u, 12.5f * u),
                    size = Size(3.5f * u, 6.5f * u),
                    cornerRadius = CornerRadius(1.5f * u, 1.5f * u),
                    style = Stroke(width = stroke)
                )
            }
        }
    }
}
