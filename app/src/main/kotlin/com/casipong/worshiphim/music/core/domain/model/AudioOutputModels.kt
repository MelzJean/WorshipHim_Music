package com.casipong.worshiphim.music.core.domain.model

import androidx.compose.runtime.Immutable

enum class OutputDeviceKind {
    USB_DAC,
    SANCTUARY_SOUNDBOARD,
    HEADPHONES,
    CAST_SPEAKER,
    PHONE_SPEAKER
}

@Immutable
data class AudioOutputDevice(
    val id: String,
    val name: String,
    val subtitle: String,
    val activeSpec: String,
    val kind: OutputDeviceKind
)
