package com.casipong.worshiphim.music.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.audio.ActiveNetworkType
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

    Spacer(
        modifier = modifier.drawWithCache {
            val violetCenter = Offset(x = size.width * 0.12f, y = size.height * 0.04f)
            val violetRadius = size.width * 0.68f
            val violetBrush = Brush.radialGradient(
                colors = listOf(topLeftGlow, Color.Transparent),
                center = violetCenter,
                radius = violetRadius
            )
            val goldCenter = Offset(x = size.width * 0.92f, y = size.height * 0.30f)
            val goldRadius = size.width * 0.62f
            val goldBrush = Brush.radialGradient(
                colors = listOf(midRightGlow, Color.Transparent),
                center = goldCenter,
                radius = goldRadius
            )
            onDrawBehind {
                drawCircle(brush = violetBrush, radius = violetRadius, center = violetCenter)
                drawCircle(brush = goldBrush, radius = goldRadius, center = goldCenter)
            }
        }
    )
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
    onOpenConnectionStatus: () -> Unit = {},
    hasMiniPlayer: Boolean = false,
    listState: LazyListState = rememberLazyListState(0, 0),
    modifier: Modifier = Modifier
) {
    val hasContent = feed.spotlight != null || feed.quickPicks.isNotEmpty() || feed.trending.isNotEmpty() || feed.devotionalHymns.isNotEmpty() || feed.extraShelves.isNotEmpty()
    var failedArtworkIds by remember { mutableStateOf(emptySet<String>()) }
    val onArtFail: (String) -> Unit = { id -> failedArtworkIds = failedArtworkIds + id }
    fun List<WorshipTrack>.withCover() = filter { it.hasCoverPhoto && it.id !in failedArtworkIds }
    val visibleSpotlight = feed.spotlight?.takeIf { it.hasCoverPhoto && it.id !in failedArtworkIds }
    val visibleQuickPicks = feed.quickPicks.withCover(); val visibleTrending = feed.trending.withCover(); val visibleDevotional = feed.devotionalHymns.withCover()

    LaunchedEffect(listState, hasContent, isLoadingMore, isRefreshing, isBackgroundRefreshing, feed.extraShelves.size) {
        if (!hasContent || isLoadingMore || isRefreshing || isBackgroundRefreshing) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            info.totalItemsCount > 0 && (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - 5
        }.distinctUntilChanged().collect { if (it) onLoadMore() }
    }

    val context = LocalContext.current
    val appContainer = remember(context) { (context.applicationContext as? WorshipHimApplication)?.container }
    val networkType by appContainer?.networkQualityResolver?.networkType?.collectAsState() ?: remember { mutableStateOf(ActiveNetworkType.WIFI) }
    val isOffline = networkType == ActiveNetworkType.OFFLINE
    val downloadedEntities by appContainer?.database?.savedTrackDao()?.observeOfflineDownloads()?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) }
    val localTracks by appContainer?.catalogRepository?.localTracks?.collectAsState() ?: remember { mutableStateOf(emptyList()) }
    val offlineTracks = remember(downloadedEntities, localTracks) { (downloadedEntities.map { it.toDomain() } + localTracks).distinctBy { it.id } }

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
        if (isOffline) {
            item(key = "offline-banner") {
                val shape = RoundedCornerShape(14.dp)
                Text(
                    text = "Offline Mode • Playing downloaded & on-device worship",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), shape)
                        .clickable(onClick = onOpenConnectionStatus)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
            if (offlineTracks.isNotEmpty()) {
                item(key = "offline-library-shelf") {
                    WorshipCarouselSection(
                        title = "Downloaded & On-Device",
                        tracks = offlineTracks,
                        onSeeAllClick = { onSeeShelf("Downloaded & On-Device", offlineTracks) },
                        onTrackClick = onSelectTrack
                    )
                }
            }
        }
        item(key = "section_for_you", contentType = "spotlight") {
            if (visibleSpotlight != null) {
                HeroSpotlightSection(
                    track = visibleSpotlight,
                    isPlayingCurrent = isPlaying && activeTrackId == visibleSpotlight.id,
                    onPlayClick = onSelectTrack,
                    onArtworkFailed = { onArtFail(visibleSpotlight.id) }
                )
            } else {
                HeroSpotlightSkeleton()
            }
        }
        if (visibleQuickPicks.isNotEmpty()) {
            item(key = "section_quick_picks", contentType = "quick_picks") {
                QuickWorshipPicksSection(
                    tracks = visibleQuickPicks,
                    onTrackClick = onSelectTrack,
                    onArtworkFailed = onArtFail
                )
            }
        }

        if (visibleTrending.isNotEmpty()) {
            item(key = "section_trending_ccm", contentType = "carousel") {
                WorshipCarouselSection(
                    title = "Trending CCM & Gospel",
                    tracks = visibleTrending,
                    onSeeAllClick = { onSeeShelf("Trending CCM & Gospel", visibleTrending) },
                    onTrackClick = onSelectTrack,
                    onArtworkFailed = onArtFail
                )
            }
        }
        if (visibleDevotional.isNotEmpty()) {
            item(key = "section_devotional_hymns", contentType = "carousel") {
                WorshipCarouselSection(
                    title = "Hymns & Acoustic Devotion",
                    tracks = visibleDevotional,
                    onSeeAllClick = { onSeeShelf("Hymns & Acoustic Devotion", visibleDevotional) },
                    onTrackClick = onSelectTrack,
                    onArtworkFailed = onArtFail
                )
            }
        }
        items(items = feed.extraShelves, key = { "shelf_${it.id}" }, contentType = { "carousel" }) { shelf ->
            val shelfTracks = shelf.tracks.withCover()
            if (shelfTracks.isNotEmpty()) {
                WorshipCarouselSection(
                    title = shelf.title,
                    tracks = shelfTracks,
                    onSeeAllClick = { onSeeShelf(shelf.title, shelfTracks) },
                    onTrackClick = onSelectTrack,
                    onArtworkFailed = onArtFail
                )
            }
        }
        if (isLoadingMore) {
            item(key = "home-loading-more", contentType = "loading") {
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