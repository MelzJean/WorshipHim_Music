package com.casipong.worshiphim.music.core.domain.model

import androidx.compose.runtime.Immutable

enum class WorshipUpdateFilter(val label: String) {
    ALL("All"),
    NEW_RELEASES("New Releases"),
    TEAM_SYNC("Team Sync"),
    APP_UPDATES("App Updates")
}

enum class WorshipUpdateDestination {
    ARTIST_VICTORY,
    TEAM_LINEUP,
    PLAYLIST_SOAKING,
    AUDIO_SETTINGS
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
    val isUnreadByDefault: Boolean
)
