package com.casipong.worshiphim.music.feature.explore

import com.casipong.worshiphim.music.core.domain.model.ExploreCategory
import com.casipong.worshiphim.music.core.domain.model.ExploreCategoryIcon
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry

object ExploreCatalogData {
    val categories: List<ExploreCategory> = listOf(
        ExploreCategory("cat-contemporary", "Contemporary Praise", ExploreCategoryIcon.CELEBRATION, false, HomeGenre.CONTEMPORARY),
        ExploreCategory("cat-tagalog-joy", "Tagalog Praise & Joy", ExploreCategoryIcon.GROUPS, true, HomeGenre.GOSPEL_CHOIR),
        ExploreCategory("cat-soaking", "Soaking & Instrumental Prayer", ExploreCategoryIcon.PIANO, false, HomeGenre.SOAKING),
        ExploreCategory("cat-altar", "Altar Call & Surrender", ExploreCategoryIcon.SUNNY, true, HomeGenre.ANTHEMS),
        ExploreCategory("cat-hymns", "Timeless Hymns", ExploreCategoryIcon.BOOK, false, HomeGenre.HYMNS),
        ExploreCategory("cat-acoustic", "Acoustic Devotion", ExploreCategoryIcon.MUSIC_NOTE, true, HomeGenre.ACOUSTIC)
    )

    val ministries: List<WorshipMinistry> = listOf(
        WorshipMinistry("min-victory", "Victory Worship", "", false, 0xFF7C5CFF),
        WorshipMinistry("min-musikatha", "Musikatha", "", true, 0xFFFABC45),
        WorshipMinistry("min-faithmusic", "Faithmusic Manila", "", false, 0xFF4F46E5),
        WorshipMinistry("min-malayang", "Malayang Pilipino", "", true, 0xFFFABC45),
        WorshipMinistry("min-overflow", "Overflow TV", "", false, 0xFF7C5CFF),
        WorshipMinistry("min-hislife", "His Life Worship", "", true, 0xFFFABC45),
        WorshipMinistry("min-elevation", "Elevation Worship", "", false, 0xFF4F46E5),
        WorshipMinistry("min-hillsong", "Hillsong Worship", "", true, 0xFFFABC45),
        WorshipMinistry("min-planetshakers", "Planetshakers", "", false, 0xFF7C5CFF),
        WorshipMinistry("min-maverick", "Maverick City Music", "", true, 0xFFFABC45),
        WorshipMinistry("min-brandon", "Brandon Lake", "", false, 0xFF4F46E5),
        WorshipMinistry("min-phil", "Phil Wickham", "", true, 0xFFFABC45),
        WorshipMinistry("min-cece", "CeCe Winans", "", false, 0xFF7C5CFF),
        WorshipMinistry("min-upperroom", "UPPERROOM", "", true, 0xFFFABC45),
        WorshipMinistry("min-yeti", "Yeti Salma", "", false, 0xFF4F46E5)
    )
}
