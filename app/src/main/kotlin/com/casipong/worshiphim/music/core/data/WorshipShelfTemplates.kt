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
    val tagalogAll: List<WorshipShelfTemplate> = listOf(
        WorshipShelfTemplate("victory-worship", "Victory Worship", "Victory Worship Tagalog", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("musikatha", "Musikatha", "Musikatha worship songs", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("malayang-pilipino", "Malayang Pilipino", "Malayang Pilipino worship", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("overflow-tv", "Overflow TV Worship", "Overflow TV worship", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("faithmusic-manila", "Faithmusic Manila", "Faithmusic Manila worship", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("rommel-guevara", "Rommel Guevara", "Rommel Guevara worship", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("papuri-singers", "Papuri Singers", "Papuri Singers Tagalog", HomeGenre.HYMNS),
        WorshipShelfTemplate("his-life-worship", "His Life Worship", "His Life Worship Tagalog", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("tagalog-praise", "Tagalog Praise & Worship", "Tagalog Praise and Worship", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("opm-christian", "OPM Christian Worship", "OPM Christian praise and worship", HomeGenre.ANTHEMS),
        WorshipShelfTemplate("tagalog-acoustic", "Tagalog Acoustic Worship", "Tagalog acoustic worship", HomeGenre.ACOUSTIC),
        WorshipShelfTemplate("tagalog-sunday", "Sunday Tagalog Worship", "Tagalog Christian worship songs", HomeGenre.ANTHEMS)
    )

    val all: List<WorshipShelfTemplate> = tagalogAll + listOf(
        WorshipShelfTemplate("hillsong", "Hillsong Worship", "Hillsong Worship", HomeGenre.ANTHEMS),
        WorshipShelfTemplate("elevation", "Elevation Worship", "Elevation Worship", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("maverick-city", "Maverick City Music", "Maverick City Music", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("planetshakers", "Planetshakers", "Planetshakers", HomeGenre.ANTHEMS),
        WorshipShelfTemplate("bethel-music", "Bethel Music", "Bethel Music", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("phil-wickham", "Phil Wickham", "Phil Wickham", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("sunday-morning", "Sunday Morning Worship", "Sunday Morning Worship", HomeGenre.ANTHEMS),
        WorshipShelfTemplate("brandon-lake", "Brandon Lake", "Brandon Lake", HomeGenre.CONTEMPORARY),
        WorshipShelfTemplate("soaking-instrumental", "Soaking & Instrumental", "Soaking worship instrumental", HomeGenre.SOAKING)
    )

    fun shuffled(seed: Long): List<WorshipShelfTemplate> = all.shuffled(Random(seed))

    fun tagalogForDay(daySeed: Long): List<WorshipShelfTemplate> = tagalogAll.shuffled(Random(daySeed))
}
