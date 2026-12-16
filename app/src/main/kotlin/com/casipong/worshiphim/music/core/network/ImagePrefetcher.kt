package com.casipong.worshiphim.music.core.network

import android.content.Context
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import com.casipong.worshiphim.music.core.ui.upgradeThumbnailUrl

object ImagePrefetcher {

    private const val DEFAULT_PREFETCH_COUNT = 8
    private const val SHELF_THUMB_SIZE_PX = 320

    fun prefetchThumbnails(
        context: Context,
        urls: List<String>,
        maxCount: Int = DEFAULT_PREFETCH_COUNT
    ) {
        if (urls.isEmpty() || maxCount <= 0) return
        val imageLoader = SingletonImageLoader.get(context.applicationContext)
        urls.asSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(maxCount)
            .forEach { rawUrl ->
                val resolvedUrl = upgradeThumbnailUrl(rawUrl, preferMaxRes = false)
                if (resolvedUrl.isNotBlank()) {
                    val request = ImageRequest.Builder(context.applicationContext)
                        .data(resolvedUrl)
                        .size(SHELF_THUMB_SIZE_PX, SHELF_THUMB_SIZE_PX)
                        .build()
                    imageLoader.enqueue(request)
                }
            }
    }
}
