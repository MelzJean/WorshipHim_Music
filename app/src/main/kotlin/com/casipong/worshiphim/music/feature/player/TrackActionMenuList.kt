package com.casipong.worshiphim.music.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.library.ChevronRightIcon

@Composable
internal fun TrackActionMenuList(
    artistName: String,
    languageTag: String,
    keyBadge: String,
    onDetails: () -> Unit,
    onChords: () -> Unit,
    onLyrics: () -> Unit,
    onMinistry: () -> Unit,
    onShare: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
    else colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
    val cardBorder = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.55f)
    val dividerColor = colorScheme.outlineVariant.copy(alpha = 0.30f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(18.dp))
    ) {
        MenuRow(
            title = "Song Details & Audio Specs",
            subtitle = "Bitrate, credits & devotional story",
            onClick = onDetails,
            leading = { InfoCircleIcon(tint = colorScheme.secondary, size = 20.dp) }
        )
        HorizontalDivider(color = dividerColor, thickness = 1.dp)
        MenuRow(
            title = "View Chords & Transpose",
            onClick = onChords,
            leading = { GenreTagIcon(tint = colorScheme.primary, size = 20.dp) },
            trailingBadge = keyBadge
        )
        HorizontalDivider(color = dividerColor, thickness = 1.dp)
        MenuRow(
            title = "Open Live Synced Lyrics",
            onClick = onLyrics,
            leading = { CreditsBookIcon(tint = colorScheme.primary, size = 20.dp) },
            trailingBadge = languageTag
        )
        HorizontalDivider(color = dividerColor, thickness = 1.dp)
        MenuRow(
            title = "Go to Ministry • ${artistName.ifBlank { "Worship Artist" }}",
            onClick = onMinistry,
            leading = { PersonArtistIcon(tint = colorScheme.onSurfaceVariant, size = 20.dp) }
        )
        HorizontalDivider(color = dividerColor, thickness = 1.dp)
        MenuRow(
            title = "Share Song or Lyric Card",
            onClick = onShare,
            leading = { ShareGlyphIcon(tint = colorScheme.secondary, size = 20.dp) }
        )
    }
}

@Composable
private fun MenuRow(
    title: String,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    subtitle: String? = null,
    trailingBadge: String? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        leading()
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailingBadge != null) {
            Text(
                text = trailingBadge,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = colorScheme.primary,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colorScheme.primaryContainer.copy(alpha = 0.25f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        } else {
            ChevronRightIcon(tint = colorScheme.onSurfaceVariant, size = 16.dp)
        }
    }
}
