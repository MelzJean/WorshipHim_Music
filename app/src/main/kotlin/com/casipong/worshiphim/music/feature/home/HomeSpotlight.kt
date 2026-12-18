package com.casipong.worshiphim.music.feature.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.WorshipArtworkImage
import com.casipong.worshiphim.music.core.ui.theme.AccentViolet
import com.casipong.worshiphim.music.core.ui.theme.DarkBackground
import com.casipong.worshiphim.music.core.ui.theme.DarkOnPrimary
import com.casipong.worshiphim.music.core.ui.theme.DarkOnSurface
import com.casipong.worshiphim.music.core.ui.theme.DarkOnSurfaceVariant
import com.casipong.worshiphim.music.core.ui.theme.DarkPrimary
import com.casipong.worshiphim.music.core.ui.theme.DarkSecondary
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.player.LocalInspectTrack

@Composable
fun WorshipArtwork(
    artworkUrl: String,
    contentDescription: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    preferMaxRes: Boolean = false,
    contentScale: ContentScale = ContentScale.Fit,
    onLoadFailed: () -> Unit = {}
) {
    WorshipArtworkImage(
        artworkUrl = artworkUrl,
        contentDescription = contentDescription,
        accentColor = accentColor,
        modifier = modifier,
        preferMaxRes = preferMaxRes,
        contentScale = contentScale,
        onLoadFailed = onLoadFailed,
        placeholder = {
            LibraryMusicIcon(
                tint = Color.White.copy(alpha = 0.36f),
                size = 24.dp
            )
        }
    )
}

@Composable
fun HeroSpotlightSection(
    track: WorshipTrack,
    isPlayingCurrent: Boolean,
    onPlayClick: (WorshipTrack) -> Unit,
    onArtworkFailed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalLiquidGlassColors.current.isDark
    val colorScheme = MaterialTheme.colorScheme
    val scrimColor = if (isDark) DarkBackground else Color(0xFF0F172A)
    val fabBg = if (isDark) DarkPrimary.copy(alpha = 0.90f) else colorScheme.primary
    val fabTint = if (isDark) DarkOnPrimary else colorScheme.onPrimary
    val onInspectTrack = LocalInspectTrack.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(256.dp)
            .shadow(if (isDark) 16.dp else 8.dp)
            .combinedClickable(
                onClick = { onPlayClick(track) },
                onLongClick = { onInspectTrack(track) }
            )
    ) {
        WorshipArtwork(
            artworkUrl = track.artworkUrl,
            contentDescription = "Worship stage bathed in warm gold and violet light",
            accentColor = AccentViolet,
            contentScale = ContentScale.Crop,
            onLoadFailed = onArtworkFailed,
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

@Composable
fun HeroSpotlightSkeleton(modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "heroSkeleton")
    val shimmerAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.70f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heroSkeletonAlpha"
    )
    val baseColor = colorScheme.surfaceContainerHigh.copy(alpha = shimmerAlpha)
    val barColor = colorScheme.onSurface.copy(alpha = shimmerAlpha * 0.25f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(256.dp)
            .background(baseColor)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(barColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(barColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.45f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(barColor)
            )
        }
    }
}
