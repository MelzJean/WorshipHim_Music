package com.casipong.worshiphim.music.feature.recap

import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import java.util.Locale

internal fun recapLanguageBadge(title: String, artist: String): String {
    val text = "$title $artist".lowercase(Locale.getDefault())
    val bisaya = listOf("gugma", "ginhawa", "kinabuhi", "bisaya", "cebuano", "pagdayeg", "balaan")
    val tagalog = listOf("tapat", "ikaw", "panginoon", "diyos", "hesus", "pagsamba", "papuri", "salamat", "dakila", "luwalhati", "kanlungan", "tagalog", "musikatha", "papuri!", "himaya", "sambahin")
    return when {
        bisaya.any { it in text } -> "CEB"
        tagalog.any { it in text } -> "TL"
        else -> "EN"
    }
}

internal fun normalizeArtistKey(name: String): String =
    name.lowercase(Locale.getDefault()).replace(Regex("[^a-z0-9]+"), " ").trim()

internal fun fallbackMinistry(name: String): WorshipMinistry = WorshipMinistry(
    id = "recap_${normalizeArtistKey(name).replace(' ', '_').ifBlank { "ministry" }}",
    name = name.ifBlank { "Worship Ministry" },
    avatarUrl = "",
    useSecondaryRing = false,
    accentHue = 0xFF7C5CFF
)
