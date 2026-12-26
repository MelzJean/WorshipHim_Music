package com.casipong.worshiphim.music.feature.player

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.audio.MinusOneJobState
import com.casipong.worshiphim.music.core.audio.MinusOneModelState
import com.casipong.worshiphim.music.core.data.download.DownloadStatus
import com.casipong.worshiphim.music.core.domain.model.ExploreCategoryIcon
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.explore.ExploreCategoryGlyph
import com.casipong.worshiphim.music.feature.library.DownloadDoneIcon

@Composable
fun TrackInfoAndChordsSection(
    track: WorshipTrack,
    isLiked: Boolean,
    isPlaying: Boolean = false,
    isDownloaded: Boolean = false,
    downloadStatus: DownloadStatus? = null,
    isMinusOneEnabled: Boolean = false,
    minusOneState: MinusOneModelState = MinusOneModelState.NotDownloaded,
    minusOneJobState: MinusOneJobState = MinusOneJobState.Idle,
    onToggleLike: () -> Unit,
    onDownloadClick: () -> Unit = {},
    onMinusOneClick: () -> Unit = {},
    onArtistClick: () -> Unit,
    onOutputClick: () -> Unit,
    onSoakingClick: () -> Unit,
    onChordsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = track.title, style = MaterialTheme.typography.headlineLarge, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = track.artist, style = MaterialTheme.typography.bodyLarge, color = colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.clickable(onClick = onArtistClick))
            }
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape)
                    .background(if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.60f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f))
                    .border(1.dp, colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f), CircleShape)
                    .clickable(onClick = onToggleLike),
                contentAlignment = Alignment.Center
            ) { HeartIcon(filled = isLiked, tint = if (isLiked) colorScheme.secondary else colorScheme.onSurfaceVariant) }
        }

        val pillBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.70f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
        val pillBorder = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.50f else 0.60f)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item(key = "download-offline") {
                val dlLabel = when {
                    downloadStatus is DownloadStatus.Downloading -> "Saving ${(downloadStatus.progress * 100).toInt()}%"
                    downloadStatus is DownloadStatus.Queued -> "Queued..."
                    downloadStatus is DownloadStatus.Failed -> "Retry Save"
                    isDownloaded || downloadStatus is DownloadStatus.Completed -> "Offline"
                    else -> "Save Offline"
                }
                QuickActionPill(label = dlLabel, bg = pillBg, border = pillBorder, onClick = onDownloadClick) {
                    DownloadDoneIcon(tint = if (isDownloaded || downloadStatus is DownloadStatus.Completed) colorScheme.secondary else colorScheme.onSurfaceVariant, size = 14.dp)
                }
            }
            item(key = "usb-dac") {
                QuickActionPill(label = "USB-C DAC", bg = pillBg, border = pillBorder, onClick = onOutputClick) {
                    ExploreCategoryGlyph(icon = ExploreCategoryIcon.HEADPHONES, tint = colorScheme.primary, size = 14.dp)
                }
            }
            item(key = "sleep-timer") {
                QuickActionPill(label = "Sleep Timer", bg = pillBg, border = pillBorder, onClick = onSoakingClick) {
                    SleepMoonIcon(tint = colorScheme.secondary, size = 14.dp)
                }
            }
            item(key = "minus-one") {
                val jobForTrack = minusOneJobState.takeIf {
                    (it is MinusOneJobState.Preparing && it.trackId == track.id) ||
                        (it is MinusOneJobState.Error && it.trackId == track.id)
                }
                val minusLabel = when {
                    minusOneState is MinusOneModelState.Downloading -> "Minus-One ${(minusOneState.progress * 100).toInt()}%"
                    minusOneState is MinusOneModelState.Verifying -> "Verifying..."
                    jobForTrack is MinusOneJobState.Preparing -> {
                        val pct = (jobForTrack.progress * 100).toInt()
                        if (pct > 0) "Preparing AI $pct%" else "Preparing AI..."
                    }
                    jobForTrack is MinusOneJobState.Error -> "Minus-One Failed"
                    isMinusOneEnabled -> "Minus-One ON"
                    else -> "Minus-One"
                }
                val canToggleMinusOne = !track.isLiveRadio && (isPlaying || isMinusOneEnabled)
                val minusTint = when {
                    !canToggleMinusOne -> colorScheme.onSurfaceVariant
                    isMinusOneEnabled -> colorScheme.secondary
                    else -> colorScheme.primary
                }
                val minusBg = if (isMinusOneEnabled) colorScheme.secondary.copy(alpha = 0.18f) else pillBg
                val minusBorder = if (isMinusOneEnabled) colorScheme.secondary.copy(alpha = 0.65f) else pillBorder
                val minusTextColor = when {
                    !canToggleMinusOne -> colorScheme.onSurfaceVariant
                    isMinusOneEnabled -> colorScheme.secondary
                    else -> colorScheme.onSurface
                }
                QuickActionPill(
                    label = minusLabel,
                    bg = minusBg,
                    border = minusBorder,
                    textColor = minusTextColor,
                    enabled = canToggleMinusOne,
                    onClick = onMinusOneClick
                ) {
                    ExploreCategoryGlyph(icon = ExploreCategoryIcon.MUSIC_NOTE, tint = minusTint, size = 14.dp)
                }
            }
            item(key = "chords-lyrics") {
                QuickActionPill(label = "Chords • WorshipHim", bg = pillBg, border = pillBorder, onClick = onChordsClick) {
                    ExploreCategoryGlyph(icon = ExploreCategoryIcon.MUSIC_NOTE, tint = colorScheme.primary, size = 14.dp)
                }
            }
        }
    }
}

@Composable
internal fun QuickActionPill(
    label: String,
    bg: Color,
    border: Color,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.38f)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        icon()
        Text(text = label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = textColor)
    }
}
