package com.casipong.worshiphim.music.feature.recap

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.core.ui.theme.ScreenTransitions
import com.casipong.worshiphim.music.feature.player.ShareGlyphIcon

@Composable
fun StartupRecapHost(
    startupRecap: StartupRecapResult?,
    onPlayTrack: (WorshipTrack) -> Unit,
    onContinueSet: (List<WorshipTrack>) -> Unit,
    onOpenMinistry: (WorshipMinistry) -> Unit,
    onOpenFullRecap: (WorshipRecapPeriod) -> Unit,
    onOpenLibrary: () -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(visible = startupRecap != null, enter = ScreenTransitions.sheetEnter, exit = ScreenTransitions.sheetExit) {
        when (startupRecap) {
            is StartupRecapResult.Daily -> YesterdayRecapPopup(
                model = startupRecap.model,
                onPlayTopTrack = { onDismiss(); onPlayTrack(it) },
                onContinueSet = { onDismiss(); onContinueSet(it) },
                onOpenFullRecap = { onDismiss(); onOpenFullRecap(WorshipRecapPeriod.YESTERDAY) },
                onDismiss = onDismiss
            )
            is StartupRecapResult.Weekly -> WeeklyRecapPopup(
                model = startupRecap.model,
                onOpenMinistry = { onDismiss(); onOpenMinistry(it) },
                onPlayTopTrack = { onDismiss(); onPlayTrack(it) },
                onOpenFullRecap = { onDismiss(); onOpenFullRecap(WorshipRecapPeriod.WEEKLY) },
                onDismiss = onDismiss
            )
            is StartupRecapResult.Monthly -> MonthlyRecapPopup(
                model = startupRecap.model,
                onPlayTrack = { onDismiss(); onPlayTrack(it) },
                onOpenMinistry = { onDismiss(); onOpenMinistry(it) },
                onOpenFullRecap = { onDismiss(); onOpenFullRecap(WorshipRecapPeriod.LAST_MONTH) },
                onDismiss = onDismiss
            )
            is StartupRecapResult.Yearly -> YearlyRecapPopup(
                model = startupRecap.model,
                onPlayTrack = { onDismiss(); onPlayTrack(it) },
                onOpenMinistry = { onDismiss(); onOpenMinistry(it) },
                onOpenLibrary = { onDismiss(); onOpenLibrary() },
                onDismiss = onDismiss
            )
            null -> Unit
        }
    }
}

@Composable
fun WeeklyRecapPopup(
    model: WeeklyRecapUiModel,
    onOpenMinistry: (WorshipMinistry) -> Unit,
    onPlayTopTrack: (WorshipTrack) -> Unit,
    onOpenFullRecap: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val c = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val cardBrush = Brush.verticalGradient(
        if (glass.isDark) listOf(c.surfaceContainerHigh.copy(alpha = 0.96f), c.surfaceContainer.copy(alpha = 0.96f), c.surfaceContainerLow.copy(alpha = 0.96f))
        else listOf(c.surfaceContainerLowest.copy(alpha = 0.98f), c.surfaceContainerLow.copy(alpha = 0.96f))
    )
    val border = c.outlineVariant.copy(alpha = if (glass.isDark) 0.55f else 0.70f)

    Box(
        modifier = modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
            .padding(horizontal = 16.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(cardBrush)
                .border(1.dp, border, RoundedCornerShape(28.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.clip(CircleShape).background(c.primaryContainer.copy(alpha = 0.30f))
                        .border(1.dp, c.primary.copy(alpha = 0.40f), CircleShape).padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecapCalendarWeekIcon(tint = c.primary)
                    Text(model.milestoneLabel.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.primary)
                }
                Box(
                    modifier = Modifier.size(32.dp).clip(CircleShape).background(c.surfaceContainerHighest.copy(alpha = 0.65f))
                        .border(1.dp, border, CircleShape).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) { RecapCloseIcon(tint = c.onSurfaceVariant, size = 16.dp) }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Your Week in Worship", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold), color = c.onSurface)
                Text(model.summarySubtitle, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
            }

            WeeklyBarChartCard(model = model, border = border)
            WeeklyHighlightsGrid(model = model, border = border, onOpenMinistry = onOpenMinistry)
            WeeklyTopSongsCard(model = model, border = border, onPlayTopTrack = onPlayTopTrack)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(CircleShape).background(c.primary).clickable {
                        val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, model.shareSummary) }
                        val chooser = Intent.createChooser(intent, "Share Weekly Recap").apply { if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                        runCatching { context.startActivity(chooser) }
                    }.padding(vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
                ) {
                    ShareGlyphIcon(tint = c.onPrimary, size = 17.dp)
                    Text("Share Weekly Recap", style = MaterialTheme.typography.labelLarge, color = c.onPrimary, modifier = Modifier.padding(start = 8.dp))
                }
                Box(
                    modifier = Modifier.fillMaxWidth().clip(CircleShape).background(c.surfaceContainerHighest.copy(alpha = 0.50f))
                        .border(1.dp, border, CircleShape).clickable(onClick = onOpenFullRecap).padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) { Text("View Full Worship Recap", style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant) }
            }
        }
    }
}
