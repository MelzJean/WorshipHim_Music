package com.casipong.worshiphim.music.feature.player

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.AudioOutputDevice
import com.casipong.worshiphim.music.core.domain.model.OutputDeviceKind
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop

@Composable
fun AudioOutputScreen(
    isPlaying: Boolean,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    track: WorshipTrack? = null,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    var devices by remember { mutableStateOf(loadConnectedOutputs(audioManager)) }

    DisposableEffect(audioManager) {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                devices = loadConnectedOutputs(audioManager)
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                devices = loadConnectedOutputs(audioManager)
            }
        }
        audioManager?.registerAudioDeviceCallback(callback, null)
        onDispose { audioManager?.unregisterAudioDeviceCallback(callback) }
    }

    val activeDevice = remember(devices, isPlaying) { pickActiveOutput(devices, isPlaying) } ?: fallbackPhoneSpeaker()
    val otherDevices = devices.filterNot { it.id == activeDevice.id }

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        if (track != null) {
            DynamicMeshBackdrop(track = track, modifier = Modifier.fillMaxSize())
            FullBleedArtworkHeader(track = track, modifier = Modifier.align(Alignment.TopCenter).alpha(0.38f))
        } else {
            AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())
        }

        Column(modifier = Modifier.fillMaxSize()) {
            AudioOutputTopBar(
                onBackClick = onDismiss,
                onSettingsClick = onOpenSettings
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "active-device") {
                    ActiveOutputDeviceCard(device = activeDevice, isPlaying = isPlaying)
                }

                item(key = "outputs-heading") {
                    Text(
                        text = if (otherDevices.isNotEmpty()) "Connected Audio Outputs" else "Switch Audio Output",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (otherDevices.isEmpty()) {
                    item(key = "system-switcher") {
                        OutputDeviceRow(
                            device = AudioOutputDevice(
                                id = "system-output-switcher",
                                name = "Pair or Switch Output",
                                subtitle = "Open Bluetooth & audio routing settings",
                                activeSpec = "System Audio",
                                kind = OutputDeviceKind.CAST_SPEAKER
                            ),
                            isActive = false,
                            onClick = { openSystemOutputSwitcher(context) }
                        )
                    }
                } else {
                    items(items = otherDevices, key = { it.id }) { device ->
                        OutputDeviceRow(
                            device = device,
                            isActive = false,
                            onClick = { openSystemOutputSwitcher(context) }
                        )
                    }
                }
            }
        }
    }
}

private fun loadConnectedOutputs(audioManager: AudioManager?): List<AudioOutputDevice> {
    if (audioManager == null) return listOf(fallbackPhoneSpeaker())
    val raw = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
    val mapped = raw.mapNotNull { info -> info.toOutputDevice() }
        .distinctBy { "${it.kind.name}-${it.name.lowercase()}" }
        .sortedBy { outputPriority(it.kind) }
    return mapped.ifEmpty { listOf(fallbackPhoneSpeaker()) }
}

private fun AudioDeviceInfo.toOutputDevice(): AudioOutputDevice? {
    val kind = when (type) {
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_HEADSET,
        AudioDeviceInfo.TYPE_USB_ACCESSORY -> OutputDeviceKind.USB_DAC
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> OutputDeviceKind.HEADPHONES
        AudioDeviceInfo.TYPE_HDMI,
        AudioDeviceInfo.TYPE_HDMI_ARC,
        AudioDeviceInfo.TYPE_LINE_DIGITAL,
        AudioDeviceInfo.TYPE_LINE_ANALOG,
        AudioDeviceInfo.TYPE_AUX_LINE -> OutputDeviceKind.CAST_SPEAKER
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> OutputDeviceKind.PHONE_SPEAKER
        else -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                (type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    type == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
                    type == AudioDeviceInfo.TYPE_BLE_BROADCAST)
            ) {
                OutputDeviceKind.HEADPHONES
            } else {
                return null
            }
        }
    }

    val label = productName?.toString()?.trim()?.takeIf { it.isNotBlank() }
    val name = when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "This Phone Speaker"
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> label ?: "Wired Headphones"
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_HEADSET,
        AudioDeviceInfo.TYPE_USB_ACCESSORY -> label ?: "USB Audio Device"
        else -> label ?: "Connected Output"
    }

    val typeLabel = when (type) {
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth Audio"
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "3.5mm / Wired"
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_HEADSET,
        AudioDeviceInfo.TYPE_USB_ACCESSORY -> "USB Audio"
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Built-in Speaker"
        else -> "Connected"
    }

    val maxRate = sampleRates.maxOrNull()
    val spec = if (maxRate != null && maxRate > 0) {
        val khz = if (maxRate % 1000 == 0) "${maxRate / 1000}" else "%.1f".format(maxRate / 1000.0)
        "$typeLabel • up to ${khz}kHz"
    } else {
        "$typeLabel • Output available"
    }

    return AudioOutputDevice(
        id = "audio-$id",
        name = name,
        subtitle = "$typeLabel • Connected",
        activeSpec = spec,
        kind = kind
    )
}

private fun outputPriority(kind: OutputDeviceKind): Int = when (kind) {
    OutputDeviceKind.USB_DAC -> 0
    OutputDeviceKind.HEADPHONES -> 1
    OutputDeviceKind.CAST_SPEAKER -> 2
    OutputDeviceKind.SANCTUARY_SOUNDBOARD -> 3
    OutputDeviceKind.PHONE_SPEAKER -> 4
}

private fun pickActiveOutput(devices: List<AudioOutputDevice>, isPlaying: Boolean): AudioOutputDevice? {
    if (devices.isEmpty()) return null
    val external = devices.firstOrNull { it.kind != OutputDeviceKind.PHONE_SPEAKER }
    // AudioManager.getDevices() reports connected outputs, not the exact active route.
    // When playing, prefer an external route when present; otherwise use the top-priority device.
    return if (isPlaying && external != null) external else devices.first()
}

private fun fallbackPhoneSpeaker(): AudioOutputDevice = AudioOutputDevice(
    id = "audio-phone-speaker",
    name = "This Phone Speaker",
    subtitle = "Built-in Speaker • Ready",
    activeSpec = "Built-in Speaker",
    kind = OutputDeviceKind.PHONE_SPEAKER
)

private fun openSystemOutputSwitcher(context: Context) {
    val candidates = buildList {
        add(Intent("com.android.settings.panel.action.MEDIA_OUTPUT"))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            add(Intent(Settings.Panel.ACTION_VOLUME))
        }
        add(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        add(Intent(Settings.ACTION_SOUND_SETTINGS))
    }
    for (intent in candidates) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(intent) }.isSuccess) return
    }
}
