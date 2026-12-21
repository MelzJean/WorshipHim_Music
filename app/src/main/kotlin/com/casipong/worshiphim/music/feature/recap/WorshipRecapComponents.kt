package com.casipong.worshiphim.music.feature.recap

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.RecapTopTrackItem
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.WorshipArtwork
import com.casipong.worshiphim.music.feature.player.LocalInspectTrack

@Composable
fun MonthlyHeroStatCard(monthLabel: String, totalDuration: String, summaryText: String, streakLabel: String, peakHourLabel: String, modeLabel: String, audioLabel: String, modifier: Modifier = Modifier) {
    val glass = LocalLiquidGlassColors.current
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    val gradient = androidx.compose.ui.graphics.Brush.linearGradient(listOf(c.primaryContainer.copy(alpha = if (glass.isDark) 0.30f else 0.55f), c.surfaceContainer.copy(alpha = if (glass.isDark) 0.80f else 0.92f), c.secondaryContainer.copy(alpha = if (glass.isDark) 0.25f else 0.55f)))
    val border = c.outlineVariant.copy(alpha = if (glass.isDark) 0.50f else 0.60f)
    Column(modifier = modifier.fillMaxWidth().clip(shape).background(gradient).border(1.dp, border, shape).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(monthLabel.uppercase(), style = MaterialTheme.typography.labelSmall, color = c.secondary)
            if (streakLabel.isNotBlank()) Text(streakLabel, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.secondary, modifier = Modifier.clip(CircleShape).background(c.secondaryContainer.copy(alpha = 0.40f)).border(1.dp, c.secondary.copy(alpha = 0.40f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp))
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(totalDuration, style = MaterialTheme.typography.headlineMedium, color = c.onSurface)
            Text("in worship", style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant, modifier = Modifier.padding(bottom = 3.dp))
        }
        Text(summaryText, style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HeroStat(peakHourLabel, "Peak Hour", Modifier.weight(1f))
            HeroStat(modeLabel, "Soaking Mode", Modifier.weight(1f))
            HeroStat(audioLabel, "Playback", Modifier.weight(1f), c.primary)
        }
    }
}

@Composable
private fun HeroStat(value: String, label: String, modifier: Modifier, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Column(modifier = modifier) {
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun TopMinistryAndStyleRow(topMinistry: WorshipMinistry, topMinistryHours: String, topStyleLabel: String, topStylePercent: String, onMinistryClick: () -> Unit, modifier: Modifier = Modifier) {
    val glass = LocalLiquidGlassColors.current
    val c = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) c.surfaceContainer.copy(alpha = 0.70f) else c.surfaceContainerLowest.copy(alpha = 0.88f)
    val border = c.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    val shape = RoundedCornerShape(16.dp)
    Row(modifier = modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.weight(1f).fillMaxHeight().clip(shape).background(cardBg).border(1.dp, border, shape).clickable(onClick = onMinistryClick).padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                WorshipArtwork(artworkUrl = topMinistry.avatarUrl, contentDescription = topMinistry.name, accentColor = Color(topMinistry.accentHue), modifier = Modifier.size(44.dp).clip(CircleShape).border(2.dp, c.primary, CircleShape))
                Text(topMinistryHours, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.primary)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { Text("Top Ministry", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant); Text(topMinistry.name, style = MaterialTheme.typography.titleMedium, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        Column(modifier = Modifier.weight(1f).fillMaxHeight().clip(shape).background(cardBg).border(1.dp, border, shape).padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SparkleStarIcon(tint = c.secondary, size = 24.dp)
                Text(topStylePercent, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.secondary)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { Text("Top Style", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant); Text(topStyleLabel, style = MaterialTheme.typography.titleMedium, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@Composable
fun LanguageMixCard(shares: List<MonthlyLanguageShare>, modifier: Modifier = Modifier) {
    if (shares.isEmpty()) return
    val glass = LocalLiquidGlassColors.current
    val c = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) c.surfaceContainer.copy(alpha = 0.70f) else c.surfaceContainerLowest.copy(alpha = 0.88f)
    val border = c.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    val colors = listOf(c.primary, c.secondary, c.tertiary)
    Column(modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cardBg).border(1.dp, border, RoundedCornerShape(16.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Worship Languages", style = MaterialTheme.typography.labelMedium, color = c.onSurface)
            Text(shares.take(3).joinToString(" • ") { it.code }, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.secondary)
        }
        Row(modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(c.surfaceContainerHighest)) {
            shares.forEachIndexed { idx, share -> Box(modifier = Modifier.weight(share.percent.toFloat().coerceAtLeast(1f)).fillMaxHeight().background(colors.getOrElse(idx) { c.primary })) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            shares.take(3).forEach { share -> Text("${languageName(share.code)} ${share.percent}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.onSurfaceVariant) }
        }
    }
}

private fun languageName(code: String): String = when (code) { "TL" -> "Tagalog"; "EN" -> "English"; "ES" -> "Español"; "PT" -> "Português"; "KO" -> "Korean"; "ID" -> "Indonesian"; "SW" -> "Swahili"; "CEB" -> "Bisaya"; else -> code }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecapTrackRow(item: RecapTopTrackItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val glass = LocalLiquidGlassColors.current
    val c = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) c.surfaceContainer.copy(alpha = 0.65f) else c.surfaceContainerLowest.copy(alpha = 0.88f)
    val border = c.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.60f)
    val shape = RoundedCornerShape(16.dp)
    val onInspectTrack = LocalInspectTrack.current
    Row(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(shape).background(cardBg).border(1.dp, border, shape).combinedClickable(onClick = onClick, onLongClick = { onInspectTrack(item.track) }).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("${item.rank}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = if (item.rank == 1) c.secondary else c.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(20.dp))
        WorshipArtwork(artworkUrl = item.track.artworkUrl, contentDescription = item.track.title, accentColor = Color(item.track.accentHue), modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.track.title, style = MaterialTheme.typography.titleMedium, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${item.track.artist} • ${item.playCountLabel}", style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SparkleStarIcon(tint: Color, size: Dp = 24.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val star = Path().apply { moveTo(12f * u, 3f * u); lineTo(14.3f * u, 9.7f * u); lineTo(21f * u, 12f * u); lineTo(14.3f * u, 14.3f * u); lineTo(12f * u, 21f * u); lineTo(9.7f * u, 14.3f * u); lineTo(3f * u, 12f * u); lineTo(9.7f * u, 9.7f * u); close() }
        drawPath(path = star, color = tint, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
