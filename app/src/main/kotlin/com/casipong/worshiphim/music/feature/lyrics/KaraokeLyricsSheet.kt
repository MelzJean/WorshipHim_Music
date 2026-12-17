package com.casipong.worshiphim.music.feature.lyrics

import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.KaraokeSeparationState
import com.casipong.worshiphim.music.feature.player.DynamicMeshBackdrop
import kotlinx.coroutines.launch

@Composable
fun KaraokeLyricsSheet(
    track: WorshipTrack,
    isPlaying: Boolean,
    progress: Float,
    onProgressChange: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    onNextTrack: () -> Unit,
    onExitKaraoke: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember(context) { (context.applicationContext as WorshipHimApplication).container }
    val scope = rememberCoroutineScope()
    var minusOneTrackId by remember { mutableStateOf<String?>(null) }
    var isAiSeparating by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    LaunchedEffect(isAiSeparating) {
        elapsedSec = 0
        while (isAiSeparating) {
            kotlinx.coroutines.delay(1_000L)
            elapsedSec += 1
        }
    }
    var lyricsTrack by remember { mutableStateOf(track) }
    LaunchedEffect(track.id) {
        if (track.id != minusOneTrackId) lyricsTrack = track
    }
    val vm: SyncedLyricsViewModel = viewModel(
        key = "lyrics-${lyricsTrack.id}",
        factory = SyncedLyricsViewModel.factory(lyricsTrack, container.lyricsRepository)
    )
    val state by vm.uiState.collectAsState()
    val positionMs by container.audioController.currentPositionMs.collectAsState()
    val durationMs by container.audioController.durationMs.collectAsState()
    val separationState by container.aiMinusOneClient.state.collectAsState()
    val aiStatusText = when (val s = separationState) {
        is KaraokeSeparationState.Loading -> "${s.stage} (${elapsedSec}s)"
        is KaraokeSeparationState.Error -> "Error: ${s.message}"
        else -> null
    }
    val totalMs = durationMs.coerceAtLeast(lyricsTrack.durationMs).coerceAtLeast(1L)
    val effectivePosMs = if (positionMs > 0L) positionMs else (progress * totalMs).toLong()
    val activeIndex = remember(effectivePosMs, state.lines) {
        state.lines.indexOfLast { it.timestampMs <= effectivePosMs }.coerceAtLeast(0)
    }

    BackHandler(enabled = backHandlerEnabled, onBack = onExitKaraoke)

    Box(modifier = modifier.fillMaxSize().background(Color(0xFF07090D))) {
        DynamicMeshBackdrop(track = track, modifier = Modifier.fillMaxSize())
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.58f)))

        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            KaraokeHeaderBar(track = track)

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.isLoading -> CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    state.isSynced && state.lines.isNotEmpty() -> {
                        val listState = rememberLazyListState()
                        LaunchedEffect(activeIndex) { listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0)) }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                            contentPadding = PaddingValues(top = 36.dp, bottom = 36.dp),
                            verticalArrangement = Arrangement.spacedBy(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            itemsIndexed(state.lines, key = { i, line -> "${line.timestampMs}-$i" }) { index, line ->
                                val isActive = index == activeIndex
                                val isNear = index == activeIndex + 1 || index == activeIndex - 1
                                Text(
                                    text = line.text,
                                    fontSize = if (isActive) 28.sp else if (isNear) 20.sp else 17.sp,
                                    lineHeight = if (isActive) 36.sp else 26.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isActive) Color.White else Color.White.copy(alpha = if (isNear) 0.65f else 0.35f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .then(
                                            if (isActive) Modifier.background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)).padding(14.dp)
                                            else Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                        .clickable { onProgressChange((line.timestampMs.toFloat() / totalMs).coerceIn(0f, 1f)) }
                                )
                            }
                        }
                    }
                    state.plainLyrics.isNotEmpty() -> Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        state.plainLyrics.forEach { line ->
                            Text(text = line, fontSize = 20.sp, lineHeight = 28.sp, color = Color.White, textAlign = TextAlign.Center)
                        }
                    }
                    else -> Text(
                        text = state.error ?: SyncedLyricsViewModel.EMPTY_LYRICS_MESSAGE,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.Center).padding(24.dp)
                    )
                }
            }

            KaraokeBottomControls(
                isPlaying = isPlaying,
                isAiSeparating = isAiSeparating,
                aiStatusText = aiStatusText,
                isMinusOneActive = track.id == minusOneTrackId,
                onAiMinusOne = {
                    if (isAiSeparating) {
                        container.aiMinusOneClient.cancel()
                        isAiSeparating = false
                        return@KaraokeBottomControls
                    }
                    isAiSeparating = true
                    Toast.makeText(context, "Preparing AI Minus-One instrumental...", Toast.LENGTH_SHORT).show()
                    scope.launch {
                        val result = container.aiMinusOneClient.getOrSeparateInstrumental(lyricsTrack)
                        isAiSeparating = false
                        result.onSuccess { instrumental ->
                            minusOneTrackId = instrumental.id
                            container.audioController.setKaraokeModeEnabled(false)
                            container.audioController.playTrack(instrumental, listOf(instrumental))
                            Toast.makeText(context, "Playing AI Minus-One instrumental", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            Toast.makeText(context, err.message ?: "AI Minus-One failed", Toast.LENGTH_LONG).show()
                        }
                    }
                },
                onTogglePlay = onTogglePlay,
                onNextTrack = onNextTrack,
                onExitKaraoke = onExitKaraoke
            )
        }
    }
}
