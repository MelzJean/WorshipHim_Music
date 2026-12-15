package com.casipong.worshiphim.music.feature.artist

import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.ArtistAlbumItem
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import com.casipong.worshiphim.music.feature.home.PlayPauseGlyph
import com.casipong.worshiphim.music.feature.player.ShuffleIcon

@Composable
fun ArtistProfileScreen(
    ministry: WorshipMinistry,
    activeTrackId: String,
    onSelectTrack: (WorshipTrack) -> Unit,
    onAlbumClick: (ArtistAlbumItem) -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profile = remember(ministry.id) { ArtistCatalogData.profileForMinistry(ministry) }
    var isFollowing by rememberSaveable(ministry.id) { mutableStateOf(true) }

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 180.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item(key = "artist-hero") {
                ArtistProfileHero(
                    profile = profile,
                    onBackClick = onDismiss,
                    onMoreClick = {
                        Toast.makeText(
                            context,
                            "${profile.name} link copied",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }

            item(key = "artist-actions") {
                ArtistActionRow(
                    isFollowing = isFollowing,
                    onToggleFollow = { isFollowing = !isFollowing },
                    onShuffleClick = {
                        profile.popularSongs.randomOrNull()?.let { onSelectTrack(it.track) }
                    },
                    onPlayAllClick = {
                        profile.popularSongs.firstOrNull()?.let { onSelectTrack(it.track) }
                    }
                )
            }

            item(key = "popular-heading") {
                Text(
                    text = "Popular Worship Songs",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            items(
                items = profile.popularSongs,
                key = { "${it.rank}-${it.track.id}" }
            ) { item ->
                PopularSongRow(
                    item = item,
                    isActive = item.track.id == activeTrackId,
                    onClick = { onSelectTrack(item.track) }
                )
            }

            item(key = "albums-heading") {
                Text(
                    text = "Albums & Live Sessions",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            item(key = "albums-carousel") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = profile.albums,
                        key = { it.id }
                    ) { album ->
                        AlbumCarouselTile(
                            album = album,
                            onClick = { onAlbumClick(album) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistActionRow(
    isFollowing: Boolean,
    onToggleFollow: () -> Unit,
    onShuffleClick: () -> Unit,
    onPlayAllClick: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val pillBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.75f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.50f else 0.60f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (isFollowing) pillBg else colorScheme.primary)
                .border(1.dp, if (isFollowing) border else colorScheme.primary, CircleShape)
                .clickable(onClick = onToggleFollow)
                .padding(horizontal = 20.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isFollowing) "Following" else "Follow",
                style = MaterialTheme.typography.labelMedium,
                color = if (isFollowing) colorScheme.onSurface else colorScheme.onPrimary
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(pillBg)
                    .border(1.dp, border, CircleShape)
                    .clickable(onClick = onShuffleClick),
                contentAlignment = Alignment.Center
            ) {
                ShuffleIcon(tint = colorScheme.onSurface)
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(colorScheme.primary)
                    .clickable(onClick = onPlayAllClick),
                contentAlignment = Alignment.Center
            ) {
                PlayPauseGlyph(isPlaying = false, tint = colorScheme.onPrimary, size = 22.dp)
            }
        }
    }
}
