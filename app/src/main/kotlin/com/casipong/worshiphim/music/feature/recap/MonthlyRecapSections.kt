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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.home.WorshipArtwork

@Composable
internal fun MonthlyHeroCard(model: MonthlyRecapUiModel, border: Color) {
    val c = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(c.primaryContainer.copy(alpha = 0.30f), c.surfaceContainer.copy(alpha = 0.85f), c.secondaryContainer.copy(alpha = 0.25f))))
            .border(1.dp, border, RoundedCornerShape(24.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("LAST MONTH", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.secondary,
                modifier = Modifier.clip(CircleShape).background(c.secondaryContainer.copy(alpha = 0.40f)).border(1.dp, c.secondary.copy(alpha = 0.40f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp))
            Text(model.deltaLabel, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.primary)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(model.totalDurationLabel, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = c.onSurface)
                Text("in worship", style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant, modifier = Modifier.padding(bottom = 3.dp))
            }
            Text(model.totalSongsLabel, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
        }
        Row(modifier = Modifier.fillMaxWidth().height(64.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            model.weekBars.forEach { bar ->
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Text(bar.hoursLabel, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = MaterialTheme.typography.labelSmall.fontSize * 0.9f), color = if (bar.isPeak) c.secondary else c.onSurfaceVariant)
                    Box(modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 4.dp), contentAlignment = Alignment.BottomCenter) {
                        val brush = if (bar.isPeak) Brush.verticalGradient(listOf(c.secondary, c.primary)) else Brush.verticalGradient(listOf(c.primary.copy(alpha = 0.80f), c.primary.copy(alpha = 0.45f)))
                        Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(bar.fraction).clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)).background(brush))
                    }
                    Text(bar.label, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = if (bar.isPeak) c.secondary else c.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MonthlyChip(model.leftChipLabel, Modifier.weight(1f)) { RecapMoodIcon(tint = c.primary, size = 16.dp) }
            MonthlyChip(model.rightChipLabel, Modifier.weight(1f)) { RecapFlameIcon(tint = c.secondary, size = 16.dp) }
        }
    }
}

@Composable
private fun MonthlyChip(text: String, modifier: Modifier = Modifier, icon: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(modifier = modifier.clip(RoundedCornerShape(12.dp)).background(c.surfaceContainerLowest.copy(alpha = 0.55f)).border(1.dp, c.outlineVariant.copy(alpha = 0.40f), RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        icon(); Text(text, style = MaterialTheme.typography.labelSmall, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun MonthlyTopSongsSection(songs: List<MonthlySongRankItem>, ministriesCountLabel: String = "", border: Color, onPlayTrack: (WorshipTrack) -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Top Songs", style = MaterialTheme.typography.titleMedium, color = c.onSurface)
            if (ministriesCountLabel.isNotBlank()) Text(ministriesCountLabel, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.secondary)
        }
        songs.forEach { item ->
            val highlight = item.rank == 1
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceContainer.copy(alpha = 0.75f))
                    .border(1.dp, if (highlight) c.primary.copy(alpha = 0.40f) else border, RoundedCornerShape(16.dp)).clickable { onPlayTrack(item.track) }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(item.rank.toString(), style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = if (highlight) c.secondary else c.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.size(width = 20.dp, height = 18.dp))
                WorshipArtwork(artworkUrl = item.track.artworkUrl, contentDescription = item.track.title, accentColor = Color(item.track.accentHue), modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(item.track.title, style = MaterialTheme.typography.titleSmall, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(item.badge, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = if (highlight) c.primary else c.onSurfaceVariant,
                    modifier = Modifier.clip(CircleShape).background(if (highlight) c.primaryContainer.copy(alpha = 0.30f) else c.surfaceContainerHighest.copy(alpha = 0.60f)).padding(horizontal = 8.dp, vertical = 3.dp))
            }
        }
    }
}

@Composable
internal fun MonthlyMinistriesSection(ministries: List<MonthlyMinistryRankItem>, border: Color, onOpenMinistry: (WorshipMinistry) -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Most Visited Ministries", style = MaterialTheme.typography.titleMedium, color = c.onSurface)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ministries.forEachIndexed { idx, item ->
                val accent = if (idx == 0) c.primary else c.secondary
                Column(modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(c.surfaceContainer.copy(alpha = 0.70f)).border(1.dp, border, RoundedCornerShape(16.dp)).clickable { onOpenMinistry(item.ministry) }.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        WorshipArtwork(artworkUrl = item.ministry.avatarUrl, contentDescription = item.ministry.name, accentColor = Color(item.ministry.accentHue), modifier = Modifier.size(42.dp).clip(CircleShape).border(2.dp, accent, CircleShape))
                        Text(item.hoursLabel, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = accent)
                    }
                    Column { Text(item.rankLabel, style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant); Text(item.ministry.name, style = MaterialTheme.typography.titleSmall, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }
}

@Composable
internal fun MonthlyInsightsGrid(model: MonthlyRecapUiModel, border: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MonthlyInsight("Best Streak", model.bestStreakLabel, Modifier.weight(1f), border) { RecapFlameIcon(tint = MaterialTheme.colorScheme.secondary) }
            MonthlyInsight("Peak Hour", model.peakHourLabel, Modifier.weight(1f), border) { RecapTwilightIcon(tint = MaterialTheme.colorScheme.primary) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MonthlyInsight("Active Days", model.activeDaysLabel, Modifier.weight(1f), border) { RecapCalendarWeekIcon(tint = MaterialTheme.colorScheme.primary) }
            MonthlyInsight("Total Plays", model.totalPlaysLabel, Modifier.weight(1f), border) { RecapPlayIcon(tint = MaterialTheme.colorScheme.secondary) }
        }
    }
}

@Composable
private fun MonthlyInsight(label: String, value: String, modifier: Modifier, border: Color, icon: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(modifier = modifier.clip(RoundedCornerShape(16.dp)).background(c.surfaceContainer.copy(alpha = 0.70f)).border(1.dp, border, RoundedCornerShape(16.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        icon(); Column { Text(label, style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant); Text(value, style = MaterialTheme.typography.titleSmall, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

@Composable
internal fun MonthlyLanguageCard(shares: List<MonthlyLanguageShare>, border: Color) {
    val c = MaterialTheme.colorScheme
    val colors = listOf(c.primary, c.secondary, c.tertiary)
    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceContainer.copy(alpha = 0.70f)).border(1.dp, border, RoundedCornerShape(16.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Worship Languages", style = MaterialTheme.typography.labelMedium, color = c.onSurface)
        Row(modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(c.surfaceContainerHighest)) {
            shares.forEachIndexed { idx, share -> Box(modifier = Modifier.weight(share.percent.toFloat().coerceAtLeast(1f)).fillMaxHeight().background(colors.getOrElse(idx) { c.primary })) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            shares.forEach { share -> Text("${share.code} ${share.percent}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.onSurfaceVariant) }
        }
    }
}

@Composable
internal fun MonthlyLyricCard(quote: String, attribution: String, border: Color) {
    val c = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceContainerLowest.copy(alpha = 0.70f)).border(1.dp, c.secondary.copy(alpha = 0.35f), RoundedCornerShape(16.dp)).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RecapQuoteIcon(tint = c.secondary, size = 18.dp)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("MOST REPLAYED LYRIC", style = MaterialTheme.typography.labelSmall, color = c.secondary)
            Text(quote, style = MaterialTheme.typography.bodyMedium, color = c.onSurface)
            Text(attribution, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.onSurfaceVariant)
        }
    }
}
