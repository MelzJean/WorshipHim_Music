package com.casipong.worshiphim.music.feature.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors

@Composable
fun MoodPlayableDrawer(
    title: String,
    tracks: List<WorshipTrack>,
    isLoading: Boolean,
    onPlayAll: () -> Unit,
    onTrackClick: (WorshipTrack) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.85f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.95f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
                Text("${tracks.size} Songs • Ready to Play", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colorScheme.secondary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (tracks.isNotEmpty()) {
                    Text(
                        text = "Play All",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onPrimary,
                        modifier = Modifier.clip(CircleShape).background(colorScheme.primary).clickable(onClick = onPlayAll).padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Text(
                    text = "✕",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.clip(CircleShape).background(colorScheme.surfaceContainer).clickable(onClick = onClose).padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        }
        if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        tracks.take(4).forEachIndexed { idx, track ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onTrackClick(track) }.padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(track.title, style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 8.dp))
                Text(formatDuration(track.durationMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colorScheme.onSurfaceVariant)
            }
            if (idx < tracks.take(4).lastIndex) HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.25f))
        }
    }
}
