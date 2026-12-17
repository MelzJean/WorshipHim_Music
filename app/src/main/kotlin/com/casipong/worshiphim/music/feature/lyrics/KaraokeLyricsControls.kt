package com.casipong.worshiphim.music.feature.lyrics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.home.PlayPauseGlyph
import com.casipong.worshiphim.music.feature.player.KaraokeMicIcon
import com.casipong.worshiphim.music.feature.player.SkipTrackIcon
import kotlin.math.roundToInt

@Composable
internal fun KaraokeHeaderBar(track: WorshipTrack) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.70f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(
            modifier = Modifier.clip(CircleShape).background(colorScheme.secondary.copy(alpha = 0.20f))
                .border(1.dp, colorScheme.secondary.copy(alpha = 0.55f), CircleShape).padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KaraokeMicIcon(muted = true, tint = colorScheme.secondary, size = 14.dp)
            Text("Karaoke", style = MaterialTheme.typography.labelSmall, color = colorScheme.secondary)
        }
    }
}

@Composable
internal fun KaraokeBottomControls(
    isPlaying: Boolean,
    isAiSeparating: Boolean,
    aiStatusText: String?,
    isMinusOneActive: Boolean,
    onAiMinusOne: () -> Unit,
    onTogglePlay: () -> Unit,
    onNextTrack: () -> Unit,
    onExitKaraoke: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(24.dp)).background(Color(0xCC141824))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when {
                    isAiSeparating -> aiStatusText ?: "Separating vocals..."
                    aiStatusText?.startsWith("Error:") == true -> aiStatusText
                    isMinusOneActive -> "AI Minus-One Active"
                    else -> "AI Minus-One"
                },
                style = MaterialTheme.typography.labelMedium,
                color = when {
                    aiStatusText?.startsWith("Error:") == true -> colorScheme.error
                    isMinusOneActive || isAiSeparating -> colorScheme.secondary
                    else -> Color.White.copy(alpha = 0.85f)
                }
            )
            Box(
                modifier = Modifier.clip(CircleShape)
                    .background(if (isMinusOneActive) colorScheme.secondary.copy(alpha = 0.25f) else colorScheme.primary.copy(alpha = 0.22f))
                    .border(1.dp, if (isMinusOneActive) colorScheme.secondary else colorScheme.primary.copy(alpha = 0.65f), CircleShape)
                    .clickable(onClick = onAiMinusOne)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = when {
                        isAiSeparating -> "Cancel"
                        isMinusOneActive -> "Minus-One Active"
                        else -> "AI Minus-One"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMinusOneActive) colorScheme.secondary else Color.White
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(colorScheme.primary).clickable(onClick = onTogglePlay),
                    contentAlignment = Alignment.Center
                ) { PlayPauseGlyph(isPlaying = isPlaying, tint = colorScheme.onPrimary, size = 20.dp) }
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).clickable(onClick = onNextTrack),
                    contentAlignment = Alignment.Center
                ) { SkipTrackIcon(isNext = true, tint = Color.White, size = 20.dp) }
            }
            Box(
                modifier = Modifier.clip(CircleShape).background(colorScheme.secondaryContainer.copy(alpha = 0.35f))
                    .border(1.dp, colorScheme.secondary.copy(alpha = 0.55f), CircleShape)
                    .clickable(onClick = onExitKaraoke).padding(horizontal = 16.dp, vertical = 10.dp)
            ) { Text("Exit Karaoke", style = MaterialTheme.typography.labelLarge, color = colorScheme.secondary) }
        }
    }
}
