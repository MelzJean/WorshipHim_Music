package com.casipong.worshiphim.music.feature.recap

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.RecapTopTrackItem
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.explore.ExploreCatalogData
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import com.casipong.worshiphim.music.feature.home.HomeCatalogData

@Composable
fun WorshipRecapScreen(
    onSelectTrack: (WorshipTrack) -> Unit,
    onSelectMinistry: (WorshipMinistry) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val topMinistry = remember { ExploreCatalogData.ministries.first() }
    val topTracks = remember {
        listOf(
            RecapTopTrackItem(1, HomeCatalogData.spotlightTrack, "42 plays"),
            RecapTopTrackItem(2, HomeCatalogData.quickPicks[2], "31 plays"),
            RecapTopTrackItem(3, HomeCatalogData.devotionalHymns[0], "27 plays")
        )
    }

    val context = LocalContext.current
    BackHandler(onBack = onDismiss)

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
                        monthLabel = "December 2026",
                        totalDuration = "42h 18m",
                        summaryText = "You listened to 184 gospel & CCM songs across 14 worship ministries.",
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
