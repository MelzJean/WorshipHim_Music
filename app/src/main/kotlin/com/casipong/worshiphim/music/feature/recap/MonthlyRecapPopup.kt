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
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import com.casipong.worshiphim.music.feature.player.ShareGlyphIcon

@Composable
fun MonthlyRecapPopup(
    model: MonthlyRecapUiModel,
    onPlayTrack: (WorshipTrack) -> Unit,
    onOpenMinistry: (WorshipMinistry) -> Unit,
    onOpenFullRecap: () -> Unit,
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
        context.startActivity(Intent.createChooser(intent, "Share Monthly Recap"))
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
                        Text(text = "MONTHLY RECAP", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colorScheme.secondary)
                        Text(text = model.monthTitle, style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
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
                MonthlyHeroCard(model = model, border = border)
                MonthlyTopSongsSection(songs = model.topSongs, border = border, onPlayTrack = onPlayTrack)
                if (model.topMinistries.isNotEmpty()) {
                    MonthlyMinistriesSection(ministries = model.topMinistries, border = border, onOpenMinistry = onOpenMinistry)
                }
                if (model.languageShares.isNotEmpty()) {
                    MonthlyLanguageCard(shares = model.languageShares, border = border)
                }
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
                        Text(text = "Share Monthly Recap", style = MaterialTheme.typography.labelLarge, color = colorScheme.onPrimary, modifier = Modifier.padding(start = 8.dp))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(colorScheme.surfaceContainer.copy(alpha = 0.80f))
                            .border(1.dp, border, CircleShape)
                            .clickable(onClick = onOpenFullRecap)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "View Full Worship Recap", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurface)
                    }
                }
            }
        }
    }
}
