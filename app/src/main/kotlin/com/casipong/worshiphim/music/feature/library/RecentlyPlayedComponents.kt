package com.casipong.worshiphim.music.feature.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.data.local.SavedTrackEntity
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.ArrowBackIcon
import com.casipong.worshiphim.music.feature.artist.MoreVertDotsIcon
import com.casipong.worshiphim.music.feature.home.WorshipArtwork
import com.casipong.worshiphim.music.feature.player.LocalInspectTrack

internal enum class HistoryFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    WEEK("This Week")
}

@Composable
internal fun RecentlyPlayedTopBar(onBackClick: () -> Unit, onClearClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val btnBg = cs.surfaceContainer.copy(alpha = if (glass.isDark) 0.75f else 0.90f)
    val border = cs.outlineVariant.copy(alpha = 0.45f)
    Row(
        modifier = Modifier.fillMaxWidth().background(cs.surface.copy(alpha = 0.75f)).statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(btnBg).border(1.dp, border, CircleShape).clickable(onClick = onBackClick), Alignment.Center) {
            ArrowBackIcon(tint = cs.onSurface)
        }
        Text("Recently Played", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
        Text(
            text = "Clear",
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.clip(CircleShape).background(btnBg).border(1.dp, border, CircleShape).clickable(onClick = onClearClick).padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
internal fun HistoryFilterRow(selected: HistoryFilter, onSelect: (HistoryFilter) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HistoryFilter.entries.forEach { filter ->
            val active = filter == selected
            val bg = if (active) cs.primary else cs.surfaceContainer.copy(alpha = if (glass.isDark) 0.75f else 0.90f)
            val fg = if (active) cs.onPrimary else cs.onSurfaceVariant
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(bg)
                    .then(if (!active) Modifier.border(1.dp, cs.outlineVariant.copy(alpha = 0.45f), CircleShape) else Modifier)
                    .clickable { onSelect(filter) }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(filter.label, style = MaterialTheme.typography.labelMedium, color = fg)
            }
        }
    }
}

@Composable
internal fun HistoryGroupCard(
    items: List<SavedTrackEntity>,
    onSelectTrack: (WorshipTrack) -> Unit,
    timeLabelProvider: (Long) -> String
) {
    val cs = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val shape = RoundedCornerShape(18.dp)
    val onInspectTrack = LocalInspectTrack.current
    Column(
        modifier = Modifier.fillMaxWidth().clip(shape).background(cs.surfaceContainer.copy(alpha = if (glass.isDark) 0.75f else 0.90f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.45f), shape).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items.forEachIndexed { idx, entity ->
            if (idx > 0) HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.25f))
            val track = entity.toDomain()
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.weight(1f).clickable { onSelectTrack(track) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WorshipArtwork(track.artworkUrl, track.title, Color(track.accentHue), Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.labelLarge, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${track.artist} • ${timeLabelProvider(entity.lastPlayedAt)}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                IconButton(onClick = { onInspectTrack(track) }, modifier = Modifier.size(32.dp)) {
                    MoreVertDotsIcon(tint = cs.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
internal fun ClearedHistoryCard(onUndoClear: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier.fillMaxWidth().clip(shape).background(cs.surfaceContainer.copy(alpha = if (glass.isDark) 0.75f else 0.90f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.45f), shape).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(cs.primaryContainer.copy(alpha = 0.25f)).border(1.dp, cs.primary.copy(alpha = 0.35f), CircleShape), Alignment.Center) {
            HistoryClockIcon(tint = cs.primary)
        }
        Text("Listening History Cleared", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
        Text("Your recently played worship tracks will appear here as you listen.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
        Box(
            modifier = Modifier.clip(CircleShape).background(cs.primary).clickable(onClick = onUndoClear).padding(horizontal = 18.dp, vertical = 9.dp)
        ) {
            Text("Undo Clear", style = MaterialTheme.typography.labelLarge, color = cs.onPrimary)
        }
    }
}

@Composable
private fun HistoryClockIcon(tint: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f; val sw = 2.dp.toPx()
        drawCircle(tint, 9f * u, Offset(12f * u, 12f * u), style = Stroke(sw))
        drawLine(tint, Offset(12f * u, 7f * u), Offset(12f * u, 12.5f * u), sw, StrokeCap.Round)
        drawLine(tint, Offset(12f * u, 12.5f * u), Offset(15.5f * u, 14.5f * u), sw, StrokeCap.Round)
    }
}
