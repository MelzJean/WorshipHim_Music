package com.casipong.worshiphim.music.core.domain.model

data class UserSettings(
    val themeMode: ThemeModeOption = ThemeModeOption.DARK_OBSIDIAN,
    val refractionIntensity: RefractionIntensity = RefractionIntensity.BALANCED,
    val ambientGlowEnabled: Boolean = true,
    val accentPalette: AccentPaletteOption = AccentPaletteOption.SANCTUARY_GOLD,
    val wifiQualityIndex: Int = 0,
    val mobileQualityIndex: Int = 1,
    val autoAdjustWeakSignal: Boolean = true,
    val downloadQualityIndex: Int = 0,
    val downloadDirectoryUri: String = "",
    val downloadDirectoryLabel: String = "/storage/emulated/0/Music/WorshipHim",
    val downloadWifiOnly: Boolean = true,
    val autoDownloadLiked: Boolean = true,
    val autoDownloadLyrics: Boolean = true,
    val crossfadeSeconds: Float = 4.5f,
    val gaplessEnabled: Boolean = true,
    val loudnessNormalization: Boolean = true,
    val loudnessBoostEnabled: Boolean = true,
    val bitPerfectUsbDac: Boolean = true,
    val keepScreenOnLyrics: Boolean = true,
    val dynamicLockscreenWallpaper: Boolean = false,
    val sleepTimerIndex: Int = 0,
    val syncChordsWithWorshipHim: Boolean = true,
    val hasCompletedOnboarding: Boolean = false,
    val equalizerEnabled: Boolean = true,
    val equalizerPreset: String = "Flat",
    val equalizerBands: String = "0,0,0,0,0,0,0,0,0,0,0,0,0,0,0",
    val hideShortAudioUnder60s: Boolean = true,
    val activeLocalFolderPath: String = "/storage/emulated/0/Music",
    val activeLocalFolderUri: String? = null,
    val lastSeenVersionCode: Int = 0,
    val minusOneServerUrl: String = DEFAULT_MINUS_ONE_SERVER_URL,
    val minusOneApiKey: String = ""
) {
    companion object {
        const val DEFAULT_MINUS_ONE_SERVER_URL = "http://161.118.215.141:8080"
    }
}
