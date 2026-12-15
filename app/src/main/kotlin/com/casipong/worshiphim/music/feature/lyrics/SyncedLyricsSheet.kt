package com.casipong.worshiphim.music.feature.lyrics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.LyricLine
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncedLyricsSheet(
    track: WorshipTrack,
    onSeekTo: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val container = remember(context) { (context.applicationContext as WorshipHimApplication).container }
    val vm: SyncedLyricsViewModel = viewModel(
        key = "lyrics-${track.id}",
        factory = SyncedLyricsViewModel.factory(track, container.database.savedTrackDao(), container.lrcLibDataSource)
    )
    val state by vm.uiState.collectAsState()
    val positionMs by container.audioController.currentPositionMs.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeColor = Color(0xFFCABEFF)
    val accentColor = Color(0xFFFABC45)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = 320.dp, max = 680.dp).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = track.title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(text = track.artist, style = MaterialTheme.typography.bodyMedium, color = accentColor)
                Text(text = "• ${state.sourceLabel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            when {
                state.isLoading -> Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = activeColor)
                }
                state.lines.isNotEmpty() -> SyncedLinesList(
                    lines = state.lines,
                    positionMs = positionMs,
                    activeColor = activeColor,
                    accentColor = accentColor,
                    onSeekTo = onSeekTo
                )
                state.plainLyrics.isNotEmpty() -> PlainLyricsList(state.plainLyrics, activeColor)
                else -> Text(
                    text = state.error ?: "No lyrics available.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
            Box(Modifier.padding(bottom = 24.dp))
        }
    }
}

@Composable
private fun SyncedLinesList(
    lines: List<LyricLine>,
    positionMs: Long,
    activeColor: Color,
    accentColor: Color,
    onSeekTo: (Long) -> Unit
) {
    val activeIndex = remember(lines, positionMs) {
        lines.indexOfLast { it.timestampMs <= positionMs }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState()
    LaunchedEffect(activeIndex) {
        if (lines.isNotEmpty()) {
            val target = (activeIndex - 2).coerceAtLeast(0)
            listState.animateScrollToItem(target)
        }
    }
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 24.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        itemsIndexed(lines, key = { i, line -> "${line.timestampMs}-$i" }) { index, line ->
            val active = index == activeIndex
            Text(
                text = line.text,
                style = if (active) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.bodyLarge,
                fontSize = if (active) 26.sp else 18.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                color = when {
                    active -> activeColor
                    index < activeIndex -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSeekTo(line.timestampMs) }
                    .padding(vertical = 6.dp, horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun PlainLyricsList(lines: List<String>, activeColor: Color) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            Text(
                text = "Unsynced lyrics",
                style = MaterialTheme.typography.labelLarge,
                color = activeColor,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        itemsIndexed(lines) { _, line ->
            Text(
                text = line,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
            )
        }
    }
}
