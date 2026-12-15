package com.casipong.worshiphim.music.core.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class RecapTopTrackItem(
    val rank: Int,
    val track: WorshipTrack,
    val playCountLabel: String
)
