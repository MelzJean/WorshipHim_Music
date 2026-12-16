package com.casipong.worshiphim.music.feature.player

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.casipong.worshiphim.music.feature.home.PlayPauseGlyph

@Composable
fun TransportControlsRow(
    isPlaying: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    onToggleShuffle: () -> Unit,
    onPreviousTrack: () -> Unit,
    onTogglePlay: () -> Unit,
    onNextTrack: () -> Unit,
    onToggleRepeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val playCorner by animateDpAsState(targetValue = if (isPlaying) 18.dp else 32.dp, label = "playMorphCorner")
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onToggleShuffle), contentAlignment = Alignment.Center) {
            ShuffleIcon(tint = if (isShuffle) colorScheme.primary else colorScheme.onSurfaceVariant)
        }
        Box(modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onPreviousTrack), contentAlignment = Alignment.Center) {
            SkipTrackIcon(isNext = false, tint = colorScheme.onSurface)
        }
        Box(
            modifier = Modifier.size(64.dp).shadow(16.dp, RoundedCornerShape(playCorner))
                .clip(RoundedCornerShape(playCorner)).background(colorScheme.primary).clickable(onClick = onTogglePlay),
            contentAlignment = Alignment.Center
        ) { PlayPauseGlyph(isPlaying = isPlaying, tint = colorScheme.onPrimary, size = 28.dp) }
        Box(modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onNextTrack), contentAlignment = Alignment.Center) {
            SkipTrackIcon(isNext = true, tint = colorScheme.onSurface)
        }
        Box(modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onToggleRepeat), contentAlignment = Alignment.Center) {
            RepeatIcon(
                tint = if (repeatMode != Player.REPEAT_MODE_OFF) colorScheme.primary else colorScheme.onSurfaceVariant,
                isRepeatOne = repeatMode == Player.REPEAT_MODE_ONE
            )
        }
    }
}
