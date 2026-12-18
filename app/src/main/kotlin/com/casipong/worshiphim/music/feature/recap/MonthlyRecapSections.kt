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
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        colorScheme.primaryContainer.copy(alpha = 0.30f),
                        colorScheme.surfaceContainer.copy(alpha = 0.85f),
                        colorScheme.secondaryContainer.copy(alpha = 0.25f)
                    )
                )
            )
            .border(1.dp, border, RoundedCornerShape(24.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = model.badgeLabel.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = colorScheme.secondary,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colorScheme.secondaryContainer.copy(alpha = 0.40f))
                    .border(1.dp, colorScheme.secondary.copy(alpha = 0.40f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
            Text(text = model.countsLabel, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colorScheme.primary)
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = model.totalDurationLabel, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = colorScheme.onSurface)
            Text(text = "in worship", style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 3.dp))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MonthlyChip(text = model.leftChipLabel, modifier = Modifier.weight(1f)) { RecapMoodIcon(tint = colorScheme.primary, size = 16.dp) }
            MonthlyChip(text = model.rightChipLabel, modifier = Modifier.weight(1f)) { RecapFlameIcon(tint = colorScheme.secondary, size = 16.dp) }
        }
    }
}

@Composable
private fun MonthlyChip(text: String, modifier: Modifier = Modifier, icon: @Composable () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colorScheme.surfaceContainerLowest.copy(alpha = 0.55f))
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        icon()
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun MonthlyTopSongsSection(
    songs: List<MonthlySongRankItem>,
    border: Color,
    onPlayTrack: (WorshipTrack) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = "Top Songs", style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
        songs.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colorScheme.surfaceContainer.copy(alpha = 0.75f))
                    .border(1.dp, border, RoundedCornerShape(16.dp))
                    .clickable { onPlayTrack(item.track) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = item.rank.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = if (item.rank == 1) colorScheme.secondary else colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.size(width = 20.dp, height = 18.dp)
                )
                WorshipArtwork(
                    artworkUrl = item.track.artworkUrl,
                    contentDescription = item.track.title,
                    accentColor = Color(item.track.accentHue),
                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = item.track.title, style = MaterialTheme.typography.titleSmall, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(text = item.subtitle, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
internal fun MonthlyMinistriesSection(
    ministries: List<MonthlyMinistryRankItem>,
    border: Color,
    onOpenMinistry: (WorshipMinistry) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = "Most Visited Ministries", style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ministries.forEachIndexed { idx, item ->
                val accent = if (idx == 0) colorScheme.primary else colorScheme.secondary
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colorScheme.surfaceContainer.copy(alpha = 0.70f))
                        .border(1.dp, border, RoundedCornerShape(16.dp))
                        .clickable { onOpenMinistry(item.ministry) }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        WorshipArtwork(
                            artworkUrl = item.ministry.avatarUrl,
                            contentDescription = item.ministry.name,
                            accentColor = Color(item.ministry.accentHue),
                            modifier = Modifier.size(42.dp).clip(CircleShape).border(2.dp, accent, CircleShape)
                        )
                        Text(text = item.hoursLabel, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = accent)
                    }
                    Column {
                        Text(text = item.rankLabel, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                        Text(text = item.ministry.name, style = MaterialTheme.typography.titleSmall, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
internal fun MonthlyLanguageCard(shares: List<MonthlyLanguageShare>, border: Color) {
    val colorScheme = MaterialTheme.colorScheme
    val colors = listOf(colorScheme.primary, colorScheme.secondary, colorScheme.tertiary)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colorScheme.surfaceContainer.copy(alpha = 0.70f))
            .border(1.dp, border, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = "Worship Languages", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurface)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(colorScheme.surfaceContainerHighest)
        ) {
            shares.forEachIndexed { idx, share ->
                Box(modifier = Modifier.weight(share.percent.toFloat().coerceAtLeast(1f)).fillMaxHeight().background(colors.getOrElse(idx) { colorScheme.primary }))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            shares.forEach { share ->
                Text(text = "${share.code} ${share.percent}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colorScheme.onSurfaceVariant)
            }
        }
    }
}
