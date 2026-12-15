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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.PlaylistDetailData
import com.casipong.worshiphim.music.core.domain.model.PlaylistTrackItem
import com.casipong.worshiphim.music.core.domain.model.PlaylistVisibility
import com.casipong.worshiphim.music.core.domain.model.SuggestedWorshipSong
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import com.casipong.worshiphim.music.feature.home.HomeCatalogData

@Composable
fun CreatePlaylistScreen(
    onSavePlaylist: (PlaylistDetailData) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coverOptions = remember {
        listOf(
            HomeCatalogData.spotlightTrack,
            HomeCatalogData.quickPicks[2],
            HomeCatalogData.quickPicks[3]
        )
    }
    val suggestedSongs = remember {
        listOf(
            SuggestedWorshipSong("sug-tapat-ka", HomeCatalogData.spotlightTrack, "5:12"),
            SuggestedWorshipSong("sug-goodness", HomeCatalogData.quickPicks[2], "4:56"),
            SuggestedWorshipSong("sug-it-is-well", HomeCatalogData.devotionalHymns[0], "4:09")
        )
    }

    var coverIdx by rememberSaveable { mutableIntStateOf(0) }
    var title by rememberSaveable { mutableStateOf("Evening Prayer & Hymns") }
    var notes by rememberSaveable { mutableStateOf("") }
    var visibility by rememberSaveable { mutableStateOf(PlaylistVisibility.WORSHIP_TEAM) }
    var selectedSongIds by remember { mutableStateOf(setOf("sug-tapat-ka")) }

    BackHandler(onBack = onDismiss)

    val selectedCover = coverOptions[coverIdx % coverOptions.size]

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
                        .ifEmpty {
                            listOf(PlaylistTrackItem(HomeCatalogData.spotlightTrack, "5:12", isDownloaded = true))
                        }
                    val cleanTitle = title.trim().ifEmpty { "Evening Prayer & Hymns" }
                    onSavePlaylist(
                        PlaylistDetailData(
                            id = "custom-${cleanTitle.lowercase().replace(' ', '-')}",
                            title = cleanTitle,
                            metaLabel = "${chosenTracks.size} songs • ${visibility.label} • Lossless",
                            coverUrl = selectedCover.artworkUrl,
                            accentHue = selectedCover.accentHue,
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
                        coverUrl = selectedCover.artworkUrl,
                        accentHue = selectedCover.accentHue,
                        title = title,
                        notes = notes,
                        visibility = visibility,
                        onCycleCover = { coverIdx = (coverIdx + 1) % coverOptions.size },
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
