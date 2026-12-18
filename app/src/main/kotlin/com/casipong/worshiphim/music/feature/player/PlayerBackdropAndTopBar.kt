package com.casipong.worshiphim.music.feature.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.AccentGold
import com.casipong.worshiphim.music.core.ui.theme.AccentViolet
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.WorshipArtwork

@Composable
fun NowPlayingTopBar(
    onDismiss: () -> Unit,
    onEqClick: () -> Unit,
    onCreditsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val buttonBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.60f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(buttonBg)
                .border(1.dp, border, CircleShape)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            ChevronDownIcon(tint = colorScheme.onSurface)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "WORSHIPHIM AUDIO",
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.70f)
                        else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
                    )
                    .border(1.dp, colorScheme.secondary.copy(alpha = 0.40f), CircleShape)
                    .clickable(onClick = onEqClick)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GraphicEqIcon(tint = colorScheme.secondary)
                Text(
                    text = "Lossless • EQ",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.secondary
                )
            }
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(buttonBg)
                .border(1.dp, border, CircleShape)
                .clickable(onClick = onCreditsClick),
            contentAlignment = Alignment.Center
        ) {
            MoreDotsIcon(tint = colorScheme.onSurface)
        }
    }
}

@Composable
fun DynamicMeshBackdrop(
    track: WorshipTrack,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val isDark = glass.isDark
    val isMonochrome = glass.accentPalette == com.casipong.worshiphim.music.core.domain.model.AccentPaletteOption.MONOCHROME
    val isMaterialYou = glass.accentPalette == com.casipong.worshiphim.music.core.domain.model.AccentPaletteOption.MATERIAL_YOU
    val primaryGlow = when {
        isMonochrome -> Color.Transparent
        isMaterialYou -> Color(track.accentHue).copy(alpha = 0.28f)
        else -> glass.accentViolet.copy(alpha = 0.25f)
    }
    val secondaryGlow = when {
        isMonochrome -> Color.Transparent
        isMaterialYou -> colorScheme.secondary.copy(alpha = 0.16f)
        else -> glass.accentGold.copy(alpha = 0.15f)
    }

    Box(modifier = modifier) {
        WorshipArtwork(
            artworkUrl = track.artworkUrl,
            contentDescription = "",
            accentColor = Color(track.accentHue),
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (isDark) 0.42f else 0.22f)
        )
        if (!isMonochrome) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primaryGlow, Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.10f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.15f, size.height * 0.10f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondaryGlow, Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.75f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.88f, size.height * 0.75f)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to colorScheme.surface.copy(alpha = if (isDark) 0.60f else 0.75f),
                        0.5f to colorScheme.surface.copy(alpha = if (isDark) 0.50f else 0.70f),
                        1.0f to colorScheme.surface.copy(alpha = 0.96f)
                    )
                )
        )
    }
}

@Composable
fun FullBleedArtworkHeader(
    track: WorshipTrack,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalLiquidGlassColors.current.isDark

    Box(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(0.56f)
    ) {
        WorshipArtwork(
            artworkUrl = track.artworkUrl,
            contentDescription = "${track.title} album cover",
            accentColor = Color(track.accentHue),
            preferMaxRes = true,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Top scrim for crisp header & status bar legibility
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(112.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to colorScheme.surface.copy(alpha = if (isDark) 0.80f else 0.75f),
                        0.5f to colorScheme.surface.copy(alpha = if (isDark) 0.35f else 0.30f),
                        1.0f to Color.Transparent
                    )
                )
        )
        // Smooth vertical fade into surface right at the track title
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(144.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to colorScheme.surface.copy(alpha = 0.70f),
                        1.0f to colorScheme.surface
                    )
                )
        )
    }
}

@Composable
internal fun DoubleTapHeartBurst(trigger: Int, tint: Color, modifier: Modifier = Modifier) {
    if (trigger <= 0) return
    val scale = remember(trigger) { Animatable(0.4f) }
    val alpha = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) { alpha.snapTo(1f); scale.animateTo(1.15f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)); alpha.animateTo(0f, tween(360)) }
    if (alpha.value > 0.01f) Box(modifier = modifier, contentAlignment = Alignment.Center) { HeartIcon(filled = true, tint = tint.copy(alpha = alpha.value), size = (76f * scale.value).dp) }
}
