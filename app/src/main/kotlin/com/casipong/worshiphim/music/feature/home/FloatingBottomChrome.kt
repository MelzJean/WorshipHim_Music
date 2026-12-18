package com.casipong.worshiphim.music.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.casipong.worshiphim.music.core.domain.model.BottomNavTab
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.core.ui.theme.ScreenTransitions
import com.casipong.worshiphim.music.core.ui.theme.trueLiquidGlassPill
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.rememberLiquidState

@Composable
fun FloatingBottomChrome(
    currentTrack: WorshipTrack?,
    isPlaying: Boolean,
    progress: Float,
    selectedTab: BottomNavTab,
    onTogglePlay: () -> Unit,
    onMiniPlayerClick: () -> Unit,
    onTabSelected: (BottomNavTab) -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    liquidState: LiquidState = rememberLiquidState()
) {
    AnimatedVisibility(
        visible = visible,
        enter = ScreenTransitions.bottomChromeEnter,
        exit = ScreenTransitions.bottomChromeExit,
        modifier = modifier
    ) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedVisibility(
            visible = currentTrack != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            currentTrack?.let { track ->
                FloatingCapsuleMiniPlayer(
                    track = track,
                    isPlaying = isPlaying,
                    progress = progress,
                    onTogglePlay = onTogglePlay,
                    onClick = onMiniPlayerClick,
                    liquidState = liquidState
                )
            }
        }

        FloatingCapsuleBottomNav(
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            liquidState = liquidState
        )
    }
    }
}

@Composable
private fun FloatingCapsuleBottomNav(
    selectedTab: BottomNavTab,
    onTabSelected: (BottomNavTab) -> Unit,
    liquidState: LiquidState
) {
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val season = remember { HomeSeason.current() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = RectangleShape,
                ambientColor = Color.Black.copy(alpha = 0.22f),
                spotColor = Color.Black.copy(alpha = 0.28f)
            )
            .background(colorScheme.surfaceContainerHigh)
            .seasonalNavEffect(season = season, glass = glass, colorScheme = colorScheme, isEdgeToEdge = true)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BottomNavTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val pillBg = if (selected) colorScheme.secondaryContainer else Color.Transparent
            val contentColor = if (selected) {
                colorScheme.onSecondaryContainer
            } else {
                colorScheme.onSurfaceVariant
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(pillBg)
                    .clickable { onTabSelected(tab) }
                    .padding(vertical = 22.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (tab) {
                    BottomNavTab.HOME -> HomeGlyphIcon(
                        tint = contentColor,
                        size = 20.dp
                    )
                    BottomNavTab.EXPLORE -> ExploreCompassIcon(
                        tint = contentColor,
                        size = 20.dp
                    )
                    BottomNavTab.LIBRARY -> LibraryMusicIcon(
                        tint = contentColor,
                        size = 20.dp
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = contentColor,
                    maxLines = 1
                )
            }
        }
    }
}
