package com.casipong.worshiphim.music.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.SettingsCatalog
import com.casipong.worshiphim.music.feature.library.ChevronRightIcon
import java.util.Locale

@Composable
fun PlaybackDspSection(
    crossfadeSeconds: Float,
    gaplessEnabled: Boolean,
    loudnessNorm: Boolean,
    uniformVolume: Boolean,
    usbDacBitPerfect: Boolean,
    keepScreenOnLyrics: Boolean,
    dynamicLockscreenWallpaper: Boolean,
    sleepTimerIndex: Int,
    equalizerPresetLabel: String,
    onCrossfadeChange: (Float) -> Unit,
    onGaplessChange: (Boolean) -> Unit,
    onLoudnessChange: (Boolean) -> Unit,
    onUniformVolumeChange: (Boolean) -> Unit,
    onUsbDacChange: (Boolean) -> Unit,
    onKeepScreenChange: (Boolean) -> Unit,
    onDynamicLockscreenWallpaperChange: (Boolean) -> Unit,
    onSleepTimerSelect: (Int) -> Unit,
    onOpenEqualizer: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val dividerColor = colorScheme.outlineVariant.copy(alpha = 0.25f)

    SettingsSectionCard(
        title = "Playback, DSP & Worship",
        accentColor = colorScheme.secondary
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Crossfade Duration", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
                Text(
                    text = String.format(Locale.US, "%.1fs", crossfadeSeconds),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.primary
                )
            }
            Slider(
                value = crossfadeSeconds,
                onValueChange = onCrossfadeChange,
                valueRange = 0f..12f,
                colors = SliderDefaults.colors(
                    thumbColor = colorScheme.primary,
                    activeTrackColor = colorScheme.primary,
                    inactiveTrackColor = colorScheme.surfaceContainerHighest
                )
            )
        }

        SettingsSwitchRow("Gapless Worship Transitions", gaplessEnabled, onGaplessChange)
        HorizontalDivider(color = dividerColor)
        SettingsSwitchRow(
            title = "Loudness Normalization",
            subtitle = "ReplayGain for hymns & live anthems",
            checked = loudnessNorm,
            onCheckedChange = onLoudnessChange
        )
        HorizontalDivider(color = dividerColor)
        SettingsSwitchRow(
            title = "Uniform Volume",
            subtitle = if (uniformVolume) "All tracks play at the same loudness" else "Dynamic loudness based on album",
            checked = uniformVolume,
            onCheckedChange = onUniformVolumeChange
        )
        HorizontalDivider(color = dividerColor)
        SettingsSwitchRow(
            title = "Spatial Audio / USB DAC Bit-Perfect",
            subtitle = "Direct hardware output bypass",
            checked = usbDacBitPerfect,
            onCheckedChange = onUsbDacChange
        )
        HorizontalDivider(color = dividerColor)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenEqualizer),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("15-Band Equalizer", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
                Text("Preset: $equalizerPresetLabel", style = MaterialTheme.typography.labelMedium, color = colorScheme.secondary)
            }
            ChevronRightIcon(tint = colorScheme.onSurfaceVariant)
        }

        HorizontalDivider(color = dividerColor)
        SettingsSwitchRow("Keep Screen On During Lyrics", keepScreenOnLyrics, onKeepScreenChange)
        HorizontalDivider(color = dividerColor)
        SettingsSwitchRow(
            title = "Full-Bleed Lockscreen Wallpaper",
            subtitle = "Fill the lockscreen edge-to-edge with album art while playing",
            checked = dynamicLockscreenWallpaper,
            onCheckedChange = onDynamicLockscreenWallpaperChange
        )
        HorizontalDivider(color = dividerColor)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sleep Timer", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
            SettingsSegmentedRow(
                label = "",
                options = SettingsCatalog.sleepTimers,
                selectedIndex = sleepTimerIndex,
                onSelect = onSleepTimerSelect
            )
        }
    }
}
