package com.casipong.worshiphim.music.core.domain.model

import androidx.compose.runtime.Immutable

enum class WorshipUpdateFilter(val label: String) {
    ALL("All"),
    NEW_RELEASES("New Releases"),
    TEAM_SYNC("Team Sync"),
    APP_UPDATES("App Updates")
}

sealed interface WorshipUpdateDestination {
    data class PlayTrack(val track: WorshipTrack) : WorshipUpdateDestination
    data object OpenDownloads : WorshipUpdateDestination
    data object OpenLibrary : WorshipUpdateDestination
    data object OpenTeamLineUp : WorshipUpdateDestination
    data object OpenSettingsUpdate : WorshipUpdateDestination
}

@Immutable
data class WorshipUpdateItem(
    val id: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val filter: WorshipUpdateFilter,
    val destination: WorshipUpdateDestination,
    val avatarUrl: String?,
    val highlightPrimary: Boolean,
    val isUnreadByDefault: Boolean,
    val timestampMs: Long = 0L
)
