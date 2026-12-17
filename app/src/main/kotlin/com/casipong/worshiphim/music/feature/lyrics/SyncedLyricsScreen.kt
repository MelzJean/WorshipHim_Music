package com.casipong.worshiphim.music.feature.lyrics

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.player.ChevronDownIcon
import com.casipong.worshiphim.music.feature.player.DynamicMeshBackdrop
import com.casipong.worshiphim.music.feature.player.KaraokeMicIcon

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
    val context = LocalContext.current
    val container = remember(context) { (context.applicationContext as WorshipHimApplication).container }
    val vm: SyncedLyricsViewModel = viewModel(
        key = "lyrics-${track.id}",
        factory = SyncedLyricsViewModel.factory(track, container.lyricsRepository)
    )
    val state by vm.uiState.collectAsState()
    val isKaraokeEnabled = track.sourceBadge == "AI Minus-One"
    val positionMs by container.audioController.currentPositionMs.collectAsState()
    val durationMs by container.audioController.durationMs.collectAsState()
    val totalMs = durationMs.coerceAtLeast(track.durationMs).coerceAtLeast(1L)
    val effectivePosMs = if (positionMs > 0L) positionMs else (progress * totalMs).toLong()
    val activeIndex = remember(effectivePosMs, state.lines) {
        state.lines.indexOfLast { it.timestampMs <= effectivePosMs }.coerceAtLeast(0)
    }
    var showEditDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        DynamicMeshBackdrop(track = track, modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            LyricsTopHeader(
                track = track,
                isKaraokeEnabled = isKaraokeEnabled,
                onToggleKaraoke = { container.audioController.setKaraokeModeEnabled(!isKaraokeEnabled) },
                onDismiss = onDismiss,
                onEditClick = { showEditDialog = true }
            )

            when {
                state.isLoading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
                state.isSynced && state.lines.isNotEmpty() -> {
                    val listState = rememberLazyListState()
                    LaunchedEffect(activeIndex) { listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0)) }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 24.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        itemsIndexed(state.lines, key = { i, line -> "${line.timestampMs}-$i" }) { index, line ->
                            LyricLineItem(
                                text = line.text,
                                isActive = index == activeIndex,
                                isNear = index == activeIndex + 1,
                                onClick = { onProgressChange((line.timestampMs.toFloat() / totalMs).coerceIn(0f, 1f)) }
                            )
                        }
                    }
                }
                state.plainLyrics.isNotEmpty() -> Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp).padding(bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PlainLyricsPill(accentColor = MaterialTheme.colorScheme.primary)
                    state.plainLyrics.forEach { line ->
                        Text(text = line, fontSize = 19.sp, lineHeight = 28.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                else -> Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LyricsEmptyState(message = state.error ?: SyncedLyricsViewModel.EMPTY_LYRICS_MESSAGE, onAddClick = { showEditDialog = true })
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

    if (showEditDialog) {
        LyricsEditDialog(
            songTitle = track.title,
            initialLyrics = state.rawLyrics,
            onDismiss = { showEditDialog = false },
            onSave = { vm.saveCustomLyrics(it) },
            artistName = track.artist,
            currentPositionMs = (progress * track.durationMs).toLong().coerceAtLeast(0L)
        )
    }
}

@Composable
private fun LyricsTopHeader(
    track: WorshipTrack,
    isKaraokeEnabled: Boolean,
    onToggleKaraoke: () -> Unit,
    onDismiss: () -> Unit,
    onEditClick: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) colorScheme.surface.copy(alpha = 0.40f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.80f)
    val btnBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.65f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    val btnBorder = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    val karaokeBg = if (isKaraokeEnabled) colorScheme.secondaryContainer.copy(alpha = 0.40f) else btnBg
    val karaokeBorder = if (isKaraokeEnabled) colorScheme.secondary.copy(alpha = 0.60f) else btnBorder
    val karaokeTint = if (isKaraokeEnabled) colorScheme.secondary else colorScheme.primary

    Column(modifier = Modifier.fillMaxWidth().background(headerBg).statusBarsPadding().padding(top = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(btnBg).border(1.dp, btnBorder, CircleShape).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) { ChevronDownIcon(tint = colorScheme.onSurface, size = 18.dp) }

            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = track.title, style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = track.artist, style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.clip(CircleShape).background(karaokeBg).border(1.dp, karaokeBorder, CircleShape)
                        .clickable(onClick = onToggleKaraoke).padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    KaraokeMicIcon(muted = isKaraokeEnabled, tint = karaokeTint, size = 15.dp)
                    Text(
                        text = if (isKaraokeEnabled) "Vocals Off" else "Karaoke",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isKaraokeEnabled) colorScheme.secondary else colorScheme.onSurface
                    )
                }
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(btnBg).border(1.dp, btnBorder, CircleShape).clickable(onClick = onEditClick),
                    contentAlignment = Alignment.Center
                ) { EditPencilIcon(tint = colorScheme.onSurface, size = 18.dp) }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.30f else 0.50f))
    }
}

@Composable
private fun LyricLineItem(text: String, isActive: Boolean, isNear: Boolean, onClick: () -> Unit) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    if (isActive) {
        val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.70f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
        val shape = RoundedCornerShape(24.dp)
        Box(
            modifier = Modifier.fillMaxWidth().shadow(if (glass.isDark) 16.dp else 6.dp, shape).clip(shape)
                .background(cardBg).border(1.dp, colorScheme.primary.copy(alpha = 0.40f), shape)
                .clickable(onClick = onClick).padding(16.dp)
        ) { Text(text = text, style = MaterialTheme.typography.displayLarge, color = colorScheme.onSurface) }
    } else {
        Text(
            text = text,
            style = if (isNear) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().alpha(if (isNear) 0.85f else 0.75f).clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}
