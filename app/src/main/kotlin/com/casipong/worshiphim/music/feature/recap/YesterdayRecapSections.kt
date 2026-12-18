package com.casipong.worshiphim.music.feature.recap

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.home.WorshipArtwork
import com.casipong.worshiphim.music.feature.player.ShareGlyphIcon

@Composable
internal fun YesterdayRecapHeroCard(
    model: YesterdayRecapUiModel,
    border: Color
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        colorScheme.primaryContainer.copy(alpha = 0.30f),
                        colorScheme.surfaceContainerHigh.copy(alpha = 0.70f),
                        colorScheme.secondaryContainer.copy(alpha = 0.25f)
                    )
                )
            )
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = "YESTERDAY'S TIME", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = model.minutesLabel,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface
                )
                Text(
                    text = model.avgDeltaLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = colorScheme.secondary,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(colorScheme.surfaceContainerLowest.copy(alpha = 0.65f))
                .border(1.dp, colorScheme.secondary.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RecapFlameIcon(tint = colorScheme.secondary, size = 18.dp)
            Column {
                Text(
                    text = model.streakLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = colorScheme.onSurface
                )
                Text(text = "Streak", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun YesterdayRecapTopTrackCard(
    model: YesterdayRecapUiModel,
    border: Color,
    onPlayTopTrack: (WorshipTrack) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = "MOST PLAYED YESTERDAY", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.70f))
                .border(1.dp, border, RoundedCornerShape(18.dp))
                .clickable { onPlayTopTrack(model.topTrack) }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WorshipArtwork(
                artworkUrl = model.topTrack.artworkUrl,
                contentDescription = model.topTrack.title,
                accentColor = Color(model.topTrack.accentHue),
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = model.topTrack.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = model.topTrackSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colorScheme.primaryContainer.copy(alpha = 0.35f))
                    .border(1.dp, colorScheme.primary.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                RecapPlayIcon(tint = colorScheme.primary, size = 18.dp)
            }
        }
    }
}

@Composable
internal fun SnapshotMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.55f))
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.40f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        icon()
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun YesterdayRecapActions(
    border: Color,
    onContinueSet: () -> Unit,
    onShareCard: () -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(colorScheme.primary)
                .clickable(onClick = onContinueSet)
                .padding(vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RecapPlayIcon(tint = colorScheme.onPrimary, size = 18.dp)
            Text(
                text = "Continue Yesterday's Set",
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onPrimary,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerHighest.copy(alpha = 0.70f))
                    .border(1.dp, border, CircleShape)
                    .clickable(onClick = onShareCard)
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShareGlyphIcon(tint = colorScheme.secondary, size = 16.dp)
                Text(
                    text = "Share Card",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurface,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerHighest.copy(alpha = 0.45f))
                    .border(1.dp, border, CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "Go to Home", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
            }
        }
    }
}
