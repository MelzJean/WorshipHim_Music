package com.casipong.worshiphim.music.feature.soaking

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.settings.SettingsSwitchRow
import kotlin.math.roundToInt

@Composable
fun AmbientSanctuaryPadsSection(
    worshipPadLevel: Float,
    eveningRainLevel: Float,
    fadeOutEnabled: Boolean,
    onWorshipPadChange: (Float) -> Unit,
    onEveningRainChange: (Float) -> Unit,
    onFadeOutChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.65f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    val dividerColor = colorScheme.outlineVariant.copy(alpha = 0.25f)
    val shape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Ambient Sanctuary Pads",
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onSurface
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (!glass.isDark) Modifier.shadow(3.dp, shape) else Modifier)
                .clip(shape)
                .background(cardBg)
                .border(1.dp, border, shape)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PadVolumeSlider(
                label = "Warm Worship Pad (Key of G)",
                value = worshipPadLevel,
                accentColor = colorScheme.secondary,
                onValueChange = onWorshipPadChange
            )

            HorizontalDivider(color = dividerColor)

            PadVolumeSlider(
                label = "Soft Evening Rain",
                value = eveningRainLevel,
                accentColor = colorScheme.primary,
                onValueChange = onEveningRainChange
            )

            HorizontalDivider(color = dividerColor)

            SettingsSwitchRow(
                title = "Fade Out Over Last 30s",
                subtitle = "Smoothly lowers volume before sleep",
                checked = fadeOutEnabled,
                onCheckedChange = onFadeOutChange
            )
        }
    }
}

@Composable
private fun PadVolumeSlider(
    label: String,
    value: Float,
    accentColor: Color,
    onValueChange: (Float) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface
            )
            Text(
                text = "${value.roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = accentColor
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = colorScheme.secondary,
                activeTrackColor = accentColor,
                inactiveTrackColor = colorScheme.primary.copy(alpha = 0.20f)
            )
        )
    }
}
