package com.casipong.worshiphim.music.feature.player

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.data.download.DownloadStatus
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.WorshipArtwork
import com.casipong.worshiphim.music.feature.library.DownloadDoneIcon

@Composable
internal fun TrackActionMenuHeader(
    track: WorshipTrack,
    specs: AudioTechnicalSpecs,
    isLiked: Boolean,
    onToggleLike: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val likeBg = if (isLiked) Color(0xFFF43F5E).copy(alpha = 0.16f) else colorScheme.surfaceContainerHigh
    val likeBorder = if (isLiked) Color(0xFFFB7185).copy(alpha = 0.60f)
    else colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.50f else 0.65f)
    val likeTint = if (isLiked) Color(0xFFFB7185) else colorScheme.onSurfaceVariant

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WorshipArtwork(
            artworkUrl = track.artworkUrl,
            contentDescription = track.title,
            accentColor = Color(track.accentHue),
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${track.artist} • ${specs.durationAndEra}",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = specs.codecContainer,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = colorScheme.secondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colorScheme.secondaryContainer.copy(alpha = 0.35f))
                        .border(1.dp, colorScheme.secondary.copy(alpha = 0.40f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
                Text(
                    text = listOfNotNull(specs.musicalKey, specs.tempoBpm).joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(likeBg)
                .border(1.dp, likeBorder, CircleShape)
                .clickable(onClick = onToggleLike),
            contentAlignment = Alignment.Center
        ) {
            HeartIcon(filled = isLiked, tint = likeTint, size = 20.dp)
        }
    }
}

@Composable
internal fun TrackActionQuickGrid(
    isDownloaded: Boolean,
    downloadStatus: DownloadStatus?,
    onPlayNow: () -> Unit,
    onPlayNext: () -> Unit,
    onPlaylist: () -> Unit,
    onDownload: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val tileBg = if (glass.isDark) colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
    else colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
    val tileBorder = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    val dlLabel = when (downloadStatus) {
        is DownloadStatus.Downloading -> "${(downloadStatus.progress * 100).toInt()}%"
        is DownloadStatus.Queued -> "Queued"
        else -> if (isDownloaded) "Saved" else "Download"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(colorScheme.primary)
                .clickable(onClick = onPlayNow)
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PlayTriangleFilledIcon(tint = colorScheme.onPrimary, size = 20.dp)
            Text(
                text = "Play Now",
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }

        QuickGridTile("Play Next", tileBg, tileBorder, onPlayNext, Modifier.weight(1f)) {
            PlayNextIcon(tint = colorScheme.primary, size = 20.dp)
        }
        QuickGridTile("Playlist", tileBg, tileBorder, onPlaylist, Modifier.weight(1f)) {
            QueueAddListIcon(tint = colorScheme.secondary, size = 20.dp)
        }
        QuickGridTile(dlLabel, tileBg, tileBorder, onDownload, Modifier.weight(1f)) {
            DownloadDoneIcon(tint = colorScheme.primary, size = 20.dp)
        }
    }
}

@Composable
private fun QuickGridTile(
    label: String,
    bg: Color,
    border: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        icon()
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlayTriangleFilledIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.28f, h * 0.18f)
            lineTo(w * 0.82f, h * 0.50f)
            lineTo(w * 0.28f, h * 0.82f)
            close()
        }
        drawPath(path, tint)
    }
}
