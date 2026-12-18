package com.casipong.worshiphim.music.feature.player

import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.liquefiable
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
internal fun NowPlayingSwipeArtworkDeck(
    track: WorshipTrack,
    queue: List<WorshipTrack>,
    enabled: Boolean,
    liquidState: LiquidState,
    onPreviousTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onSelectTrack: (WorshipTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    val pages = remember(queue, track.id) {
        if (queue.any { it.id == track.id }) queue else listOf(track)
    }
    val currentIndex = remember(pages, track.id) {
        pages.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = currentIndex, pageCount = { pages.size })
    val latestTrackId by rememberUpdatedState(track.id)
    val latestIndex by rememberUpdatedState(currentIndex)
    val latestPages by rememberUpdatedState(pages)
    var userSwipedPending by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.interactionSource) {
        pagerState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> userSwipedPending = true
                is DragInteraction.Cancel -> userSwipedPending = false
            }
        }
    }

    LaunchedEffect(currentIndex, pages.size) {
        if (pagerState.currentPage != currentIndex && !pagerState.isScrollInProgress) {
            userSwipedPending = false
            pagerState.scrollToPage(currentIndex)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                if (!userSwipedPending) return@collect
                userSwipedPending = false
                val target = latestPages.getOrNull(settled) ?: return@collect
                if (target.id != latestTrackId) {
                    when {
                        settled == latestIndex + 1 -> onNextTrack()
                        settled == latestIndex - 1 -> onPreviousTrack()
                        else -> onSelectTrack(target)
                    }
                }
            }
    }

    HorizontalPager(
        state = pagerState,
        beyondViewportPageCount = 1,
        userScrollEnabled = enabled,
        key = { idx -> "${pages.getOrNull(idx)?.id ?: "page"}-$idx" },
        modifier = modifier.fillMaxSize().liquefiable(liquidState)
    ) { page ->
        val pageTrack = pages.getOrNull(page) ?: return@HorizontalPager
        Box(modifier = Modifier.fillMaxSize()) {
            FullBleedArtworkHeader(
                track = pageTrack,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}
