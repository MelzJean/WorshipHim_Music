package com.casipong.worshiphim.music.feature.downloads

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.data.download.DownloadStatus
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.ArrowBackIcon
import com.casipong.worshiphim.music.feature.home.PlayPauseGlyph
import com.casipong.worshiphim.music.feature.home.WorshipArtwork
import com.casipong.worshiphim.music.feature.search.CloseGlyphIcon

@Composable
internal fun DownloadsQueueTopBar(onBackClick: () -> Unit, onSettingsClick: () -> Unit) {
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
        Text("Downloads Queue", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
        Box(Modifier.size(36.dp).clip(CircleShape).background(btnBg).border(1.dp, border, CircleShape).clickable(onClick = onSettingsClick), Alignment.Center) {
            TuneSlidersIcon(tint = cs.primary)
        }
    }
}

@Composable
internal fun DownloadsOverallSummaryCard(
    activeCount: Int,
    totalCount: Int,
    overallProgress: Float,
    qualityLabel: String,
    anyPaused: Boolean,
    onTogglePauseAll: () -> Unit,
    onClearDone: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val cardBg = cs.surfaceContainer.copy(alpha = if (glass.isDark) 0.75f else 0.92f)
    val shape = RoundedCornerShape(20.dp)
    val pct = (overallProgress * 100).toInt().coerceIn(0, 100)
    val headline = if (activeCount > 0) "Downloading $activeCount ${if (activeCount == 1) "Track" else "Tracks"}" else if (totalCount > 0) "$totalCount Queued / Paused" else "No Active Downloads"

    Column(
        modifier = Modifier.fillMaxWidth().clip(shape).background(cardBg).border(1.dp, cs.primary.copy(alpha = 0.40f), shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(cs.primaryContainer.copy(alpha = 0.28f)).border(1.dp, cs.primary.copy(alpha = 0.40f), RoundedCornerShape(12.dp)), Alignment.Center) {
                    DownloadingArrowIcon(tint = cs.primary)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(headline, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    Text(qualityLabel, style = MaterialTheme.typography.labelSmall, color = cs.secondary)
                }
            }
            Text(
                text = if (activeCount > 0) "Active" else "Idle",
                style = MaterialTheme.typography.labelSmall,
                color = cs.primary,
                modifier = Modifier.clip(CircleShape).background(cs.primaryContainer.copy(alpha = 0.25f)).border(1.dp, cs.primary.copy(alpha = 0.35f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("$totalCount ${if (totalCount == 1) "item" else "items"} in queue", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                Text("$pct%", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            }
            LinearProgressIndicator(progress = { overallProgress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = cs.primary, trackColor = cs.surfaceContainerHighest)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier.weight(1f).clip(CircleShape).background(cs.primary).clickable(onClick = onTogglePauseAll).padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(if (anyPaused) "Resume All" else "Pause All", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = cs.onPrimary)
            }
            Box(
                modifier = Modifier.weight(1f).clip(CircleShape).background(cs.background.copy(alpha = 0.70f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.45f), CircleShape).clickable(onClick = onClearDone).padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Clear Done", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
            }
        }
    }
}

@Composable
internal fun ActiveDownloadItemCard(
    track: WorshipTrack,
    status: DownloadStatus,
    onTogglePause: () -> Unit,
    onCancel: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val shape = RoundedCornerShape(18.dp)
    val isDownloading = status is DownloadStatus.Downloading
    val isPaused = status is DownloadStatus.Paused || status is DownloadStatus.Failed
    val progress = when (status) {
        is DownloadStatus.Downloading -> status.progress
        is DownloadStatus.Paused -> status.progress
        else -> 0f
    }
    val statusText = when (status) {
        is DownloadStatus.Downloading -> "Downloading • ${(status.progress * 100).toInt()}%"
        is DownloadStatus.Queued -> "Queued • Waiting"
        is DownloadStatus.Paused -> "Paused • ${(status.progress * 100).toInt()}%"
        is DownloadStatus.Failed -> "Failed • ${status.reason}"
        is DownloadStatus.Completed -> "Completed"
    }
    val borderCol = if (isDownloading) cs.primary.copy(alpha = 0.40f) else cs.outlineVariant.copy(alpha = 0.45f)

    Column(
        modifier = Modifier.fillMaxWidth().clip(shape).background(cs.surfaceContainer.copy(alpha = if (glass.isDark) 0.72f else 0.90f)).border(1.dp, borderCol, shape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                WorshipArtwork(track.artworkUrl, track.title, Color(track.accentHue), Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(track.title, style = MaterialTheme.typography.labelLarge, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(statusText, style = MaterialTheme.typography.labelSmall, color = if (status is DownloadStatus.Failed) cs.error else if (isDownloading) cs.primary else cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(cs.background.copy(alpha = 0.70f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.45f), CircleShape).clickable(onClick = onTogglePause), Alignment.Center) {
                    PlayPauseGlyph(isPlaying = !isPaused, tint = cs.onSurface, size = 14.dp)
                }
                Box(Modifier.size(32.dp).clip(CircleShape).background(cs.background.copy(alpha = 0.70f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.45f), CircleShape).clickable(onClick = onCancel), Alignment.Center) {
                    CloseGlyphIcon(tint = cs.onSurfaceVariant, size = 14.dp)
                }
            }
        }
        if (isDownloading || status is DownloadStatus.Paused) {
            LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape), color = if (isDownloading) cs.primary else cs.secondary, trackColor = cs.surfaceContainerHighest)
        }
    }
}

@Composable
internal fun CompletedDownloadsCard(tracks: List<WorshipTrack>, onSelectTrack: (WorshipTrack) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier.fillMaxWidth().clip(shape).background(cs.surfaceContainer.copy(alpha = if (glass.isDark) 0.70f else 0.90f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.45f), shape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        tracks.forEachIndexed { index, track ->
            if (index > 0) HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.25f))
            Row(modifier = Modifier.fillMaxWidth().clickable { onSelectTrack(track) }, horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    WorshipArtwork(track.artworkUrl, track.title, Color(track.accentHue), Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.labelLarge, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artist, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                CheckCircleIcon(tint = cs.secondary)
            }
        }
    }
}

@Composable
private fun TuneSlidersIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f; val sw = 1.8.dp.toPx()
        listOf(7f, 12f, 17f).forEachIndexed { i, y ->
            drawLine(tint, Offset(4f * u, y * u), Offset(20f * u, y * u), sw, StrokeCap.Round)
            val cx = when (i) { 0 -> 15f; 1 -> 9f; else -> 14f }
            drawCircle(tint, 2.2f * u, Offset(cx * u, y * u))
        }
    }
}

@Composable
private fun DownloadingArrowIcon(tint: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f; val sw = 2.dp.toPx()
        drawCircle(tint, 9f * u, Offset(12f * u, 12f * u), style = Stroke(sw))
        drawLine(tint, Offset(12f * u, 7f * u), Offset(12f * u, 15.5f * u), sw, StrokeCap.Round)
        drawLine(tint, Offset(8.5f * u, 12.5f * u), Offset(12f * u, 16f * u), sw, StrokeCap.Round)
        drawLine(tint, Offset(15.5f * u, 12.5f * u), Offset(12f * u, 16f * u), sw, StrokeCap.Round)
    }
}

@Composable
private fun CheckCircleIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f; val sw = 2.dp.toPx()
        drawCircle(tint, 9f * u, Offset(12f * u, 12f * u), style = Stroke(sw))
        drawLine(tint, Offset(8.5f * u, 12.2f * u), Offset(11f * u, 14.8f * u), sw, StrokeCap.Round)
        drawLine(tint, Offset(11f * u, 14.8f * u), Offset(16f * u, 9.5f * u), sw, StrokeCap.Round)
    }
}
