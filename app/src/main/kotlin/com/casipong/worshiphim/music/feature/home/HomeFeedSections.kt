package com.casipong.worshiphim.music.feature.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.DarkBackground
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.player.LocalInspectTrack

@Composable
fun QuickWorshipPicksSection(
    tracks: List<WorshipTrack>,
    onTrackClick: (WorshipTrack) -> Unit,
    onArtworkFailed: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "Quick Worship Picks",
            style = MaterialTheme.typography.titleLarge,
            color = colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(12.dp))

        val rows = tracks.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { track ->
                        key(track.id) {
                            QuickPickCard(
                                track = track,
                                onClick = { onTrackClick(track) },
                                onArtworkFailed = { onArtworkFailed(track.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPickCard(
    track: WorshipTrack,
    onClick: () -> Unit,
    onArtworkFailed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.65f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.60f)
    val shape = RoundedCornerShape(16.dp)
    val onInspectTrack = LocalInspectTrack.current
    Row(
        modifier = modifier
            .clip(shape)
            .background(cardBg)
            .border(1.dp, border, shape)
            .combinedClickable(onClick = onClick, onLongClick = { onInspectTrack(track) })
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        WorshipArtwork(
            artworkUrl = track.artworkUrl,
            contentDescription = track.title,
            accentColor = Color(track.accentHue),
            contentScale = ContentScale.Crop,
            onLoadFailed = onArtworkFailed,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
        )

        Text(
            text = track.title,
            style = MaterialTheme.typography.labelLarge,
            color = colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun WorshipCarouselSection(
    title: String,
    tracks: List<WorshipTrack>,
    onSeeAllClick: () -> Unit,
    onTrackClick: (WorshipTrack) -> Unit,
    onArtworkFailed: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface
            )

            Text(
                text = "See all",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSeeAllClick)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = tracks,
                key = { it.id },
                contentType = { "carousel_card" }
            ) { track ->
                WorshipCarouselCard(
                    track = track,
                    onClick = { onTrackClick(track) },
                    onArtworkFailed = { onArtworkFailed(track.id) }
                )
            }
        }
    }
}

@Composable
private fun WorshipCarouselCard(
    track: WorshipTrack,
    onClick: () -> Unit,
    onArtworkFailed: () -> Unit = {}
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalLiquidGlassColors.current.isDark
    val onInspectTrack = LocalInspectTrack.current

    Column(
        modifier = Modifier
            .width(160.dp)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = { onInspectTrack(track) }),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .shadow(if (isDark) 8.dp else 4.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
        ) {
            WorshipArtwork(
                artworkUrl = track.artworkUrl,
                contentDescription = "${track.title} album cover",
                accentColor = Color(track.accentHue),
                onLoadFailed = onArtworkFailed,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isDark) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    DarkBackground.copy(alpha = 0.70f)
                                )
                            )
                        )
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = track.title, style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = track.artist, style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 2.dp))
        }
    }
}
