package com.casipong.worshiphim.music.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.AccentPaletteOption
import com.casipong.worshiphim.music.core.domain.model.RefractionIntensity
import com.casipong.worshiphim.music.core.domain.model.SettingsCatalog
import com.casipong.worshiphim.music.core.domain.model.ThemeModeOption
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.core.ui.theme.accentPalettePreviewDots

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceSettingsSection(
    themeMode: ThemeModeOption,
    refraction: RefractionIntensity,
    ambientGlowEnabled: Boolean,
    palette: AccentPaletteOption,
    onThemeModeChange: (ThemeModeOption) -> Unit,
    onRefractionChange: (RefractionIntensity) -> Unit,
    onAmbientGlowChange: (Boolean) -> Unit,
    onPaletteChange: (AccentPaletteOption) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val dividerColor = colorScheme.outlineVariant.copy(alpha = 0.25f)

    SettingsSectionCard(
        title = "Appearance & Liquid Glass",
        accentColor = colorScheme.primary
    ) {
        SettingsSegmentedRow(
            label = "Theme Mode",
            options = ThemeModeOption.entries.map { it.label },
            selectedIndex = ThemeModeOption.entries.indexOf(themeMode),
            onSelect = { onThemeModeChange(ThemeModeOption.entries[it]) }
        )

        SettingsSegmentedRow(
            label = "Glass Refraction Intensity",
            options = RefractionIntensity.entries.map { it.label },
            selectedIndex = RefractionIntensity.entries.indexOf(refraction),
            onSelect = { onRefractionChange(RefractionIntensity.entries[it]) }
        )

        HorizontalDivider(color = dividerColor)

        SettingsSwitchRow(
            title = "Dynamic Album-Art Ambient Glow",
            subtitle = "Real-time color extraction behind glass",
            checked = ambientGlowEnabled,
            onCheckedChange = onAmbientGlowChange
        )

        HorizontalDivider(color = dividerColor)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Accent Palette",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 3
            ) {
                AccentPaletteOption.entries.forEach { option ->
                    val selected = option == palette
                    val dots = accentPalettePreviewDots(option, colorScheme.primary, colorScheme.secondary, colorScheme.outline)
                    val bg = if (selected) {
                        colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.25f else 0.70f)
                    } else if (glass.isDark) {
                        colorScheme.background.copy(alpha = 0.50f)
                    } else {
                        colorScheme.surfaceContainerLow
                    }
                    val border = if (selected) {
                        colorScheme.primary.copy(alpha = 0.50f)
                    } else {
                        colorScheme.outlineVariant.copy(alpha = 0.35f)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(bg)
                            .border(1.dp, border, RoundedCornerShape(14.dp))
                            .clickable { onPaletteChange(option) }
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.size(14.dp).clip(CircleShape).background(dots.first))
                            Box(Modifier.size(14.dp).clip(CircleShape).background(dots.second))
                        }
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StreamingQualitySection(
    wifiIndex: Int,
    cellIndex: Int,
    autoAdjustSignal: Boolean,
    onWifiSelect: (Int) -> Unit,
    onCellSelect: (Int) -> Unit,
    onAutoAdjustChange: (Boolean) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val dividerColor = colorScheme.outlineVariant.copy(alpha = 0.25f)

    SettingsSectionCard(
        title = "Streaming Audio Quality",
        accentColor = colorScheme.secondary
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Wi-Fi Streaming", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
                Text("24-bit / 192kHz", style = MaterialTheme.typography.labelSmall, color = colorScheme.secondary)
            }
            SettingsPillGroup(
                options = SettingsCatalog.wifiQualities,
                selectedIndex = wifiIndex,
                onSelect = onWifiSelect
            )
        }

        HorizontalDivider(color = dividerColor)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Mobile Data Streaming", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
                Text("160 kbps", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary)
            }
            SettingsPillGroup(
                options = SettingsCatalog.cellQualities,
                selectedIndex = cellIndex,
                onSelect = onCellSelect
            )
        }

        HorizontalDivider(color = dividerColor)

        SettingsSwitchRow(
            title = "Auto-Adjust on Weak Signal",
            subtitle = "Prevent buffering during live worship",
            checked = autoAdjustSignal,
            onCheckedChange = onAutoAdjustChange
        )
    }
}
