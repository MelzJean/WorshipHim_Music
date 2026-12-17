package com.casipong.worshiphim.music.feature.settings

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.WaveformEmblemIcon
import com.casipong.worshiphim.music.feature.library.ChevronRightIcon

@Composable
fun EcosystemAndAboutSections(
    syncChordsEnabled: Boolean,
    exportConfirmed: Boolean,
    importConfirmed: Boolean,
    updateState: SettingsUpdateUiState,
    historyExpanded: Boolean,
    coffeeSupported: Boolean,
    onSyncChordsChange: (Boolean) -> Unit,
    onOpenLocalAudio: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onCheckUpdate: () -> Unit,
    onToggleHistory: () -> Unit,
    onSupportCoffee: () -> Unit,
    onOpenWhatsNew: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val versionTag = "v${BuildConfig.VERSION_NAME.substringBefore("-")}"
    val buildNum = BuildConfig.VERSION_CODE
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val dividerColor = colorScheme.outlineVariant.copy(alpha = 0.25f)
    val btnBg = if (glass.isDark) colorScheme.background.copy(alpha = 0.70f) else colorScheme.surfaceContainerLow

    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        SettingsSectionCard(
            title = "WorshipHim Ecosystem & Local",
            accentColor = colorScheme.primary
        ) {
            SettingsSwitchRow(
                title = "Sync Chords & Line-Up",
                subtitle = "Connect with WorshipHim App",
                checked = syncChordsEnabled,
                onCheckedChange = onSyncChordsChange
            )
            HorizontalDivider(color = dividerColor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenLocalAudio),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("Scan Local Device Audio Folders", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
                    Text("Index offline MP3 & FLAC gospel files", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
                }
                ChevronRightIcon(tint = colorScheme.primary)
            }
            HorizontalDivider(color = dividerColor)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val exportLabel = if (exportConfirmed) "Exported!" else "Export Backup"
                val importLabel = if (importConfirmed) "Restored!" else "Import Backup"
                listOf(
                    Triple(exportLabel, exportConfirmed, onExportBackup),
                    Triple(importLabel, importConfirmed, onImportBackup)
                ).forEach { (label, confirmed, onClick) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (confirmed) colorScheme.primaryContainer.copy(alpha = 0.35f) else btnBg)
                            .border(
                                1.dp,
                                if (confirmed) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.45f),
                                CircleShape
                            )
                            .clickable(onClick = onClick)
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (confirmed) colorScheme.primary else colorScheme.onSurface
                        )
                    }
                }
            }
        }

        SettingsSectionCard(
            title = "Updates, Support & About",
            accentColor = colorScheme.secondary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.15f else 0.65f))
                    .border(1.dp, colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenWhatsNew)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (buildNum <= 1) "Release Highlights" else "What's New",
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(versionTag, style = MaterialTheme.typography.labelSmall, color = colorScheme.primary)
                        ChevronRightIcon(tint = colorScheme.primary, size = 14.dp)
                    }
                }
                Text("• Liquid Glass spatial UI & dynamic album-art refraction", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
                Text("• 15-Band Equalizer with Sanctuary & AutoEQ", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
                Text("• Hi-Res Lossless & live synced lyrics", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
            }

            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAbout),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Check for Update", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
                    Text(updateState.statusText(versionTag, buildNum), style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colorScheme.primary)
                        .clickable(enabled = !updateState.isChecking, onClick = onCheckUpdate)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(updateState.buttonLabel(), style = MaterialTheme.typography.labelSmall, color = colorScheme.onPrimary)
                }
            }

            if (buildNum > 1) {
                HorizontalDivider(color = dividerColor)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onToggleHistory),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Update History", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
                        Text(if (historyExpanded) "Hide" else "Show", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary)
                    }
                    if (historyExpanded) {
                        Text("$versionTag (Dec 2026) — Initial release with Liquid Glass UI, 15-Band EQ, and synced lyrics", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colorScheme.secondaryContainer.copy(alpha = if (glass.isDark) 0.30f else 0.70f))
                    .border(1.dp, colorScheme.secondary.copy(alpha = 0.40f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Buy Me a Coffee", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
                    Text("Support WorshipHim Music", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colorScheme.secondary)
                        .clickable(onClick = onSupportCoffee)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (coffeeSupported) "Thank You!" else "Support",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAbout),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colorScheme.primary.copy(alpha = 0.15f))
                            .border(1.dp, colorScheme.primary.copy(alpha = 0.30f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        WaveformEmblemIcon(tint = colorScheme.primary, size = 18.dp)
                    }
                    Column {
                        Text("About WorshipHim Music", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
                        Text("Gospel & CCM Streaming • $versionTag", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
                    }
                }
                Text("MIT • Privacy", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            }
        }
    }
}
