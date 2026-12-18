package com.casipong.worshiphim.music.feature.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.data.local.RecentlyPlayedDeviceBackup
import com.casipong.worshiphim.music.core.data.local.SavedTrackEntity
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun RecentlyPlayedScreen(
    onSelectTrack: (WorshipTrack) -> Unit,
    onOpenRecap: () -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)
    val context = LocalContext.current
    val container = remember(context) { (context.applicationContext as? WorshipHimApplication)?.container }
    val dao = container?.database?.savedTrackDao()
    val scope = rememberCoroutineScope()
    val recentEntities by dao?.observeRecentlyPlayed()?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) }
    var selectedFilter by remember { mutableStateOf(HistoryFilter.ALL) }
    var clearedBackup by remember { mutableStateOf<List<SavedTrackEntity>?>(null) }

    val now = System.currentTimeMillis()
    val startOfToday = remember(now / 60_000L) {
        Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
    }
    val startOfYesterday = startOfToday - 86_400_000L

    val todayItems = remember(recentEntities, startOfToday) { recentEntities.filter { it.lastPlayedAt >= startOfToday } }
    val yesterdayItems = remember(recentEntities, startOfToday, startOfYesterday) { recentEntities.filter { it.lastPlayedAt in startOfYesterday until startOfToday } }
    val earlierItems = remember(recentEntities, startOfYesterday) { recentEntities.filter { it.lastPlayedAt < startOfYesterday } }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize()) {
            RecentlyPlayedTopBar(
                onBackClick = onDismiss,
                onClearClick = {
                    if (recentEntities.isEmpty()) return@RecentlyPlayedTopBar
                    clearedBackup = recentEntities
                    scope.launch(Dispatchers.IO) {
                        dao?.clearRecentlyPlayed()
                        if (dao != null) RecentlyPlayedDeviceBackup.syncRecentlyPlayed(context, dao)
                    }
                }
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item(key = "history-filters") {
                    HistoryFilterRow(selected = selectedFilter, onSelect = { selectedFilter = it })
                }

                if (clearedBackup != null && recentEntities.isEmpty()) {
                    item(key = "history-cleared") {
                        ClearedHistoryCard(onUndoClear = {
                            val restore = clearedBackup.orEmpty()
                            clearedBackup = null
                            if (restore.isNotEmpty()) {
                                scope.launch(Dispatchers.IO) {
                                    dao?.upsertAll(restore)
                                    if (dao != null) RecentlyPlayedDeviceBackup.syncRecentlyPlayed(context, dao)
                                }
                            }
                        })
                    }
                } else if (recentEntities.isEmpty()) {
                    item(key = "history-empty") {
                        Text("No listening history yet. Play a worship song to start.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    if ((selectedFilter == HistoryFilter.ALL || selectedFilter == HistoryFilter.TODAY) && todayItems.isNotEmpty()) {
                        item(key = "sec-today") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Today", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${todayItems.size} ${if (todayItems.size == 1) "Track" else "Tracks"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                HistoryGroupCard(todayItems, onSelectTrack) { formatRelativeTime(it, now) }
                            }
                        }
                    }
                    if ((selectedFilter == HistoryFilter.ALL || selectedFilter == HistoryFilter.YESTERDAY) && yesterdayItems.isNotEmpty()) {
                        item(key = "sec-yesterday") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Yesterday", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${yesterdayItems.size} ${if (yesterdayItems.size == 1) "Track" else "Tracks"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                HistoryGroupCard(yesterdayItems, onSelectTrack) { formatClockTime(it) }
                            }
                        }
                    }
                    if ((selectedFilter == HistoryFilter.ALL || selectedFilter == HistoryFilter.WEEK) && earlierItems.isNotEmpty()) {
                        item(key = "sec-week") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Earlier This Week", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text("View Recap", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable(onClick = onOpenRecap))
                                }
                                HistoryGroupCard(earlierItems, onSelectTrack) { formatDayTime(it) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatRelativeTime(ts: Long, now: Long): String {
    val diffMin = ((now - ts) / 60_000L).coerceAtLeast(0L)
    return when {
        diffMin < 2L -> "Just now"
        diffMin < 60L -> "${diffMin}m ago"
        else -> "${diffMin / 60L}h ago"
    }
}

private fun formatClockTime(ts: Long): String =
    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(ts))

private fun formatDayTime(ts: Long): String =
    SimpleDateFormat("EEE • h:mm a", Locale.getDefault()).format(Date(ts))
