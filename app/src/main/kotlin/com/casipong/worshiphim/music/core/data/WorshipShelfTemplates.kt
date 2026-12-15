package com.casipong.worshiphim.music.core.data

import com.casipong.worshiphim.music.core.domain.model.HomeGenre

data class WorshipShelfTemplate(
    val id: String,
    val title: String,
    val query: String,
    val genre: HomeGenre
)

object WorshipShelfTemplates {
    val all: List<WorshipShelfTemplate> = listOf(
        WorshipShelfTemplate("victory-worship", "Victory Worship", "Victory Worship songs", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("hillsong", "Hillsong Worship", "Hillsong Worship official", HomeGenre.ANTHEMS),
        WorshipShelfTemplate("elevation", "Elevation Worship", "Elevation Worship songs", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("maverick-city", "Maverick City", "Maverick City Music", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("musikatha", "Musikatha", "Musikatha worship songs", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("malayang-pilipino", "Malayang Pilipino", "Malayang Pilipino worship", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("planetshakers", "Planetshakers", "Planetshakers praise", HomeGenre.ANTHEMS),
        WorshipShelfTemplate("bethel-music", "Bethel Music", "Bethel Music worship", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("phil-wickham", "Phil Wickham", "Phil Wickham songs", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("brandon-lake", "Brandon Lake", "Brandon Lake worship", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("soaking-instrumental", "Soaking & Instrumental", "Soaking worship instrumental", HomeGenre.SOAKING),
        WorshipShelfTemplate("tagalog-worship-2025", "Latest Tagalog Worship", "Tagalog Christian worship 2025 2026", HomeGenre.CONTEMPORARY)
    )
}
