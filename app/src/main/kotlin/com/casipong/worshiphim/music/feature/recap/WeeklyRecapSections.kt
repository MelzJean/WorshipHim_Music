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
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.70f))
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = model.totalDurationLabel, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = colorScheme.onSurface)
                Text(text = "total", style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 3.dp))
            }
            Text(
                text = model.peakDayLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = colorScheme.secondary,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colorScheme.secondaryContainer.copy(alpha = 0.40f))
                    .border(1.dp, colorScheme.secondary.copy(alpha = 0.40f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Row(modifier = Modifier.fillMaxWidth().height(64.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            model.bars.forEach { bar ->
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f, fill = true), contentAlignment = Alignment.BottomCenter) {
                        val barBrush = if (bar.isPeak) {
                            Brush.verticalGradient(listOf(colorScheme.secondary, colorScheme.primary))
                        } else {
                            Brush.verticalGradient(listOf(colorScheme.primary.copy(alpha = 0.75f), colorScheme.primary.copy(alpha = 0.45f)))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(bar.fraction)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(barBrush)
                        )
                    }
                    Text(
                        text = bar.dayInitial,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = if (bar.isPeak) colorScheme.secondary else colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun WeeklyBentoRow(model: WeeklyRecapUiModel, border: Color, onOpenMinistry: (WorshipMinistry) -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
                .border(1.dp, border, RoundedCornerShape(16.dp))
                .clickable { onOpenMinistry(model.topMinistry) }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WorshipArtwork(
                artworkUrl = model.topMinistry.avatarUrl,
                contentDescription = model.topMinistry.name,
                accentColor = Color(model.topMinistry.accentHue),
                modifier = Modifier.size(38.dp).clip(CircleShape).border(1.dp, colorScheme.primary, CircleShape)
            )
            Column {
                Text(text = "Top Ministry", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                Text(text = model.topMinistry.name, style = MaterialTheme.typography.titleSmall, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
                .border(1.dp, border, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colorScheme.secondaryContainer.copy(alpha = 0.35f))
                    .border(1.dp, colorScheme.secondary.copy(alpha = 0.40f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = model.topLanguageCode, style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = colorScheme.secondary)
            }
            Column {
                Text(text = "Top Language", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                Text(text = model.topLanguageLabel, style = MaterialTheme.typography.titleSmall, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun WeeklyTopTrackCard(model: WeeklyRecapUiModel, border: Color, onPlayTopTrack: (WorshipTrack) -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
            .border(1.dp, border, RoundedCornerShape(16.dp))
            .clickable { onPlayTopTrack(model.topTrack) }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WorshipArtwork(
            artworkUrl = model.topTrack.artworkUrl,
            contentDescription = model.topTrack.title,
            accentColor = Color(model.topTrack.accentHue),
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = "#1 Song This Week", style = MaterialTheme.typography.labelSmall, color = colorScheme.secondary)
            Text(text = model.topTrack.title, style = MaterialTheme.typography.titleSmall, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = model.topTrackSubtitle, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        RecapPlayIcon(tint = colorScheme.primary, size = 20.dp)
    }
}
