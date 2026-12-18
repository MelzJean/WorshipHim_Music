package com.casipong.worshiphim.music.feature.playlist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.data.BundledWorshipSeed
import com.casipong.worshiphim.music.core.data.local.PlaylistEntity
import com.casipong.worshiphim.music.core.data.local.PlaylistTrackCrossRef
import com.casipong.worshiphim.music.core.data.local.PlaylistsDeviceBackup
import com.casipong.worshiphim.music.core.data.local.SavedTrackEntity
import com.casipong.worshiphim.music.core.domain.model.PlaylistDetailData
import com.casipong.worshiphim.music.core.domain.model.PlaylistTrackItem
import com.casipong.worshiphim.music.core.domain.model.PlaylistVisibility
import com.casipong.worshiphim.music.core.domain.model.SuggestedWorshipSong
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import com.casipong.worshiphim.music.feature.home.HomeCatalogData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun CreatePlaylistScreen(
    onSavePlaylist: (PlaylistDetailData) -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = remember(context) { (context.applicationContext as? WorshipHimApplication)?.container }
    val onlineTracks by appContainer?.catalogRepository?.onlineTracks?.collectAsState() ?: remember { mutableStateOf(emptyList()) }
    val scope = rememberCoroutineScope()
    val candidatePool = remember(onlineTracks) { (onlineTracks + BundledWorshipSeed.tracks + HomeCatalogData.allTracks).distinctBy { it.id } }
    val coverOptions = remember(candidatePool) { candidatePool.take(6) }
    val suggestedSongs = remember(candidatePool) {
        candidatePool.take(10).map { track ->
            SuggestedWorshipSong("sug-${track.id}", track, if (track.durationMs > 0) "%d:%02d".format(track.durationMs / 60000, (track.durationMs / 1000) % 60) else "--:--")
        }
    }

    var coverIdx by rememberSaveable { mutableIntStateOf(0) }
    var title by rememberSaveable { mutableStateOf("Evening Prayer & Hymns") }
    var notes by rememberSaveable { mutableStateOf("") }
    var visibility by rememberSaveable { mutableStateOf(PlaylistVisibility.WORSHIP_TEAM) }
    var selectedSongIds by rememberSaveable(
        stateSaver = androidx.compose.runtime.saveable.Saver(
            save = { it.toList() },
            restore = { it.toSet() }
        )
    ) { mutableStateOf(suggestedSongs.firstOrNull()?.id?.let { setOf(it) } ?: emptySet()) }

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    val selectedCover = coverOptions.getOrNull(if (coverOptions.isEmpty()) 0 else coverIdx % coverOptions.size)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            CreatePlaylistTopBar(
                onCancelClick = onDismiss,
                onSaveClick = {
                    val chosenTracks = suggestedSongs
                        .filter { it.id in selectedSongIds }
                        .map { PlaylistTrackItem(it.track, it.durationLabel, isDownloaded = true) }

                    val cleanTitle = title.trim().ifEmpty { "Evening Prayer & Hymns" }
                    val playlistId = "custom-${cleanTitle.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')}"
                    val cleanNotes = notes.trim()
                    if (appContainer != null) {
                        scope.launch(Dispatchers.IO) {
                            val db = appContainer.database
                            db.playlistDao().upsertPlaylist(PlaylistEntity(id = playlistId, name = cleanTitle, description = cleanNotes))
                            if (chosenTracks.isNotEmpty()) {
                                db.savedTrackDao().upsertAll(chosenTracks.map { SavedTrackEntity.fromDomain(it.track) })
                                chosenTracks.forEach { db.playlistDao().addTrackToPlaylist(PlaylistTrackCrossRef(playlistId, it.track.id)) }
                            }
                            PlaylistsDeviceBackup.syncPlaylists(context, db.playlistDao())
                        }
                    }
                    onSavePlaylist(
                        PlaylistDetailData(
                            id = playlistId,
                            title = cleanTitle,
                            metaLabel = "${chosenTracks.size} songs • ${visibility.label}",
                            coverUrl = selectedCover?.artworkUrl.orEmpty(),
                            accentHue = selectedCover?.accentHue ?: 0xFF7C5CFF,
                            tracks = chosenTracks
                        )
                    )
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 20.dp,
                    bottom = 180.dp
                ),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                item(key = "playlist-metadata") {
                    PlaylistMetadataSection(
                        coverUrl = selectedCover?.artworkUrl.orEmpty(),
                        accentHue = selectedCover?.accentHue ?: 0xFF7C5CFF,
                        title = title,
                        notes = notes,
                        visibility = visibility,
                        onCycleCover = { if (coverOptions.isNotEmpty()) coverIdx = (coverIdx + 1) % coverOptions.size },
                        onTitleChange = { title = it },
                        onNotesChange = { notes = it },
                        onVisibilityChange = { visibility = it }
                    )
                }

                item(key = "quick-add-songs") {
                    QuickAddSongsSection(
                        songs = suggestedSongs,
                        selectedSongIds = selectedSongIds,
                        onToggleSong = { id ->
                            selectedSongIds = if (id in selectedSongIds) {
                                selectedSongIds - id
                            } else {
                                selectedSongIds + id
                            }
                        }
                    )
                }
            }
        }
    }
}
