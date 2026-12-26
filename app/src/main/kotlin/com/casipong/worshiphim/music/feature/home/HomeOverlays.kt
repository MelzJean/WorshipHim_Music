package com.casipong.worshiphim.music.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import com.casipong.worshiphim.music.core.domain.model.ThemeModeOption
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.domain.model.WorshipUpdateDestination
import com.casipong.worshiphim.music.core.ui.theme.ScreenTransitions
import com.casipong.worshiphim.music.feature.artist.ArtistProfileScreen
import com.casipong.worshiphim.music.feature.downloads.DownloadsQueueScreen
import com.casipong.worshiphim.music.feature.library.LocalAudioScreen
import com.casipong.worshiphim.music.feature.library.RecentlyPlayedScreen
import com.casipong.worshiphim.music.feature.lineup.TeamLineUpScreen
import com.casipong.worshiphim.music.feature.minusone.MinusOneReadyScreen
import com.casipong.worshiphim.music.feature.offline.ConnectionStatusScreen
import com.casipong.worshiphim.music.feature.playlist.CreatePlaylistScreen
import com.casipong.worshiphim.music.feature.playlist.PlaylistCatalogData
import com.casipong.worshiphim.music.feature.playlist.PlaylistDetailScreen
import com.casipong.worshiphim.music.feature.recap.WorshipRecapScreen
import com.casipong.worshiphim.music.feature.search.SearchResultsScreen
import com.casipong.worshiphim.music.feature.settings.SettingsScreen
import com.casipong.worshiphim.music.feature.updates.WorshipUpdatesScreen

@Composable
fun HomeOverlays(
    activeRoute: HomeRoute?,
    stackDepth: Int,
    isTopMost: Boolean,
    activeTrackId: String,
    themeMode: ThemeModeOption,
    onThemeModeChange: (ThemeModeOption) -> Unit,
    onSelectTrack: (WorshipTrack) -> Unit,
    onPushRoute: (HomeRoute) -> Unit,
    onReplaceTopRoute: (HomeRoute) -> Unit,
    onPopRoute: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenExplore: () -> Unit,
    onBottomChromeVisibilityChange: (Boolean) -> Unit = {}
) {
    val saveableStateHolder = rememberSaveableStateHolder()
    AnimatedContent(
        targetState = activeRoute to stackDepth,
        contentKey = { (route, _) -> route?.saveKey ?: "none" },
        transitionSpec = {
            when {
                targetState.first == null -> EnterTransition.None togetherWith ScreenTransitions.drillExit
                initialState.first == null -> ScreenTransitions.drillEnter togetherWith ExitTransition.None
                targetState.second >= initialState.second ->
                    ScreenTransitions.drillEnter togetherWith fadeOut(tween(180))
                else -> fadeIn(tween(180)) togetherWith ScreenTransitions.drillExit
            }
        },
        label = "homeOverlaysContent"
    ) { (route, _) ->
        if (route == null) return@AnimatedContent
        val backEnabled = isTopMost && route == activeRoute
        saveableStateHolder.SaveableStateProvider(route.saveKey) {
            when (route) {
                HomeRoute.Search -> SearchResultsScreen(
                    onSelectTrack = onSelectTrack,
                    onOpenNowPlaying = { onPushRoute(HomeRoute.NowPlaying) },
                    onSelectMinistry = { onPushRoute(HomeRoute.Artist(it)) },
                    onSelectPlaylist = { onPushRoute(HomeRoute.Playlist(PlaylistCatalogData.forPlaylist(it))) },
                    onDismiss = onPopRoute,
                    hasMiniPlayer = activeTrackId.isNotBlank(),
                    backHandlerEnabled = backEnabled
                )
                is HomeRoute.Artist -> ArtistProfileScreen(
                    ministry = route.ministry,
                    activeTrackId = activeTrackId,
                    onSelectTrack = onSelectTrack,
                    onAlbumClick = { onPushRoute(HomeRoute.Playlist(it)) },
                    onDismiss = onPopRoute,
                    backHandlerEnabled = backEnabled
                )
                is HomeRoute.Playlist -> PlaylistDetailScreen(
                    detail = route.detail,
                    activeTrackId = activeTrackId,
                    onSelectTrack = onSelectTrack,
                    onOpenQueue = { onPushRoute(HomeRoute.NowPlaying) },
                    onDismiss = onPopRoute,
                    backHandlerEnabled = backEnabled
                )
                HomeRoute.Settings -> SettingsScreen(
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    onOpenLocalAudio = { onPushRoute(HomeRoute.LocalAudio) },
                    onOpenDownloadsQueue = { onPushRoute(HomeRoute.DownloadsQueue) },
                    onOpenTeamLineUp = { onPushRoute(HomeRoute.TeamLineUp) },
                    onOpenRecap = { onPushRoute(HomeRoute.Recap()) },
                    onBottomChromeVisibilityChange = onBottomChromeVisibilityChange,
                    onDismiss = onPopRoute,
                    backHandlerEnabled = backEnabled
                )
                HomeRoute.DownloadsQueue -> DownloadsQueueScreen(
                    onSelectTrack = { onSelectTrack(it); onPushRoute(HomeRoute.NowPlaying) },
                    onOpenSettings = { onPushRoute(HomeRoute.Settings) },
                    onOpenLocalFiles = { onPushRoute(HomeRoute.LocalAudio) },
                    onDismiss = onPopRoute,
                    backHandlerEnabled = backEnabled
                )
                HomeRoute.RecentlyPlayed -> RecentlyPlayedScreen(
                    onSelectTrack = { onSelectTrack(it); onPushRoute(HomeRoute.NowPlaying) },
                    onOpenRecap = { onPushRoute(HomeRoute.Recap()) },
                    onDismiss = onPopRoute,
                    backHandlerEnabled = backEnabled
                )
                HomeRoute.LocalAudio -> LocalAudioScreen(
                    onSelectTrack = { onSelectTrack(it); onPushRoute(HomeRoute.NowPlaying) },
                    onDismiss = onPopRoute,
                    backHandlerEnabled = backEnabled
                )
                HomeRoute.CreatePlaylist -> CreatePlaylistScreen(
                    onSavePlaylist = { onReplaceTopRoute(HomeRoute.Playlist(it)) },
                    onDismiss = onPopRoute,
                    backHandlerEnabled = backEnabled
                )
                is HomeRoute.Recap -> WorshipRecapScreen(
                    initialPeriod = route.initialPeriod,
                    onSelectTrack = { onSelectTrack(it); onPushRoute(HomeRoute.NowPlaying) },
                    onSelectMinistry = { onPushRoute(HomeRoute.Artist(it)) },
                    onDismiss = onPopRoute,
                    backHandlerEnabled = backEnabled
                )
                HomeRoute.TeamLineUp -> TeamLineUpScreen(
                    onSelectTrack = { onSelectTrack(it); onPushRoute(HomeRoute.NowPlaying) },
                    onOpenNowPlaying = { onPushRoute(HomeRoute.NowPlaying) },
                    onDismiss = onPopRoute,
                    backHandlerEnabled = backEnabled
                )
                HomeRoute.MinusOneReady -> {
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    val audio = (ctx.applicationContext as? com.casipong.worshiphim.music.WorshipHimApplication)?.container?.audioController
                    MinusOneReadyScreen(
                        activeTrackId = activeTrackId,
                        onPlayMinusOneTrack = { track, queue ->
                            if (audio != null) audio.playTrack(track, queue) else onSelectTrack(track)
                            onPushRoute(HomeRoute.NowPlaying)
                        },
                        onDismiss = onPopRoute,
                        backHandlerEnabled = backEnabled
                    )
                }
                HomeRoute.Updates -> WorshipUpdatesScreen(
                    onNavigate = { destination ->
                        when (destination) {
                            is WorshipUpdateDestination.PlayTrack -> {
                                onSelectTrack(destination.track)
                                onPushRoute(HomeRoute.NowPlaying)
                            }
                            WorshipUpdateDestination.OpenDownloads -> onPushRoute(HomeRoute.DownloadsQueue)
                            WorshipUpdateDestination.OpenLibrary -> onOpenLibrary()
                            WorshipUpdateDestination.OpenTeamLineUp -> onPushRoute(HomeRoute.TeamLineUp)
                            WorshipUpdateDestination.OpenSettingsUpdate -> onPushRoute(HomeRoute.Settings)
                        }
                    },
                    onDismiss = onPopRoute,
                    backHandlerEnabled = backEnabled
                )
                HomeRoute.ConnectionStatus -> ConnectionStatusScreen(
                    onOpenLibrary = onOpenLibrary,
                    onOpenExplore = onOpenExplore,
                    onOpenCreatePlaylist = { onPushRoute(HomeRoute.CreatePlaylist) },
                    onOpenLocalFiles = { onPushRoute(HomeRoute.LocalAudio) },
                    onDismiss = onPopRoute,
                    backHandlerEnabled = backEnabled
                )
                HomeRoute.NowPlaying, is HomeRoute.SongInspector, is HomeRoute.TrackActionMenu -> Unit
            }
        }
    }
}
