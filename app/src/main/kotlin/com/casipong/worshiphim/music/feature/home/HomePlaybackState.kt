package com.casipong.worshiphim.music.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.HomeFeedContent
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.ImagePrefetcher
import com.casipong.worshiphim.music.core.ui.WorshipHaptics


@Stable
class HomePlaybackBridge(
    val displayTrack: WorshipTrack?,
    val displayPlaying: Boolean,
    val displayProgress: Float,
    val feed: HomeFeedContent,
    val isInitialLoaded: Boolean = false,
    val isLoading: Boolean,
    val isBackgroundRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String?,
    val onSelectTrack: (WorshipTrack) -> Unit,
    val onTogglePlay: () -> Unit,
    val onSeekFraction: (Float) -> Unit,
    val onStepTrack: (Int) -> Unit,
    val onRetry: () -> Unit,
    val onLoadMore: () -> Unit = {},
    val onRefresh: () -> Unit = {}
)

@Composable
fun rememberHomePlaybackBridge(selectedGenre: HomeGenre): HomePlaybackBridge {
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as? WorshipHimApplication)?.container
    }
    val homeViewModel: HomeViewModel? = if (appContainer != null) {
        viewModel(
            factory = HomeViewModel.factory(
                catalogRepository = appContainer.catalogRepository,
                audioController = appContainer.audioController
            )
        )
    } else {
        null
    }

    LaunchedEffect(selectedGenre, homeViewModel) {
        if (homeViewModel != null && homeViewModel.uiState.value.selectedGenre != selectedGenre) {
            homeViewModel.selectGenre(selectedGenre)
        }
    }

    val homeState = homeViewModel?.uiState?.collectAsState()?.value
    val playbackState = appContainer?.audioController?.uiState?.collectAsState()?.value

    var activeTrack by remember { mutableStateOf<WorshipTrack?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackProgress by remember { mutableFloatStateOf(0.0f) }

    val feed = homeState?.feed ?: remember { HomeFeedContent(null, emptyList(), emptyList(), emptyList(), emptyList()) }
    val displayTrack = playbackState?.currentTrack ?: activeTrack
    val displayPlaying = if (playbackState?.currentTrack != null) playbackState.isPlaying else isPlaying
    val displayProgress = if (playbackState != null && playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        playbackProgress
    }

    val allTracks = remember(feed) {
        val spotList = feed.spotlight?.let { listOf(it) } ?: emptyList()
        (spotList + feed.quickPicks + feed.trending + feed.devotionalHymns + feed.extraShelves.flatMap { it.tracks })
            .distinctBy { it.id }
    }

    LaunchedEffect(allTracks) {
        if (allTracks.isNotEmpty()) {
            ImagePrefetcher.prefetchThumbnails(
                context = context,
                urls = allTracks.map { it.artworkUrl },
                maxCount = 8
            )
        }
    }

    return HomePlaybackBridge(
        displayTrack = displayTrack,
        displayPlaying = displayPlaying,
        displayProgress = displayProgress,
        feed = feed,
        isInitialLoaded = homeState?.isInitialLoaded ?: true,
        isLoading = homeState?.isManualRefreshing == true,
        isBackgroundRefreshing = homeState?.isBackgroundRefreshing == true,
        isLoadingMore = homeState?.isLoadingMore == true,
        errorMessage = homeState?.errorMessage,
        onSelectTrack = { track ->
            WorshipHaptics.tap(context)
            if (homeViewModel != null) {
                if (playbackState?.currentTrack?.id == track.id) {
                    appContainer.audioController.playPause()
                } else {
                    homeViewModel.playTrack(track)
                }
            } else if (activeTrack?.id == track.id) {
                isPlaying = !isPlaying
            } else {
                activeTrack = track
                playbackProgress = 0.15f
                isPlaying = true
            }
        },
        onTogglePlay = {
            if (appContainer != null) {
                if (playbackState?.currentTrack == null && displayTrack != null) {
                    homeViewModel?.playTrack(displayTrack)
                } else if (playbackState?.currentTrack != null) {
                    appContainer.audioController.playPause()
                }
            } else {
                isPlaying = !isPlaying
            }
        },
        onSeekFraction = { frac ->
            val dur = playbackState?.durationMs ?: 0L
            if (dur > 0L && appContainer != null) {
                appContainer.audioController.seekTo((frac * dur).toLong())
            } else {
                playbackProgress = frac
            }
        },
        onStepTrack = { delta ->
            if (playbackState?.currentTrack != null) {
                if (delta > 0) appContainer.audioController.skipNext()
                else appContainer.audioController.skipPrevious()
            } else if (allTracks.isNotEmpty()) {
                val idx = allTracks.indexOfFirst { it.id == activeTrack?.id }.coerceAtLeast(0)
                val nextIdx = (idx + delta + allTracks.size) % allTracks.size
                activeTrack = allTracks[nextIdx]
                playbackProgress = 0f
                isPlaying = true
            }
        },
        onRetry = { homeViewModel?.refresh(force = true) },
        onLoadMore = { homeViewModel?.loadMoreShelves() },
        onRefresh = { homeViewModel?.refresh(force = true) }
    )
}
