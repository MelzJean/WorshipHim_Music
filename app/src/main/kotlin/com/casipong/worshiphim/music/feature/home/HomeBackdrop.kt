package com.casipong.worshiphim.music.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.casipong.worshiphim.music.core.domain.model.HomeFeedContent
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.AccentGold
import com.casipong.worshiphim.music.core.ui.theme.AccentViolet
import com.casipong.worshiphim.music.core.ui.theme.LightPrimaryContainer
import com.casipong.worshiphim.music.core.ui.theme.LightSecondaryContainer
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors

@Composable
fun AmbientRefractionBackdrop(modifier: Modifier = Modifier) {
    val isDark = LocalLiquidGlassColors.current.isDark
    val topLeftGlow = if (isDark) {
        AccentViolet.copy(alpha = 0.25f)
    } else {
        LightPrimaryContainer.copy(alpha = 0.60f)
    }
    val midRightGlow = if (isDark) {
        AccentGold.copy(alpha = 0.15f)
    } else {
        LightSecondaryContainer.copy(alpha = 0.70f)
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
    onRefresh: () -> Unit = {},
    onLoadMore: () -> Unit = {},
    onSelectTrack: (WorshipTrack) -> Unit,
    onSeeTrending: () -> Unit,
    onSeeHymns: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasContent = feed.spotlight != null ||
        feed.quickPicks.isNotEmpty() ||
        feed.trending.isNotEmpty() ||
        feed.devotionalHymns.isNotEmpty() ||
        feed.extraShelves.isNotEmpty()

    val listState = rememberLazyListState()

    LaunchedEffect(listState, hasContent, isLoadingMore, feed.extraShelves.size) {
        if (!hasContent || isLoadingMore) return@LaunchedEffect
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && (total <= 5 || lastVisible >= total - 3)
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
        contentPadding = PaddingValues(top = 16.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        if (!hasContent) {
            item(key = "home-loading") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 96.dp, start = 24.dp, end = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Loading worship music...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        feed.spotlight?.let { spotlight ->
            item(key = "hero-spotlight") {
                HeroSpotlightSection(
                    track = spotlight,
                    isPlayingCurrent = isPlaying && activeTrackId == spotlight.id,
                    onPlayClick = onSelectTrack
                )
            }
        }
        if (feed.quickPicks.isNotEmpty()) {
            item(key = "quick-picks") {
                QuickWorshipPicksSection(
                    tracks = feed.quickPicks,
                    onTrackClick = onSelectTrack
                )
            }
        }

        if (feed.trending.isNotEmpty()) {
            item(key = "trending-ccm") {
                WorshipCarouselSection(
                    title = "Trending CCM & Gospel",
                    tracks = feed.trending,
                    onSeeAllClick = onSeeTrending,
                    onTrackClick = onSelectTrack
                )
            }
        }
        if (feed.devotionalHymns.isNotEmpty()) {
            item(key = "devotional-hymns") {
                WorshipCarouselSection(
                    title = "Hymns & Acoustic Devotion",
                    tracks = feed.devotionalHymns,
                    onSeeAllClick = onSeeHymns,
                    onTrackClick = onSelectTrack
                )
            }
        }
        items(items = feed.extraShelves, key = { it.id }) { shelf ->
            WorshipCarouselSection(
                title = shelf.title,
                tracks = shelf.tracks,
                onSeeAllClick = onSeeTrending,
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