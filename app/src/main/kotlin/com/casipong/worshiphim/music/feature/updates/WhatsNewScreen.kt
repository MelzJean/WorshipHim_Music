package com.casipong.worshiphim.music.feature.updates

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WhatsNewCatalog
import com.casipong.worshiphim.music.core.domain.model.WhatsNewDestination
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import kotlinx.coroutines.delay

@Composable
fun WhatsNewScreen(
    onNavigate: (WhatsNewDestination) -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    var isInstalling by rememberSaveable { mutableStateOf(false) }
    var isInstalled by rememberSaveable { mutableStateOf(false) }
    var progressPct by rememberSaveable { mutableIntStateOf(0) }
    var historyExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isInstalling) {
        if (isInstalling) {
            while (progressPct < 100) {
                delay(350L)
                progressPct = (progressPct + 25).coerceAtMost(100)
            }
            isInstalling = false
            isInstalled = true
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
            WhatsNewTopBar(
                versionBadge = WhatsNewCatalog.LATEST_VERSION_BADGE,
                onBackClick = onDismiss
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item(key = "hero") {
                    UpdateReleaseHeroCard(
                        isInstalling = isInstalling,
                        isInstalled = isInstalled,
                        progressPct = progressPct,
                        onInstallClick = {
                            if (!isInstalling && !isInstalled) {
                                progressPct = 0
                                isInstalling = true
                            }
                        }
                    )
                }

                item(key = "highlights-header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Release Highlights",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${WhatsNewCatalog.highlights.size} Features",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(items = WhatsNewCatalog.highlights, key = { it.id }) { highlight ->
                    ReleaseHighlightCard(
                        item = highlight,
                        onActionClick = { onNavigate(highlight.destination) }
                    )
                }

                item(key = "previous-releases") {
                    PreviousReleasesCard(
                        releases = WhatsNewCatalog.previousReleases,
                        expanded = historyExpanded,
                        onToggleExpanded = { historyExpanded = !historyExpanded }
                    )
                }
            }
        }
    }
}
