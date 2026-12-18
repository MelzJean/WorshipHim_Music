package com.casipong.worshiphim.music.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
    placeholder: (@Composable () -> Unit)? = null,
    onLoadFailed: () -> Unit = {}
) {
    val context = LocalContext.current
    val cleanUrl = artworkUrl.trim()
    val primaryUrl = remember(cleanUrl, preferMaxRes) { upgradeThumbnailUrl(cleanUrl, preferMaxRes) }
    val fallbacks = remember(cleanUrl, primaryUrl) {
        buildList {
            fallbackThumbnailUrl(primaryUrl)?.let { add(it) }
            if (cleanUrl.isNotEmpty() && cleanUrl != primaryUrl && cleanUrl !in this) add(cleanUrl)
        }
    }
    var activeUrl by remember(primaryUrl) { mutableStateOf(primaryUrl) }
    var fallbackIdx by remember(primaryUrl) { mutableStateOf(0) }
    var loaded by remember(primaryUrl) { mutableStateOf(false) }
    val imageAlpha by animateFloatAsState(targetValue = if (loaded) 1f else 0f, label = "artworkAlpha")

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center
    ) {
        if (activeUrl.isEmpty()) {
            androidx.compose.runtime.LaunchedEffect(primaryUrl) { onLoadFailed() }
        } else {
            val request = remember(activeUrl, preferMaxRes) {
                ImageRequest.Builder(context)
                    .data(activeUrl)
                    .apply { if (!preferMaxRes) size(320, 320) }
                    .crossfade(150)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = contentScale,
                onSuccess = { loaded = true },
                onError = {
                    val next = fallbacks.getOrNull(fallbackIdx)
                    if (next != null) {
                        fallbackIdx += 1
                        activeUrl = next
                    } else {
                        onLoadFailed()
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(imageAlpha)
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
