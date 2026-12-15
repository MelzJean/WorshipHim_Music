package com.casipong.worshiphim.music.feature.offline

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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.ArrowBackIcon
import com.casipong.worshiphim.music.feature.home.WaveformEmblemIcon
import com.casipong.worshiphim.music.feature.library.FolderOpenIcon

@Composable
fun ConnectionStatusTopBar(
    onBackClick: () -> Unit,
    onOpenLocalFiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) colorScheme.surface.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
    val btnBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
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
                text = "Connection Status",
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface
            )

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(btnBg)
                    .border(1.dp, border, CircleShape)
                    .clickable(onClick = onOpenLocalFiles),
                contentAlignment = Alignment.Center
            ) {
                FolderOpenIcon(tint = colorScheme.primary, size = 18.dp)
            }
        }
        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.30f))
    }
}

@Composable
fun ConnectionModeSwitcher(
    isOfflineMode: Boolean,
    onSelectMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val trackBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.75f) else colorScheme.surfaceContainerLow.copy(alpha = 0.90f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(trackBg)
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f), CircleShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf(true to "Offline Mode", false to "Empty Search").forEach { (offline, label) ->
            val selected = isOfflineMode == offline
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (selected) colorScheme.primary else colorScheme.surface.copy(alpha = 0f))
                    .clickable { onSelectMode(offline) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ConnectionStateCard(
    title: String,
    description: String,
    primaryLabel: String,
    secondaryLabel: String,
    useSecondaryIconAccent: Boolean,
    onPrimaryClick: () -> Unit,
    onSecondaryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.70f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.92f)
    val iconTint = if (useSecondaryIconAccent) colorScheme.secondary else colorScheme.primary
    val iconBg = if (useSecondaryIconAccent) colorScheme.secondaryContainer else colorScheme.primaryContainer

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(iconBg.copy(alpha = 0.25f))
                .border(1.dp, iconTint.copy(alpha = 0.40f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            WaveformEmblemIcon(tint = iconTint, size = 30.dp)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleLarge, color = colorScheme.onSurface, textAlign = TextAlign.Center)
            Text(text = description, style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }

        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(colorScheme.primary)
                    .clickable(onClick = onPrimaryClick)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = primaryLabel, style = MaterialTheme.typography.labelLarge, color = colorScheme.onPrimary)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(colorScheme.background.copy(alpha = 0.70f))
                    .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f), CircleShape)
                    .clickable(onClick = onSecondaryClick)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = secondaryLabel, style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurface)
            }
        }
    }
}

@Composable
fun CachedOfflineSummaryCard(
    onBrowseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.70f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .clickable(onClick = onBrowseClick)
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colorScheme.primaryContainer.copy(alpha = 0.20f))
                    .border(1.dp, colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                FolderOpenIcon(tint = colorScheme.primary, size = 18.dp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = "48 Tracks Cached Offline", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
                Text(text = "1.42 GB • FLAC & Lyrics Ready", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            }
        }
        Text(text = "Browse", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary)
    }
}
