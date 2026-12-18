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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.library.ChevronRightIcon

@Composable
internal fun EcosystemSectionCard(
    syncChordsEnabled: Boolean,
    exportConfirmed: Boolean,
    importConfirmed: Boolean,
    onSyncChordsChange: (Boolean) -> Unit,
    onOpenLocalAudio: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val dividerColor = colorScheme.outlineVariant.copy(alpha = 0.25f)
    val btnBg = if (glass.isDark) colorScheme.background.copy(alpha = 0.70f) else colorScheme.surfaceContainerLow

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
}
