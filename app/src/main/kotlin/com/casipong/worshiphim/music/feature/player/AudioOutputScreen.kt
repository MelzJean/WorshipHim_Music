package com.casipong.worshiphim.music.feature.player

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.AudioOutputDevice
import com.casipong.worshiphim.music.core.domain.model.OutputDeviceKind
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop

@Composable
fun AudioOutputScreen(
    isPlaying: Boolean,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val devices = remember {
        listOf(
            AudioOutputDevice(
                id = "dev-usb-dac",
                name = "Hi-Res USB-C DAC",
                subtitle = "Bit-Perfect USB Audio • Connected",
                activeSpec = "Bit-Perfect • 24-bit/192kHz",
                kind = OutputDeviceKind.USB_DAC
            ),
            AudioOutputDevice(
                id = "dev-sanctuary",
                name = "Main Sanctuary Soundboard",
                subtitle = "AirPlay 2 • Lossless Wi-Fi",
                activeSpec = "AirPlay 2 • Lossless",
                kind = OutputDeviceKind.SANCTUARY_SOUNDBOARD
            ),
            AudioOutputDevice(
                id = "dev-sony",
                name = "Sony WH-1000XM5",
                subtitle = "Bluetooth LDAC • Connected",
                activeSpec = "Bluetooth LDAC • 990 kbps",
                kind = OutputDeviceKind.HEADPHONES
            ),
            AudioOutputDevice(
                id = "dev-cast",
                name = "Living Room Speaker",
                subtitle = "Google Cast • Ready",
                activeSpec = "Google Cast • 24-bit/96kHz",
                kind = OutputDeviceKind.CAST_SPEAKER
            ),
            AudioOutputDevice(
                id = "dev-phone",
                name = "This Phone Speaker",
                subtitle = "Dolby Atmos Spatial",
                activeSpec = "Dolby Atmos Spatial",
                kind = OutputDeviceKind.PHONE_SPEAKER
            )
        )
    }

    var activeDeviceId by rememberSaveable { mutableStateOf(devices.first().id) }
    val activeDevice = devices.firstOrNull { it.id == activeDeviceId } ?: devices.first()

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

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
                        text = "Available Worship Outputs",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                items(
                    items = devices.drop(1),
                    key = { it.id }
                ) { device ->
                    OutputDeviceRow(
                        device = device,
                        isActive = device.id == activeDeviceId,
                        onClick = { activeDeviceId = device.id }
                    )
                }
            }
        }
    }
}
