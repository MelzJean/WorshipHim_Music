package com.casipong.worshiphim.music.feature.recap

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.ArrowBackIcon
import com.casipong.worshiphim.music.feature.player.ShareGlyphIcon

@Composable
fun WorshipRecapTopBar(onBackClick: () -> Unit, onShareClick: () -> Unit, modifier: Modifier = Modifier) {
    val glass = LocalLiquidGlassColors.current
    val c = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) c.surface.copy(alpha = 0.75f) else c.surfaceContainerLowest.copy(alpha = 0.85f)
    val btnBg = if (glass.isDark) c.surfaceContainer.copy(alpha = 0.75f) else c.surfaceContainerLowest.copy(alpha = 0.90f)
    val border = c.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    Column(modifier = modifier.fillMaxWidth().background(headerBg).statusBarsPadding()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(btnBg).border(1.dp, border, CircleShape).clickable(onClick = onBackClick), contentAlignment = Alignment.Center) {
                ArrowBackIcon(tint = c.onSurface, size = 18.dp)
            }
            Text("Worship Recap", style = MaterialTheme.typography.titleLarge, color = c.onSurface)
            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(btnBg).border(1.dp, border, CircleShape).clickable(onClick = onShareClick), contentAlignment = Alignment.Center) {
                ShareGlyphIcon(tint = c.secondary, size = 18.dp)
            }
        }
        HorizontalDivider(thickness = 1.dp, color = c.outlineVariant.copy(alpha = if (glass.isDark) 0.30f else 0.50f))
    }
}
