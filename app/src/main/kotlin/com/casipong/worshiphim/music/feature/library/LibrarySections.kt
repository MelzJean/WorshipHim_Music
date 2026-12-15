package com.casipong.worshiphim.music.feature.library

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.LibraryCollectionItem
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.WorshipArtwork
import com.casipong.worshiphim.music.feature.player.HeartIcon

@Composable
fun LibrarySummaryRow(
    onLikedClick: () -> Unit,
    onOfflineClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LibrarySummaryCard(
            title = "Liked Worship",
            subtitle = "Auto-synced",
            countLabel = "48",
            useSecondaryAccent = false,
            onClick = onLikedClick,
            modifier = Modifier.weight(1f)
        ) {
            HeartIcon(filled = true, tint = colorScheme.primary, size = 22.dp)
        }

        LibrarySummaryCard(
            title = "Offline Lossless",
            subtitle = "1.4 GB cached",
            countLabel = "12",
            useSecondaryAccent = true,
            onClick = onOfflineClick,
            modifier = Modifier.weight(1f)
        ) {
            DownloadDoneIcon(tint = colorScheme.secondary, size = 22.dp)
        }
    }
}

@Composable
private fun LibrarySummaryCard(
    title: String,
    subtitle: String,
    countLabel: String,
    useSecondaryAccent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val startColor = if (useSecondaryAccent) {
        colorScheme.secondaryContainer.copy(alpha = if (glass.isDark) 0.30f else 0.55f)
    } else {
        colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.25f else 0.55f)
    }
    val endColor = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.80f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    }
    val countColor = when {
        useSecondaryAccent && glass.isDark -> colorScheme.secondary
        useSecondaryAccent -> colorScheme.onSecondaryContainer
        else -> colorScheme.primary
    }
    val borderColor = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .then(if (!glass.isDark) Modifier.shadow(3.dp, shape) else Modifier)
            .clip(shape)
            .background(Brush.linearGradient(listOf(startColor, endColor)))
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon()
            Text(
                text = countLabel,
                style = MaterialTheme.typography.labelSmall,
                color = countColor
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SavedPlaylistRow(
    item: LibraryCollectionItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.65f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
    }
    val borderColor = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.60f)
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .then(if (!glass.isDark) Modifier.shadow(2.dp, shape) else Modifier)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WorshipArtwork(
            artworkUrl = item.artworkUrl,
            contentDescription = item.title,
            accentColor = Color(item.accentHue),
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(12.dp))
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (item.isDownloaded) {
            DownloadDoneIcon(tint = colorScheme.secondary, size = 18.dp)
        } else {
            ChevronRightIcon(tint = colorScheme.onSurfaceVariant, size = 18.dp)
        }
    }
}

@Composable
fun LibraryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val bg = if (selected) {
        colorScheme.primary
    } else if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.65f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
    }
    val textColor = if (selected) colorScheme.onPrimary else colorScheme.onSurface
    val borderColor = if (selected) {
        colorScheme.primary
    } else {
        colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.60f)
    }

    Box(
        modifier = Modifier
            .then(if (selected) Modifier.shadow(2.dp, CircleShape) else Modifier)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1
        )
    }
}
