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

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun YearlyLanguagesSection(badges: List<String>, border: Color) {
    val colorScheme = androidx.compose.material3.MaterialTheme.colorScheme
    androidx.compose.foundation.layout.Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
            .background(colorScheme.surfaceContainer.copy(alpha = 0.70f))
            .border(1.dp, border, androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)
    ) {
        androidx.compose.material3.Text(text = "${badges.size} Global Languages Explored", style = androidx.compose.material3.MaterialTheme.typography.labelMedium, color = colorScheme.onSurface)
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
        ) {
            badges.forEachIndexed { idx, label ->
                val pillBg = when (idx) {
                    0 -> colorScheme.primaryContainer.copy(alpha = 0.30f)
                    1 -> colorScheme.secondaryContainer.copy(alpha = 0.35f)
                    else -> colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
                }
                val pillBorder = when (idx) {
                    0 -> colorScheme.primary.copy(alpha = 0.40f)
                    1 -> colorScheme.secondary.copy(alpha = 0.40f)
                    else -> border
                }
                val textColor = when (idx) {
                    0 -> colorScheme.primary
                    1 -> colorScheme.secondary
                    else -> colorScheme.onSurface
                }
                androidx.compose.material3.Text(
                    text = label,
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                    color = textColor,
                    modifier = Modifier
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(pillBg)
                        .border(1.dp, pillBorder, androidx.compose.foundation.shape.CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}
