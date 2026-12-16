package com.casipong.worshiphim.music.core.data

import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import kotlin.random.Random

data class WorshipShelfTemplate(
    val id: String,
    val title: String,
    val query: String,
    val genre: HomeGenre
)

object WorshipShelfTemplates {
    val all: List<WorshipShelfTemplate> = listOf(
        WorshipShelfTemplate("victory-worship", "Victory Worship", "Victory Worship", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("musikatha", "Musikatha", "Musikatha", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("malayang-pilipino", "Malayang Pilipino", "Malayang Pilipino", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("overflow-tv", "Overflow TV Worship", "Overflow TV worship", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("hillsong", "Hillsong Worship", "Hillsong Worship", HomeGenre.ANTHEMS),
        WorshipShelfTemplate("elevation", "Elevation Worship", "Elevation Worship", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("maverick-city", "Maverick City Music", "Maverick City Music", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("planetshakers", "Planetshakers", "Planetshakers", HomeGenre.ANTHEMS),
        WorshipShelfTemplate("bethel-music", "Bethel Music", "Bethel Music", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("phil-wickham", "Phil Wickham", "Phil Wickham", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("tagalog-praise", "Tagalog Praise & Worship", "Tagalog Praise and Worship", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("sunday-morning", "Sunday Morning Worship", "Sunday Morning Worship", HomeGenre.ANTHEMS),
        WorshipShelfTemplate("brandon-lake", "Brandon Lake", "Brandon Lake", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("soaking-instrumental", "Soaking & Instrumental", "Soaking worship instrumental", HomeGenre.SOAKING)
    )

    fun shuffled(seed: Long): List<WorshipShelfTemplate> = all.shuffled(Random(seed))
}
