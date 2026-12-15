package com.casipong.worshiphim.music.core.domain.model

enum class EqPreset(val label: String, val gainsDb: List<Int>) {
    FLAT("Flat", List(15) { 0 }),
    CATHEDRAL_WARMTH("Cathedral Warmth", listOf(4, 3, 2, 1, 0, -1, -1, 1, 2, 3, 3, 2, 1, 0, -1)),
    ACOUSTIC_HYMNS("Acoustic Hymns", listOf(-1, 0, 1, 2, 2, 1, 0, 1, 3, 4, 4, 3, 2, 1, 0)),
    VOCAL_CLARITY("Vocal Clarity", listOf(-3, -2, -1, 0, 1, 2, 4, 5, 6, 5, 4, 2, 0, -1, -2)),
    GOSPEL_BASS("Gospel Bass", listOf(6, 5, 4, 3, 2, 1, 0, 1, 2, 2, 1, 0, -1, -1, -2));

    companion object {
        fun fromLabel(label: String): EqPreset = entries.firstOrNull { it.label == label } ?: FLAT
    }
}

object EqFrequencies {
    val labels: List<String> = listOf(
        "25Hz", "40Hz", "63Hz", "100Hz", "160Hz",
        "250Hz", "400Hz", "630Hz", "1kHz", "1.6kHz",
        "2.5kHz", "4kHz", "6.3kHz", "10kHz", "16kHz"
    )
    val hz: List<Float> = listOf(
        25f, 40f, 63f, 100f, 160f, 250f, 400f, 630f, 1000f, 1600f, 2500f, 4000f, 6300f, 10000f, 16000f
    )
}

fun String.toGainList(): List<Int> =
    split(",").mapNotNull { it.trim().toIntOrNull()?.coerceIn(-12, 12) }
        .let { list -> if (list.size == 15) list else List(15) { 0 } }

fun List<Int>.toGainString(): String = joinToString(",") { it.coerceIn(-12, 12).toString() }
