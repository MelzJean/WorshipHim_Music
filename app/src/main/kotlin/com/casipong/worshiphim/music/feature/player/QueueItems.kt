package com.casipong.worshiphim.music.feature.player

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.QueueEntry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.formatTrackSubtitleMeta
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.AnimatedEqualizerBars
import com.casipong.worshiphim.music.feature.home.WorshipArtwork
import com.casipong.worshiphim.music.feature.library.DragHandleIcon

@Composable
fun PinnedNowPlayingCard(
    track: WorshipTrack,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.75f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
    }
    val shape = RoundedCornerShape(24.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(if (glass.isDark) 10.dp else 4.dp, shape)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), shape)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WorshipArtwork(
            artworkUrl = track.artworkUrl,
            contentDescription = track.title,
            accentColor = Color(track.accentHue),
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
        )
        Column(modifier = Modifier.weight(1f)) {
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
        AnimatedEqualizerBars(isPlaying = isPlaying)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QueueTrackRow(
    entry: QueueEntry,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    isDragging: Boolean = false,
    dragHandleModifier: Modifier = Modifier,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (isDragging) {
        colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
    } else if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.60f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
    }
    val border = if (isDragging) {
        colorScheme.primary.copy(alpha = 0.70f)
    } else {
        colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.60f)
    }
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isDragging || !glass.isDark) Modifier.shadow(if (isDragging) 8.dp else 2.dp, shape) else Modifier)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, border, shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WorshipArtwork(
            artworkUrl = entry.track.artworkUrl,
            contentDescription = entry.track.title,
            accentColor = Color(entry.track.accentHue),
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.track.title,
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatTrackSubtitleMeta(entry.track),
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = entry.durationLabel,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant
        )
        Box(
            modifier = dragHandleModifier
                .size(36.dp),
            contentAlignment = Alignment.Center
        ) {
            DragHandleIcon(tint = if (isDragging) colorScheme.primary else colorScheme.onSurfaceVariant)
        }
    }
}

internal fun Modifier.queueDragHandle(
    trackId: String,
    listState: LazyListState,
    getOrder: () -> List<QueueEntry>,
    setOrder: (List<QueueEntry>) -> Unit,
    getOffset: () -> Float,
    setOffset: (Float) -> Unit,
    onDragStart: () -> Unit,
    onDragFinish: (commit: Boolean) -> Unit
): Modifier = pointerInput(trackId) {
    detectVerticalDragGestures(
        onDragStart = { onDragStart() },
        onDragEnd = { onDragFinish(true) },
        onDragCancel = { onDragFinish(false) },
        onVerticalDrag = { change, dragAmount ->
            change.consume()
            val nextOffset = getOffset() + dragAmount
            setOffset(nextOffset)
            val order = getOrder()
            val idx = order.indexOfFirst { it.track.id == trackId }
            val visible = listState.layoutInfo.visibleItemsInfo
            val curInfo = visible.firstOrNull { it.key == trackId } ?: return@detectVerticalDragGestures
            val centerY = curInfo.offset + curInfo.size / 2f + nextOffset
            val targetIdx = when {
                nextOffset > 0 && idx < order.lastIndex -> {
                    val nextInfo = visible.firstOrNull { it.key == order[idx + 1].track.id }
                    if (nextInfo != null && centerY > nextInfo.offset + nextInfo.size / 2f) idx + 1 else null
                }
                nextOffset < 0 && idx > 0 -> {
                    val prevInfo = visible.firstOrNull { it.key == order[idx - 1].track.id }
                    if (prevInfo != null && centerY < prevInfo.offset + prevInfo.size / 2f) idx - 1 else null
                }
                else -> null
            }
            if (targetIdx != null) {
                val swappedInfo = visible.firstOrNull { it.key == order[targetIdx].track.id }
                val mutable = order.toMutableList()
                val moved = mutable.removeAt(idx)
                mutable.add(targetIdx, moved)
                setOrder(mutable)
                val delta = (swappedInfo?.size ?: curInfo.size) + 10.dp.toPx()
                setOffset(nextOffset + if (targetIdx > idx) -delta else delta)
            }
        }
    )
}

internal fun formatQueueDuration(ms: Long): String {
    if (ms <= 0L) return "--:--"
    val totalSec = ms / 1000L
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}
