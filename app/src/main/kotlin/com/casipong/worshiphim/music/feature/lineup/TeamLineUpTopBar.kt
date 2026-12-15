package com.casipong.worshiphim.music.feature.lineup

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.ArrowBackIcon

@Composable
fun TeamLineUpTopBar(
    isSyncing: Boolean,
    onBackClick: () -> Unit,
    onSyncClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) {
        colorScheme.surface.copy(alpha = 0.75f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
    }
    val btnBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.75f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(headerBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(btnBg)
                    .border(1.dp, border, CircleShape)
                    .clickable(onClick = onBackClick),
                contentAlignment = Alignment.Center
            ) {
                ArrowBackIcon(tint = colorScheme.onSurface, size = 18.dp)
            }

            Text(
                text = "Team Line-Up",
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface
            )

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.25f else 0.70f))
                    .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), CircleShape)
                    .clickable(onClick = onSyncClick)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SyncArrowsIcon(tint = colorScheme.primary, size = 14.dp)
                Text(
                    text = if (isSyncing) "Syncing..." else "Synced",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.primary
                )
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.30f else 0.50f)
        )
    }
}

@Composable
private fun SyncArrowsIcon(tint: Color, size: Dp = 14.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val topArc = Path().apply {
            moveTo(6f * u, 9f * u)
            cubicTo(8f * u, 5.5f * u, 13.5f * u, 4.5f * u, 17f * u, 7.5f * u)
            lineTo(19f * u, 9.5f * u)
        }
        val bottomArc = Path().apply {
            moveTo(18f * u, 15f * u)
            cubicTo(16f * u, 18.5f * u, 10.5f * u, 19.5f * u, 7f * u, 16.5f * u)
            lineTo(5f * u, 14.5f * u)
        }
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(topArc, tint, style = stroke)
        drawPath(bottomArc, tint, style = stroke)
    }
}
