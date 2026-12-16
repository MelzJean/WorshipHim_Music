package com.casipong.worshiphim.music.feature.home

import com.casipong.worshiphim.music.core.domain.model.HomeFeedContent
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack

/** Legacy fallback holder (no hardcoded catalog data). Real content comes from repositories. */
object HomeCatalogData {
    val spotlightTrack: WorshipTrack? = null
    val quickPicks: List<WorshipTrack> = emptyList()
    val trendingTracks: List<WorshipTrack> = emptyList()
    val devotionalHymns: List<WorshipTrack> = emptyList()
    val allTracks: List<WorshipTrack> = emptyList()

    fun feedForGenre(@Suppress("UNUSED_PARAMETER") genre: HomeGenre): HomeFeedContent =
        HomeFeedContent(null, emptyList(), emptyList(), emptyList(), emptyList())
}
