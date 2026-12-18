package com.casipong.worshiphim.music.feature.updates

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.core.domain.model.WorshipUpdateDestination
import com.casipong.worshiphim.music.core.domain.model.WorshipUpdateFilter
import com.casipong.worshiphim.music.core.domain.model.WorshipUpdateItem
import com.casipong.worshiphim.music.feature.explore.ExploreCatalogData
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop

@Composable
fun WorshipUpdatesScreen(
    onNavigate: (WorshipUpdateDestination) -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val allUpdates = remember {
        listOf(
            WorshipUpdateItem(
                id = "upd-victory-album",
                badge = "New Live Album",
                title = "Victory Worship released Awit ng Pagsamba",
                subtitle = "Available now in 24-bit Hi-Res Lossless • 2h ago",
                filter = WorshipUpdateFilter.NEW_RELEASES,
                destination = WorshipUpdateDestination.ARTIST_VICTORY,
                avatarUrl = ExploreCatalogData.ministries.first().avatarUrl,
                highlightPrimary = true,
                isUnreadByDefault = true
            ),
            WorshipUpdateItem(
                id = "upd-team-sync",
                badge = "WorshipHim Sync",
                title = "Sunday 9:00 AM Line-Up Updated",
                subtitle = "4 worship songs synced for Main Sanctuary • 5h ago",
                filter = WorshipUpdateFilter.TEAM_SYNC,
                destination = WorshipUpdateDestination.TEAM_LINEUP,
                avatarUrl = null,
                highlightPrimary = false,
                isUnreadByDefault = true
            ),
            WorshipUpdateItem(
                id = "upd-quiet-time",
                badge = "Curated Update",
                title = "New acoustic tracks in Quiet Time & Soaking",
                subtitle = "Norton Hall Band & Bethel Music • Yesterday",
                filter = WorshipUpdateFilter.NEW_RELEASES,
                destination = WorshipUpdateDestination.PLAYLIST_SOAKING,
                avatarUrl = "https://lh3.googleusercontent.com/aida/ALJJyrDjF6fwkrdLBLLyhwTVwCPVwj8eqUhYiqILMoRkJn2QMmfSKqiJ_q8XQamnNxenTBOr5e4EyMbTQlBME_laa15F6pS0UOBysA-ESmTMzBcigMZXv9ZRrqCd-mDJlQ_Uv9LauKLlY3MRZNjUcHSx7NvNURhmSyoGm21aCW4FHj0fzurpLD97kA7qfNTkaTwMUKG15eq2SJcjdP6Tkim8etVt5fPwwiRA4p8CA2Q7ygcQFxJhVoQ2tEWsEPaT880G",
                highlightPrimary = false,
                isUnreadByDefault = false
            ),
            WorshipUpdateItem(
                id = "upd-app-release",
                badge = "App Update",
                title = "WorshipHim Music v${BuildConfig.VERSION_NAME.substringBefore("-")} is live",
                subtitle = "Liquid Glass UI, 15-Band EQ & USB DAC mode • 2d ago",
                filter = WorshipUpdateFilter.APP_UPDATES,
                destination = WorshipUpdateDestination.AUDIO_SETTINGS,
                avatarUrl = null,
                highlightPrimary = false,
                isUnreadByDefault = false
            )
        )
    }

    var selectedFilter by rememberSaveable { mutableStateOf(WorshipUpdateFilter.ALL) }
    var unreadIds by remember {
        mutableStateOf(allUpdates.filter { it.isUnreadByDefault }.map { it.id }.toSet())
    }

    val filteredUpdates = remember(selectedFilter) {
        if (selectedFilter == WorshipUpdateFilter.ALL) allUpdates
        else allUpdates.filter { it.filter == selectedFilter }
    }

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            WorshipUpdatesHeader(
                selectedFilter = selectedFilter,
                onFilterSelected = { selectedFilter = it },
                onBackClick = onDismiss,
                onMarkReadClick = { unreadIds = emptySet() }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = 180.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = filteredUpdates,
                    key = { it.id }
                ) { item ->
                    WorshipUpdateCard(
                        item = item,
                        isUnread = item.id in unreadIds,
                        onClick = {
                            unreadIds = unreadIds - item.id
                            onNavigate(item.destination)
                        }
                    )
                }
            }
        }
    }
}
