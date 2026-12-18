package com.casipong.worshiphim.music.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.LibraryCollectionItem
import com.casipong.worshiphim.music.core.domain.model.SearchSongMatch
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.ui.theme.DarkOnSecondary
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.VerifiedBadgeIcon
import com.casipong.worshiphim.music.feature.home.PlayPauseGlyph
import com.casipong.worshiphim.music.feature.home.SearchGlyphIcon
import com.casipong.worshiphim.music.feature.home.WorshipArtwork
import com.casipong.worshiphim.music.feature.library.ChevronRightIcon

@Composable
fun TopResultCard(
    ministry: WorshipMinistry,
    onMinistryClick: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val startColor = colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.30f else 0.55f)
    val endColor = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.80f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.50f else 0.60f)
    val shape = RoundedCornerShape(24.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(if (glass.isDark) 10.dp else 4.dp, shape)
            .clip(shape)
            .background(Brush.linearGradient(listOf(startColor, endColor)))
            .border(1.dp, border, shape)
            .clickable(onClick = onMinistryClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(colorScheme.primary)
                    .padding(2.dp)
            ) {
                WorshipArtwork(
                    artworkUrl = ministry.avatarUrl,
                    contentDescription = ministry.name,
                    accentColor = Color(ministry.accentHue),
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = ministry.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    VerifiedBadgeIcon(
                        tint = colorScheme.secondary,
                        checkTint = if (glass.isDark) DarkOnSecondary else Color.White,
                        size = 16.dp
                    )
                }
                Text(
                    text = "Worship Ministry • 1.8M listeners",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(
            modifier = Modifier
                .size(44.dp)
                .shadow(6.dp, CircleShape)
                .clip(CircleShape)
                .background(colorScheme.primary)
                .clickable(onClick = onPlayClick),
            contentAlignment = Alignment.Center
        ) {
            PlayPauseGlyph(isPlaying = false, tint = colorScheme.onPrimary, size = 20.dp)
        }
    }
}

@Composable
fun SearchSongRow(
    match: SearchSongMatch,
    onClick: () -> Unit,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    SearchTrackRow(
        track = match.track,
        durationLabel = match.durationLabel,
        onClick = onClick,
        onMoreClick = onMoreClick,
        modifier = modifier
    )
}

@Composable
fun SearchPlaylistRow(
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
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.60f)
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .then(if (!glass.isDark) Modifier.shadow(2.dp, shape) else Modifier)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, border, shape)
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
        Column(modifier = Modifier.weight(1f)) {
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
        ChevronRightIcon(tint = colorScheme.onSurfaceVariant)
    }
}

@Composable
fun RecentSearchesSection(
    searches: List<String>,
    onSelectQuery: (String) -> Unit,
    onRemoveQuery: (String) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val rowBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.55f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.35f else 0.55f)
    val shape = RoundedCornerShape(14.dp)

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Recent Searches", style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
            Text(
                text = "Clear",
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.primary,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClearAll).padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        searches.forEach { term ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(shape).background(rowBg).border(1.dp, border, shape)
                    .clickable { onSelectQuery(term) }.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SearchGlyphIcon(tint = colorScheme.onSurfaceVariant, size = 16.dp)
                Text(term, style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                CloseGlyphIcon(tint = colorScheme.onSurfaceVariant, size = 16.dp, modifier = Modifier.clickable { onRemoveQuery(term) })
            }
        }
    }
}
