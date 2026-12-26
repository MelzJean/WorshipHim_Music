package com.casipong.worshiphim.music.feature.recap

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.home.WorshipArtwork

@Composable
internal fun WeeklyBarChartCard(model: WeeklyRecapUiModel, border: Color) {
    val c = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(c.surfaceContainerHigh.copy(alpha = 0.70f)).border(1.dp, border, RoundedCornerShape(18.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(model.totalDurationLabel, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = c.onSurface)
                Text(model.deltaLabel, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.primary, modifier = Modifier.padding(bottom = 3.dp))
            }
            Text(
                text = model.peakDayLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = c.secondary,
                modifier = Modifier.clip(CircleShape).background(c.secondaryContainer.copy(alpha = 0.40f))
                    .border(1.dp, c.secondary.copy(alpha = 0.40f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Row(modifier = Modifier.fillMaxWidth().height(84.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            model.bars.forEach { bar ->
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Text("${bar.minutes}m", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = MaterialTheme.typography.labelSmall.fontSize * 0.9f), color = if (bar.isPeak) c.secondary else c.onSurfaceVariant)
                    Box(modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 4.dp), contentAlignment = Alignment.BottomCenter) {
                        val brush = if (bar.isPeak) Brush.verticalGradient(listOf(c.secondary, c.primary)) else Brush.verticalGradient(listOf(c.primary.copy(alpha = 0.75f), c.primary.copy(alpha = 0.45f)))
                        Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(bar.fraction).clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)).background(brush))
                    }
                    Text(bar.dayInitial, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = if (bar.isPeak) c.secondary else c.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

@Composable
internal fun WeeklyHighlightsGrid(model: WeeklyRecapUiModel, border: Color, onOpenMinistry: (WorshipMinistry) -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(c.surfaceContainerHigh.copy(alpha = 0.65f))
                    .border(1.dp, border, RoundedCornerShape(16.dp)).clickable { onOpenMinistry(model.topMinistry) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WorshipArtwork(artworkUrl = model.topMinistry.avatarUrl, contentDescription = model.topMinistry.name, accentColor = Color(model.topMinistry.accentHue), modifier = Modifier.size(40.dp).clip(CircleShape).border(1.dp, c.primary, CircleShape))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Top Ministry", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                    Text(model.topMinistrySubtitle, style = MaterialTheme.typography.titleSmall, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(c.surfaceContainerHigh.copy(alpha = 0.65f))
                    .border(1.dp, border, RoundedCornerShape(16.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(c.secondaryContainer.copy(alpha = 0.35f)).border(1.dp, c.secondary.copy(alpha = 0.40f), CircleShape), contentAlignment = Alignment.Center) {
                    Text(model.topLanguageCode, style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = c.secondary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Top Language", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                    Text(model.topLanguageLabel, style = MaterialTheme.typography.titleSmall, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HighlightMetricCard(model.devotionModeLabel, model.devotionModeValue, Modifier.weight(1f), border) { RecapMoodIcon(tint = c.primary) }
            HighlightMetricCard(model.prepLabel, model.prepValue, Modifier.weight(1f), border) { RecapPrepIcon(tint = c.secondary) }
        }
    }
}

@Composable
private fun HighlightMetricCard(label: String, value: String, modifier: Modifier, border: Color, icon: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).background(c.surfaceContainerHigh.copy(alpha = 0.65f)).border(1.dp, border, RoundedCornerShape(16.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        icon()
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelMedium, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun WeeklyTopSongsCard(model: WeeklyRecapUiModel, border: Color, onPlayTopTrack: (WorshipTrack) -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("TOP SONGS THIS WEEK", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
        model.topSongs.forEachIndexed { index, item ->
            if (index == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surfaceContainerHigh.copy(alpha = 0.75f))
                        .border(1.dp, c.secondary.copy(alpha = 0.40f), RoundedCornerShape(18.dp)).clickable { onPlayTopTrack(item.track) }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("1", style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = c.secondary)
                    WorshipArtwork(artworkUrl = item.track.artworkUrl, contentDescription = item.track.title, accentColor = Color(item.track.accentHue), modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.track.title, style = MaterialTheme.typography.titleSmall, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${item.track.artist} • ${item.playsLabel}", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    RecapPlayIcon(tint = c.primary, size = 20.dp)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surfaceContainerHigh.copy(alpha = 0.55f))
                        .border(1.dp, border, RoundedCornerShape(14.dp)).clickable { onPlayTopTrack(item.track) }.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("${index + 1}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.onSurfaceVariant)
                    WorshipArtwork(artworkUrl = item.track.artworkUrl, contentDescription = item.track.title, accentColor = Color(item.track.accentHue), modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.track.title, style = MaterialTheme.typography.labelLarge, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${item.track.artist} • ${item.playsLabel}", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (item.badge.isNotBlank()) {
                        Text(item.badge, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.onSurfaceVariant, modifier = Modifier.clip(CircleShape).background(c.surfaceContainerLowest.copy(alpha = 0.70f)).padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }
        }
    }
}
