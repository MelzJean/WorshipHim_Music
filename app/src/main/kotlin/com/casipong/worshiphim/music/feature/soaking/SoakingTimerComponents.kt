package com.casipong.worshiphim.music.feature.soaking

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.casipong.worshiphim.music.core.domain.model.SoakingTimerPreset
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.ArrowBackIcon
import com.casipong.worshiphim.music.core.ui.components.rememberHasAppUpdate
import com.casipong.worshiphim.music.feature.settings.SettingsGearIcon
import java.util.Locale

@Composable
fun SoakingTopBar(
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) {
        colorScheme.surface.copy(alpha = 0.60f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.80f)
    }
    val btnBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.75f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(headerBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(btnBg)
                    .border(1.dp, border, CircleShape)
                    .clickable(onClick = onBackClick),
                contentAlignment = Alignment.Center
            ) {
                ArrowBackIcon(tint = colorScheme.onSurface, size = 18.dp)
            }

            Text(
                text = "Soaking & Sleep Timer",
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface
            )

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(btnBg)
                    .border(1.dp, border, CircleShape)
                    .clickable(onClick = onSettingsClick),
                contentAlignment = Alignment.Center
            ) {
                SettingsGearIcon(
                    tint = colorScheme.onSurface,
                    size = 18.dp,
                    hasUpdate = rememberHasAppUpdate()
                )
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.30f else 0.50f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CountdownRingCard(
    selectedPreset: SoakingTimerPreset,
    remainingSeconds: Int,
    isRunning: Boolean,
    hasStarted: Boolean,
    onSelectPreset: (SoakingTimerPreset) -> Unit,
    onToggleTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.65f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    val shape = RoundedCornerShape(28.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(if (glass.isDark) 16.dp else 6.dp, shape)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, border, shape)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier
                .size(176.dp)
                .clip(CircleShape)
                .background(colorScheme.background.copy(alpha = if (glass.isDark) 0.50f else 0.75f))
                .border(4.dp, colorScheme.primary.copy(alpha = 0.40f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "REMAINING",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = colorScheme.secondary
                )
                Text(
                    text = formatTimerSeconds(remainingSeconds),
                    style = TextStyle(
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colorScheme.onSurface
                )
                Text(
                    text = if (remainingSeconds == 0) "Sanctuary sleep active" else selectedPreset.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SoakingTimerPreset.entries.forEach { preset ->
                val selected = preset == selectedPreset
                val chipBg = if (selected) {
                    colorScheme.primary
                } else {
                    colorScheme.background.copy(alpha = if (glass.isDark) 0.60f else 0.85f)
                }
                val chipBorder = if (selected) {
                    colorScheme.primary
                } else {
                    colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.60f)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(chipBg)
                        .border(1.dp, chipBorder, CircleShape)
                        .clickable { onSelectPreset(preset) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        val ctaLabel = when {
            isRunning -> "Pause Soaking Timer"
            hasStarted && remainingSeconds > 0 -> "Resume Soaking Timer"
            else -> "Start Soaking Timer"
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(6.dp, CircleShape)
                .clip(CircleShape)
                .background(colorScheme.primary)
                .clickable(onClick = onToggleTimer)
                .padding(vertical = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = ctaLabel,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onPrimary
            )
        }
    }
}

private fun formatTimerSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
