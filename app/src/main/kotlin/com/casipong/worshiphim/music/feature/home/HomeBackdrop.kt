package com.casipong.worshiphim.music.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.HomeFeedContent
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.AccentGold
import com.casipong.worshiphim.music.core.ui.theme.AccentViolet
import com.casipong.worshiphim.music.core.ui.theme.LightPrimaryContainer
import com.casipong.worshiphim.music.core.ui.theme.LightSecondaryContainer
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors

@Composable
fun AmbientRefractionBackdrop(modifier: Modifier = Modifier) {
    val isDark = LocalLiquidGlassColors.current.isDark
    val topLeftGlow = if (isDark) {
        AccentViolet.copy(alpha = 0.25f)
    } else {
        LightPrimaryContainer.copy(alpha = 0.60f)
    }
    val midRightGlow = if (isDark) {
        AccentGold.copy(alpha = 0.15f)
    } else {
        LightSecondaryContainer.copy(alpha = 0.70f)
    }

    Canvas(modifier = modifier) {
        val violetCenter = Offset(x = size.width * 0.12f, y = size.height * 0.04f)
        val violetRadius = size.width * 0.68f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(topLeftGlow, Color.Transparent),
                center = violetCenter,
                radius = violetRadius
            ),
            radius = violetRadius,
            center = violetCenter
        )

        val goldCenter = Offset(x = size.width * 0.92f, y = size.height * 0.30f)
        val goldRadius = size.width * 0.62f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(midRightGlow, Color.Transparent),
                center = goldCenter,
                radius = goldRadius
            ),
            radius = goldRadius,
            center = goldCenter
        )
    }
}

@Composable
fun HomeFeedBody(
    feed: HomeFeedContent,
    activeTrackId: String,
    isPlaying: Boolean,
    onSelectTrack: (WorshipTrack) -> Unit,
    onSeeTrending: () -> Unit,
    onSeeHymns: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 16.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        item(key = "hero-spotlight") {
            HeroSpotlightSection(
                track = feed.spotlight,
                isPlayingCurrent = isPlaying && activeTrackId == feed.spotlight.id,
                onPlayClick = onSelectTrack
            )
        }
        item(key = "quick-picks") {
            QuickWorshipPicksSection(
                tracks = feed.quickPicks,
                onTrackClick = onSelectTrack
            )
        }
        if (feed.liveRadio.isNotEmpty()) {
            item(key = "live-worship-radio") {
                WorshipCarouselSection(
                    title = "24/7 Live Worship Radio",
                    tracks = feed.liveRadio,
                    onSeeAllClick = onSeeTrending,
                    onTrackClick = onSelectTrack
                )
            }
        }
        item(key = "trending-ccm") {
            WorshipCarouselSection(
                title = "Trending CCM & Gospel",
                tracks = feed.trending,
                onSeeAllClick = onSeeTrending,
                onTrackClick = onSelectTrack
            )
        }
        item(key = "devotional-hymns") {
            WorshipCarouselSection(
                title = "Hymns & Acoustic Devotion",
                tracks = feed.devotionalHymns,
                onSeeAllClick = onSeeHymns,
                onTrackClick = onSelectTrack
            )
        }
    }
}
