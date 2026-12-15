package com.casipong.worshiphim.music.feature.lyrics

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.SyncedLyricLine
import com.casipong.worshiphim.music.core.domain.model.WorshipLyricsCatalog
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.player.ChevronDownIcon
import com.casipong.worshiphim.music.feature.player.DynamicMeshBackdrop

@Composable
fun SyncedLyricsScreen(
    track: WorshipTrack,
    isPlaying: Boolean,
    progress: Float,
    onProgressChange: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val lines = remember(track.id) { WorshipLyricsCatalog.lyricsForTrack(track.id) }
    val activeIndex = remember(progress, lines) {
        val idx = lines.indexOfLast { progress >= it.progressMarker - 0.12f }
        if (idx < 0) 0 else idx
    }

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        DynamicMeshBackdrop(track = track, modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            LyricsTopHeader(track = track, onDismiss = onDismiss)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 28.dp)
                    .padding(bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)
            ) {
                lines.forEachIndexed { index, line ->
                    LyricLineItem(
                        line = line,
                        isActive = index == activeIndex,
                        isNear = index == activeIndex + 1,
                        onClick = { onProgressChange(line.progressMarker) }
                    )
                }
            }
        }

        LyricsFloatingPill(
            track = track,
            isPlaying = isPlaying,
            progress = progress,
            onTogglePlay = onTogglePlay,
            onPillClick = onDismiss,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun LyricsTopHeader(
    track: WorshipTrack,
    onDismiss: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) {
        colorScheme.surface.copy(alpha = 0.40f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.80f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBg)
            .statusBarsPadding()
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.65f)
                        else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
                    )
                    .border(
                        1.dp,
                        colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f),
                        CircleShape
                    )
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                ChevronDownIcon(tint = colorScheme.onSurface, size = 18.dp)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.size(36.dp))
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.30f else 0.50f)
        )
    }
}

@Composable
private fun LyricLineItem(
    line: SyncedLyricLine,
    isActive: Boolean,
    isNear: Boolean,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme

    if (isActive) {
        val cardBg = if (glass.isDark) {
            colorScheme.surfaceContainer.copy(alpha = 0.70f)
        } else {
            colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
        }
        val shape = RoundedCornerShape(24.dp)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(if (glass.isDark) 16.dp else 6.dp, shape)
                .clip(shape)
                .background(cardBg)
                .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), shape)
                .clickable(onClick = onClick)
                .padding(16.dp)
        ) {
            Text(
                text = line.text,
                style = MaterialTheme.typography.displayLarge,
                color = colorScheme.onSurface
            )
        }
    } else {
        Text(
            text = line.text,
            style = if (isNear) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (isNear) 0.85f else 0.75f)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}
