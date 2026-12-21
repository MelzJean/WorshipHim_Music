package com.casipong.worshiphim.music.feature.offline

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.audio.ActiveNetworkType
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import kotlinx.coroutines.delay

@Composable
fun ConnectionStatusScreen(
    onOpenLibrary: () -> Unit,
    onOpenExplore: () -> Unit,
    onOpenCreatePlaylist: () -> Unit,
    onOpenLocalFiles: () -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resolver = remember(context) {
        (context.applicationContext as? WorshipHimApplication)?.container?.networkQualityResolver
    }
    val networkType by (resolver?.networkType?.collectAsState()
        ?: remember { mutableStateOf(ActiveNetworkType.OFFLINE) })
    val isOffline = networkType == ActiveNetworkType.OFFLINE
    var isRetrying by rememberSaveable { mutableStateOf(false) }
    var retryLabel by rememberSaveable { mutableStateOf("Retry Connection") }

    LaunchedEffect(isRetrying) {
        if (isRetrying) {
            retryLabel = "Checking network..."
            delay(900L)
            isRetrying = false
        }
    }
    LaunchedEffect(networkType, isRetrying) {
        if (!isRetrying) {
            retryLabel = if (isOffline) "Retry Connection" else "Connection detected"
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
            ConnectionStatusTopBar(
                onBackClick = onDismiss,
                onOpenLocalFiles = onOpenLocalFiles
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item(key = "state-panel") {
                    if (isOffline) {
                        ConnectionStateCard(
                            title = "You're Offline",
                            description = "No internet connection detected. Your downloaded worship sets and local audio files are ready to play.",
                            primaryLabel = "Open Downloaded Worship",
                            secondaryLabel = retryLabel,
                            useSecondaryIconAccent = true,
                            onPrimaryClick = onOpenLibrary,
                            onSecondaryClick = { if (!isRetrying) isRetrying = true }
                        )
                    } else {
                        val networkLabel = when (networkType) {
                            ActiveNetworkType.WIFI -> "Wi-Fi"
                            ActiveNetworkType.CELLULAR -> "Mobile data"
                            ActiveNetworkType.OFFLINE -> "Offline"
                        }
                        ConnectionStateCard(
                            title = "You're Online",
                            description = "$networkLabel is connected. You can explore worship music, create playlists, or browse local files.",
                            primaryLabel = "Explore Worship Catalog",
                            secondaryLabel = "Create New Playlist",
                            useSecondaryIconAccent = false,
                            onPrimaryClick = onOpenExplore,
                            onSecondaryClick = onOpenCreatePlaylist
                        )
                    }
                }

                item(key = "cached-summary") {
                    CachedOfflineSummaryCard(onBrowseClick = onOpenLocalFiles)
                }
            }
        }
    }
}
