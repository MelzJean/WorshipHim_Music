package com.casipong.worshiphim.music.feature.eq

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.player.ChevronDownIcon
import com.casipong.worshiphim.music.feature.player.GraphicEqIcon

@Composable
fun SpatialFeatureCardsRow(
    spatialStageLabel: String,
    bassBoostLabel: String,
    onSpatialStageClick: () -> Unit,
    onBassBoostClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SpatialFeatureCard(
            title = "Spatial Stage",
            subtitle = "Cathedral hall depth",
            badge = spatialStageLabel,
            accentColor = colorScheme.primary,
            onClick = onSpatialStageClick,
            modifier = Modifier.weight(1f)
        ) {
            SpatialAudioIcon(tint = colorScheme.primary)
        }

        SpatialFeatureCard(
            title = "Warmth & Bass",
            subtitle = "Rich sub-bass lift",
            badge = bassBoostLabel,
            accentColor = colorScheme.secondary,
            onClick = onBassBoostClick,
            modifier = Modifier.weight(1f)
        ) {
            GraphicEqIcon(tint = colorScheme.secondary, size = 20.dp)
        }
    }
}

@Composable
private fun SpatialFeatureCard(
    title: String,
    subtitle: String,
    badge: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.65f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
    }
    val borderColor = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .then(if (!glass.isDark) Modifier.shadow(3.dp, shape) else Modifier)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon()
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = colorScheme.onSurface
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SpatialAudioIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.9.dp.toPx()
        drawCircle(color = tint, radius = 3.2f * u, center = Offset(9f * u, 9.5f * u), style = Stroke(stroke))
        drawLine(tint, Offset(4f * u, 19f * u), Offset(14f * u, 19f * u), stroke, StrokeCap.Round)
        drawArc(
            color = tint,
            startAngle = -45f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(13f * u, 5f * u),
            size = Size(6f * u, 9f * u),
            style = Stroke(stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = tint,
            startAngle = -50f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(15.5f * u, 2.5f * u),
            size = Size(7f * u, 14f * u),
            style = Stroke(stroke, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun EqTopBar(
    isEqEnabled: Boolean,
    onToggleEnabled: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) {
        colorScheme.surface.copy(alpha = 0.65f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.80f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBg)
            .statusBarsPadding()
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.70f)
                        else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
                    )
                    .border(
                        1.dp,
                        colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f),
                        CircleShape
                    )
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                ChevronDownIcon(tint = colorScheme.onSurface, size = 18.dp)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "15-Band EQ",
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface
                )
                Text(
                    text = "Lossless • 48kHz",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.secondary
                )
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isEqEnabled) colorScheme.primary else colorScheme.surfaceContainerHighest)
                    .clickable(onClick = onToggleEnabled)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isEqEnabled) "ON" else "OFF",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isEqEnabled) colorScheme.onPrimary else colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.30f else 0.50f)
        )
    }
}
