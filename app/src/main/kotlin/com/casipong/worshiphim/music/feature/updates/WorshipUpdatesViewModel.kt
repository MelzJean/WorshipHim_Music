package com.casipong.worshiphim.music.feature.updates

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.core.data.WorshipCatalogRepository
import com.casipong.worshiphim.music.core.data.local.PlaylistDao
import com.casipong.worshiphim.music.core.data.local.PlaylistWithTracks
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.data.local.SavedTrackEntity
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.domain.model.WorshipUpdateDestination
import com.casipong.worshiphim.music.core.domain.model.WorshipUpdateFilter
import com.casipong.worshiphim.music.core.domain.model.WorshipUpdateItem
import com.casipong.worshiphim.music.core.network.AppUpdateCheckResult
import com.casipong.worshiphim.music.core.notifications.DiscoveredReleaseEntry
import com.casipong.worshiphim.music.core.notifications.WorshipUpdatesStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class WorshipUpdatesUiState(
    val items: List<WorshipUpdateItem> = emptyList(),
    val readIds: Set<String> = emptySet(),
    val isRefreshing: Boolean = false
) {
    val unreadCount: Int
        get() = items.count { it.isUnreadByDefault && it.id !in readIds }
}

class WorshipUpdatesViewModel(
    private val updatesStore: WorshipUpdatesStore,
    private val catalogRepository: WorshipCatalogRepository,
    private val savedTrackDao: SavedTrackDao,
    private val playlistDao: PlaylistDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorshipUpdatesUiState())
    val uiState: StateFlow<WorshipUpdatesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { updatesStore.refreshAppUpdate() }
        viewModelScope.launch {
            combine(
                combine(
                    updatesStore.discoveredReleases,
                    catalogRepository.onlineTracks,
                    updatesStore.appUpdateResult
                ) { discovered, online, appUpdate -> Triple(discovered, online, appUpdate) },
                combine(
                    savedTrackDao.observeOfflineDownloads(),
                    playlistDao.observePlaylistsWithTracks(),
                    updatesStore.readIds
                ) { downloads, playlists, readIds -> Triple(downloads, playlists, readIds) }
            ) { (discovered, online, appUpdate), (downloads, playlists, readIds) ->
                val items = buildUpdateItems(discovered, online, appUpdate, downloads, playlists)
                WorshipUpdatesUiState(items = items, readIds = readIds, isRefreshing = _uiState.value.isRefreshing)
            }.collect { state -> _uiState.value = state }
        }
    }

    fun markRead(id: String) { updatesStore.markRead(id) }

    fun markAllRead() { updatesStore.markAllRead(_uiState.value.items.map { it.id }) }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            updatesStore.refreshAppUpdate(force = true)
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    private fun buildUpdateItems(
        discovered: List<DiscoveredReleaseEntry>,
        onlineTracks: List<WorshipTrack>,
        appUpdate: AppUpdateCheckResult?,
        downloads: List<SavedTrackEntity>,
        playlists: List<PlaylistWithTracks>
    ): List<WorshipUpdateItem> = buildList {
        addAppUpdateItem(appUpdate)?.let(::add)
        addDiscoveredReleaseItems(discovered).forEach(::add)
        val discoveredIds = discovered.map { it.track.id }.toSet()
        addFeaturedTrackItems(onlineTracks, discoveredIds).forEach(::add)
        addOfflineDownloadsItem(downloads)?.let(::add)
        addPlaylistsSyncItem(playlists)?.let(::add)
    }.sortedWith(compareByDescending<WorshipUpdateItem> { it.highlightPrimary }.thenByDescending { it.timestampMs })

    private fun addAppUpdateItem(result: AppUpdateCheckResult?): WorshipUpdateItem? {
        val cleanVersion = BuildConfig.VERSION_NAME.substringBefore("-")
        return when (result) {
            is AppUpdateCheckResult.UpdateAvailable -> WorshipUpdateItem(
                id = "app-update-${result.latestVersion}",
                badge = "Update Available",
                title = "WorshipHim Music v${result.latestVersion} is ready",
                subtitle = result.releaseNotes.lineSequence().firstOrNull { it.isNotBlank() }?.trim()
                    ?: "Tap to download and install in Settings",
                filter = WorshipUpdateFilter.APP_UPDATES,
                destination = WorshipUpdateDestination.OpenSettingsUpdate,
                avatarUrl = null,
                highlightPrimary = true,
                isUnreadByDefault = true,
                timestampMs = System.currentTimeMillis()
            )
            else -> WorshipUpdateItem(
                id = "app-installed-$cleanVersion",
                badge = "App Version",
                title = "WorshipHim Music v$cleanVersion",
                subtitle = if (result is AppUpdateCheckResult.UpToDate) {
                    "You're up to date • Tap for app & audio settings"
                } else {
                    "Installed version • Tap to check for updates in Settings"
                },
                filter = WorshipUpdateFilter.APP_UPDATES,
                destination = WorshipUpdateDestination.OpenSettingsUpdate,
                avatarUrl = null,
                highlightPrimary = false,
                isUnreadByDefault = false,
                timestampMs = 0L
            )
        }
    }

    private fun addDiscoveredReleaseItems(discovered: List<DiscoveredReleaseEntry>): List<WorshipUpdateItem> =
        discovered.take(6).mapIndexed { index, entry ->
            val track = entry.track
            val timeLabel = formatRelativeTime(entry.discoveredAtMs)
            WorshipUpdateItem(
                id = "release-${track.id}",
                badge = "New Worship Release",
                title = track.title,
                subtitle = "${track.artist} • $timeLabel",
                filter = WorshipUpdateFilter.NEW_RELEASES,
                destination = WorshipUpdateDestination.PlayTrack(track),
                avatarUrl = track.artworkUrl.takeIf { it.isNotBlank() },
                highlightPrimary = index == 0,
                isUnreadByDefault = true,
                timestampMs = entry.discoveredAtMs
            )
        }

    private fun addFeaturedTrackItems(
        onlineTracks: List<WorshipTrack>,
        excludeIds: Set<String>
    ): List<WorshipUpdateItem> =
        onlineTracks.asSequence()
            .filter { !it.isLiveRadio && it.id !in excludeIds && it.title.isNotBlank() }
            .take(4)
            .map { track ->
                WorshipUpdateItem(
                    id = "catalog-${track.id}",
                    badge = "Fresh in Catalog",
                    title = track.title,
                    subtitle = "${track.artist} • ${track.genre.label}",
                    filter = WorshipUpdateFilter.NEW_RELEASES,
                    destination = WorshipUpdateDestination.PlayTrack(track),
                    avatarUrl = track.artworkUrl.takeIf { it.isNotBlank() },
                    highlightPrimary = false,
                    isUnreadByDefault = false,
                    timestampMs = 1L
                )
            }.toList()

    private fun addOfflineDownloadsItem(downloads: List<SavedTrackEntity>): WorshipUpdateItem? {
        if (downloads.isEmpty()) return null
        val latest = downloads.first()
        val timeLabel = if (latest.downloadedAt > 0L) " • ${formatRelativeTime(latest.downloadedAt)}" else ""
        return WorshipUpdateItem(
            id = "offline-downloads-${downloads.size}-${latest.id}",
            badge = "Offline Library",
            title = "${downloads.size} worship ${if (downloads.size == 1) "song" else "songs"} ready offline",
            subtitle = "Latest: ${latest.title} — ${latest.artist}$timeLabel",
            filter = WorshipUpdateFilter.TEAM_SYNC,
            destination = WorshipUpdateDestination.OpenDownloads,
            avatarUrl = latest.artworkUrl.takeIf { it.isNotBlank() },
            highlightPrimary = false,
            isUnreadByDefault = false,
            timestampMs = latest.downloadedAt
        )
    }

    private fun addPlaylistsSyncItem(playlists: List<PlaylistWithTracks>): WorshipUpdateItem? {
        if (playlists.isEmpty()) return null
        val latest = playlists.first()
        val count = latest.tracks.size
        return WorshipUpdateItem(
            id = "playlists-sync-${playlists.size}-${latest.playlist.id}",
            badge = "Worship Library",
            title = "${playlists.size} worship ${if (playlists.size == 1) "playlist" else "playlists"} saved",
            subtitle = "Latest: ${latest.playlist.name} ($count ${if (count == 1) "song" else "songs"})",
            filter = WorshipUpdateFilter.TEAM_SYNC,
            destination = WorshipUpdateDestination.OpenLibrary,
            avatarUrl = latest.tracks.firstOrNull()?.artworkUrl?.takeIf { it.isNotBlank() },
            highlightPrimary = false,
            isUnreadByDefault = false,
            timestampMs = latest.playlist.createdAtMs
        )
    }

    private fun formatRelativeTime(timestampMs: Long): String {
        if (timestampMs <= 0L) return "Recently"
        val diff = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
        val minutes = diff / 60_000L
        val hours = diff / 3_600_000L
        val days = diff / 86_400_000L
        return when {
            minutes < 2L -> "Just now"
            minutes < 60L -> "${minutes}m ago"
            hours < 24L -> "${hours}h ago"
            days == 1L -> "Yesterday"
            else -> "${days}d ago"
        }
    }

    companion object {
        fun factory(
            updatesStore: WorshipUpdatesStore,
            catalogRepository: WorshipCatalogRepository,
            savedTrackDao: SavedTrackDao,
            playlistDao: PlaylistDao
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                WorshipUpdatesViewModel(updatesStore, catalogRepository, savedTrackDao, playlistDao) as T
        }
    }
}
