package com.casipong.worshiphim.music.feature.onboarding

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.ArrowBackIcon
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import com.casipong.worshiphim.music.feature.home.WaveformEmblemIcon
import com.casipong.worshiphim.music.feature.library.ChevronRightIcon
import com.casipong.worshiphim.music.feature.library.FolderOpenIcon

@Composable
fun AudioSetupScreen(
    onBack: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    var localStorageEnabled by rememberSaveable { mutableStateOf(true) }
    var bluetoothCastEnabled by rememberSaveable { mutableStateOf(true) }
    var notificationsEnabled by rememberSaveable { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) colorScheme.surface.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
    val btnBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.70f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.92f)
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxWidth().background(headerBg).statusBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(btnBg)
                            .border(1.dp, border, CircleShape)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        ArrowBackIcon(tint = colorScheme.onSurface, size = 18.dp)
                    }

                    Text(text = "Audio Setup", style = MaterialTheme.typography.titleLarge, color = colorScheme.onSurface)

                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onContinue)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.30f))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Prepare Your Sanctuary",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "Enable device permissions for lossless offline playback, spatial Bluetooth routing, and Sunday setlist alerts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(cardBg)
                            .border(1.dp, border, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PermissionSwitchRow(
                            title = "Local Audio Storage",
                            subtitle = "Index offline MP3, FLAC & .lrc files",
                            checked = localStorageEnabled,
                            useSecondaryAccent = false,
                            useFolderIcon = true,
                            onCheckedChange = { localStorageEnabled = it }
                        )
                        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.25f))
                        PermissionSwitchRow(
                            title = "Bluetooth & Cast Devices",
                            subtitle = "Auto-switch Spatial Audio & USB DAC",
                            checked = bluetoothCastEnabled,
                            useSecondaryAccent = true,
                            useFolderIcon = false,
                            onCheckedChange = { bluetoothCastEnabled = it }
                        )
                        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.25f))
                        PermissionSwitchRow(
                            title = "Team Line-Up & Releases",
                            subtitle = "Alerts for Sunday setlist updates",
                            checked = notificationsEnabled,
                            useSecondaryAccent = false,
                            useFolderIcon = false,
                            onCheckedChange = { notificationsEnabled = it }
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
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
                        Text(text = "Continue to Worship", style = MaterialTheme.typography.labelLarge, color = colorScheme.onPrimary)
                        ChevronRightIcon(tint = colorScheme.onPrimary, size = 16.dp)
                    }
                    Text(
                        text = "You can adjust these anytime in Audio Settings",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    useSecondaryAccent: Boolean,
    useFolderIcon: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val accent = if (useSecondaryAccent) colorScheme.secondary else colorScheme.primary
    val accentBg = if (useSecondaryAccent) colorScheme.secondaryContainer else colorScheme.primaryContainer

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentBg.copy(alpha = 0.22f))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (useFolderIcon) {
                    FolderOpenIcon(tint = accent, size = 18.dp)
                } else {
                    WaveformEmblemIcon(tint = accent, size = 18.dp)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
                Text(text = subtitle, style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colorScheme.onPrimary,
                checkedTrackColor = colorScheme.primary,
                uncheckedThumbColor = colorScheme.onSurfaceVariant,
                uncheckedTrackColor = colorScheme.surfaceContainerHighest
            )
        )
    }
}
