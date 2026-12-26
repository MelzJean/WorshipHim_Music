package com.casipong.worshiphim.music.feature.home

import com.casipong.worshiphim.music.core.domain.model.PlaylistDetailData
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.recap.WorshipRecapPeriod

/**
 * Navigation routes for overlays and full-screen sheets hosted by [HomeScreen].
 */
sealed interface HomeRoute {
    val isFullScreenSheet: Boolean get() = false
    val saveKey: String

    data object Search : HomeRoute {
        override val saveKey: String = "search"
    }

    data class Artist(val ministry: WorshipMinistry) : HomeRoute {
        override val saveKey: String = "artist:${ministry.id}"
    }

    data class Playlist(val detail: PlaylistDetailData) : HomeRoute {
        override val saveKey: String = "playlist:${detail.id}"
    }

    data object Settings : HomeRoute {
        override val saveKey: String = "settings"
    }

    data object LocalAudio : HomeRoute {
        override val saveKey: String = "local_audio"
    }

    data object DownloadsQueue : HomeRoute {
        override val saveKey: String = "downloads_queue"
    }

    data object RecentlyPlayed : HomeRoute {
        override val saveKey: String = "recently_played"
    }

    data object CreatePlaylist : HomeRoute {
        override val saveKey: String = "create_playlist"
    }

    data class Recap(
        val initialPeriod: WorshipRecapPeriod = WorshipRecapPeriod.THIS_MONTH
    ) : HomeRoute {
        override val saveKey: String = "recap:${initialPeriod.name}"
    }

    data object TeamLineUp : HomeRoute {
        override val saveKey: String = "team_lineup"
    }

    data object MinusOneReady : HomeRoute {
        override val saveKey: String = "minus_one_ready"
    }

    data object Updates : HomeRoute {
        override val saveKey: String = "updates"
    }

    data object ConnectionStatus : HomeRoute {
        override val saveKey: String = "connection_status"
    }

    data object NowPlaying : HomeRoute {
        override val isFullScreenSheet: Boolean = true
        override val saveKey: String = "now_playing"
    }

    data class SongInspector(val track: WorshipTrack) : HomeRoute {
        override val isFullScreenSheet: Boolean = true
        override val saveKey: String = "song_inspector:${track.id}"
    }

    data class TrackActionMenu(val track: WorshipTrack) : HomeRoute {
        override val isFullScreenSheet: Boolean = true
        override val saveKey: String = "track_action_menu:${track.id}"
    }
}

internal fun List<HomeRoute>.pushRoute(route: HomeRoute): List<HomeRoute> =
    if (lastOrNull() == route) this else this + route

internal fun List<HomeRoute>.popRoute(): List<HomeRoute> =
    if (isEmpty()) this else dropLast(1)

internal fun List<HomeRoute>.replaceTopRoute(route: HomeRoute): List<HomeRoute> =
    if (isEmpty()) listOf(route) else dropLast(1) + route
