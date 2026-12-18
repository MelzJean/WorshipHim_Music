package com.casipong.worshiphim.music.feature.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.core.ui.theme.trueLiquidGlassPill
import com.casipong.worshiphim.music.feature.home.HomeSeason
import com.casipong.worshiphim.music.feature.home.seasonalNavEffect
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.rememberLiquidState

@Composable
fun PlayerBottomDock(
    onEqClick: () -> Unit,
    onLyricsClick: () -> Unit,
    onQueueClick: () -> Unit,
    onOutputClick: () -> Unit,
    modifier: Modifier = Modifier,
    liquidState: LiquidState = rememberLiquidState()
) {
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val season = remember { HomeSeason.current() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .trueLiquidGlassPill(liquidState, shape = RectangleShape)
            .seasonalNavEffect(season = season, glass = glass, colorScheme = colorScheme, drawStandardBorder = false, isEdgeToEdge = true)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DockActionItem(
            label = "Equalizer",
            tint = colorScheme.secondary,
            onClick = onEqClick,
            modifier = Modifier.weight(1f)
        ) { TuneEqIcon(tint = colorScheme.secondary) }

        DockActionItem(
            label = "Lyrics",
            tint = colorScheme.onSurface,
            onClick = onLyricsClick,
            modifier = Modifier.weight(1f)
        ) { LyricsIcon(tint = colorScheme.onSurface) }

        DockActionItem(
            label = "Queue",
            tint = colorScheme.onSurfaceVariant,
            onClick = onQueueClick,
            modifier = Modifier.weight(1f)
        ) { QueueMusicIcon(tint = colorScheme.onSurfaceVariant) }

        DockActionItem(
            label = "Output",
            tint = colorScheme.onSurfaceVariant,
            onClick = onOutputClick,
            modifier = Modifier.weight(1f)
        ) { SpeakerOutputIcon(tint = colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun DockActionItem(
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        icon()
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TuneEqIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.8.dp.toPx()
        listOf(6f, 12f, 18f).forEachIndexed { index, y ->
            drawLine(tint, Offset(4f * u, y * u), Offset(20f * u, y * u), stroke, StrokeCap.Round)
            val knobX = when (index) {
                0 -> 14f
                1 -> 9f
                else -> 16f
            }
            drawCircle(tint, radius = 2f * u, center = Offset(knobX * u, y * u))
        }
    }
}

@Composable
private fun LyricsIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.8.dp.toPx()
        listOf(6f to 16f, 10.5f to 20f, 15f to 14f).forEach { (y, endX) ->
            drawLine(tint, Offset(4f * u, y * u), Offset(endX * u, y * u), stroke, StrokeCap.Round)
        }
        drawCircle(tint, radius = 2.2f * u, center = Offset(17.5f * u, 17.5f * u))
    }
}

@Composable
private fun QueueMusicIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.8.dp.toPx()
        listOf(7f, 11.5f, 16f).forEach { y ->
            drawLine(tint, Offset(4f * u, y * u), Offset(14f * u, y * u), stroke, StrokeCap.Round)
        }
        val play = Path().apply {
            moveTo(16.5f * u, 12.5f * u)
            lineTo(20.5f * u, 15f * u)
            lineTo(16.5f * u, 17.5f * u)
            close()
        }
        drawPath(play, color = tint)
    }
}

@Composable
private fun SpeakerOutputIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(6f * u, 4f * u),
            size = androidx.compose.ui.geometry.Size(12f * u, 16f * u),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5f * u),
            style = stroke
        )
        drawCircle(tint, radius = 2.8f * u, center = Offset(12f * u, 14f * u), style = stroke)
        drawCircle(tint, radius = 1f * u, center = Offset(12f * u, 8f * u))
    }
}

@Composable
fun ShareGlyphIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.8.dp.toPx()
        drawLine(tint, Offset(12f * u, 14f * u), Offset(12f * u, 4.5f * u), stroke, StrokeCap.Round)
        val arrow = Path().apply {
            moveTo(8.5f * u, 8f * u)
            lineTo(12f * u, 4.5f * u)
            lineTo(15.5f * u, 8f * u)
        }
        drawPath(arrow, tint, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val tray = Path().apply {
            moveTo(5f * u, 13f * u)
            lineTo(5f * u, 19.5f * u)
            lineTo(19f * u, 19.5f * u)
            lineTo(19f * u, 13f * u)
        }
        drawPath(tray, tint, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
