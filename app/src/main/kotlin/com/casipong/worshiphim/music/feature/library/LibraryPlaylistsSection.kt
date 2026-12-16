package com.casipong.worshiphim.music.feature.library

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.LibraryCollectionItem
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack

internal fun LazyListScope.libraryPlaylistsSection(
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
    onUnlike: (WorshipTrack) -> Unit
) {
    item(key = "playlists-heading") {
        Text(
            text = "Saved Worship Playlists",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )
    }
    items(items = filteredPlaylists, key = { it.id }) { item ->
        SavedPlaylistRow(
            item = item,
            onClick = { onOpenPlaylist(item) },
            onDelete = { onDeletePlaylist(item.id) }
        )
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
    if (likedTracks.isNotEmpty()) {
        item(key = "liked-heading") {
            Text("Liked Songs (${likedTracks.size})", style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }
        items(items = likedTracks, key = { "liked-${it.id}" }) { track ->
            LibraryTrackRow(track = track, onPlayClick = { onPlayLiked(track) }, onDeleteDownload = { onUnlike(track) })
        }
    }
    if (offlineDownloads.isNotEmpty()) {
        item(key = "offline-heading") {
            Text("Offline Downloads (${offlineDownloads.size})", style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }
        items(items = offlineDownloads, key = { "dl-${it.id}" }) { track ->
            LibraryTrackRow(track = track, showOfflineBadge = true, onPlayClick = { onPlayOffline(track) },
                onDeleteDownload = { onDeleteDownload(track.id) })
        }
    }
    if (recentlyPlayed.isNotEmpty()) {
        item(key = "recent-heading") {
            Text("Recently Played", style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }
        items(items = recentlyPlayed.take(10), key = { "rec-${it.id}" }) { track ->
            LibraryTrackRow(track = track, onPlayClick = { onPlayRecent(track) })
        }
    }
}
