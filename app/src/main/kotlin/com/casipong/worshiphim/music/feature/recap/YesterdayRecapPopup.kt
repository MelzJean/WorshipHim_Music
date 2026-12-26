package com.casipong.worshiphim.music.feature.recap

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.BackHandler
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
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors

@Composable
fun YesterdayRecapPopup(
    model: YesterdayRecapUiModel,
    onPlayTopTrack: (WorshipTrack) -> Unit,
    onContinueSet: (List<WorshipTrack>) -> Unit,
    onOpenFullRecap: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val cardBrush = Brush.verticalGradient(
        if (glass.isDark) listOf(
            colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            colorScheme.surfaceContainer.copy(alpha = 0.96f),
            colorScheme.surfaceContainerLow.copy(alpha = 0.96f)
        ) else listOf(
            colorScheme.surfaceContainerLowest.copy(alpha = 0.98f),
            colorScheme.surfaceContainerLow.copy(alpha = 0.96f)
        )
    )
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.55f else 0.70f)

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
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.clip(CircleShape).background(colorScheme.secondaryContainer.copy(alpha = 0.40f))
                        .border(1.dp, colorScheme.secondary.copy(alpha = 0.40f), CircleShape).padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecapTwilightIcon(tint = colorScheme.secondary)
                    Text(model.dateLabel.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colorScheme.secondary)
                }
                Box(
                    modifier = Modifier.size(32.dp).clip(CircleShape).background(colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
                        .border(1.dp, border, CircleShape).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) { RecapCloseIcon(tint = colorScheme.onSurfaceVariant, size = 16.dp) }
            }

            val greeting = remember {
                when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
                    in 4..11 -> "Good Morning, Worshipper"
                    in 12..17 -> "Good Afternoon, Worshipper"
                    else -> "Good Evening, Worshipper"
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(greeting, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold), color = colorScheme.onSurface)
                Text(model.summaryText, style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant)
            }

            YesterdayRecapHeroCard(model = model, border = border)
            YesterdayTopSongsSection(model = model, border = border, onPlayTrack = onPlayTopTrack)
            YesterdayMetricsGrid(model = model)
            model.lyricQuote?.let { quote ->
                model.lyricQuoteAttribution?.let { attribution ->
                    YesterdayLyricQuoteCard(quote = quote, attribution = attribution, border = border)
                }
            }
            YesterdayRecapActions(
                border = border,
                onContinueSet = { onContinueSet(model.continueTracks) },
                onShareCard = {
                    val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, model.shareSummary) }
                    val chooser = Intent.createChooser(intent, "Share Yesterday's Recap").apply {
                        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(chooser) }
                },
                onOpenFullRecap = onOpenFullRecap
            )
        }
    }
}
