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
import com.casipong.worshiphim.music.feature.home.WorshipArtwork

@Composable
internal fun YearlyHeroCard(model: YearlyRecapUiModel) {
    val c = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(c.secondaryContainer.copy(alpha = 0.35f), c.surfaceContainer.copy(alpha = 0.85f), c.primaryContainer.copy(alpha = 0.35f))))
            .border(1.dp, c.secondary.copy(alpha = 0.45f), RoundedCornerShape(24.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.clip(CircleShape).background(c.secondaryContainer.copy(alpha = 0.45f)).border(1.dp, c.secondary.copy(alpha = 0.50f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RecapMoodIcon(tint = c.secondary, size = 14.dp)
                Text("HAPPY NEW YEAR ${model.currentYear}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.secondary)
            }
            Text(model.streakLabel, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.primary)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Welcome to ${model.currentYear}!", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold), color = c.onSurface)
            Text("As we step into a new year, let's look back at your ${model.previousYear} Year in Worship.", style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(c.outlineVariant.copy(alpha = 0.35f)))
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(model.totalHoursLabel, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = c.onSurface)
            Text("of worship in ${model.previousYear}", style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant, modifier = Modifier.padding(bottom = 3.dp))
        }
        Text(model.breakdownLabel, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
    }
}

@Composable
internal fun YearlyJourneyCard(model: YearlyRecapUiModel, border: Color) {
    val c = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceContainer.copy(alpha = 0.75f)).border(1.dp, border, RoundedCornerShape(16.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${model.previousYear} Monthly Journey", style = MaterialTheme.typography.labelMedium, color = c.onSurface)
            Text(model.peakMonthLabel, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.secondary,
                modifier = Modifier.clip(CircleShape).background(c.secondaryContainer.copy(alpha = 0.40f)).border(1.dp, c.secondary.copy(alpha = 0.40f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp))
        }
        Row(modifier = Modifier.fillMaxWidth().height(80.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
            model.monthBars.forEach { bar ->
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.BottomCenter) {
                        val brush = if (bar.isPeak) Brush.verticalGradient(listOf(c.secondary, c.primary)) else Brush.verticalGradient(listOf(c.primary.copy(alpha = 0.80f), c.primary.copy(alpha = 0.45f)))
                        Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(bar.fraction).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)).background(brush))
                    }
                    Text(bar.label, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = MaterialTheme.typography.labelSmall.fontSize * 0.85f), color = if (bar.isPeak) c.secondary else c.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        Text(model.journeyNote, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
    }
}

@Composable
internal fun YearlyRhythmCard(model: YearlyRecapUiModel) {
    val c = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceContainer.copy(alpha = 0.75f)).border(1.dp, c.primary.copy(alpha = 0.40f), RoundedCornerShape(16.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(modifier = Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(c.primaryContainer.copy(alpha = 0.30f)).border(1.dp, c.primary.copy(alpha = 0.45f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { RecapTwilightIcon(tint = c.primary, size = 22.dp) }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("YOUR ${model.previousYear} WORSHIP RHYTHM", style = MaterialTheme.typography.labelSmall, color = c.secondary)
            Text(model.rhythmTitle, style = MaterialTheme.typography.titleMedium, color = c.onSurface)
            Text(model.rhythmSubtitle, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        }
    }
}

@Composable
internal fun YearlyMilestonesGrid(model: YearlyRecapUiModel, border: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            YearlyMetric("Longest Streak", model.longestStreakLabel, Modifier.weight(1f), border) { RecapFlameIcon(tint = MaterialTheme.colorScheme.secondary) }
            YearlyMetric("Active Days", model.activeDaysLabel, Modifier.weight(1f), border) { RecapMoodIcon(tint = MaterialTheme.colorScheme.primary) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            YearlyMetric("Songs Played", model.uniqueSongsLabel, Modifier.weight(1f), border) { RecapLyricsIcon(tint = MaterialTheme.colorScheme.primary) }
            YearlyMetric("Total Plays", model.totalPlaysLabel, Modifier.weight(1f), border) { RecapPlayIcon(tint = MaterialTheme.colorScheme.secondary) }
        }
    }
}

@Composable
private fun YearlyMetric(label: String, value: String, modifier: Modifier, border: Color, icon: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(modifier = modifier.clip(RoundedCornerShape(16.dp)).background(c.surfaceContainer.copy(alpha = 0.70f)).border(1.dp, border, RoundedCornerShape(16.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        icon(); Column { Text(label, style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant); Text(value, style = MaterialTheme.typography.titleSmall, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

@Composable
internal fun YearlyTopMinistriesSection(model: YearlyRecapUiModel, border: Color, onOpenMinistry: (com.casipong.worshiphim.music.core.domain.model.WorshipMinistry) -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Top Ministries of ${model.previousYear}", style = MaterialTheme.typography.titleMedium, color = c.onSurface)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            model.topMinistries.forEachIndexed { idx, item ->
                val accent = when (idx) { 0 -> c.primary; 1 -> c.secondary; else -> c.outlineVariant }
                Column(modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(c.surfaceContainer.copy(alpha = 0.75f)).border(1.dp, if (idx == 0) c.primary.copy(alpha = 0.40f) else border, RoundedCornerShape(16.dp)).clickable { onOpenMinistry(item.ministry) }.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WorshipArtwork(artworkUrl = item.ministry.avatarUrl, contentDescription = item.ministry.name, accentColor = Color(item.ministry.accentHue), modifier = Modifier.size(48.dp).clip(CircleShape).border(2.dp, accent, CircleShape))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(item.ministry.name, style = MaterialTheme.typography.labelLarge, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(item.hoursLabel, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = accent)
                    }
                }
            }
        }
    }
}

@Composable
internal fun YearlyLanguagesSection(model: YearlyRecapUiModel, border: Color) {
    val c = MaterialTheme.colorScheme
    val colors = listOf(c.primary, c.secondary, c.tertiary, c.primary.copy(alpha = 0.55f), c.secondary.copy(alpha = 0.55f))
    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceContainer.copy(alpha = 0.70f)).border(1.dp, border, RoundedCornerShape(16.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${model.languageShares.size} Global Languages Explored", style = MaterialTheme.typography.labelMedium, color = c.onSurface)
            Text("In-app recap", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.secondary)
        }
        Row(modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(c.surfaceContainerHighest)) {
            model.languageShares.forEachIndexed { idx, share -> Box(modifier = Modifier.weight(share.percent.toFloat().coerceAtLeast(1f)).fillMaxHeight().background(colors.getOrElse(idx) { c.primary })) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            model.languageShares.take(3).forEachIndexed { idx, share ->
                Text("${share.code} • ${share.percent}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colors.getOrElse(idx) { c.onSurfaceVariant },
                    modifier = Modifier.clip(CircleShape).background(c.surfaceContainerLowest.copy(alpha = 0.55f)).border(1.dp, border, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp))
            }
        }
        if (model.languageShares.size > 3) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                model.languageShares.drop(3).forEach { share ->
                    Text("${share.code} • ${share.percent}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.onSurfaceVariant,
                        modifier = Modifier.clip(CircleShape).background(c.surfaceContainerLowest.copy(alpha = 0.55f)).border(1.dp, border, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }
        }
    }
}
