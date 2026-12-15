package com.casipong.worshiphim.music.feature.home

import androidx.compose.runtime.Composable
import com.casipong.worshiphim.music.core.domain.model.PlaylistDetailData
import com.casipong.worshiphim.music.core.domain.model.ThemeModeOption
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.domain.model.WorshipUpdateDestination
import com.casipong.worshiphim.music.feature.artist.ArtistProfileScreen
import com.casipong.worshiphim.music.feature.explore.ExploreCatalogData
import com.casipong.worshiphim.music.feature.library.LibraryCatalogData
import com.casipong.worshiphim.music.feature.library.LocalAudioScreen
import com.casipong.worshiphim.music.feature.lineup.TeamLineUpScreen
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
    isSearchOpen: Boolean,
    isSettingsOpen: Boolean,
    isLocalAudioOpen: Boolean,
    isCreatePlaylistOpen: Boolean,
    isRecapOpen: Boolean,
    isTeamLineUpOpen: Boolean,
    isUpdatesOpen: Boolean,
    isConnectionStatusOpen: Boolean = false,
    isNowPlayingOpen: Boolean = false,
    selectedMinistry: WorshipMinistry?,
    selectedPlaylist: PlaylistDetailData?,
    activeTrackId: String,
    themeMode: ThemeModeOption,
    onThemeModeChange: (ThemeModeOption) -> Unit,
    onSelectTrack: (WorshipTrack) -> Unit,
    onSelectMinistry: (WorshipMinistry?) -> Unit,
    onSelectPlaylist: (PlaylistDetailData?) -> Unit,
    onDismissSearch: () -> Unit,
    onDismissSettings: () -> Unit,
    onDismissLocalAudio: () -> Unit,
    onDismissCreatePlaylist: () -> Unit,
    onDismissRecap: () -> Unit,
    onDismissTeamLineUp: () -> Unit,
    onDismissUpdates: () -> Unit,
    onDismissConnectionStatus: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenLocalAudio: () -> Unit,
    onOpenCreatePlaylist: () -> Unit = {},
    onOpenLibrary: () -> Unit = {},
    onOpenExplore: () -> Unit = {},
    onOpenTeamLineUp: () -> Unit,
    onOpenRecap: () -> Unit,
    onOpenNowPlaying: () -> Unit
) {
    if (isSearchOpen) {
        SearchResultsScreen(
            onSelectTrack = onSelectTrack,
            onSelectMinistry = { ministry ->
                onSelectMinistry(ministry)
                onDismissSearch()
            },
            onSelectPlaylist = { item ->
                onSelectPlaylist(PlaylistCatalogData.forPlaylist(item))
                onDismissSearch()
            },
            onDismiss = onDismissSearch
        )
    }

    selectedMinistry?.let { ministry ->
        ArtistProfileScreen(
            ministry = ministry,
            activeTrackId = activeTrackId,
            onSelectTrack = onSelectTrack,
            onAlbumClick = { album ->
                onSelectPlaylist(PlaylistCatalogData.forAlbum(album))
            },
            onDismiss = { onSelectMinistry(null) },
            backHandlerEnabled = !isNowPlayingOpen && selectedPlaylist == null
        )
    }

    selectedPlaylist?.let { detail ->
        PlaylistDetailScreen(
            detail = detail,
            activeTrackId = activeTrackId,
            onSelectTrack = onSelectTrack,
            onOpenQueue = onOpenNowPlaying,
            onDismiss = { onSelectPlaylist(null) },
            backHandlerEnabled = !isNowPlayingOpen
        )
    }

    if (isSettingsOpen) {
        SettingsScreen(
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            onOpenLocalAudio = {
                onDismissSettings()
                onOpenLocalAudio()
            },
            onOpenTeamLineUp = onOpenTeamLineUp,
            onOpenRecap = onOpenRecap,
            onDismiss = onDismissSettings,
            backHandlerEnabled = !isNowPlayingOpen
        )
    }

    if (isLocalAudioOpen) {
        LocalAudioScreen(
            onSelectTrack = { track ->
                onSelectTrack(track)
                onOpenNowPlaying()
            },
            onDismiss = onDismissLocalAudio
        )
    }

    if (isCreatePlaylistOpen) {
        CreatePlaylistScreen(
            onSavePlaylist = { detail ->
                onDismissCreatePlaylist()
                onSelectPlaylist(detail)
            },
            onDismiss = onDismissCreatePlaylist
        )
    }

    if (isRecapOpen) {
        WorshipRecapScreen(
            onSelectTrack = { track ->
                onSelectTrack(track)
                onOpenNowPlaying()
            },
            onSelectMinistry = { ministry ->
                onDismissRecap()
                onSelectMinistry(ministry)
            },
            onDismiss = onDismissRecap
        )
    }

    if (isTeamLineUpOpen) {
        TeamLineUpScreen(
            onSelectTrack = { track ->
                onSelectTrack(track)
                onOpenNowPlaying()
            },
            onDismiss = onDismissTeamLineUp
        )
    }

    if (isUpdatesOpen) {
        WorshipUpdatesScreen(
            onNavigate = { destination ->
                onDismissUpdates()
                when (destination) {
                    WorshipUpdateDestination.ARTIST_VICTORY ->
                        onSelectMinistry(ExploreCatalogData.ministries.first())
                    WorshipUpdateDestination.TEAM_LINEUP -> onOpenTeamLineUp()
                    WorshipUpdateDestination.PLAYLIST_SOAKING ->
                        onSelectPlaylist(PlaylistCatalogData.forPlaylist(LibraryCatalogData.savedPlaylists[1]))
                    WorshipUpdateDestination.AUDIO_SETTINGS -> onOpenSettings()
                }
            },
            onDismiss = onDismissUpdates
        )
    }

    if (isConnectionStatusOpen) {
        ConnectionStatusScreen(
            onOpenLibrary = {
                onDismissConnectionStatus()
                onOpenLibrary()
            },
            onOpenExplore = {
                onDismissConnectionStatus()
                onOpenExplore()
            },
            onOpenCreatePlaylist = {
                onDismissConnectionStatus()
                onOpenCreatePlaylist()
            },
            onOpenLocalFiles = {
                onDismissConnectionStatus()
                onOpenLocalAudio()
            },
            onDismiss = onDismissConnectionStatus,
            backHandlerEnabled = !isNowPlayingOpen
        )
    }
}
