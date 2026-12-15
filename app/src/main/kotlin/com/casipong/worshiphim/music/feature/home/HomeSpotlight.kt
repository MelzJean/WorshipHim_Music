package com.casipong.worshiphim.music.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.AccentGold
import com.casipong.worshiphim.music.core.ui.theme.AccentViolet
import com.casipong.worshiphim.music.core.ui.theme.DarkBackground
import com.casipong.worshiphim.music.core.ui.theme.DarkOnPrimary
import com.casipong.worshiphim.music.core.ui.theme.DarkOnSurface
import com.casipong.worshiphim.music.core.ui.theme.DarkOnSurfaceVariant
import com.casipong.worshiphim.music.core.ui.theme.DarkPrimary
import com.casipong.worshiphim.music.core.ui.theme.DarkSecondary
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors

@Composable
fun WorshipArtwork(
    artworkUrl: String,
    contentDescription: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.55f),
                    AccentGold.copy(alpha = 0.35f),
                    DarkBackground
                )
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        WaveformEmblemIcon(
            tint = Color.White.copy(alpha = 0.22f),
            size = 24.dp
        )
        AsyncImage(
            model = artworkUrl,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun HeroSpotlightSection(
    track: WorshipTrack,
    isPlayingCurrent: Boolean,
    onPlayClick: (WorshipTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalLiquidGlassColors.current.isDark
    val colorScheme = MaterialTheme.colorScheme
    val scrimColor = if (isDark) DarkBackground else Color(0xFF0F172A)
    val fabBg = if (isDark) DarkPrimary.copy(alpha = 0.90f) else colorScheme.primary
    val fabTint = if (isDark) DarkOnPrimary else colorScheme.onPrimary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(256.dp)
            .shadow(if (isDark) 16.dp else 8.dp)
            .clickable { onPlayClick(track) }
    ) {
        WorshipArtwork(
            artworkUrl = track.artworkUrl,
            contentDescription = "Worship stage bathed in warm gold and violet light",
            accentColor = AccentViolet,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to scrimColor.copy(alpha = if (isDark) 0.45f else 0.35f),
                        1.0f to scrimColor.copy(alpha = if (isDark) 1f else 0.90f)
                    )
                )
        )
        if (isDark) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to DarkBackground.copy(alpha = 0.75f),
                            0.55f to Color.Transparent
                        )
                    )
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "WORSHIP SPOTLIGHT",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkSecondary
                )
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.displayLarge,
                    color = DarkOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isDark) DarkOnSurfaceVariant else DarkOnSurface.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .shadow(if (isDark) 12.dp else 8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(fabBg)
                    .clickable { onPlayClick(track) },
                contentAlignment = Alignment.Center
            ) {
                PlayPauseGlyph(
                    isPlaying = isPlayingCurrent,
                    tint = fabTint,
                    size = 22.dp
                )
            }
        }
    }
}
