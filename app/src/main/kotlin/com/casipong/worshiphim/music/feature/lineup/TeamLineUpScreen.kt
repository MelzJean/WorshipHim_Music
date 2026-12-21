package com.casipong.worshiphim.music.feature.lineup

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.audio.AudioBpmAnalyzer
import com.casipong.worshiphim.music.core.domain.model.TeamLineUpSongItem
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.explore.ExploreCatalogData
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import com.casipong.worshiphim.music.feature.player.SongInspectorCatalog
import kotlinx.coroutines.delay

@Composable
fun TeamLineUpScreen(
    onSelectTrack: (WorshipTrack) -> Unit,
    onDismiss: () -> Unit,
    onOpenNowPlaying: () -> Unit = {},
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as? WorshipHimApplication)?.container
    }
    var isSyncing by remember { mutableStateOf(false) }
    var syncTick by remember { mutableIntStateOf(0) }

    val playlists by appContainer?.database?.playlistDao()?.observePlaylistsWithTracks()?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) }
    val likedEntities by appContainer?.database?.savedTrackDao()?.observeFavorites()?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) }
    val liveQueue by appContainer?.audioController?.queue?.collectAsState()
        ?: remember { mutableStateOf(emptyList()) }

    val lineupTracks = remember(playlists, likedEntities, liveQueue, syncTick) {
        val dedicated = playlists.firstOrNull { pw ->
            pw.tracks.isNotEmpty() && LINEUP_KEYWORDS.any { kw -> pw.playlist.name.contains(kw, ignoreCase = true) }
        } ?: playlists.firstOrNull { it.tracks.isNotEmpty() }
        when {
            dedicated != null -> dedicated.tracks.map { it.toDomain() }
            likedEntities.isNotEmpty() -> likedEntities.take(6).map { it.toDomain() }
            else -> liveQueue.take(6)
        }
    }

    val serviceSongs = remember(lineupTracks, syncTick) {
        val total = lineupTracks.size
        lineupTracks.mapIndexed { idx, track ->
            val analysis = AudioBpmAnalyzer.getCachedAnalysis(track.id)
            val badge = when {
                analysis?.musicalKey != null && analysis.bpm != null -> "${analysis.musicalKey} • ${analysis.bpm}"
                analysis?.bpm != null -> "${analysis.bpm} BPM"
                analysis?.musicalKey != null -> "Key ${analysis.musicalKey}"
                else -> SongInspectorCatalog.languageBadgeFor(track)
            }
            val role = serviceRoleFor(idx, total)
            TeamLineUpSongItem(
                orderNumber = "%02d".format(idx + 1),
                title = track.title,
                roleAndArtist = "$role • ${track.artist.ifBlank { "Worship Ministry" }}",
                bpmLabel = badge,
                useSecondaryBadge = idx == 0 || idx == total - 1,
                track = track
            )
        }
    }

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    LaunchedEffect(isSyncing) {
        if (isSyncing) {
            delay(380L)
            syncTick++
            isSyncing = false
            val msg = if (serviceSongs.isNotEmpty()) {
                "Synced ${serviceSongs.size} songs in Service Order"
            } else {
                "Tip: Create a 'Sunday Lineup' playlist or like songs to populate Service Order"
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val teamMembers = remember { ExploreCatalogData.ministries.take(3) }
    val playLineupFrom: (WorshipTrack) -> Unit = { start ->
        val ac = appContainer?.audioController
        if (ac != null && lineupTracks.isNotEmpty()) {
            val startIdx = lineupTracks.indexOfFirst { it.id == start.id }.coerceAtLeast(0)
            val ordered = lineupTracks.drop(startIdx) + lineupTracks.take(startIdx)
            ac.continueTrackSet(ordered)
            onOpenNowPlaying()
        } else {
            onSelectTrack(start)
        }
    }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize()) {
            TeamLineUpTopBar(
                isSyncing = isSyncing,
                onBackClick = onDismiss,
                onSyncClick = { if (!isSyncing) isSyncing = true }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = 180.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "service-info") {
                    ServiceInfoCard(
                        teamMembers = teamMembers,
                        songCount = serviceSongs.size,
                        onRehearseClick = {
                            val firstTrack = serviceSongs.firstOrNull()?.track
                            if (firstTrack != null) playLineupFrom(firstTrack)
                            else Toast.makeText(context, "Like songs or create a playlist to rehearse", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                item(key = "setlist-heading") {
                    Text(
                        text = "Service Order",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                }

                if (serviceSongs.isEmpty()) {
                    item(key = "setlist-empty") {
                        Text(
                            text = "No songs synced yet. Create a 'Sunday Lineup' playlist or like worship songs, then tap Sync.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                } else {
                    items(items = serviceSongs, key = { "${it.orderNumber}_${it.track.id}" }) { item ->
                        TeamLineUpSongRow(item = item, onClick = { playLineupFrom(item.track) })
                    }
                }
            }
        }
    }
}

private val LINEUP_KEYWORDS = listOf("lineup", "line up", "sunday", "service", "setlist", "team")

private fun serviceRoleFor(index: Int, total: Int): String = when {
    index == 0 -> "Opening Praise"
    total >= 3 && index == total - 1 -> "Closing Anthem"
    index == 1 -> "Congregational"
    index == 2 -> "Adoration"
    else -> "Ministry Response"
}
