package com.casipong.worshiphim.music.core.domain.model

data class SyncedLyricLine(
    val id: String,
    val text: String,
    val progressMarker: Float
)

object WorshipLyricsCatalog {
    private val tapatKaLyrics = listOf(
        SyncedLyricLine("l1", "Sa bawat araw ng buhay ko", 0.25f),
        SyncedLyricLine("l2", "Tapat Ka kailanman, Panginoon", 0.46f),
        SyncedLyricLine("l3", "Walang hanggang pag-ibig Mo’y sapat", 0.68f),
        SyncedLyricLine("l4", "Purihin Ka magpakailanman", 0.86f)
    )

    fun lyricsForTrack(trackId: String): List<SyncedLyricLine> =
        if (trackId == "spotlight-tapat-ka") {
            tapatKaLyrics
        } else {
            listOf(
                SyncedLyricLine("g1", "Your grace abounds in deepest waters", 0.25f),
                SyncedLyricLine("g2", "Spirit lead me where my trust is without borders", 0.46f),
                SyncedLyricLine("g3", "You are faithful through every season", 0.68f),
                SyncedLyricLine("g4", "All glory and honor belong to You", 0.86f)
            )
        }
}
