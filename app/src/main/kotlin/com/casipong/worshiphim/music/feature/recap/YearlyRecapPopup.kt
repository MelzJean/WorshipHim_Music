package com.casipong.worshiphim.music.feature.recap

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import com.casipong.worshiphim.music.feature.player.ShareGlyphIcon

@Composable
fun YearlyRecapPopup(
    model: YearlyRecapUiModel,
    onPlayTrack: (WorshipTrack) -> Unit,
    onOpenLibrary: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.65f)
    val shareAction = {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, model.shareSummary)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${model.previousYear} Recap"))
    }

    Box(modifier = modifier.fillMaxSize().background(colorScheme.background)) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxWidth().background(colorScheme.surface.copy(alpha = 0.78f)).statusBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colorScheme.surfaceContainer.copy(alpha = 0.75f))
                            .border(1.dp, border, CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) { RecapCloseIcon(tint = colorScheme.onSurface, size = 18.dp) }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "ANNUAL RECAP", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colorScheme.secondary)
                        Text(text = "${model.previousYear} Year in Worship", style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colorScheme.surfaceContainer.copy(alpha = 0.75f))
                            .border(1.dp, border, CircleShape)
                            .clickable(onClick = shareAction),
                        contentAlignment = Alignment.Center
                    ) { ShareGlyphIcon(tint = colorScheme.secondary, size = 17.dp) }
                }
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.25f))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                YearlyHeroCard(model = model)
                YearlyRhythmCard(model = model)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Your Top 5 Songs of ${model.previousYear}", style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
                    MonthlyTopSongsSection(songs = model.topSongs, border = border, onPlayTrack = onPlayTrack)
                }
                YearlyLanguagesSection(badges = model.languageBadges, border = border)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(colorScheme.primary)
                            .clickable(onClick = shareAction)
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ShareGlyphIcon(tint = colorScheme.onPrimary, size = 17.dp)
                        Text(text = "Share ${model.previousYear} Recap", style = MaterialTheme.typography.labelLarge, color = colorScheme.onPrimary, modifier = Modifier.padding(start = 8.dp))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(colorScheme.surfaceContainer.copy(alpha = 0.80f))
                            .border(1.dp, border, CircleShape)
                            .clickable(onClick = onOpenLibrary)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "Back to Library", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun YearlyHeroCard(model: YearlyRecapUiModel) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        colorScheme.secondaryContainer.copy(alpha = 0.35f),
                        colorScheme.surfaceContainer.copy(alpha = 0.85f),
                        colorScheme.primaryContainer.copy(alpha = 0.35f)
                    )
                )
            )
            .border(1.dp, colorScheme.secondary.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colorScheme.secondaryContainer.copy(alpha = 0.45f))
                    .border(1.dp, colorScheme.secondary.copy(alpha = 0.50f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RecapMoodIcon(tint = colorScheme.secondary, size = 14.dp)
                Text(text = "HAPPY NEW YEAR ${model.currentYear}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colorScheme.secondary)
            }
            Text(text = model.streakLabel, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colorScheme.primary)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = "Welcome to ${model.currentYear}!", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold), color = colorScheme.onSurface)
            Text(text = "As we step into a new year, let's look back at your ${model.previousYear} Year in Worship.", style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant)
        }
        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.35f))
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = model.totalHoursLabel, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = colorScheme.onSurface)
            Text(text = "of worship in ${model.previousYear}", style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 3.dp))
        }
        Text(text = model.breakdownLabel, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun YearlyRhythmCard(model: YearlyRecapUiModel) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colorScheme.surfaceContainer.copy(alpha = 0.75f))
            .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colorScheme.primaryContainer.copy(alpha = 0.30f))
                .border(1.dp, colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) { RecapTwilightIcon(tint = colorScheme.primary, size = 22.dp) }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = "YOUR ${model.previousYear} WORSHIP RHYTHM", style = MaterialTheme.typography.labelSmall, color = colorScheme.secondary)
            Text(text = model.rhythmTitle, style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
            Text(text = model.rhythmSubtitle, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
        }
    }
}
