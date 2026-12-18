package com.casipong.worshiphim.music.feature.updates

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.core.domain.model.ReleaseArchiveCategory
import com.casipong.worshiphim.music.core.domain.model.ReleaseArchiveEntry
import com.casipong.worshiphim.music.core.domain.model.UpdateHistoryCatalog
import com.casipong.worshiphim.music.core.network.GitHubUpdateChecker
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop

@Composable
fun UpdateHistoryScreen(
    onDismiss: () -> Unit,
    onOpenAbout: (() -> Unit)? = null,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val currentVersionTag = remember { "v${BuildConfig.VERSION_NAME.substringBefore("-")}" }
    var releases by remember {
        mutableStateOf(UpdateHistoryCatalog.fallbackEntries(currentVersionTag, BuildConfig.VERSION_CODE))
    }
    var selectedCategory by rememberSaveable { mutableStateOf(ReleaseArchiveCategory.ALL) }
    var expandedTags by remember { mutableStateOf(setOf(currentVersionTag)) }

    LaunchedEffect(Unit) {
        val remote = GitHubUpdateChecker.fetchAllReleases()
        if (remote.isNotEmpty()) {
            val mapped = remote.map { dto ->
                UpdateHistoryCatalog.fromReleaseMarkdown(
                    tagName = dto.tagName,
                    releaseName = dto.name,
                    publishedDate = dto.publishedAt,
                    body = dto.body,
                    currentVersionTag = currentVersionTag
                )
            }
            releases = mapped
            expandedTags = mapped.take(2).map { it.versionTag }.toSet()
        }
    }

    val filteredReleases = remember(releases, selectedCategory) {
        if (selectedCategory == ReleaseArchiveCategory.ALL) releases
        else releases.filter { selectedCategory in it.categories }
    }
    val allExpanded = filteredReleases.isNotEmpty() && filteredReleases.all { it.versionTag in expandedTags }

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            UpdateHistoryTopBar(versionBadge = currentVersionTag, onBackClick = onDismiss)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "summary") {
                    InstalledVersionSummaryCard(
                        versionTag = currentVersionTag,
                        buildCode = BuildConfig.VERSION_CODE,
                        releaseCount = releases.size,
                        onViewHighlightsClick = onDismiss
                    )
                }

                item(key = "filters") {
                    ArchiveFilterRow(selected = selectedCategory, onSelect = { selectedCategory = it })
                }

                item(key = "archive-header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Release Archive", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = if (allExpanded) "Collapse All" else "Expand All",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clip(CircleShape).clickable {
                                expandedTags = if (allExpanded) emptySet() else filteredReleases.map { it.versionTag }.toSet()
                            }.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                itemsIndexed(items = filteredReleases, key = { idx, entry -> "${idx}_${entry.versionTag}" }) { _, entry ->
                    val isExpanded = entry.versionTag in expandedTags
                    ReleaseArchiveCard(
                        entry = entry,
                        expanded = isExpanded,
                        onToggle = {
                            expandedTags = if (isExpanded) expandedTags - entry.versionTag else expandedTags + entry.versionTag
                        }
                    )
                }

                if (onOpenAbout != null) {
                    item(key = "about-footer") {
                        Box(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "About WorshipHim Music",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clip(CircleShape).clickable(onClick = onOpenAbout).padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
