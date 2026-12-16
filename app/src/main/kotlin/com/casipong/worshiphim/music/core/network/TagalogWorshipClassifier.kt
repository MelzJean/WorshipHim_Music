package com.casipong.worshiphim.music.core.network

import com.casipong.worshiphim.music.core.domain.model.WorshipTrack

object TagalogWorshipClassifier {

    private val TAGALOG_WORDS = listOf(
        "ang", "ng", "sa", "ko", "mo", "ka", "ikaw", "ako", "aming", "iyong",
        "panginoon", "diyos", "hesus", "papuri", "luwalhati", "salamat", "tapat",
        "sapat", "pag-ibig", "puso", "buhay", "awit", "kailanman", "walang hanggan",
        "biyaya", "kapayapaan", "dakila", "banal", "espiritu", "hari", "paghariin",
        "isisigaw", "maghari", "nagkulang"
    )

    private val FILIPINO_MINISTRIES = listOf(
        "musikatha", "malayang pilipino", "faithmusic", "papuri",
        "overflow tv", "his life worship", "spring worship", "hope filipino"
    )

    private val TAGALOG_REGEX = Regex(
        pattern = (TAGALOG_WORDS + FILIPINO_MINISTRIES)
            .joinToString(separator = "|") { token ->
                "\\b" + Regex.escape(token).replace("\\ ", "\\s+") + "\\b"
            },
        option = RegexOption.IGNORE_CASE
    )

    private val YEAR_IN_TITLE_REGEX = Regex("\\b(19[0-9]{2}|20[0-9]{2})\\b")

    fun isStrictTagalogWorship(title: String, artist: String): Boolean {
        val cleanTitle = title.trim()
        val cleanArtist = artist.trim()
        if (cleanTitle.isBlank() && cleanArtist.isBlank()) return false
        return TAGALOG_REGEX.containsMatchIn(cleanTitle) || TAGALOG_REGEX.containsMatchIn(cleanArtist)
    }

    fun isModernRelease(track: WorshipTrack, minYear: Int = 2024): Boolean {
        val explicitYear = track.releaseYear
        if (explicitYear != null && explicitYear < minYear) return false

        val titleMatches = YEAR_IN_TITLE_REGEX.findAll(track.title)
        for (match in titleMatches) {
            val year = match.value.toIntOrNull() ?: continue
            if (year in 1990 until minYear) return false
        }
        return true
    }

    fun isModernStrictTagalog(track: WorshipTrack, minYear: Int = 2024): Boolean =
        isStrictTagalogWorship(track.title, track.artist) && isModernRelease(track, minYear)
}
