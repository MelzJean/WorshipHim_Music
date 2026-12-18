package com.casipong.worshiphim.music.feature.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.QueueEntry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.WorshipHaptics
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.lyrics.LyricsFloatingPill

@Composable
fun QueueScreen(
    currentTrack: WorshipTrack,
    isPlaying: Boolean,
    progress: Float,
    onSelectTrack: (WorshipTrack) -> Unit,
    onTogglePlay: () -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = remember(context) { (context.applicationContext as? WorshipHimApplication)?.container }
    val liveQueue by appContainer?.audioController?.queue?.collectAsState()
        ?: remember { mutableStateOf(emptyList()) }
    val isShuffled by appContainer?.audioController?.shuffleEnabled?.collectAsState()
        ?: remember { mutableStateOf(false) }

    val queueItems = remember(liveQueue, currentTrack.id) {
        liveQueue.filter { it.id != currentTrack.id }.distinctBy { it.id }.map { track ->
            QueueEntry(
                track = track,
                durationLabel = if (track.isLiveRadio) "LIVE" else formatQueueDuration(track.durationMs)
            )
        }
    }

    var localOrder by remember(queueItems) { mutableStateOf(queueItems) }
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val listState = rememberLazyListState()
    val onInspectTrack = LocalInspectTrack.current
    val scope = rememberCoroutineScope()
    val dismissOffsetY = remember { Animatable(0f) }
    val dismissConnection = rememberQueueDismissConnection(dismissOffsetY, scope, onDismiss)

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { translationY = dismissOffsetY.value }
            .nestedScroll(dismissConnection)
            .background(MaterialTheme.colorScheme.surface)
    ) {
        DynamicMeshBackdrop(track = currentTrack, modifier = Modifier.fillMaxSize())
        FullBleedArtworkHeader(track = currentTrack, modifier = Modifier.align(Alignment.TopCenter).alpha(0.38f))

        Column(modifier = Modifier.fillMaxSize()) {
            QueueTopHeader(
                isShuffled = isShuffled,
                onShuffleClick = { appContainer?.audioController?.toggleShuffle() },
                onDismiss = onDismiss,
                modifier = Modifier.queueHeaderSwipeDismiss(dismissOffsetY, scope, onDismiss)
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "now-playing-label") {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                item(key = "now-playing-card") {
                    PinnedNowPlayingCard(
                        track = currentTrack,
                        isPlaying = isPlaying,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                item(key = "playing-next-label") {
                    Text(
                        text = "PLAYING NEXT • ${queueItems.size} SONGS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
                    )
                }

                if (localOrder.isEmpty()) {
                    item(key = "queue-empty") {
                        Text(
                            text = "No upcoming songs in queue.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                } else {
                    items(items = localOrder, key = { it.track.id }) { entry ->
                        val isDragging = draggedId == entry.track.id
                        val dragModifier = Modifier.queueDragHandle(
                            trackId = entry.track.id,
                            listState = listState,
                            getOrder = { localOrder },
                            setOrder = {
                                localOrder = it
                                WorshipHaptics.tick(context)
                            },
                            getOffset = { dragOffsetY },
                            setOffset = { dragOffsetY = it },
                            onDragStart = {
                                draggedId = entry.track.id; dragOffsetY = 0f
                                WorshipHaptics.longPress(context)
                            },
                            onDragFinish = { commit ->
                                draggedId = null; dragOffsetY = 0f
                                if (commit) appContainer?.audioController?.reorderUpcomingQueue(localOrder.map { it.track })
                            }
                        )
                        QueueTrackRow(
                            entry = entry,
                            onClick = { onSelectTrack(entry.track) },
                            onLongClick = { onInspectTrack(entry.track) },
                            isDragging = isDragging,
                            dragHandleModifier = dragModifier,
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .zIndex(if (isDragging) 1f else 0f)
                                .then(if (!isDragging) Modifier.animateItem() else Modifier)
                                .graphicsLayer { translationY = if (isDragging) dragOffsetY else 0f }
                        )
                    }
                }
            }
        }

        LyricsFloatingPill(
            track = currentTrack,
            isPlaying = isPlaying,
            progress = progress,
            onTogglePlay = onTogglePlay,
            onPillClick = onDismiss,
            opaqueSurface = true,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun QueueTopHeader(
    isShuffled: Boolean,
    onShuffleClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) {
        colorScheme.surface.copy(alpha = 0.45f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.80f)
    }
    val btnBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.70f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Column(
        modifier = modifier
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
                modifier = Modifier.size(36.dp).clip(CircleShape).background(btnBg).border(1.dp, border, CircleShape).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) { ChevronDownIcon(tint = colorScheme.onSurface, size = 18.dp) }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "Up Next Queue", style = MaterialTheme.typography.titleLarge, color = colorScheme.onSurface)
                Text(text = "Contemporary Praise Radio", style = MaterialTheme.typography.labelSmall, color = colorScheme.secondary)
            }

            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(btnBg).border(1.dp, border, CircleShape).clickable(onClick = onShuffleClick),
                contentAlignment = Alignment.Center
            ) { ShuffleIcon(tint = if (isShuffled) colorScheme.secondary else colorScheme.primary, size = 18.dp) }
        }

        HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.30f else 0.50f))
    }
}
