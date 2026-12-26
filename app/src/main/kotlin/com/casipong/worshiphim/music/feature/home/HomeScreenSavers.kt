package com.casipong.worshiphim.music.feature.home

import androidx.compose.runtime.saveable.Saver
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.PlaylistDetailData
import com.casipong.worshiphim.music.core.domain.model.PlaylistTrackItem
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.recap.WorshipRecapPeriod

internal val WorshipMinistrySaver: Saver<WorshipMinistry?, Any> = Saver(
    save = { value ->
        if (value == null) {
            false
        } else {
            arrayListOf<Any>(value.id, value.name, value.avatarUrl, value.useSecondaryRing, value.accentHue)
        }
    },
    restore = { raw ->
        val list = raw as? List<*> ?: return@Saver null
        if (list.size < 5) return@Saver null
        WorshipMinistry(
            id = list[0] as String,
            name = list[1] as String,
            avatarUrl = list[2] as String,
            useSecondaryRing = list[3] as Boolean,
            accentHue = list[4] as Long
        )
    }
)

internal fun encodeWorshipTrack(t: WorshipTrack): ArrayList<Any?> = arrayListOf(
    t.id, t.title, t.artist, t.subtitle, t.artworkUrl, t.genre.name,
    t.accentHue, t.streamUrl, t.lowBitrateUrl, t.bitrateKbps, t.durationMs,
    t.isLiveRadio, t.isLocal, t.releaseYear, t.clipStartMs, t.clipEndMs,
    t.renditionTag, t.sourceBadge
)

internal fun decodeWorshipTrack(row: List<Any?>): WorshipTrack? {
    if (row.size < 18) return null
    val genre = runCatching { HomeGenre.valueOf(row[5] as String) }.getOrDefault(HomeGenre.FOR_YOU)
    return WorshipTrack(
        id = row[0] as String,
        title = row[1] as String,
        artist = row[2] as String,
        subtitle = row[3] as String,
        artworkUrl = row[4] as String,
        genre = genre,
        accentHue = row[6] as Long,
        streamUrl = row[7] as String,
        lowBitrateUrl = row[8] as String,
        bitrateKbps = row[9] as Int,
        durationMs = row[10] as Long,
        isLiveRadio = row[11] as Boolean,
        isLocal = row[12] as Boolean,
        releaseYear = row[13] as Int?,
        clipStartMs = row[14] as Long?,
        clipEndMs = row[15] as Long?,
        renditionTag = row[16] as String?,
        sourceBadge = row[17] as String
    )
}

internal val PlaylistDetailSaver: Saver<PlaylistDetailData?, Any> = Saver(
    save = { value ->
        if (value == null) {
            false
        } else {
            val encodedTracks = ArrayList<ArrayList<Any?>>(value.tracks.size)
            for (item in value.tracks) {
                val row = encodeWorshipTrack(item.track)
                row.add(item.durationLabel)
                row.add(item.isDownloaded)
                encodedTracks.add(row)
            }
            arrayListOf<Any>(value.id, value.title, value.metaLabel, value.coverUrl, value.accentHue, encodedTracks)
        }
    },
    restore = { raw ->
        val list = raw as? List<*> ?: return@Saver null
        if (list.size < 6) return@Saver null
        @Suppress("UNCHECKED_CAST")
        val rawTracks = list[5] as? List<List<Any?>> ?: emptyList()
        val tracks = rawTracks.mapNotNull { row ->
            if (row.size < 20) return@mapNotNull null
            val track = decodeWorshipTrack(row) ?: return@mapNotNull null
            PlaylistTrackItem(
                track = track,
                durationLabel = row[18] as String,
                isDownloaded = row[19] as Boolean
            )
        }
        PlaylistDetailData(
            id = list[0] as String,
            title = list[1] as String,
            metaLabel = list[2] as String,
            coverUrl = list[3] as String,
            accentHue = list[4] as Long,
            tracks = tracks
        )
    }
)

internal val HomeBackStackSaver: Saver<List<HomeRoute>, Any> = Saver(
    save = { stack ->
        ArrayList<Any>(stack.size).apply {
            for (route in stack) {
                val entry: ArrayList<Any> = when (route) {
                    HomeRoute.Search -> arrayListOf("search")
                    is HomeRoute.Artist -> arrayListOf("artist", WorshipMinistrySaver.run { save(route.ministry) } ?: false)
                    is HomeRoute.Playlist -> arrayListOf("playlist", PlaylistDetailSaver.run { save(route.detail) } ?: false)
                    HomeRoute.Settings -> arrayListOf("settings")
                    HomeRoute.LocalAudio -> arrayListOf("local_audio")
                    HomeRoute.DownloadsQueue -> arrayListOf("downloads_queue")
                    HomeRoute.RecentlyPlayed -> arrayListOf("recently_played")
                    HomeRoute.CreatePlaylist -> arrayListOf("create_playlist")
                    is HomeRoute.Recap -> arrayListOf("recap", route.initialPeriod.name)
                    HomeRoute.TeamLineUp -> arrayListOf("team_lineup")
                    HomeRoute.MinusOneReady -> arrayListOf("minus_one_ready")
                    HomeRoute.Updates -> arrayListOf("updates")
                    HomeRoute.ConnectionStatus -> arrayListOf("connection_status")
                    HomeRoute.NowPlaying -> arrayListOf("now_playing")
                    is HomeRoute.SongInspector -> arrayListOf("song_inspector", encodeWorshipTrack(route.track))
                    is HomeRoute.TrackActionMenu -> arrayListOf("track_action_menu", encodeWorshipTrack(route.track))
                }
                add(entry)
            }
        }
    },
    restore = { raw ->
        val items = raw as? List<*> ?: return@Saver emptyList()
        items.mapNotNull { item ->
            val entry = item as? List<*> ?: return@mapNotNull null
            when (entry.firstOrNull() as? String) {
                "search" -> HomeRoute.Search
                "artist" -> (entry.getOrNull(1)?.let { WorshipMinistrySaver.restore(it) })?.let { HomeRoute.Artist(it) }
                "playlist" -> (entry.getOrNull(1)?.let { PlaylistDetailSaver.restore(it) })?.let { HomeRoute.Playlist(it) }
                "settings" -> HomeRoute.Settings
                "local_audio" -> HomeRoute.LocalAudio
                "downloads_queue" -> HomeRoute.DownloadsQueue
                "recently_played" -> HomeRoute.RecentlyPlayed
                "create_playlist" -> HomeRoute.CreatePlaylist
                "recap" -> {
                    val period = (entry.getOrNull(1) as? String)
                        ?.let { runCatching { WorshipRecapPeriod.valueOf(it) }.getOrNull() }
                        ?: WorshipRecapPeriod.THIS_MONTH
                    HomeRoute.Recap(period)
                }
                "team_lineup" -> HomeRoute.TeamLineUp
                "minus_one_ready" -> HomeRoute.MinusOneReady
                "updates" -> HomeRoute.Updates
                "connection_status" -> HomeRoute.ConnectionStatus
                "now_playing" -> HomeRoute.NowPlaying
                "song_inspector" -> {
                    @Suppress("UNCHECKED_CAST")
                    val trackRow = entry.getOrNull(1) as? List<Any?>
                    trackRow?.let(::decodeWorshipTrack)?.let { HomeRoute.SongInspector(it) }
                }
                "track_action_menu" -> {
                    @Suppress("UNCHECKED_CAST")
                    val trackRow = entry.getOrNull(1) as? List<Any?>
                    trackRow?.let(::decodeWorshipTrack)?.let { HomeRoute.TrackActionMenu(it) }
                }
                else -> null
            }
        }
    }
)
