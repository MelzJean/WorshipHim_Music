package com.casipong.worshiphim.music.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.ui.WorshipHaptics
import com.casipong.worshiphim.music.core.domain.model.BottomNavTab
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.ThemeModeOption
import com.casipong.worshiphim.music.core.ui.components.rememberHasAppUpdate
import com.casipong.worshiphim.music.core.ui.theme.ScreenTransitions
import com.casipong.worshiphim.music.core.ui.theme.WorshipHimTheme
import com.casipong.worshiphim.music.feature.explore.ExploreScreen
import com.casipong.worshiphim.music.feature.library.LibraryScreen
import com.casipong.worshiphim.music.feature.player.LocalInspectTrack
import com.casipong.worshiphim.music.feature.player.LocalOpenTrackMenu
import com.casipong.worshiphim.music.feature.player.NowPlayingScreen
import com.casipong.worshiphim.music.feature.player.SongInspectorHost
import com.casipong.worshiphim.music.feature.player.TrackActionMenuHost
import com.casipong.worshiphim.music.feature.playlist.PlaylistCatalogData
import com.casipong.worshiphim.music.feature.recap.StartupRecapHost
import com.casipong.worshiphim.music.feature.recap.StartupRecapResult
import com.casipong.worshiphim.music.feature.recap.WeeklyRecapLoader
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState

@Composable
fun HomeScreen(
    themeMode: ThemeModeOption,
    onThemeModeChange: (ThemeModeOption) -> Unit,
    onToggleTheme: () -> Unit,
    hideEmblemForSplash: Boolean = false,
    onEmblemPositioned: (Offset, Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var selectedGenre by rememberSaveable { mutableStateOf(HomeGenre.FOR_YOU) }
    var selectedTab by rememberSaveable { mutableStateOf(BottomNavTab.HOME) }
    var backStack by rememberSaveable(stateSaver = HomeBackStackSaver) { mutableStateOf(emptyList()) }
    val pushRoute: (HomeRoute) -> Unit = { backStack = backStack.pushRoute(it) }
    val popRoute: () -> Unit = { backStack = backStack.popRoute() }
    val replaceTopRoute: (HomeRoute) -> Unit = { backStack = backStack.replaceTopRoute(it) }
    val topRoute = backStack.lastOrNull()
    val activeChromeRoute = backStack.lastOrNull { !it.isFullScreenSheet }
    var hideBottomChromeInSettings by rememberSaveable { mutableStateOf(false) }
    val showBottomChrome = !(activeChromeRoute is HomeRoute.Settings && hideBottomChromeInSettings)
    val playback = rememberHomePlaybackBridge(selectedGenre = selectedGenre)
    val listState = rememberLazyListState(0, 0)
    var anchoredTop by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(playback.isInitialLoaded) { if (playback.isInitialLoaded && !anchoredTop) { listState.scrollToItem(0); anchoredTop = true } }
    val context = LocalContext.current
    val appContainer = remember(context) { (context.applicationContext as? WorshipHimApplication)?.container }
    val hasUnreadUpdates by (appContainer?.worshipUpdatesStore?.hasUnreadUpdates?.collectAsState(initial = false)
        ?: remember { mutableStateOf(false) })
    val hasAppUpdate = rememberHasAppUpdate()
    var startupRecap by remember { mutableStateOf<StartupRecapResult?>(null) }
    LaunchedEffect(appContainer) {
        if (appContainer != null) startupRecap = WeeklyRecapLoader.loadStartupRecap(context, appContainer)
    }
    BackHandler(enabled = selectedTab != BottomNavTab.HOME && backStack.isEmpty() && startupRecap == null) { selectedTab = BottomNavTab.HOME }
    val liquidState = rememberLiquidState()
    val sheetStateHolder = rememberSaveableStateHolder()
    CompositionLocalProvider(
        LocalInspectTrack provides { WorshipHaptics.longPress(context); pushRoute(HomeRoute.SongInspector(it)) },
        LocalOpenTrackMenu provides { pushRoute(HomeRoute.TrackActionMenu(it)) }
    ) {
    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(modifier = Modifier.fillMaxSize().liquefiable(liquidState)) {
            AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())
            SeasonalAtmosphereOverlay(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = ScreenTransitions.tabTransform(),
                label = "homeTabContent"
            ) { tab ->
                Column(modifier = Modifier.fillMaxSize()) {
                    when (tab) {
                        BottomNavTab.HOME -> {
                            HomeHeader(
                                selectedGenre = selectedGenre,
                                onGenreSelected = { selectedGenre = it },
                                onToggleTheme = onToggleTheme,
                                onSearchClick = { pushRoute(HomeRoute.Search) },
                                onUpdatesClick = { pushRoute(HomeRoute.Updates) },
                                onSettingsClick = { pushRoute(HomeRoute.Settings) },
                                hasUnreadUpdates = hasUnreadUpdates,
                                hasAppUpdate = hasAppUpdate,
                                hideEmblemForSplash = hideEmblemForSplash,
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
                                onSeeShelf = { title, tracks -> pushRoute(HomeRoute.Playlist(PlaylistCatalogData.forShelf(title, tracks))) },
                                onOpenConnectionStatus = { pushRoute(HomeRoute.ConnectionStatus) },
                                hasMiniPlayer = playback.displayTrack != null,
                                listState = listState
                            )
                        }
                        BottomNavTab.EXPLORE -> {
                            ExploreScreen(
                                onCategoryClick = { genre -> selectedGenre = genre; selectedTab = BottomNavTab.HOME },
                                onMinistryClick = { pushRoute(HomeRoute.Artist(it)) },
                                onSearchSubmit = { pushRoute(HomeRoute.Search) },
                                onToggleTheme = onToggleTheme,
                                onOpenRecentlyPlayed = { pushRoute(HomeRoute.RecentlyPlayed) },
                                onOpenPlaylist = { pushRoute(HomeRoute.Playlist(it)) },
                                onOpenLiked = { pushRoute(HomeRoute.Playlist(PlaylistCatalogData.forLikedTracks(it))) },
                                hasMiniPlayer = playback.displayTrack != null
                            )
                        }

                        BottomNavTab.LIBRARY -> {
                            LibraryScreen(
                                onOpenPlaylist = { pushRoute(HomeRoute.Playlist(PlaylistCatalogData.forPlaylist(it))) },
                                onCreatePlaylist = { pushRoute(HomeRoute.CreatePlaylist) },
                                onOpenSettings = { pushRoute(HomeRoute.Settings) },
                                onOpenLocalAudio = { pushRoute(HomeRoute.LocalAudio) },
                                onOpenRecap = { pushRoute(HomeRoute.Recap) },
                                onOpenTeamLineUp = { pushRoute(HomeRoute.TeamLineUp) },
                                onOpenRecentlyPlayed = { pushRoute(HomeRoute.RecentlyPlayed) },
                                onOpenLiked = { pushRoute(HomeRoute.Playlist(PlaylistCatalogData.forLikedTracks(it))) },
                                onOpenNowPlaying = { pushRoute(HomeRoute.NowPlaying) },
                                onToggleTheme = onToggleTheme,
                                hasMiniPlayer = playback.displayTrack != null
                            )
                        }
                    }
                }
            }
        }

        HomeOverlays(
            activeRoute = activeChromeRoute,
            stackDepth = backStack.size,
            isTopMost = activeChromeRoute != null && topRoute == activeChromeRoute,
            activeTrackId = playback.displayTrack?.id ?: "",
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            onSelectTrack = playback.onSelectTrack,
            onPushRoute = pushRoute,
            onReplaceTopRoute = replaceTopRoute,
            onPopRoute = popRoute,
            onOpenLibrary = { backStack = emptyList(); selectedTab = BottomNavTab.LIBRARY },
            onOpenExplore = { backStack = emptyList(); selectedTab = BottomNavTab.EXPLORE },
            onBottomChromeVisibilityChange = { visible -> hideBottomChromeInSettings = !visible }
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
            onMiniPlayerClick = { pushRoute(HomeRoute.NowPlaying) },
            onTabSelected = { backStack = emptyList(); selectedTab = it },
            modifier = Modifier.align(Alignment.BottomCenter),
            visible = showBottomChrome,
            liquidState = liquidState
        )

        val inspectorUnderNowPlaying = topRoute is HomeRoute.SongInspector &&
            backStack.dropLast(1).lastOrNull() is HomeRoute.NowPlaying
        val showNowPlaying = (topRoute is HomeRoute.NowPlaying || inspectorUnderNowPlaying) &&
            playback.displayTrack != null
        AnimatedVisibility(
            visible = showNowPlaying,
            enter = ScreenTransitions.sheetEnter,
            exit = ScreenTransitions.sheetExit
        ) {
            val track = playback.displayTrack ?: return@AnimatedVisibility
            sheetStateHolder.SaveableStateProvider(HomeRoute.NowPlaying.saveKey) {
                NowPlayingScreen(
                    track = track,
                    isPlaying = playback.displayPlaying,
                    progress = playback.displayProgress,
                    onProgressChange = playback.onSeekFraction,
                    onSelectTrack = playback.onSelectTrack,
                    onTogglePlay = playback.onTogglePlay,
                    onPreviousTrack = { playback.onStepTrack(-1) },
                    onNextTrack = { playback.onStepTrack(1) },
                    onDismiss = popRoute,
                    onOpenLyrics = { backStack = emptyList(); selectedTab = BottomNavTab.LIBRARY },
                    onOpenArtist = { pushRoute(HomeRoute.Artist(it)) },
                    onOpenTeamSync = { pushRoute(HomeRoute.TeamLineUp) },
                    onOpenAlbum = { pushRoute(HomeRoute.Playlist(it)) },
                    onOpenSettings = { pushRoute(HomeRoute.Settings) },
                    backHandlerEnabled = topRoute is HomeRoute.NowPlaying
                )
            }
        }
        val inspectedRoute = topRoute as? HomeRoute.SongInspector
        SongInspectorHost(
            inspectedTrack = inspectedRoute?.track, onDismiss = popRoute, onOpenTeamSync = { pushRoute(HomeRoute.TeamLineUp) },
            onOpenArtist = { pushRoute(HomeRoute.Artist(it)) }, onOpenAlbum = { pushRoute(HomeRoute.Playlist(it)) },
            onOpenSettings = { pushRoute(HomeRoute.Settings) }, backHandlerEnabled = inspectedRoute != null && startupRecap == null
        )
        TrackActionMenuHost(
            track = (topRoute as? HomeRoute.TrackActionMenu)?.track, onPlayNow = { playback.onSelectTrack(it); replaceTopRoute(HomeRoute.NowPlaying) },
            onOpenDetails = { replaceTopRoute(HomeRoute.SongInspector(it)) }, onOpenMinistry = { replaceTopRoute(HomeRoute.Artist(it)) }, onDismiss = popRoute
        )
        StartupRecapHost(
            startupRecap = startupRecap,
            onPlayTrack = { playback.onSelectTrack(it); pushRoute(HomeRoute.NowPlaying) },
            onContinueSet = { tracks -> tracks.firstOrNull()?.let { appContainer?.audioController?.loadQueue(tracks, it, autoPlay = true); pushRoute(HomeRoute.NowPlaying) } },
            onOpenMinistry = { pushRoute(HomeRoute.Artist(it)) },
            onOpenFullRecap = { pushRoute(HomeRoute.Recap) },
            onOpenLibrary = { backStack = emptyList(); selectedTab = BottomNavTab.LIBRARY },
            onDismiss = { startupRecap = null }
        )
    }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenDarkPreview() = WorshipHimTheme(darkTheme = true) { HomeScreen(ThemeModeOption.DARK_OBSIDIAN, {}, {}) }
