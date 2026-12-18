package com.casipong.worshiphim.music.feature.recap

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.RecapTopTrackItem
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.explore.ExploreCatalogData
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import java.util.Calendar
import java.util.Locale

@Composable
fun WorshipRecapScreen(
    onSelectTrack: (WorshipTrack) -> Unit,
    onSelectMinistry: (WorshipMinistry) -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as? WorshipHimApplication)?.container
    }
    val cal = remember { Calendar.getInstance() }
    val monthKey = remember(cal) {
        "%04d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }
    val monthLabel = remember(cal) {
        val m = cal.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.getDefault()) ?: "This Month"
        "$m ${cal.get(Calendar.YEAR)}"
    }
    val history = appContainer?.database?.playbackHistoryDao()
        ?.observeByMonth(monthKey)
        ?.collectAsState(initial = emptyList())
        ?.value
        .orEmpty()

    val totalMs = history.sumOf { it.totalListenedMs }
    val totalMinutes = (totalMs / 60_000L).coerceAtLeast(0L)
    val totalDuration = if (totalMinutes >= 60L) {
        "${totalMinutes / 60L}h ${totalMinutes % 60L}m"
    } else {
        "${totalMinutes}m"
    }
    val totalPlays = history.sumOf { it.playCount }
    val ministryCount = history.map { it.artist.trim() }.filter { it.isNotBlank() }.distinct().size
    val topArtistName = history.groupBy { it.artist.trim() }
        .filterKeys { it.isNotBlank() }
        .maxByOrNull { (_, entries) -> entries.sumOf { it.totalListenedMs + it.playCount * 60_000L } }
        ?.key
    val fallbackMinistry = remember { ExploreCatalogData.ministries.first() }
    val topMinistry = remember(topArtistName, history) {
        if (topArtistName == null) {
            fallbackMinistry
        } else {
            ExploreCatalogData.ministries.firstOrNull { it.name.equals(topArtistName, ignoreCase = true) }
                ?: WorshipMinistry(
                    id = "artist-${topArtistName.lowercase().replace(" ", "-")}",
                    name = topArtistName,
                    avatarUrl = history.firstOrNull { it.artist.equals(topArtistName, ignoreCase = true) }?.artworkUrl.orEmpty(),
                    useSecondaryRing = false,
                    accentHue = 0xFF7C5CFF
                )
        }
    }
    val topTracks = remember(history) {
        history.take(10).mapIndexed { idx, entry ->
            RecapTopTrackItem(
                rank = idx + 1,
                track = WorshipTrack(
                    id = entry.trackId,
                    title = entry.title,
                    artist = entry.artist,
                    subtitle = "${entry.artist} • Worship",
                    artworkUrl = entry.artworkUrl,
                    genre = HomeGenre.FOR_YOU,
                    accentHue = 0xFF7C5CFF,
                    streamUrl = "",
                    lowBitrateUrl = "",
                    bitrateKbps = 192,
                    durationMs = 0L,
                    isLiveRadio = false,
                    isLocal = false
                ),
                playCountLabel = "${entry.playCount} ${if (entry.playCount == 1) "play" else "plays"}"
            )
        }
    }

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            WorshipRecapTopBar(
                onBackClick = onDismiss,
                onShareClick = {
                    Toast.makeText(
                        context,
                        "Worship Recap summary copied",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = 180.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "hero-stat") {
                    MonthlyHeroStatCard(
                        monthLabel = monthLabel,
                        totalDuration = totalDuration,
                        summaryText = if (history.isEmpty()) {
                            "Start listening to worship songs to build your monthly recap."
                        } else {
                            "You listened to $totalPlays plays across $ministryCount worship ${if (ministryCount == 1) "ministry" else "ministries"}."
                        },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                item(key = "ministry-style") {
                    TopMinistryAndStyleRow(
                        topMinistry = topMinistry,
                        onMinistryClick = { onSelectMinistry(topMinistry) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                item(key = "top-songs-heading") {
                    Text(
                        text = "Most Played This Month",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                }

                if (topTracks.isEmpty()) {
                    item(key = "top-songs-empty") {
                        RecapEmptyCard(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                } else {
                    items(
                        items = topTracks,
                        key = { it.rank }
                    ) { item ->
                        RecapTrackRow(
                            item = item,
                            onClick = { onSelectTrack(item.track) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecapEmptyCard(modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colorScheme.surfaceContainer.copy(alpha = if (glass.isDark) 0.65f else 0.85f))
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.40f), RoundedCornerShape(20.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "No Plays Recorded Yet",
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onSurface
        )
        Text(
            text = "Play a worship set to see your most-played songs ranked here.",
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
