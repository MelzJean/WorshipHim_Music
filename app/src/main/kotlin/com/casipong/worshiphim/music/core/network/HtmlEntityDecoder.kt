package com.casipong.worshiphim.music.core.network

import android.text.Html

object HtmlEntityDecoder {
    fun decode(raw: String?): String {
        if (raw.isNullOrBlank()) return raw.orEmpty()
        var current: String = raw
        repeat(4) {
            val decoded = Html.fromHtml(current, Html.FROM_HTML_MODE_LEGACY).toString().trim()
            if (decoded == current) return decoded
            current = decoded
        }
        return current
    }
}
