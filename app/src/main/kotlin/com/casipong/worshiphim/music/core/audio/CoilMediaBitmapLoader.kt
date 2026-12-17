package com.casipong.worshiphim.music.core.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import coil3.SingletonImageLoader
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.casipong.worshiphim.music.core.network.NewPipeDownloader
import com.casipong.worshiphim.music.core.ui.fallbackThumbnailUrl
import com.casipong.worshiphim.music.core.ui.upgradeThumbnailUrl
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class CoilMediaBitmapLoader(
    private val context: Context
) : BitmapLoader {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val requestHeaders = NetworkHeaders.Builder()
        .set("User-Agent", NewPipeDownloader.BROWSER_USER_AGENT)
        .build()

    override fun supportsMimeType(mimeType: String): Boolean =
        mimeType.startsWith("image/", ignoreCase = true)

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
        val future = SettableFuture.create<Bitmap>()
        scope.launch {
            try {
                val bitmap = BitmapFactory.decodeByteArray(data, 0, data.size)
                if (bitmap != null) {
                    future.set(bitmap)
                } else {
                    future.setException(IllegalArgumentException("Unable to decode artwork bytes"))
                }
            } catch (t: Throwable) {
                future.setException(t)
            }
        }
        return future
    }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
        val future = SettableFuture.create<Bitmap>()
        scope.launch {
            try {
                val bitmap = loadBitmapSuspend(uri.toString(), preferMaxRes = true)
                if (bitmap != null) {
                    future.set(bitmap)
                } else {
                    future.setException(IllegalStateException("Unable to load artwork: $uri"))
                }
            } catch (t: Throwable) {
                future.setException(t)
            }
        }
        return future
    }

    suspend fun loadBitmapSuspend(
        rawUrl: String,
        preferMaxRes: Boolean = true,
        targetWidth: Int? = null,
        targetHeight: Int? = null
    ): Bitmap? {
        val cleanUrl = rawUrl.trim()
        if (cleanUrl.isEmpty()) return null
        val primaryUrl = upgradeThumbnailUrl(cleanUrl, preferMaxRes = preferMaxRes)
        val fallbackUrl = fallbackThumbnailUrl(primaryUrl)
        return executeCoilRequest(primaryUrl, targetWidth, targetHeight)
            ?: fallbackUrl?.let { executeCoilRequest(it, targetWidth, targetHeight) }
    }

    private suspend fun executeCoilRequest(
        url: String,
        targetWidth: Int? = null,
        targetHeight: Int? = null
    ): Bitmap? {
        val imageLoader = SingletonImageLoader.get(context)
        val request = ImageRequest.Builder(context)
            .data(url)
            .allowHardware(false)
            .httpHeaders(requestHeaders)
            .apply {
                if (targetWidth != null && targetHeight != null && targetWidth > 0 && targetHeight > 0) {
                    size(targetWidth, targetHeight)
                }
            }
            .build()
        val result = imageLoader.execute(request)
        return (result as? SuccessResult)?.image?.toBitmap()
    }
}
