package com.casipong.worshiphim.music.feature.player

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.casipong.worshiphim.music.core.domain.model.AudioOutputDevice
import com.casipong.worshiphim.music.core.domain.model.OutputDeviceKind
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.AnimatedEqualizerBars
import com.casipong.worshiphim.music.feature.library.ChevronRightIcon

@Composable
fun ActiveOutputDeviceCard(
    device: AudioOutputDevice,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    val gradient = Brush.linearGradient(
        listOf(
            colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.25f else 0.55f),
            colorScheme.surfaceContainer.copy(alpha = if (glass.isDark) 0.80f else 0.92f)
        )
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(if (glass.isDark) 12.dp else 4.dp, shape)
            .clip(shape)
            .background(gradient)
            .border(1.dp, colorScheme.primary.copy(alpha = 0.45f), shape)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                DeviceKindIcon(
                    kind = device.kind,
                    tint = colorScheme.onPrimary,
                    size = 22.dp
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "PLAYING ON",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = colorScheme.secondary
                )
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = device.activeSpec,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = colorScheme.primary
                )
            }
        }

        AnimatedEqualizerBars(isPlaying = isPlaying)
    }
}

@Composable
fun OutputDeviceRow(
    device: AudioOutputDevice,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.65f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
    }
    val border = if (isActive) {
        colorScheme.primary.copy(alpha = 0.55f)
    } else {
        colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.60f)
    }
    val shape = RoundedCornerShape(16.dp)
    val iconTint = when (device.kind) {
        OutputDeviceKind.SANCTUARY_SOUNDBOARD -> colorScheme.secondary
        OutputDeviceKind.HEADPHONES, OutputDeviceKind.USB_DAC -> colorScheme.primary
        else -> colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardBg)
            .border(1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DeviceKindIcon(kind = device.kind, tint = iconTint, size = 22.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = device.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        ChevronRightIcon(tint = colorScheme.onSurfaceVariant, size = 18.dp)
    }
}

@Composable
private fun DeviceKindIcon(kind: OutputDeviceKind, tint: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
        when (kind) {
            OutputDeviceKind.USB_DAC, OutputDeviceKind.PHONE_SPEAKER -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(7f * u, 3.5f * u),
                    size = Size(10f * u, 17f * u),
                    cornerRadius = CornerRadius(2.5f * u),
                    style = stroke
                )
                drawCircle(tint, radius = 1f * u, center = Offset(12f * u, 17.5f * u))
            }
            OutputDeviceKind.HEADPHONES -> {
                drawArc(
                    color = tint,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(5f * u, 5f * u),
                    size = Size(14f * u, 14f * u),
                    style = stroke
                )
                drawRoundRect(tint, Offset(4f * u, 13f * u), Size(3.5f * u, 6f * u), CornerRadius(1.5f * u))
                drawRoundRect(tint, Offset(16.5f * u, 13f * u), Size(3.5f * u, 6f * u), CornerRadius(1.5f * u))
            }
            OutputDeviceKind.SANCTUARY_SOUNDBOARD, OutputDeviceKind.CAST_SPEAKER -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(4f * u, 5f * u),
                    size = Size(16f * u, 14f * u),
                    cornerRadius = CornerRadius(2.5f * u),
                    style = stroke
                )
                drawCircle(tint, radius = 3f * u, center = Offset(12f * u, 13f * u), style = stroke)
            }
        }
    }
}
