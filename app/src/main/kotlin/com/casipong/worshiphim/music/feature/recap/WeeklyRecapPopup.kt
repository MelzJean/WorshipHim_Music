package com.casipong.worshiphim.music.feature.recap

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
    onOpenFullRecap: () -> Unit,
    onOpenLibrary: () -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(visible = startupRecap != null, enter = ScreenTransitions.sheetEnter, exit = ScreenTransitions.sheetExit) {
        when (startupRecap) {
            is StartupRecapResult.Daily -> YesterdayRecapPopup(
                model = startupRecap.model,
                onPlayTopTrack = { onDismiss(); onPlayTrack(it) },
                onContinueSet = { onDismiss(); onContinueSet(it) },
                onDismiss = onDismiss
            )
            is StartupRecapResult.Weekly -> WeeklyRecapPopup(
                model = startupRecap.model,
                onOpenMinistry = { onDismiss(); onOpenMinistry(it) },
                onPlayTopTrack = { onDismiss(); onPlayTrack(it) },
                onDismiss = onDismiss
            )
            is StartupRecapResult.Monthly -> MonthlyRecapPopup(
                model = startupRecap.model,
                onPlayTrack = { onDismiss(); onPlayTrack(it) },
                onOpenMinistry = { onDismiss(); onOpenMinistry(it) },
                onOpenFullRecap = { onDismiss(); onOpenFullRecap() },
                onDismiss = onDismiss
            )
            is StartupRecapResult.Yearly -> YearlyRecapPopup(
                model = startupRecap.model,
                onPlayTrack = { onDismiss(); onPlayTrack(it) },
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
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val cardBrush = Brush.verticalGradient(
        if (glass.isDark) {
            listOf(
                colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                colorScheme.surfaceContainer.copy(alpha = 0.96f),
                colorScheme.surfaceContainerLow.copy(alpha = 0.96f)
            )
        } else {
            listOf(colorScheme.surfaceContainerLowest.copy(alpha = 0.98f), colorScheme.surfaceContainerLow.copy(alpha = 0.96f))
        }
    )
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.55f else 0.70f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(cardBrush)
                .border(1.dp, border, RoundedCornerShape(28.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colorScheme.primaryContainer.copy(alpha = 0.30f))
                        .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecapCalendarWeekIcon(tint = colorScheme.primary)
                    Text(text = model.milestoneLabel.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colorScheme.primary)
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
                        .border(1.dp, border, CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) { RecapCloseIcon(tint = colorScheme.onSurfaceVariant, size = 16.dp) }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(text = "Your Week in Worship", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold), color = colorScheme.onSurface)
                Text(text = model.summarySubtitle, style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant)
            }

            WeeklyBarChartCard(model = model, border = border)
            WeeklyBentoRow(model = model, border = border, onOpenMinistry = onOpenMinistry)
            WeeklyTopTrackCard(model = model, border = border, onPlayTopTrack = onPlayTopTrack)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(colorScheme.primary)
                        .clickable {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, model.shareSummary)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Weekly Recap"))
                        }
                        .padding(vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShareGlyphIcon(tint = colorScheme.onPrimary, size = 17.dp)
                    Text(text = "Share Weekly Recap", style = MaterialTheme.typography.labelLarge, color = colorScheme.onPrimary, modifier = Modifier.padding(start = 8.dp))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainerHighest.copy(alpha = 0.50f))
                        .border(1.dp, border, CircleShape)
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Continue Listening", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
