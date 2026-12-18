package com.casipong.worshiphim.music.feature.explore

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.ExplorePlaylistItem
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.WorshipArtwork
import com.casipong.worshiphim.music.feature.player.LocalInspectTrack

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NewWorshipReleasesSection(
    tracks: List<WorshipTrack>,
    onTrackClick: (WorshipTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tracks.isEmpty()) return
    val onInspectTrack = LocalInspectTrack.current
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "New Worship Releases",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items = tracks, key = { it.id }) { track ->
                Column(
                    modifier = Modifier.width(144.dp).combinedClickable(onClick = { onTrackClick(track) }, onLongClick = { onInspectTrack(track) }),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    ) {
                        WorshipArtwork(
                            artworkUrl = track.artworkUrl,
                            contentDescription = track.title,
                            accentColor = Color(track.accentHue),
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable { onTrackClick(track) },
                            contentAlignment = Alignment.Center
                        ) {
                            val onPrimary = MaterialTheme.colorScheme.onPrimary
                            Canvas(modifier = Modifier.size(16.dp)) {
                                val path = Path().apply {
                                    moveTo(size.width * 0.25f, size.height * 0.15f)
                                    lineTo(size.width * 0.85f, size.height * 0.50f)
                                    lineTo(size.width * 0.25f, size.height * 0.85f)
                                    close()
                                }
                                drawPath(path = path, color = onPrimary)
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(track.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artist, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrendingWorshipTop10Section(
    tracks: List<WorshipTrack>,
    onTrackClick: (WorshipTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tracks.isEmpty()) return
    val onInspectTrack = LocalInspectTrack.current
    var page by rememberSaveable { mutableIntStateOf(0) }
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.70f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    val pageItems = if (page == 0 || tracks.size <= 5) tracks.take(5) else tracks.drop(5).take(5)
    val startRank = if (page == 0 || tracks.size <= 5) 1 else 6

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Trending Worship Top 10", style = MaterialTheme.typography.titleLarge, color = colorScheme.onSurface)
            if (tracks.size > 5) {
                Row(
                    modifier = Modifier.clip(CircleShape).background(cardBg).border(1.dp, border, CircleShape).padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf("1–5", "6–10").forEachIndexed { idx, label ->
                        val active = page == idx
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = if (active) colorScheme.primary else colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) colorScheme.primaryContainer.copy(alpha = 0.30f) else Color.Transparent)
                                .clickable { page = idx }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cardBg).border(1.dp, border, RoundedCornerShape(16.dp)).padding(8.dp)
        ) {
            pageItems.forEachIndexed { idx, track ->
                val rank = startRank + idx
                val rankColor = when (rank) {
                    1 -> colorScheme.secondary
                    2 -> colorScheme.primary
                    else -> colorScheme.onSurfaceVariant
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).combinedClickable(onClick = { onTrackClick(track) }, onLongClick = { onInspectTrack(track) }).padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("$rank", style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = rankColor, textAlign = TextAlign.Center, modifier = Modifier.width(20.dp))
                    WorshipArtwork(track.artworkUrl, track.title, Color(track.accentHue), Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artist, style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(formatDuration(track.durationMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colorScheme.onSurfaceVariant)
                }
                if (idx < pageItems.lastIndex) {
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.25f))
                }
            }
        }
    }
}

@Composable
fun CuratedPlaylistsSection(
    playlists: List<ExplorePlaylistItem>,
    onPlaylistClick: (ExplorePlaylistItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (playlists.isEmpty()) return
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.70f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Column(modifier = modifier.fillMaxWidth()) {
        Text("Curated Worship Playlists", style = MaterialTheme.typography.titleLarge, color = colorScheme.onSurface, modifier = Modifier.padding(horizontal = 16.dp))
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items = playlists, key = { it.id }) { item ->
                Column(
                    modifier = Modifier.width(176.dp).clip(RoundedCornerShape(16.dp)).background(cardBg).border(1.dp, border, RoundedCornerShape(16.dp)).clickable { onPlaylistClick(item) }.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WorshipArtwork(item.artworkUrl, item.title, colorScheme.primary, Modifier.fillMaxWidth().height(112.dp).clip(RoundedCornerShape(12.dp)))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.title, style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val countLabel = if (item.trackCount > 0) "${item.trackCount} tracks • " else ""
                        Text("$countLabel${item.curator}", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

internal fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "--:--"
    val totalSec = durationMs / 1000L
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}
