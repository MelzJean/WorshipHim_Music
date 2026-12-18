package com.casipong.worshiphim.music.feature.settings

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.SettingsCatalog
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors

@Composable
fun DownloadsStorageSection(
    dlQualityIndex: Int,
    downloadDirLabel: String,
    cacheBytes: Long,
    downloadedBytes: Long,
    wifiOnlyDl: Boolean,
    autoDlLiked: Boolean,
    autoDlLyrics: Boolean,
    hideShortAudioUnder60s: Boolean,
    onDlQualitySelect: (Int) -> Unit,
    onPickFolder: () -> Unit,
    onClearCache: () -> Unit,
    onRemoveAllDownloads: () -> Unit,
    onOpenDownloadsQueue: () -> Unit = {},
    onWifiOnlyChange: (Boolean) -> Unit,
    onAutoDlLikedChange: (Boolean) -> Unit,
    onAutoDlLyricsChange: (Boolean) -> Unit,
    onHideShortAudioChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val dividerColor = colorScheme.outlineVariant.copy(alpha = 0.25f)
    val boxBg = if (glass.isDark) colorScheme.background.copy(alpha = 0.60f) else colorScheme.surfaceContainerLow
    val formattedCache = Formatter.formatShortFileSize(context, cacheBytes)
    val formattedDownloads = Formatter.formatShortFileSize(context, downloadedBytes)

    SettingsSectionCard(
        title = "Offline Downloads & Storage",
        accentColor = colorScheme.primary
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Download Audio Quality", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
            SettingsPillGroup(
                options = SettingsCatalog.downloadQualities,
                selectedIndex = dlQualityIndex,
                onSelect = onDlQualitySelect
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(boxBg)
                .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.40f), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Download Directory", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainer)
                        .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.50f), CircleShape)
                        .clickable(onClick = onPickFolder)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text("Change Folder", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary)
                }
            }
            Text(
                text = downloadDirLabel,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        SettingsSwitchRow("Hide Audio Under 60 Seconds", hideShortAudioUnder60s, onHideShortAudioChange)
        HorizontalDivider(color = dividerColor)
        Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDownloadsQueue).padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Downloads Queue", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
                Text("View active, paused & completed offline tracks", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            }
            Text("Open", style = MaterialTheme.typography.labelLarge, color = colorScheme.primary)
        }
        HorizontalDivider(color = dividerColor)
        SettingsSwitchRow("Download over Wi-Fi Only", wifiOnlyDl, onWifiOnlyChange)
        HorizontalDivider(color = dividerColor)
        Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDownloadsQueue).padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Downloads Queue", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
                Text("View active, paused & completed offline tracks", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            }
            Text("Open", style = MaterialTheme.typography.labelLarge, color = colorScheme.primary)
        }
        HorizontalDivider(color = dividerColor)
        SettingsSwitchRow("Auto-Download Liked Worship Songs", autoDlLiked, onAutoDlLikedChange)
        HorizontalDivider(color = dividerColor)
        Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDownloadsQueue).padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Downloads Queue", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
                Text("View active, paused & completed offline tracks", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            }
            Text("Open", style = MaterialTheme.typography.labelLarge, color = colorScheme.primary)
        }
        HorizontalDivider(color = dividerColor)
        SettingsSwitchRow("Download Synced Lyrics (.lrc) Auto", autoDlLyrics, onAutoDlLyricsChange)
        HorizontalDivider(color = dividerColor)
        Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDownloadsQueue).padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Downloads Queue", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
                Text("View active, paused & completed offline tracks", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            }
            Text("Open", style = MaterialTheme.typography.labelLarge, color = colorScheme.primary)
        }
        HorizontalDivider(color = dividerColor)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Offline & Cache Storage", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
                    Text(
                        "Offline: $formattedDownloads • Cache: $formattedCache",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.secondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colorScheme.surfaceContainer)
                            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.50f), CircleShape)
                            .clickable(onClick = onClearCache)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Clear Cache", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colorScheme.surfaceContainer)
                            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.50f), CircleShape)
                            .clickable(onClick = onRemoveAllDownloads)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Remove All", style = MaterialTheme.typography.labelSmall, color = colorScheme.error)
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerHighest)
            ) {
                Box(Modifier.fillMaxWidth(0.35f).fillMaxHeight().background(colorScheme.primary))
                Box(Modifier.fillMaxWidth(0.15f).fillMaxHeight().background(colorScheme.secondary))
            }
        }
    }
}
