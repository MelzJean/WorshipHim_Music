package com.casipong.worshiphim.music.feature.recap

import android.app.Activity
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import com.casipong.worshiphim.music.feature.player.ShareGlyphIcon

@Composable
fun YearlyRecapPopup(
    model: YearlyRecapUiModel,
    onPlayTrack: (WorshipTrack) -> Unit,
    onOpenMinistry: (com.casipong.worshiphim.music.core.domain.model.WorshipMinistry) -> Unit = {},
    onOpenLibrary: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val c = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val border = c.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.65f)
    val shareAction = {
        val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, model.shareSummary) }
        val chooser = Intent.createChooser(intent, "Share ${model.previousYear} Recap").apply { if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching { context.startActivity(chooser) }; Unit
    }

    Box(modifier = modifier.fillMaxSize().background(c.background)) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxWidth().background(c.surface.copy(alpha = 0.78f)).statusBarsPadding()) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(c.surfaceContainer.copy(alpha = 0.75f)).border(1.dp, border, CircleShape).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) { RecapCloseIcon(tint = c.onSurface, size = 18.dp) }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("ANNUAL RECAP", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.secondary)
                        Text("${model.previousYear} Year in Worship", style = MaterialTheme.typography.titleMedium, color = c.onSurface)
                    }
                    Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(c.surfaceContainer.copy(alpha = 0.75f)).border(1.dp, border, CircleShape).clickable(onClick = shareAction), contentAlignment = Alignment.Center) { ShareGlyphIcon(tint = c.secondary, size = 17.dp) }
                }
                HorizontalDivider(color = c.outlineVariant.copy(alpha = 0.25f))
            }

            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                YearlyHeroCard(model = model)
                YearlyJourneyCard(model = model, border = border)
                YearlyRhythmCard(model = model)
                YearlyMilestonesGrid(model = model, border = border)
                if (model.topMinistries.isNotEmpty()) YearlyTopMinistriesSection(model = model, border = border, onOpenMinistry = { onDismiss(); onOpenMinistry(it) })
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Your Top 5 Songs of ${model.previousYear}", style = MaterialTheme.typography.titleMedium, color = c.onSurface)
                    MonthlyTopSongsSection(songs = model.topSongs, border = border, onPlayTrack = onPlayTrack)
                }
                if (model.languageShares.isNotEmpty()) YearlyLanguagesSection(model = model, border = border)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().clip(CircleShape).background(c.primary).clickable(onClick = shareAction).padding(vertical = 14.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        ShareGlyphIcon(tint = c.onPrimary, size = 17.dp)
                        Text("Share ${model.previousYear} Recap", style = MaterialTheme.typography.labelLarge, color = c.onPrimary, modifier = Modifier.padding(start = 8.dp))
                    }
                    Box(modifier = Modifier.fillMaxWidth().clip(CircleShape).background(c.surfaceContainer.copy(alpha = 0.80f)).border(1.dp, border, CircleShape).clickable(onClick = onOpenLibrary).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text("Back to Library", style = MaterialTheme.typography.labelMedium, color = c.onSurface)
                    }
                }
            }
        }
    }
}
