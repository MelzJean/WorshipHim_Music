package com.casipong.worshiphim.music.feature.updates

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.core.domain.model.DynamicReleaseHighlight
import com.casipong.worshiphim.music.core.domain.model.ReleaseHighlightIcon
import com.casipong.worshiphim.music.core.domain.model.ReleaseNotesParser
import com.casipong.worshiphim.music.core.network.GitHubUpdateChecker
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop

@Composable
fun PostUpdateWhatsNewScreen(
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onContinue)

    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val versionTag = remember { "v${BuildConfig.VERSION_NAME.substringBefore("-")}" }
    var releaseNotes by remember {
        mutableStateOf(ReleaseNotesParser.fromCatalogFallback(versionTag))
    }
    val appIconBitmap = remember(context) {
        runCatching {
            context.packageManager.getApplicationIcon(context.packageName).toBitmap().asImageBitmap()
        }.getOrNull()
    }

    LaunchedEffect(Unit) {
        releaseNotes = GitHubUpdateChecker.fetchReleaseNotesForCurrentVersion()
    }

    Box(modifier = modifier.fillMaxSize().background(colorScheme.background)) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colorScheme.secondaryContainer.copy(alpha = if (glass.isDark) 0.35f else 0.75f))
                        .border(1.dp, colorScheme.secondary.copy(alpha = 0.40f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DynamicReleaseIcon(ReleaseHighlightIcon.SPARKLE, colorScheme.secondary, size = 13.dp)
                    Text(
                        text = "UPDATE ${releaseNotes.versionTag}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.secondary
                    )
                }
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onContinue).padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "hero") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.50f), RoundedCornerShape(16.dp))
                        ) {
                            if (appIconBitmap != null) {
                                Image(
                                    bitmap = appIconBitmap,
                                    contentDescription = "WorshipHim Music",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Text(
                            text = releaseNotes.heading,
                            style = MaterialTheme.typography.headlineSmall,
                            color = colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = releaseNotes.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                itemsIndexed(releaseNotes.highlights, key = { idx, item -> "${idx}_${item.title}_${item.icon.name}" }) { _, item ->
                    PostUpdateHighlightCard(item = item)
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(colorScheme.primary)
                        .clickable(onClick = onContinue)
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Continue to WorshipHim", style = MaterialTheme.typography.labelLarge, color = colorScheme.onPrimary)
                    ForwardArrowIcon(tint = colorScheme.onPrimary, size = 18.dp)
                }
                Text(
                    text = "Full release notes are always available in Settings.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun PostUpdateHighlightCard(item: DynamicReleaseHighlight) {
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val cardBg = colorScheme.surfaceContainer.copy(alpha = if (glass.isDark) 0.75f else 0.90f)
    val iconContainer = if (item.useSecondaryAccent) {
        colorScheme.secondaryContainer.copy(alpha = if (glass.isDark) 0.35f else 0.75f)
    } else {
        colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.25f else 0.70f)
    }
    val iconBorder = if (item.useSecondaryAccent) colorScheme.secondary.copy(alpha = 0.40f) else colorScheme.primary.copy(alpha = 0.40f)
    val iconTint = if (item.useSecondaryAccent) colorScheme.secondary else colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.65f), RoundedCornerShape(24.dp))
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconContainer)
                .border(1.dp, iconBorder, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            DynamicReleaseIcon(icon = item.icon, tint = iconTint, size = 20.dp)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.title, style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
            Text(item.description, style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant)
        }
    }
}
