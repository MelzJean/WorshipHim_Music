package com.casipong.worshiphim.music.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors

@Composable
fun ScriptureStoryCard(
    track: WorshipTrack,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lyricsRepository = remember(context) {
        (context.applicationContext as? WorshipHimApplication)?.container?.lyricsRepository
    }
    var stories by remember(track.id) { mutableStateOf(WorshipStoryCatalog.storiesFor(track)) }
    var matchedFromLyrics by remember(track.id) { mutableStateOf(false) }
    var cycleOffset by remember(track.id) { mutableIntStateOf(0) }

    LaunchedEffect(track.id) {
        val repo = lyricsRepository ?: return@LaunchedEffect
        val result = runCatching { repo.fetchLyrics(track) }.getOrNull() ?: return@LaunchedEffect
        if (result.hasLyrics) {
            val text = when {
                result.plainLines.isNotEmpty() -> result.plainLines.joinToString(" ")
                result.syncedLines.isNotEmpty() -> result.syncedLines.joinToString(" ") { it.text }
                else -> result.rawLyrics
            }
            if (text.isNotBlank()) {
                stories = WorshipStoryCatalog.storiesFor(track, text)
                matchedFromLyrics = true
            }
        }
    }

    val story = stories[cycleOffset % stories.size]
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    val gradient = Brush.linearGradient(
        listOf(
            colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.20f else 0.45f),
            colorScheme.surfaceContainer.copy(alpha = if (glass.isDark) 0.75f else 0.92f)
        )
    )
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(gradient)
            .border(1.dp, border, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Scripture & Worship Story",
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface
            )
            if (stories.size > 1) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainerHighest.copy(alpha = if (glass.isDark) 0.7f else 0.9f))
                        .clickable { cycleOffset = (cycleOffset + 1) % stories.size }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Next Verse",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.primary
                    )
                }
            }
        }

        Text(
            text = if (matchedFromLyrics) "${story.theme} · Matched from Lyrics" else story.theme,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colorScheme.primary
        )
        Text(
            text = story.reflection,
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurface
        )
        Text(
            text = story.verse,
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant
        )
        Text(
            text = story.reference,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = colorScheme.secondary
        )
    }
}
