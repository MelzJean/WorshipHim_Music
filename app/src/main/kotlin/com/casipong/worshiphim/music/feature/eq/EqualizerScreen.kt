package com.casipong.worshiphim.music.feature.eq

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.EqPreset
import com.casipong.worshiphim.music.core.domain.model.toGainList
import com.casipong.worshiphim.music.core.domain.model.toGainString
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import kotlinx.coroutines.launch

@Composable
fun EqualizerScreen(
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember(context) { (context.applicationContext as WorshipHimApplication).container }
    val settings by container.settingsRepository.settingsFlow.collectAsState(
        initial = com.casipong.worshiphim.music.core.domain.model.UserSettings()
    )
    val scope = rememberCoroutineScope()
    val bands = settings.equalizerBands.toGainList()
    val selectedPreset = EqPreset.fromLabel(settings.equalizerPreset)

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)
    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize()) {
            EqTopBar(
                isEqEnabled = settings.equalizerEnabled,
                onToggleEnabled = { scope.launch { container.settingsRepository.setEqualizerEnabled(!settings.equalizerEnabled) } },
                onDismiss = onDismiss
            )
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .navigationBarsPadding().padding(top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Presets", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    TextButton(onClick = {
                        scope.launch {
                            container.settingsRepository.setEqualizerPreset(EqPreset.FLAT.label)
                            container.settingsRepository.setEqualizerBands(EqPreset.FLAT.gainsDb.toGainString())
                        }
                    }) { Text("Reset", color = MaterialTheme.colorScheme.secondary) }
                }

                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(items = EqPreset.entries, key = { it.name }) { preset ->
                        PresetPill(
                            label = preset.label,
                            selected = preset == selectedPreset,
                            onClick = {
                                scope.launch {
                                    container.settingsRepository.setEqualizerPreset(preset.label)
                                    container.settingsRepository.setEqualizerBands(preset.gainsDb.toGainString())
                                }
                            }
                        )
                    }
                }

                FrequencyCurvePanel(
                    bands = bands,
                    isEqEnabled = settings.equalizerEnabled,
                    readoutText = if (settings.equalizerEnabled) "${selectedPreset.label} • 15-band" else "Equalizer off",
                    onBandChange = { index, value ->
                        val next = bands.toMutableList().also { it[index] = value.coerceIn(-12, 12) }
                        container.equalizerController.setBands(next)
                        scope.launch {
                            container.settingsRepository.setEqualizerPreset("Custom")
                            container.settingsRepository.setEqualizerBands(next.toGainString())
                        }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                SpatialFeatureCardsRow(
                    spatialStageLabel = if (settings.ambientGlowEnabled) "On" else "Off",
                    bassBoostLabel = if (settings.loudnessBoostEnabled) "On" else "Off",
                    onSpatialStageClick = { scope.launch { container.settingsRepository.setAmbientGlowEnabled(!settings.ambientGlowEnabled) } },
                    onBassBoostClick = { scope.launch { container.settingsRepository.setLoudnessBoostEnabled(!settings.loudnessBoostEnabled) } },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Loudness Boost", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("Extra volume with limiter protection", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.loudnessBoostEnabled,
                        onCheckedChange = { scope.launch { container.settingsRepository.setLoudnessBoostEnabled(it) } }
                    )
                }

                Text(
                    text = "PostEQ bands: 25Hz to 16kHz • -12dB to +12dB",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
    }
}

@Composable
private fun PresetPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val bg = if (selected) colorScheme.primary else colorScheme.surfaceContainer.copy(alpha = 0.7f)
    val fg = if (selected) colorScheme.onPrimary else colorScheme.onSurface
    Box(
        modifier = Modifier.clip(CircleShape).background(bg).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = fg) }
}
