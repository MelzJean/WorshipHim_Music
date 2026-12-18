package com.casipong.worshiphim.music.feature.updates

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipUpdateDestination
import com.casipong.worshiphim.music.core.domain.model.WorshipUpdateItem
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.WaveformEmblemIcon
import com.casipong.worshiphim.music.feature.home.WorshipArtwork

@Composable
fun WorshipUpdateCard(
    item: WorshipUpdateItem,
    isUnread: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (item.highlightPrimary) {
        colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.20f else 0.45f)
    } else if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.65f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
    }
    val border = if (item.highlightPrimary) {
        colorScheme.primary.copy(alpha = 0.40f)
    } else {
        colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.60f)
    }
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (!item.avatarUrl.isNullOrBlank()) {
            val artShape = when (item.destination) {
                is WorshipUpdateDestination.PlayTrack,
                WorshipUpdateDestination.OpenLibrary,
                WorshipUpdateDestination.OpenDownloads -> RoundedCornerShape(12.dp)
                WorshipUpdateDestination.OpenTeamLineUp,
                WorshipUpdateDestination.OpenSettingsUpdate -> CircleShape
            }
            WorshipArtwork(
                artworkUrl = item.avatarUrl,
                contentDescription = item.title,
                accentColor = colorScheme.primary,
                modifier = Modifier
                    .size(48.dp)
                    .clip(artShape)
            )
        } else {
            val isSync = item.destination == WorshipUpdateDestination.OpenTeamLineUp ||
                item.destination == WorshipUpdateDestination.OpenDownloads ||
                item.destination == WorshipUpdateDestination.OpenLibrary
            val iconBg = if (isSync) {
                colorScheme.secondaryContainer.copy(alpha = if (glass.isDark) 0.35f else 0.70f)
            } else {
                colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.25f else 0.70f)
            }
            val iconBorder = if (isSync) colorScheme.secondary.copy(alpha = 0.40f) else colorScheme.primary.copy(alpha = 0.40f)
            val iconTint = if (isSync) colorScheme.secondary else colorScheme.primary
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(iconBg)
                    .border(1.dp, iconBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                WaveformEmblemIcon(tint = iconTint, size = 20.dp)
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val badgeColor = when {
                    item.highlightPrimary -> colorScheme.secondary
                    item.destination == WorshipUpdateDestination.OpenTeamLineUp ||
                        item.destination == WorshipUpdateDestination.OpenDownloads ||
                        item.destination == WorshipUpdateDestination.OpenLibrary -> colorScheme.primary
                    else -> colorScheme.onSurfaceVariant
                }
                Text(
                    text = item.badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor
                )
                if (isUnread) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(colorScheme.primary)
                    )
                }
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
