package com.casipong.worshiphim.music.core.domain

data class LyricLine(
    val timestampMs: Long,
    val text: String
)

object LrcParser {
    private val timeRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")

    fun parse(raw: String?): List<LyricLine> {
        if (raw.isNullOrBlank()) return emptyList()
        val lines = mutableListOf<LyricLine>()
        raw.lineSequence().forEach { line ->
            val matches = timeRegex.findAll(line).toList()
            if (matches.isEmpty()) return@forEach
            val text = line.replace(timeRegex, "").trim()
            if (text.isBlank()) return@forEach
            matches.forEach { match ->
                val min = match.groupValues[1].toLongOrNull() ?: return@forEach
                val sec = match.groupValues[2].toLongOrNull() ?: return@forEach
                val fractionRaw = match.groupValues[3]
                val ms = when (fractionRaw.length) {
                    3 -> fractionRaw.toLongOrNull() ?: 0L
                    2 -> (fractionRaw.toLongOrNull() ?: 0L) * 10L
                    1 -> (fractionRaw.toLongOrNull() ?: 0L) * 100L
                    else -> 0L
                }
                lines += LyricLine(timestampMs = min * 60_000L + sec * 1_000L + ms, text = text)
            }
        }
        return lines.sortedBy { it.timestampMs }
    }

    fun plainLines(raw: String?): List<String> =
        raw?.lineSequence()?.map { it.trim() }?.filter { it.isNotBlank() }?.toList().orEmpty()
}
