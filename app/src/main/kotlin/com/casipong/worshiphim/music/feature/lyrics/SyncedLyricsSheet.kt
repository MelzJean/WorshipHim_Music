package com.casipong.worshiphim.music.feature.lyrics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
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
        factory = SyncedLyricsViewModel.factory(track, container.lyricsRepository)
    )
    val state by vm.uiState.collectAsState()
    val positionMs by container.audioController.currentPositionMs.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showEditDialog by rememberSaveable { mutableStateOf(false) }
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
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = track.title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(text = track.artist, style = MaterialTheme.typography.bodyMedium, color = accentColor)
                        if (state.sourceLabel.isNotBlank()) {
                            Text(text = "• ${state.sourceLabel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { showEditDialog = true },
                    contentAlignment = Alignment.Center
                ) { EditPencilIcon(tint = MaterialTheme.colorScheme.onSurface) }
            }

            when {
                state.isLoading -> Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = activeColor)
                }
                state.isSynced && state.lines.isNotEmpty() -> SyncedLinesList(state.lines, positionMs, activeColor, onSeekTo)
                state.plainLyrics.isNotEmpty() -> PlainLyricsList(state.plainLyrics, activeColor)
                else -> LyricsEmptyState(
                    message = state.error ?: SyncedLyricsViewModel.EMPTY_LYRICS_MESSAGE,
                    onAddClick = { showEditDialog = true },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp)
                )
            }
            Box(Modifier.padding(bottom = 24.dp))
        }
    }

    if (showEditDialog) {
        LyricsEditDialog(
            songTitle = track.title,
            initialLyrics = state.rawLyrics,
            onDismiss = { showEditDialog = false },
            onSave = { vm.saveCustomLyrics(it) },
            artistName = track.artist,
            currentPositionMs = positionMs
        )
    }
}

@Composable
private fun SyncedLinesList(lines: List<LyricLine>, positionMs: Long, activeColor: Color, onSeekTo: (Long) -> Unit) {
    val activeIndex = remember(lines, positionMs) { lines.indexOfLast { it.timestampMs <= positionMs }.coerceAtLeast(0) }
    val listState = rememberLazyListState()
    LaunchedEffect(activeIndex) {
        if (lines.isNotEmpty()) listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
    }
    LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 24.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        itemsIndexed(lines, key = { i, line -> "${line.timestampMs}-$i" }) { index, line ->
            val active = index == activeIndex
            Text(
                text = line.text,
                style = if (active) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.bodyLarge,
                fontSize = if (active) 24.sp else 18.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                color = when {
                    active -> activeColor
                    index < activeIndex -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onSeekTo(line.timestampMs) }.padding(vertical = 6.dp, horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun PlainLyricsList(lines: List<String>, accentColor: Color) {
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        item { PlainLyricsPill(accentColor = accentColor) }
        itemsIndexed(lines) { _, line ->
            Text(text = line, fontSize = 19.sp, lineHeight = 28.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f), modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp))
        }
    }
}

@Composable
internal fun PlainLyricsPill(accentColor: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.clip(CircleShape)
            .background(accentColor.copy(alpha = 0.14f))
            .border(1.dp, accentColor.copy(alpha = 0.35f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(text = "Plain Lyrics", style = MaterialTheme.typography.labelMedium, color = accentColor)
    }
}

@Composable
internal fun LyricsEmptyState(message: String = SyncedLyricsViewModel.EMPTY_LYRICS_MESSAGE, onAddClick: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
        Canvas(modifier = Modifier.size(36.dp)) {
            val u = size.width / 24f; val stroke = 1.8.dp.toPx()
            listOf(6f to 16f, 10.5f to 20f, 15f to 14f).forEach { (y, endX) ->
                drawLine(tint.copy(alpha = 0.55f), Offset(4f * u, y * u), Offset(endX * u, y * u), stroke, StrokeCap.Round)
            }
            drawCircle(tint.copy(alpha = 0.55f), radius = 2.2f * u, center = Offset(17.5f * u, 17.5f * u))
        }
        Text(text = message, style = MaterialTheme.typography.bodyLarge, color = tint, textAlign = TextAlign.Center)
        if (onAddClick != null) { OutlinedButton(onClick = onAddClick) { Text("Add Lyrics") } }
    }
}

@Composable
internal fun EditPencilIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(4f * u, 20f * u); lineTo(8.5f * u, 19f * u); lineTo(19f * u, 8.5f * u)
            lineTo(15.5f * u, 5f * u); lineTo(5f * u, 15.5f * u); close()
        }
        drawPath(path, color = tint, style = stroke)
        drawLine(tint, Offset(13.5f * u, 7f * u), Offset(17f * u, 10.5f * u), stroke.width, StrokeCap.Round)
    }
}
