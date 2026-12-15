package com.casipong.worshiphim.music.core.domain.model

enum class SoakingTimerPreset(
    val label: String,
    val initialSeconds: Int,
    val subtitle: String
) {
    FIFTEEN_MIN("15m", 15 * 60, "Gentle fade-out"),
    THIRTY_MIN("30m", 30 * 60, "Gentle fade-out"),
    FORTY_FIVE_MIN("45m", 45 * 60, "Gentle fade-out"),
    SIXTY_MIN("60m", 60 * 60, "Gentle fade-out"),
    END_TRACK("End Track", 4 * 60 + 18, "Stops after current track")
}
