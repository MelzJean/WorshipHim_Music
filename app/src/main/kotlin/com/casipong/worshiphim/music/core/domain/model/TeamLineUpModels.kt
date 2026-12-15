package com.casipong.worshiphim.music.core.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class TeamLineUpSongItem(
    val orderNumber: String,
    val title: String,
    val roleAndArtist: String,
    val bpmLabel: String,
    val useSecondaryBadge: Boolean,
    val track: WorshipTrack
)
