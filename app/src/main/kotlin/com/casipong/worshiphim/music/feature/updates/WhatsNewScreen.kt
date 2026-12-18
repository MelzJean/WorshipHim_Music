package com.casipong.worshiphim.music.feature.updates

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import com.casipong.worshiphim.music.core.ui.theme.ScreenTransitions
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.core.domain.model.ReleaseNotesParser
import com.casipong.worshiphim.music.core.domain.model.WhatsNewCatalog
import com.casipong.worshiphim.music.core.domain.model.WhatsNewDestination
import com.casipong.worshiphim.music.core.network.AppUpdateCheckResult
import com.casipong.worshiphim.music.core.network.GitHubUpdateChecker
import com.casipong.worshiphim.music.core.network.InAppUpdateDownloader
import com.casipong.worshiphim.music.core.network.InAppUpdateState
import com.casipong.worshiphim.music.core.ui.components.rememberInAppInstallLauncher
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop

@Composable
fun WhatsNewScreen(
    onNavigate: (WhatsNewDestination) -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentVersionTag = remember { "v${BuildConfig.VERSION_NAME.substringBefore("-")}" }
    var isChecking by remember { mutableStateOf(true) }
    var remoteUpdate by remember { mutableStateOf<AppUpdateCheckResult.UpdateAvailable?>(null) }
    var releaseNotes by remember {
        mutableStateOf(ReleaseNotesParser.fromCatalogFallback(currentVersionTag))
    }
    var historyExpanded by rememberSaveable { mutableStateOf(false) }
    var isFullHistoryOpen by rememberSaveable { mutableStateOf(false) }
    val downloadState by InAppUpdateDownloader.state.collectAsState()
    val installLauncher = rememberInAppInstallLauncher()

    LaunchedEffect(downloadState, remoteUpdate) {
        val ready = downloadState as? InAppUpdateState.ReadyToInstall ?: return@LaunchedEffect
        if (ready.version == remoteUpdate?.latestVersion && InAppUpdateDownloader.canInstallPackages(context)) {
            InAppUpdateDownloader.launchApkInstaller(context, ready.apkFile)
        }
    }

    LaunchedEffect(Unit) {
        val result = GitHubUpdateChecker.checkLatestRelease()
        val available = result as? AppUpdateCheckResult.UpdateAvailable
        remoteUpdate = available
        releaseNotes = if (available != null) {
            ReleaseNotesParser.parseMarkdown(
                markdown = available.releaseNotes,
                fallbackVersionTag = "v${available.latestVersion}",
                maxHighlights = 10
            )
        } else {
            GitHubUpdateChecker.fetchReleaseNotesForCurrentVersion(maxHighlights = 10)
        }
        isChecking = false
    }

    BackHandler(enabled = backHandlerEnabled && !isFullHistoryOpen, onBack = onDismiss)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            WhatsNewTopBar(
                versionBadge = releaseNotes.versionTag,
                onBackClick = onDismiss
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item(key = "hero") {
                    UpdateReleaseHeroCard(
                        remoteUpdate = remoteUpdate,
                        releaseNotes = releaseNotes,
                        isChecking = isChecking,
                        downloadState = downloadState,
                        onDownloadClick = {
                            val update = remoteUpdate ?: return@UpdateReleaseHeroCard
                            val current = downloadState
                            when {
                                current is InAppUpdateState.ReadyToInstall && current.version == update.latestVersion -> {
                                    installLauncher.installOrRequestPermission(current.apkFile)
                                }
                                current is InAppUpdateState.Downloading && current.version == update.latestVersion -> {
                                    InAppUpdateDownloader.cancelDownload()
                                }
                                update.apkDownloadUrl != null -> {
                                    InAppUpdateDownloader.startDownload(
                                        context = context,
                                        version = update.latestVersion,
                                        downloadUrl = update.apkDownloadUrl,
                                        expectedBytes = update.apkSizeBytes
                                    )
                                }
                                else -> {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.releaseUrl)))
                                    }
                                }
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
                            text = "${releaseNotes.highlights.size} Features",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                itemsIndexed(
                    items = releaseNotes.highlights,
                    key = { idx, highlight -> "${idx}_${highlight.title}_${highlight.icon.name}" }
                ) { _, highlight ->
                    val navTarget = remember(highlight.title, highlight.description) {
                        ReleaseNotesParser.destinationForText("${highlight.title} ${highlight.description}")
                    }
                    ReleaseHighlightCard(
                        item = highlight,
                        actionLabel = navTarget?.second,
                        onActionClick = navTarget?.let { (dest, _) -> { onNavigate(dest) } }
                    )
                }

                item(key = "previous-releases") {
                    PreviousReleasesCard(
                        releases = WhatsNewCatalog.previousReleases,
                        expanded = historyExpanded,
                        onToggleExpanded = { historyExpanded = !historyExpanded },
                        onOpenFullHistory = { isFullHistoryOpen = true }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = isFullHistoryOpen,
            enter = ScreenTransitions.drillEnter,
            exit = ScreenTransitions.drillExit
        ) {
            UpdateHistoryScreen(
                onDismiss = { isFullHistoryOpen = false },
                backHandlerEnabled = backHandlerEnabled && isFullHistoryOpen
            )
        }
    }
}
