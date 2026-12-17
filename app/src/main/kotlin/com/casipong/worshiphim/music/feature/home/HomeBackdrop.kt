package com.casipong.worshiphim.music.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.distinctUntilChanged
import com.casipong.worshiphim.music.core.domain.model.AccentPaletteOption
import com.casipong.worshiphim.music.core.domain.model.HomeFeedContent
import com.casipong.worshiphim.music.core.domain.model.RefractionIntensity
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors

@Composable
fun AmbientRefractionBackdrop(modifier: Modifier = Modifier) {
    val glass = LocalLiquidGlassColors.current
    if (glass.accentPalette == AccentPaletteOption.MONOCHROME) return

    val colorScheme = MaterialTheme.colorScheme
    val intensityMultiplier = when (glass.refractionIntensity) {
        RefractionIntensity.SUBTLE -> 0.45f
        RefractionIntensity.BALANCED -> 1.0f
        RefractionIntensity.ULTRA_FROST -> 1.45f
    }
    val topLeftGlow = if (glass.isDark) {
        glass.accentViolet.copy(alpha = (0.25f * intensityMultiplier).coerceAtMost(1f))
    } else {
        colorScheme.primaryContainer.copy(alpha = (0.60f * intensityMultiplier).coerceAtMost(1f))
    }
    val midRightGlow = if (glass.isDark) {
        glass.accentGold.copy(alpha = (0.15f * intensityMultiplier).coerceAtMost(1f))
    } else {
        colorScheme.secondaryContainer.copy(alpha = (0.70f * intensityMultiplier).coerceAtMost(1f))
    }

    Canvas(modifier = modifier) {
        val violetCenter = Offset(x = size.width * 0.12f, y = size.height * 0.04f)
        val violetRadius = size.width * 0.68f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(topLeftGlow, Color.Transparent),
                center = violetCenter,
                radius = violetRadius
            ),
            radius = violetRadius,
            center = violetCenter
        )

        val goldCenter = Offset(x = size.width * 0.92f, y = size.height * 0.30f)
        val goldRadius = size.width * 0.62f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(midRightGlow, Color.Transparent),
                center = goldCenter,
                radius = goldRadius
            ),
            radius = goldRadius,
            center = goldCenter
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedBody(
    feed: HomeFeedContent,
    activeTrackId: String,
    isPlaying: Boolean,
    isLoadingMore: Boolean = false,
    isRefreshing: Boolean = false,
    isBackgroundRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onLoadMore: () -> Unit = {},
    onSelectTrack: (WorshipTrack) -> Unit,
    onSeeTrending: () -> Unit,
    onSeeHymns: () -> Unit,
    onSeeShelf: (String, List<WorshipTrack>) -> Unit = { _, _ -> },
    hasMiniPlayer: Boolean = false,
    listState: LazyListState = rememberLazyListState(
        initialFirstVisibleItemIndex = 0,
        initialFirstVisibleItemScrollOffset = 0
    ),
    modifier: Modifier = Modifier
) {
    val hasContent = feed.spotlight != null ||
        feed.quickPicks.isNotEmpty() ||
        feed.trending.isNotEmpty() ||
        feed.devotionalHymns.isNotEmpty() ||
        feed.extraShelves.isNotEmpty()

    LaunchedEffect(listState, hasContent, isLoadingMore, isRefreshing, isBackgroundRefreshing, feed.extraShelves.size) {
        if (!hasContent || isLoadingMore || isRefreshing || isBackgroundRefreshing) return@LaunchedEffect
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 2
        }
            .distinctUntilChanged()
            .collect { shouldLoadMore ->
                if (shouldLoadMore) onLoadMore()
            }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 16.dp, bottom = if (hasMiniPlayer) 180.dp else 104.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        item(key = "section_for_you") {
            val spotlight = feed.spotlight
            if (spotlight != null) {
                HeroSpotlightSection(
                    track = spotlight,
                    isPlayingCurrent = isPlaying && activeTrackId == spotlight.id,
                    onPlayClick = onSelectTrack
                )
            } else {
                HeroSpotlightSkeleton()
            }
        }
        if (feed.quickPicks.isNotEmpty()) {
            item(key = "section_quick_picks") {
                QuickWorshipPicksSection(
                    tracks = feed.quickPicks,
                    onTrackClick = onSelectTrack
                )
            }
        }

        if (feed.trending.isNotEmpty()) {
            item(key = "section_trending_ccm") {
                WorshipCarouselSection(
                    title = "Trending CCM & Gospel",
                    tracks = feed.trending,
                    onSeeAllClick = { onSeeShelf("Trending CCM & Gospel", feed.trending) },
                    onTrackClick = onSelectTrack
                )
            }
        }
        if (feed.devotionalHymns.isNotEmpty()) {
            item(key = "section_devotional_hymns") {
                WorshipCarouselSection(
                    title = "Hymns & Acoustic Devotion",
                    tracks = feed.devotionalHymns,
                    onSeeAllClick = { onSeeShelf("Hymns & Acoustic Devotion", feed.devotionalHymns) },
                    onTrackClick = onSelectTrack
                )
            }
        }
        items(items = feed.extraShelves, key = { "shelf_${it.id}" }) { shelf ->
            WorshipCarouselSection(
                title = shelf.title,
                tracks = shelf.tracks,
                onSeeAllClick = { onSeeShelf(shelf.title, shelf.tracks) },
                onTrackClick = onSelectTrack
            )
        }
        if (isLoadingMore) {
            item(key = "home-loading-more") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
    }
}