package com.casipong.worshiphim.music.feature.updates

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import com.casipong.worshiphim.music.core.domain.model.ReleaseArchiveCategory
import com.casipong.worshiphim.music.core.domain.model.ReleaseArchiveEntry
import com.casipong.worshiphim.music.core.domain.model.ReleaseHighlightIcon
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.ArrowBackIcon

@Composable
internal fun UpdateHistoryTopBar(versionBadge: String, onBackClick: () -> Unit) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) colorScheme.surface.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
    val btnBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Column(modifier = Modifier.fillMaxWidth().background(headerBg).statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(btnBg).border(1.dp, border, CircleShape).clickable(onClick = onBackClick),
                contentAlignment = Alignment.Center
            ) { ArrowBackIcon(tint = colorScheme.onSurface, size = 18.dp) }
            Text("Update History", style = MaterialTheme.typography.titleLarge, color = colorScheme.onSurface)
            Box(
                modifier = Modifier.clip(CircleShape).background(colorScheme.secondaryContainer.copy(alpha = 0.30f))
                    .border(1.dp, colorScheme.secondary.copy(alpha = 0.40f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp)
            ) { Text(versionBadge, style = MaterialTheme.typography.labelSmall, color = colorScheme.secondary) }
        }
        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.30f))
    }
}

@Composable
internal fun InstalledVersionSummaryCard(
    versionTag: String,
    buildCode: Int,
    releaseCount: Int,
    onViewHighlightsClick: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.92f)

    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(cardBg)
            .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), RoundedCornerShape(24.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                    .background(colorScheme.primaryContainer.copy(alpha = 0.25f))
                    .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) { DynamicReleaseIcon(ReleaseHighlightIcon.NEW_RELEASES, colorScheme.primary, size = 20.dp) }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("WorshipHim Music", style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
                    Box(
                        modifier = Modifier.clip(CircleShape).background(colorScheme.secondaryContainer.copy(alpha = 0.35f))
                            .border(1.dp, colorScheme.secondary.copy(alpha = 0.35f), CircleShape).padding(horizontal = 8.dp, vertical = 2.dp)
                    ) { Text("Current", style = MaterialTheme.typography.labelSmall, color = colorScheme.secondary) }
                }
                Text("$versionTag • Build $buildCode", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            }
        }
        Text(
            "You are up to date with the latest WorshipHim audio, synced lyrics, and worship ministry tools.",
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant
        )
        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.25f))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier.clip(CircleShape).clickable(onClick = onViewHighlightsClick).padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DynamicReleaseIcon(ReleaseHighlightIcon.SPARKLE, colorScheme.primary, size = 15.dp)
                Text("View Release Highlights", style = MaterialTheme.typography.labelLarge, color = colorScheme.primary)
            }
            Text("$releaseCount Releases", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun ArchiveFilterRow(selected: ReleaseArchiveCategory, onSelect: (ReleaseArchiveCategory) -> Unit) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    LazyRow(contentPadding = PaddingValues(horizontal = 0.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ReleaseArchiveCategory.entries, key = { it.name }) { category ->
            val isSelected = category == selected
            Box(
                modifier = Modifier.clip(CircleShape)
                    .background(if (isSelected) colorScheme.primary else colorScheme.surfaceContainer.copy(alpha = if (glass.isDark) 0.75f else 0.90f))
                    .then(if (isSelected) Modifier else Modifier.border(1.dp, border, CircleShape))
                    .clickable { onSelect(category) }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(category.label, style = MaterialTheme.typography.labelMedium, color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun ReleaseArchiveCard(entry: ReleaseArchiveEntry, expanded: Boolean, onToggle: () -> Unit) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    val border = if (entry.isCurrent) colorScheme.primary.copy(alpha = 0.35f) else colorScheme.outlineVariant.copy(alpha = 0.45f)

    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(cardBg).border(1.dp, border, RoundedCornerShape(24.dp))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.clip(CircleShape).background(colorScheme.primaryContainer.copy(alpha = 0.25f))
                            .border(1.dp, colorScheme.primary.copy(alpha = 0.35f), CircleShape).padding(horizontal = 8.dp, vertical = 2.dp)
                    ) { Text(entry.versionTag, style = MaterialTheme.typography.labelSmall, color = colorScheme.primary) }
                    Text(entry.buildLabel, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                    Text(entry.dateLabel, style = MaterialTheme.typography.labelSmall, color = if (entry.isCurrent) colorScheme.secondary else colorScheme.onSurfaceVariant)
                }
                Text(entry.title, style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
            }
            Text(if (expanded) "Hide" else "Show", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary)
        }

        if (expanded) {
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.25f))
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                entry.highlights.forEach { item ->
                    val tint = if (item.useSecondaryAccent) colorScheme.secondary else colorScheme.primary
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Box(modifier = Modifier.padding(top = 2.dp)) {
                            DynamicReleaseIcon(icon = item.icon, tint = tint, size = 16.dp)
                        }
                        Text("${item.title}: ${item.description}", style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
