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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
    var isOfflineMode by rememberSaveable { mutableStateOf(true) }
    var isRetrying by rememberSaveable { mutableStateOf(false) }
    var retryLabel by rememberSaveable { mutableStateOf("Retry Connection") }

    LaunchedEffect(isRetrying) {
        if (isRetrying) {
            retryLabel = "Checking network..."
            delay(900L)
            retryLabel = "Still offline • Retry Connection"
            isRetrying = false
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
                item(key = "mode-switcher") {
                    ConnectionModeSwitcher(
                        isOfflineMode = isOfflineMode,
                        onSelectMode = { isOfflineMode = it }
                    )
                }

                item(key = "state-panel") {
                    if (isOfflineMode) {
                        ConnectionStateCard(
                            title = "You're Offline",
                            description = "No internet connection detected. Your downloaded worship sets and local FLAC files are ready to play.",
                            primaryLabel = "Open Downloaded Worship",
                            secondaryLabel = retryLabel,
                            useSecondaryIconAccent = true,
                            onPrimaryClick = onOpenLibrary,
                            onSecondaryClick = { if (!isRetrying) isRetrying = true }
                        )
                    } else {
                        ConnectionStateCard(
                            title = "No Matching Tracks",
                            description = "Try searching another ministry name, hymn title, or explore curated Sunday worship collections.",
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
