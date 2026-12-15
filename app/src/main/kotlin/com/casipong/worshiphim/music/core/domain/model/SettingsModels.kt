package com.casipong.worshiphim.music.core.domain.model

enum class ThemeModeOption(val label: String) {
    DARK_OBSIDIAN("Dark Obsidian"),
    LIGHT_ALABASTER("Light Alabaster"),
    SYSTEM_AUTO("System Auto")
}

enum class RefractionIntensity(val label: String) {
    SUBTLE("Subtle"),
    BALANCED("Balanced"),
    ULTRA_FROST("Ultra Frost")
}

enum class AccentPaletteOption(val label: String) {
    SANCTUARY_GOLD("Sanctuary Gold"),
    MATERIAL_YOU("Material You"),
    MONOCHROME("Monochrome")
}

object SettingsCatalog {
    val wifiQualities = listOf("Hi-Res Lossless", "High (320 kbps)", "Normal (160 kbps)")
    val cellQualities = listOf("Data Saver (96k)", "Normal (160k)", "High (320k)", "Lossless")
    val downloadQualities = listOf("Hi-Res Lossless (FLAC)", "High (320k)", "Standard (160k)")
    val sleepTimers = listOf("Off", "15m", "30m", "End Track")
    val downloadFolders = listOf(
        "/storage/emulated/0/Music/WorshipHim",
        "/storage/emulated/0/Download/WorshipHim-Lossless",
        "/storage/SDCard1/WorshipHim/Offline"
    )
}
