package com.casipong.worshiphim.music.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.LibraryCollectionItem
import com.casipong.worshiphim.music.core.domain.model.LibraryFilter
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack

internal fun LazyListScope.libraryPlaylistsSection(
    selectedFilter: LibraryFilter,
    filteredPlaylists: List<LibraryCollectionItem>,
    customPlaylists: List<com.casipong.worshiphim.music.core.data.local.PlaylistWithTracks>,
    onOpenPlaylist: (LibraryCollectionItem) -> Unit,
    likedTracks: List<WorshipTrack>,
    offlineDownloads: List<WorshipTrack>,
    recentlyPlayed: List<WorshipTrack>,
    onPlayLiked: (WorshipTrack) -> Unit,
    onPlayOffline: (WorshipTrack) -> Unit,
    onPlayRecent: (WorshipTrack) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onRemoveTrackFromPlaylist: (playlistId: String, trackId: String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onUnlike: (WorshipTrack) -> Unit,
    onOpenRecentlyPlayed: () -> Unit = {}
) {
    if (selectedFilter == LibraryFilter.ALL || selectedFilter == LibraryFilter.PLAYLISTS) {
        item(key = "playlists-heading") {
            Text(
                text = "Saved Worship Playlists",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }
        if (filteredPlaylists.isEmpty()) {
            item(key = "playlists-empty") {
                Text("No saved playlists yet. Tap + to create one.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            }
        } else {
            items(items = filteredPlaylists, key = { it.id }) { item ->
                SavedPlaylistRow(
                    item = item,
                    onClick = { onOpenPlaylist(item) },
                    onDelete = { onDeletePlaylist(item.id) }
                )
            }
        }
        customPlaylists.forEach { entry ->
            if (entry.tracks.isNotEmpty()) {
                item(key = "pl-tracks-${entry.playlist.id}") {
                    Text(
                        text = "${entry.playlist.name} • Tracks",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
                items(items = entry.tracks.take(5), key = { "pl-${entry.playlist.id}-${it.id}" }) { track ->
                    LibraryTrackRow(
                        track = track.toDomain(),
                        onPlayClick = { onPlayLiked(track.toDomain()) },
                        onDeleteDownload = { onRemoveTrackFromPlaylist(entry.playlist.id, track.id) }
                    )
                }
            }
        }
    }
    if ((selectedFilter == LibraryFilter.ALL || selectedFilter == LibraryFilter.LIKED_SONGS) && likedTracks.isNotEmpty()) {
        item(key = "liked-heading") {
            Text("Liked Songs (${likedTracks.size})", style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }
        items(items = likedTracks, key = { "liked-${it.id}" }) { track ->
            LibraryTrackRow(track = track, onPlayClick = { onPlayLiked(track) }, onDeleteDownload = { onUnlike(track) })
        }
    } else if (selectedFilter == LibraryFilter.LIKED_SONGS) {
        item(key = "liked-empty") {
            Text("No liked songs yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }
    }
    if ((selectedFilter == LibraryFilter.ALL || selectedFilter == LibraryFilter.DOWNLOADED) && offlineDownloads.isNotEmpty()) {
        item(key = "offline-heading") {
            Text("Offline Downloads (${offlineDownloads.size})", style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }
        items(items = offlineDownloads, key = { "dl-${it.id}" }) { track ->
            LibraryTrackRow(track = track, showOfflineBadge = true, onPlayClick = { onPlayOffline(track) },
                onDeleteDownload = { onDeleteDownload(track.id) })
        }
    } else if (selectedFilter == LibraryFilter.DOWNLOADED) {
        item(key = "offline-empty") {
            Text("No downloaded tracks yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }
    }
    if (selectedFilter == LibraryFilter.ARTISTS) {
        val artistTracks = (likedTracks + offlineDownloads + recentlyPlayed).distinctBy { it.id }
            .groupBy { it.artist.ifBlank { "Worship Ministry" } }
            .entries.sortedByDescending { it.value.size }
        item(key = "artists-heading") {
            Text("Artists in Your Library (${artistTracks.size})", style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }
        if (artistTracks.isEmpty()) {
            item(key = "artists-empty") {
                Text("No artists in your library yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            }
        } else {
            items(items = artistTracks, key = { "art-${it.key}" }) { (artist, tracks) ->
                val lead = tracks.first()
                LibraryTrackRow(
                    track = lead.copy(title = artist, artist = "${tracks.size} ${if (tracks.size == 1) "track" else "tracks"} in library"),
                    onPlayClick = { onPlayLiked(lead) }
                )
            }
        }
    }
    if (selectedFilter == LibraryFilter.ALL && recentlyPlayed.isNotEmpty()) {
        item(key = "recent-heading") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text("Recently Played", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Text("View All", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable(onClick = onOpenRecentlyPlayed))
            }
        }
        items(items = recentlyPlayed.take(10), key = { "rec-${it.id}" }) { track ->
            LibraryTrackRow(track = track, onPlayClick = { onPlayRecent(track) })
        }
    }
}
