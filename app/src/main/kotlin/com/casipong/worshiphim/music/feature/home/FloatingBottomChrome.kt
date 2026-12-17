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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.BottomNavTab
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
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
    liquidState: LiquidState = rememberLiquidState()
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedVisibility(
            visible = currentTrack != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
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

@Composable
private fun FloatingCapsuleBottomNav(
    selectedTab: BottomNavTab,
    onTabSelected: (BottomNavTab) -> Unit,
    liquidState: LiquidState
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .trueLiquidGlassPill(liquidState)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BottomNavTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val pillBg = if (selected) {
                colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.25f else 0.80f)
            } else {
                Color.Transparent
            }
            val contentColor = if (selected) {
                colorScheme.primary
            } else {
                colorScheme.onSurfaceVariant
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(pillBg)
                    .clickable { onTabSelected(tab) }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (tab) {
                    BottomNavTab.HOME -> HomeGlyphIcon(
                        tint = contentColor,
                        size = 18.dp
                    )
                    BottomNavTab.EXPLORE -> ExploreCompassIcon(
                        tint = contentColor,
                        size = 18.dp
                    )
                    BottomNavTab.LIBRARY -> LibraryMusicIcon(
                        tint = contentColor,
                        size = 18.dp
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor,
                    maxLines = 1
                )
            }
        }
    }
}
