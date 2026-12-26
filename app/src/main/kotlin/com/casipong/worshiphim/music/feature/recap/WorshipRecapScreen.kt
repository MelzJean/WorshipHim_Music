package com.casipong.worshiphim.music.feature.recap

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun WorshipRecapScreen(
    onSelectTrack: (WorshipTrack) -> Unit,
    onSelectMinistry: (WorshipMinistry) -> Unit,
    onDismiss: () -> Unit,
    initialPeriod: WorshipRecapPeriod = WorshipRecapPeriod.THIS_MONTH,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember(context) { (context.applicationContext as? WorshipHimApplication)?.container }
    var period by remember(initialPeriod) { mutableStateOf(initialPeriod) }
    var state by remember { mutableStateOf<WorshipRecapUiState?>(null) }
    var annualPillLabel by remember { mutableStateOf("${WorshipRecapCalculator.targetAnnualYear(emptyList())} Annual") }

    LaunchedEffect(container, period) {
        val app = container ?: return@LaunchedEffect
        val all = withContext(Dispatchers.IO) { app.database.dailyPlaybackDao().getAll() }
        annualPillLabel = "${WorshipRecapCalculator.targetAnnualYear(all)} Annual"
        state = withContext(Dispatchers.Default) { WorshipRecapCalculator.build(app, all, period) }
    }

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)
    val ui = state

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize()) {
            WorshipRecapTopBar(
                onBackClick = onDismiss,
                onShareClick = {
                    val summary = ui?.shareSummary ?: "WorshipHim Music — Worship Recap"
                    (context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)
                        ?.setPrimaryClip(ClipData.newPlainText("Worship Recap", summary))
                    val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, summary) }
                    val chooser = Intent.createChooser(intent, "Share Worship Recap").apply { if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                    if (runCatching { context.startActivity(chooser) }.isFailure) {
                        Toast.makeText(context, "Worship Recap summary copied", Toast.LENGTH_SHORT).show()
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 12.dp, bottom = 180.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "periods") {
                    PeriodPills(
                        selected = period,
                        annualLabel = annualPillLabel,
                        onSelect = { period = it },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                if (ui != null) {
                    item(key = "hero") {
                        MonthlyHeroStatCard(
                            monthLabel = ui.titleLabel,
                            totalDuration = ui.totalDurationLabel,
                            summaryText = ui.summaryText,
                            streakLabel = ui.streakLabel,
                            peakHourLabel = ui.peakHourLabel,
                            modeLabel = ui.soakingLabel,
                            audioLabel = ui.audioLabel,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                    if (ui.topTracks.isNotEmpty()) {
                        item(key = "ministry-style") {
                            TopMinistryAndStyleRow(
                                topMinistry = ui.topMinistry,
                                topMinistryHours = ui.topMinistryHours,
                                topStyleLabel = ui.topStyleLabel,
                                topStylePercent = ui.topStylePercent,
                                onMinistryClick = { onSelectMinistry(ui.topMinistry) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                    if (ui.languageShares.isNotEmpty()) {
                        item(key = "languages") { LanguageMixCard(shares = ui.languageShares, modifier = Modifier.padding(horizontal = 16.dp)) }
                    }
                    item(key = "top-heading") {
                        val heading = when (ui.period) {
                            WorshipRecapPeriod.THIS_MONTH -> "Most Played This Month"
                            WorshipRecapPeriod.LAST_MONTH -> "Most Played Last Month"
                            WorshipRecapPeriod.YESTERDAY -> "Most Played Yesterday"
                            WorshipRecapPeriod.WEEKLY -> "Most Played This Week"
                            WorshipRecapPeriod.YEARLY -> "Most Played in ${ui.titleLabel.removeSuffix(" Annual")}"
                        }
                        Text(heading, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp))
                    }
                    if (ui.topTracks.isEmpty()) {
                        item(key = "empty") { RecapEmptyCard(modifier = Modifier.padding(horizontal = 16.dp)) }
                    } else {
                        items(items = ui.topTracks, key = { "${ui.period.name}-${it.rank}-${it.track.id}" }) { item ->
                            RecapTrackRow(item = item, onClick = { onSelectTrack(item.track) })
                        }
                    }
                } else {
                    item(key = "loading-empty") { RecapEmptyCard(modifier = Modifier.padding(horizontal = 16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun PeriodPills(
    selected: WorshipRecapPeriod,
    annualLabel: String,
    onSelect: (WorshipRecapPeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val border = c.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    Row(modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WorshipRecapPeriod.entries.forEach { period ->
            val isSelected = period == selected
            val label = when (period) {
                WorshipRecapPeriod.THIS_MONTH -> java.text.SimpleDateFormat("MMMM", java.util.Locale.getDefault()).format(java.util.Calendar.getInstance().time)
                WorshipRecapPeriod.LAST_MONTH -> {
                    val cal = java.util.Calendar.getInstance().apply { set(java.util.Calendar.DAY_OF_MONTH, 1); add(java.util.Calendar.MONTH, -1) }
                    java.text.SimpleDateFormat("MMMM", java.util.Locale.getDefault()).format(cal.time)
                }
                WorshipRecapPeriod.YEARLY -> annualLabel
                else -> period.label
            }
            Box(
                modifier = Modifier.clip(CircleShape)
                    .background(if (isSelected) c.primaryContainer.copy(alpha = 0.35f) else c.surfaceContainer.copy(alpha = 0.75f))
                    .border(1.dp, if (isSelected) c.primary.copy(alpha = 0.45f) else border, CircleShape)
                    .clickable { onSelect(period) }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = if (isSelected) c.primary else c.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RecapEmptyCard(modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    Column(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(c.surfaceContainer.copy(alpha = if (glass.isDark) 0.65f else 0.85f))
            .border(1.dp, c.outlineVariant.copy(alpha = 0.40f), RoundedCornerShape(20.dp)).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("No Plays Recorded Yet", style = MaterialTheme.typography.titleMedium, color = c.onSurface)
        Text("Play a worship set to see your most-played songs ranked here.", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}
