package com.casipong.worshiphim.music.feature.recap

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.home.WorshipArtwork
import com.casipong.worshiphim.music.feature.player.ShareGlyphIcon

@Composable
internal fun YesterdayRecapHeroCard(model: YesterdayRecapUiModel, border: Color) {
    val c = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        c.primaryContainer.copy(alpha = 0.30f),
                        c.surfaceContainerHigh.copy(alpha = 0.70f),
                        c.secondaryContainer.copy(alpha = 0.25f)
                    )
                )
            )
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("YESTERDAY'S TIME", style = MaterialTheme.typography.labelSmall, color = c.primary)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(model.minutesLabel, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = c.onSurface)
                    Text(model.avgDeltaLabel, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.secondary, modifier = Modifier.padding(bottom = 3.dp))
                }
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.surfaceContainerLowest.copy(alpha = 0.65f))
                    .border(1.dp, c.secondary.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RecapFlameIcon(tint = c.secondary, size = 18.dp)
                Column {
                    Text(model.streakLabel, style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = c.onSurface)
                    Text("Streak", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                }
            }
        }
        if (model.sessions.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(c.surfaceContainerHighest)) {
                    model.sessions.forEachIndexed { index, session ->
                        val color = if (index == 0) c.secondary else c.primary
                        Box(modifier = Modifier.weight(session.fraction.coerceAtLeast(0.1f)).fillMaxWidth().height(8.dp).background(color))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    model.sessions.forEachIndexed { index, session ->
                        Text(
                            text = "${session.label} • ${session.minutes}m",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = if (index == 0) c.onSurfaceVariant else c.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun YesterdayTopSongsSection(model: YesterdayRecapUiModel, border: Color, onPlayTrack: (WorshipTrack) -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("TOP SONGS YESTERDAY", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
            Text(model.totalPlaysLabel, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.secondary)
        }
        model.topSongs.forEachIndexed { index, item ->
            val plays = item.playsLabel
            if (index == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surfaceContainerHigh.copy(alpha = 0.75f))
                        .border(1.dp, c.primary.copy(alpha = 0.40f), RoundedCornerShape(18.dp)).clickable { onPlayTrack(item.track) }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("1", style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = c.secondary, modifier = Modifier.padding(horizontal = 2.dp))
                    WorshipArtwork(artworkUrl = item.track.artworkUrl, contentDescription = item.track.title, accentColor = Color(item.track.accentHue), modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, c.primary.copy(alpha = 0.40f), RoundedCornerShape(12.dp)))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.track.title, style = MaterialTheme.typography.titleMedium, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${item.track.artist} • $plays", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(c.primaryContainer.copy(alpha = 0.35f)).border(1.dp, c.primary.copy(alpha = 0.45f), CircleShape), contentAlignment = Alignment.Center) {
                        RecapPlayIcon(tint = c.primary, size = 16.dp)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surfaceContainerHigh.copy(alpha = 0.55f))
                        .border(1.dp, border, RoundedCornerShape(14.dp)).clickable { onPlayTrack(item.track) }.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("${index + 1}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.onSurfaceVariant, modifier = Modifier.padding(horizontal = 2.dp))
                    WorshipArtwork(artworkUrl = item.track.artworkUrl, contentDescription = item.track.title, accentColor = Color(item.track.accentHue), modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(item.track.title, style = MaterialTheme.typography.labelLarge, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${item.track.artist} • $plays", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (item.badge.isNotBlank()) {
                        Text(item.badge, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.onSurfaceVariant, modifier = Modifier.clip(CircleShape).background(c.surfaceContainerLowest.copy(alpha = 0.70f)).padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun YesterdayMetricsGrid(model: YesterdayRecapUiModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SnapshotMetricCard("Languages", model.languagesLabel, Modifier.weight(1f)) { RecapGlobeIcon(tint = MaterialTheme.colorScheme.primary) }
            SnapshotMetricCard("Top Mood", model.topMoodLabel, Modifier.weight(1f)) { RecapMoodIcon(tint = MaterialTheme.colorScheme.secondary) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SnapshotMetricCard("Audio Engine", model.audioEngineLabel, Modifier.weight(1f)) { RecapAudioIcon(tint = MaterialTheme.colorScheme.primary) }
            SnapshotMetricCard("Synced Lyrics", model.syncedLyricsLabel, Modifier.weight(1f)) { RecapLyricsIcon(tint = MaterialTheme.colorScheme.secondary) }
        }
    }
}

@Composable
internal fun SnapshotMetricCard(label: String, value: String, modifier: Modifier = Modifier, icon: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier = modifier.clip(RoundedCornerShape(14.dp)).background(c.surfaceContainerHigh.copy(alpha = 0.55f))
            .border(1.dp, c.outlineVariant.copy(alpha = 0.40f), RoundedCornerShape(14.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        icon()
        Column(verticalArrangement = Arrangement.spacedBy(1.dp), modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelMedium, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun YesterdayLyricQuoteCard(quote: String, attribution: String, border: Color) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceContainerLowest.copy(alpha = 0.65f))
            .border(1.dp, c.secondary.copy(alpha = 0.35f), RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        RecapQuoteIcon(tint = c.secondary, size = 18.dp)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(quote, style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic), color = c.onSurface)
            Text(attribution, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.onSurfaceVariant)
        }
    }
}

@Composable
internal fun YesterdayRecapActions(border: Color, onContinueSet: () -> Unit, onShareCard: () -> Unit, onOpenFullRecap: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().clip(CircleShape).background(c.primary).clickable(onClick = onContinueSet).padding(vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RecapPlayIcon(tint = c.onPrimary, size = 18.dp)
            Text("Continue Yesterday's Set", style = MaterialTheme.typography.labelLarge, color = c.onPrimary, modifier = Modifier.padding(start = 8.dp))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.weight(1f).clip(CircleShape).background(c.surfaceContainerHighest.copy(alpha = 0.70f)).border(1.dp, border, CircleShape)
                    .clickable(onClick = onShareCard).padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShareGlyphIcon(tint = c.secondary, size = 16.dp)
                Text("Share Card", style = MaterialTheme.typography.labelMedium, color = c.onSurface, modifier = Modifier.padding(start = 6.dp))
            }
            Box(
                modifier = Modifier.weight(1f).clip(CircleShape).background(c.surfaceContainerHighest.copy(alpha = 0.45f)).border(1.dp, border, CircleShape)
                    .clickable(onClick = onOpenFullRecap).padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) { Text("Full Recap", style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant) }
        }
    }
}
