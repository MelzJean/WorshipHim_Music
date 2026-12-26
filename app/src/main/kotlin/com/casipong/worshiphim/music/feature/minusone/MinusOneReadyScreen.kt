package com.casipong.worshiphim.music.feature.minusone

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.audio.MinusOneReadyEntry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.ArrowBackIcon
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop

@Composable
fun MinusOneReadyScreen(
    activeTrackId: String,
    onPlayMinusOneTrack: (WorshipTrack, List<WorshipTrack>) -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    val context = LocalContext.current
    val container = remember(context) {
        (context.applicationContext as? WorshipHimApplication)?.container
    }
    var entries by remember { mutableStateOf<List<MinusOneReadyEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(MinusOneReadyFilter.ALL) }

    LaunchedEffect(refreshTick, container) {
        val repo = container?.minusOneCatalogRepository
        if (repo == null) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        entries = runCatching { repo.loadReadyEntries() }.getOrDefault(emptyList())
        isLoading = false
    }

    val visibleEntries = remember(entries, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        entries.filter { item ->
            val matchesFilter = when (selectedFilter) {
                MinusOneReadyFilter.ALL -> true
                MinusOneReadyFilter.ON_DEVICE -> item.isOnDevice
                MinusOneReadyFilter.SHARED_CLOUD -> item.isSharedCloud
            }
            val matchesQuery = q.isEmpty() ||
                item.track.title.lowercase().contains(q) ||
                item.track.artist.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val btnBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.68f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.92f)
    val btnBorder = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.65f)

    Box(modifier = modifier.fillMaxSize().background(colorScheme.surface)) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(btnBg)
                        .border(1.dp, btnBorder, CircleShape).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    ArrowBackIcon(tint = colorScheme.onSurface, size = 18.dp)
                }

                Column(
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Minus-One Ready",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "${entries.size} vocal-removed worship songs • 0 GPU quota",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(btnBg)
                        .border(1.dp, btnBorder, CircleShape).clickable { refreshTick++ },
                    contentAlignment = Alignment.Center
                ) {
                    RefreshArcIcon(tint = colorScheme.onSurface, size = 17.dp)
                }
            }

            MinusOneSearchAndFilters(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                selectedFilter = selectedFilter,
                onFilterSelected = { selectedFilter = it }
            )

            when {
                isLoading -> Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = colorScheme.secondary)
                }
                visibleEntries.isEmpty() -> Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (entries.isEmpty()) {
                            "No separated Minus-One songs yet.\n\nPlay any worship song and tap Minus-One—every separated song will appear here for instant karaoke playback without using GPU quota."
                        } else {
                            "No separated songs match your search."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                else -> {
                    val queueTracks = remember(visibleEntries) { visibleEntries.map { it.track } }
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 160.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(visibleEntries, key = { it.track.id }) { entry ->
                            MinusOneTrackRow(
                                entry = entry,
                                isActive = entry.track.id == activeTrackId,
                                onClick = {
                                    container?.minusOneModelManager?.enableMinusOneForTrack(
                                        trackId = entry.track.id,
                                        openKaraokeLyrics = true
                                    )
                                    onPlayMinusOneTrack(entry.track, queueTracks)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
