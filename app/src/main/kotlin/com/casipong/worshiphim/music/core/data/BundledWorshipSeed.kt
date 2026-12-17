package com.casipong.worshiphim.music.core.data

import com.casipong.worshiphim.music.core.domain.model.HomeFeedContent
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipShelf
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack

object BundledWorshipSeed {

    private fun seedTrack(
        videoId: String,
        title: String,
        artist: String,
        genre: HomeGenre,
        durationMs: Long,
        accentHue: Long,
        releaseYear: Int? = null,
        renditionTag: String? = null
    ) = WorshipTrack(
        id = "yt-$videoId",
        title = title,
        artist = artist,
        subtitle = "$artist • Worship",
        artworkUrl = "https://i.ytimg.com/vi/$videoId/sddefault.jpg",
        genre = genre,
        accentHue = accentHue,
        streamUrl = "https://www.youtube.com/watch?v=$videoId",
        bitrateKbps = 320,
        durationMs = durationMs,
        releaseYear = releaseYear,
        renditionTag = renditionTag
    )

    val tracks: List<WorshipTrack> = listOf(
        seedTrack("A-QY1wN9u80", "Lilim", "Victory Worship", HomeGenre.CONTEMPORARY, 342_000L, 0xFF7C5CFF, 2024, "Live"),
        seedTrack("4l0v5V0Wq8U", "Safe", "Victory Worship", HomeGenre.CONTEMPORARY, 298_000L, 0xFF3E68FF, 2024),
        seedTrack("66H4m_gN7vQ", "Tribes", "Victory Worship", HomeGenre.ANTHEMS, 315_000L, 0xFFFF9E44, 2024),
        seedTrack("e43yGgGv3jM", "Radical Love", "Victory Worship", HomeGenre.CONTEMPORARY, 276_000L, 0xFFE84A86, 2024),
        seedTrack("hvFCxPP6w-U", "Reign Forever", "Victory Worship", HomeGenre.ANTHEMS, 330_000L, 0xFF7C5CFF, 2024),
        seedTrack("vV7w_1L5h6g", "Safe (Acoustic)", "Victory Worship", HomeGenre.ACOUSTIC, 284_000L, 0xFF34C759, 2024, "Acoustic"),
        seedTrack("aYzDw66hxc4", "Lilim (Lyric Video)", "Victory Worship", HomeGenre.SOAKING, 338_000L, 0xFF5856D6, 2024),
        seedTrack("aufuxz8WCAA", "Banal Mong Tahanan", "Musikatha", HomeGenre.GOSPEL_CHOIR, 312_000L, 0xFFF5A623, 2024),
        seedTrack("plaOz5480h8", "Kalakip ng Awitin", "Musikatha", HomeGenre.GOSPEL_CHOIR, 294_000L, 0xFF3E68FF, 2024),
        seedTrack("2LRMncqEVbY", "Pupurihin Ka Sa Awit", "Musikatha", HomeGenre.ANTHEMS, 268_000L, 0xFFFF6B35, 2024),
        seedTrack("cKXITSrk5w8", "May Galak", "Musikatha", HomeGenre.GOSPEL_CHOIR, 255_000L, 0xFF34C759, 2024),
        seedTrack("7g2NKYCjN0U", "May Galak (Worship Session)", "Musikatha", HomeGenre.HYMNS, 262_000L, 0xFF28A745, 2024),
        seedTrack("mr_NgLtwA70", "Sukdulang Biyaya", "His Life Worship", HomeGenre.SOAKING, 325_000L, 0xFF7C5CFF, 2024),
        seedTrack("YHF3OfI5EYw", "Salamat Salamat", "Malayang Pilipino", HomeGenre.ANTHEMS, 305_000L, 0xFFFF9E44, 2024),
        seedTrack("zJMphstn8dE", "Overflow Worship Session", "Overflow TV", HomeGenre.ACOUSTIC, 318_000L, 0xFF00B4D8, 2024, "Live"),
        seedTrack("nYGmUqxw4BQ", "Papuri Sa Diyos", "PAPURI!", HomeGenre.HYMNS, 274_000L, 0xFFF5A623, 2024)
    )

    fun feedForGenre(genre: HomeGenre, seed: Long = 0L): HomeFeedContent {
        val base = if (genre == HomeGenre.FOR_YOU) {
            tracks
        } else {
            val matching = tracks.filter { it.genre == genre }
            (matching + tracks).distinctBy { it.id }
        }
        val prioritized = if (seed == 0L) base else base.shuffled(kotlin.random.Random(seed + genre.ordinal))
        val spotlight = prioritized.firstOrNull()
        val quickPicks = prioritized.drop(1).take(4)
        val trending = prioritized.drop(5).take(6).ifEmpty { prioritized.take(6) }
        val devotional = prioritized
            .filter { it.genre == HomeGenre.HYMNS || it.genre == HomeGenre.ACOUSTIC || it.genre == HomeGenre.SOAKING }
            .ifEmpty { prioritized.takeLast(4) }
        val victoryShelf = WorshipShelf(
            id = "seed-victory-worship",
            title = "Victory Worship Favorites",
            genre = HomeGenre.CONTEMPORARY,
            tracks = tracks.filter { it.artist.contains("Victory", ignoreCase = true) }
        )
        val tagalogShelf = WorshipShelf(
            id = "seed-tagalog-classics",
            title = "Tagalog Praise & Worship",
            genre = HomeGenre.GOSPEL_CHOIR,
            tracks = tracks.filter {
                it.artist in setOf("Musikatha", "Malayang Pilipino", "PAPURI!", "His Life Worship", "Overflow TV")
            }
        )
        val shelves = listOf(victoryShelf, tagalogShelf).filter { it.tracks.size >= 3 }
        return HomeFeedContent(
            spotlight = spotlight,
            quickPicks = quickPicks,
            trending = trending,
            devotionalHymns = devotional,
            extraShelves = shelves
        )
    }
}
