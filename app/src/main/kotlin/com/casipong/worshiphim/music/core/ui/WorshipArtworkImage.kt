package com.casipong.worshiphim.music.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.casipong.worshiphim.music.core.ui.theme.AccentGold
import com.casipong.worshiphim.music.core.ui.theme.DarkBackground

@Composable
fun WorshipArtworkImage(
    artworkUrl: String,
    contentDescription: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    preferMaxRes: Boolean = false,
    contentScale: ContentScale = ContentScale.Fit,
    placeholder: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    val cleanUrl = artworkUrl.trim()
    val primaryUrl = remember(cleanUrl, preferMaxRes) { upgradeThumbnailUrl(cleanUrl, preferMaxRes) }
    val fallbackUrl = remember(primaryUrl) { fallbackThumbnailUrl(primaryUrl) }
    var activeUrl by remember(primaryUrl) { mutableStateOf(primaryUrl) }

    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.55f),
                    AccentGold.copy(alpha = 0.35f),
                    DarkBackground
                )
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        placeholder?.invoke()

        if (activeUrl.isNotEmpty()) {
            val request = ImageRequest.Builder(context)
                .data(activeUrl)
                .apply { if (!preferMaxRes) size(320, 320) }
                .crossfade(150)
                .build()

            if (contentScale != ContentScale.Crop) {
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(18.dp)
                        .alpha(0.35f)
                )
            }
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = contentScale,
                onError = {
                    if (fallbackUrl != null && activeUrl != fallbackUrl) {
                        activeUrl = fallbackUrl
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private val YT_THUMB_REGEX = Regex(
    pattern = """(https?://(?:i\d*\.ytimg\.com|img\.youtube\.com)/vi(?:_webp)?/[^/]+/)(?:default|mqdefault|hqdefault|sddefault|maxresdefault)(\.(?:jpg|webp))(\?.*)?""",
    option = RegexOption.IGNORE_CASE
)
private val GOOGLE_SIZE_REGEX = Regex("""=(?:w\d+-h\d+|s\d+)(?:-[^&\s]*)?""", RegexOption.IGNORE_CASE)

fun upgradeThumbnailUrl(rawUrl: String, preferMaxRes: Boolean = false): String {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return ""
    YT_THUMB_REGEX.matchEntire(trimmed)?.let { match ->
        val prefix = match.groupValues[1]
        val ext = if (prefix.contains("/vi_webp/", ignoreCase = true)) ".webp" else ".jpg"
        val target = if (preferMaxRes) "maxresdefault" else "sddefault"
        return "$prefix$target$ext"
    }
    if (trimmed.contains("googleusercontent.com", ignoreCase = true) ||
        trimmed.contains("yt3.ggpht.com", ignoreCase = true)
    ) {
        return GOOGLE_SIZE_REGEX.replace(trimmed, "=w720-h720")
    }
    return trimmed
}

fun fallbackThumbnailUrl(upgradedUrl: String): String? {
    YT_THUMB_REGEX.matchEntire(upgradedUrl)?.let { match ->
        val prefix = match.groupValues[1]
        val ext = match.groupValues[2]
        if (!upgradedUrl.contains("hqdefault", ignoreCase = true)) {
            return "${prefix}hqdefault$ext"
        }
    }
    return null
}
