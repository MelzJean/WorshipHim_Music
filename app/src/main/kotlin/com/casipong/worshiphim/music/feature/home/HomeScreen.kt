package com.casipong.worshiphim.music.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.casipong.worshiphim.music.core.domain.model.BottomNavTab
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.PlaylistDetailData
import com.casipong.worshiphim.music.core.domain.model.ThemeModeOption
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.ui.theme.WorshipHimTheme
import com.casipong.worshiphim.music.feature.explore.ExploreScreen
import com.casipong.worshiphim.music.feature.library.LibraryScreen
import com.casipong.worshiphim.music.feature.player.NowPlayingScreen
import com.casipong.worshiphim.music.feature.playlist.PlaylistCatalogData
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState

@Composable
fun HomeScreen(
    themeMode: ThemeModeOption,
    onThemeModeChange: (ThemeModeOption) -> Unit,
    onToggleTheme: () -> Unit,
    onEmblemPositioned: (Offset, Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var selectedGenre by remember { mutableStateOf(HomeGenre.FOR_YOU) }
    var selectedTab by remember { mutableStateOf(BottomNavTab.HOME) }
    var isNowPlayingOpen by remember { mutableStateOf(false) }
    var isSearchOpen by remember { mutableStateOf(false) }
    var isSettingsOpen by remember { mutableStateOf(false) }
    var isLocalAudioOpen by remember { mutableStateOf(false) }
    var isCreatePlaylistOpen by remember { mutableStateOf(false) }
    var isRecapOpen by remember { mutableStateOf(false) }
    var isTeamLineUpOpen by remember { mutableStateOf(false) }
    var isUpdatesOpen by remember { mutableStateOf(false) }
    var isConnectionStatusOpen by remember { mutableStateOf(false) }
    var selectedMinistry by remember { mutableStateOf<WorshipMinistry?>(null) }
    var selectedPlaylist by remember { mutableStateOf<PlaylistDetailData?>(null) }

    val playback = rememberHomePlaybackBridge(selectedGenre = selectedGenre)
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = 0,
        initialFirstVisibleItemScrollOffset = 0
    )
    var anchoredTop by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(playback.isInitialLoaded) {
        if (playback.isInitialLoaded && !anchoredTop) {
            listState.scrollToItem(0)
            anchoredTop = true
        }
    }

    val hasOpenOverlay = isNowPlayingOpen || isSearchOpen || isSettingsOpen ||
        isLocalAudioOpen || isCreatePlaylistOpen || isRecapOpen ||
        isTeamLineUpOpen || isUpdatesOpen || isConnectionStatusOpen ||
        selectedMinistry != null || selectedPlaylist != null

    BackHandler(enabled = selectedTab != BottomNavTab.HOME && !hasOpenOverlay) {
        selectedTab = BottomNavTab.HOME
    }

    val liquidState = rememberLiquidState()

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(modifier = Modifier.fillMaxSize().liquefiable(liquidState)) {
            AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            when (selectedTab) {
                BottomNavTab.HOME -> {
                    HomeHeader(
                        selectedGenre = selectedGenre,
                        onGenreSelected = { selectedGenre = it },
                        onToggleTheme = onToggleTheme,
                        onSearchClick = { isSearchOpen = true },
                        onUpdatesClick = { isUpdatesOpen = true },
                        onSettingsClick = { isSettingsOpen = true },
                        onEmblemPositioned = onEmblemPositioned
                    )

                    HomeFeedBody(
                        feed = playback.feed,
                        activeTrackId = playback.displayTrack?.id ?: "",
                        isPlaying = playback.displayPlaying,
                        isLoadingMore = playback.isLoadingMore,
                        isRefreshing = playback.isLoading,
                        isBackgroundRefreshing = playback.isBackgroundRefreshing,
                        onRefresh = playback.onRefresh,
                        onLoadMore = playback.onLoadMore,
                        onSelectTrack = playback.onSelectTrack,
                        onSeeTrending = { selectedTab = BottomNavTab.EXPLORE },
                        onSeeHymns = { selectedTab = BottomNavTab.LIBRARY },
                        onSeeShelf = { title, tracks -> selectedPlaylist = PlaylistCatalogData.forShelf(title, tracks) },
                        hasMiniPlayer = playback.displayTrack != null,
                        listState = listState
                    )
                }

                BottomNavTab.EXPLORE -> {
                    ExploreScreen(
                        onCategoryClick = { genre ->
                            selectedGenre = genre
                            selectedTab = BottomNavTab.HOME
                        },
                        onMinistryClick = { selectedMinistry = it },
                        onSearchSubmit = { isSearchOpen = true },
                        onToggleTheme = onToggleTheme,
                        hasMiniPlayer = playback.displayTrack != null
                    )
                }

                BottomNavTab.LIBRARY -> {
                    LibraryScreen(
                        onOpenPlaylist = { selectedPlaylist = PlaylistCatalogData.forPlaylist(it) },
                        onCreatePlaylist = { isCreatePlaylistOpen = true },
                        onOpenSettings = { isSettingsOpen = true },
                        onOpenLocalAudio = { isLocalAudioOpen = true },
                        onOpenRecap = { isRecapOpen = true },
                        onOpenTeamLineUp = { isTeamLineUpOpen = true },
                        onOpenLiked = { selectedPlaylist = PlaylistCatalogData.forLikedTracks(it) },
                        onToggleTheme = onToggleTheme,
                        hasMiniPlayer = playback.displayTrack != null
                    )
                }
            }
        }

        HomeOverlays(
            isSearchOpen = isSearchOpen,
            isSettingsOpen = isSettingsOpen,
            isLocalAudioOpen = isLocalAudioOpen,
            isCreatePlaylistOpen = isCreatePlaylistOpen,
            isRecapOpen = isRecapOpen,
            isTeamLineUpOpen = isTeamLineUpOpen,
            isUpdatesOpen = isUpdatesOpen,
            isConnectionStatusOpen = isConnectionStatusOpen,
            isNowPlayingOpen = isNowPlayingOpen,
            selectedMinistry = selectedMinistry,
            selectedPlaylist = selectedPlaylist,
            activeTrackId = playback.displayTrack?.id ?: "",
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            onSelectTrack = playback.onSelectTrack,
            onSelectMinistry = { selectedMinistry = it },
            onSelectPlaylist = { selectedPlaylist = it },
            onDismissSearch = { isSearchOpen = false },
            onDismissSettings = { isSettingsOpen = false },
            onDismissLocalAudio = { isLocalAudioOpen = false },
            onDismissCreatePlaylist = { isCreatePlaylistOpen = false },
            onDismissRecap = { isRecapOpen = false },
            onDismissTeamLineUp = { isTeamLineUpOpen = false },
            onDismissUpdates = { isUpdatesOpen = false },
            onDismissConnectionStatus = { isConnectionStatusOpen = false },
            onOpenSettings = { isSettingsOpen = true },
            onOpenLocalAudio = { isLocalAudioOpen = true },
            onOpenCreatePlaylist = { isCreatePlaylistOpen = true },
            onOpenLibrary = { selectedTab = BottomNavTab.LIBRARY },
            onOpenExplore = { selectedTab = BottomNavTab.EXPLORE },
            onOpenTeamLineUp = { isTeamLineUpOpen = true },
            onOpenRecap = { isRecapOpen = true },
            onOpenNowPlaying = { isNowPlayingOpen = true }
        )
        }

        com.casipong.worshiphim.music.feature.player.PlaybackErrorBanner(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 170.dp)
        )
        FloatingBottomChrome(
            currentTrack = playback.displayTrack,
            isPlaying = playback.displayPlaying,
            progress = playback.displayProgress,
            selectedTab = selectedTab,
            onTogglePlay = playback.onTogglePlay,
            onMiniPlayerClick = { isNowPlayingOpen = true },
            onTabSelected = {
                isSearchOpen = false
                isSettingsOpen = false
                isLocalAudioOpen = false
                isCreatePlaylistOpen = false
                isRecapOpen = false
                isTeamLineUpOpen = false
                isUpdatesOpen = false
                isConnectionStatusOpen = false
                selectedMinistry = null
                selectedPlaylist = null
                selectedTab = it
            },
            modifier = Modifier.align(Alignment.BottomCenter),
            liquidState = liquidState
        )

        AnimatedVisibility(
            visible = isNowPlayingOpen && playback.displayTrack != null,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            val track = playback.displayTrack ?: return@AnimatedVisibility
            NowPlayingScreen(
                track = track,
                isPlaying = playback.displayPlaying,
                progress = playback.displayProgress,
                onProgressChange = playback.onSeekFraction,
                onSelectTrack = playback.onSelectTrack,
                onTogglePlay = playback.onTogglePlay,
                onPreviousTrack = { playback.onStepTrack(-1) },
                onNextTrack = { playback.onStepTrack(1) },
                onDismiss = { isNowPlayingOpen = false },
                onOpenLyrics = { isNowPlayingOpen = false; selectedTab = BottomNavTab.LIBRARY },
                onOpenArtist = { ministry -> isNowPlayingOpen = false; selectedMinistry = ministry },
                onOpenSettings = { isNowPlayingOpen = false; isSettingsOpen = true },
                backHandlerEnabled = isNowPlayingOpen
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenDarkPreview() {
    WorshipHimTheme(darkTheme = true) {
        HomeScreen(ThemeModeOption.DARK_OBSIDIAN, {}, {})
    }
}
