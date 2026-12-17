package com.casipong.worshiphim.music.core.audio

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.os.Build
import android.util.DisplayMetrics
import android.util.LruCache
import android.view.WindowManager
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class LockscreenWallpaperManager(
    private val context: Context,
    private val bitmapLoader: CoilMediaBitmapLoader = CoilMediaBitmapLoader(context)
) {
    private val wallpaperManager: WallpaperManager by lazy { WallpaperManager.getInstance(context) }
    private val backupFile = File(context.filesDir, BACKUP_FILE_NAME)
    private val bitmapCache = LruCache<String, Bitmap>(CACHE_CAPACITY)
    private val mutex = Mutex()
    private var hasAppliedWallpaper = false
    private var lastAppliedArtworkKey: String? = null

    suspend fun prefetchForTrack(track: WorshipTrack?) = withContext(Dispatchers.IO) {
        if (track == null) return@withContext
        val artworkUrl = track.artworkUrl.trim()
        if (artworkUrl.isEmpty()) return@withContext
        val cacheKey = cacheKeyFor(track, artworkUrl)
        if (bitmapCache.get(cacheKey)?.let { !it.isRecycled } == true) return@withContext
        renderAndCacheBitmap(cacheKey, artworkUrl)
    }

    suspend fun updateForTrack(track: WorshipTrack) = withContext(Dispatchers.IO) {
        val artworkUrl = track.artworkUrl.trim()
        if (artworkUrl.isEmpty()) return@withContext
        val cacheKey = cacheKeyFor(track, artworkUrl)
        mutex.withLock {
            if (cacheKey == lastAppliedArtworkKey) return@withLock
        }
        val styled = bitmapCache.get(cacheKey)?.takeIf { !it.isRecycled }
            ?: renderAndCacheBitmap(cacheKey, artworkUrl)
            ?: return@withContext

        mutex.withLock {
            if (cacheKey == lastAppliedArtworkKey) return@withLock
            if (!hasAppliedWallpaper && !backupFile.exists()) {
                snapshotOriginalWallpaper()
            }
            wallpaperManager.setBitmap(styled, null, true, WallpaperManager.FLAG_LOCK)
            hasAppliedWallpaper = true
            lastAppliedArtworkKey = cacheKey
        }
    }

    private suspend fun renderAndCacheBitmap(cacheKey: String, artworkUrl: String): Bitmap? {
        val (targetW, targetH) = resolveTargetSize()
        val albumArt = bitmapLoader.loadBitmapSuspend(
            rawUrl = artworkUrl,
            preferMaxRes = true,
            targetWidth = targetW,
            targetHeight = targetH
        ) ?: return null
        if (albumArt.width <= 0 || albumArt.height <= 0) return null
        val styled = composeFullBleedBitmap(albumArt, targetW, targetH)
        bitmapCache.put(cacheKey, styled)
        return styled
    }

    private fun cacheKeyFor(track: WorshipTrack, artworkUrl: String): String =
        "${track.id}|$artworkUrl"

    suspend fun restoreOriginalWallpaper() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!hasAppliedWallpaper && !backupFile.exists()) return@withLock
            if (backupFile.exists()) {
                val restored = runCatching { BitmapFactory.decodeFile(backupFile.absolutePath) }.getOrNull()
                if (restored != null) {
                    try {
                        wallpaperManager.setBitmap(restored, null, true, WallpaperManager.FLAG_LOCK)
                    } finally {
                        restored.recycle()
                    }
                } else {
                    runCatching { wallpaperManager.clear(WallpaperManager.FLAG_LOCK) }
                }
                backupFile.delete()
            } else if (hasAppliedWallpaper) {
                runCatching { wallpaperManager.clear(WallpaperManager.FLAG_LOCK) }
            }
            hasAppliedWallpaper = false
            lastAppliedArtworkKey = null
            bitmapCache.evictAll()
        }
    }

    private fun snapshotOriginalWallpaper() {
        runCatching {
            val descriptor = wallpaperManager.getWallpaperFile(WallpaperManager.FLAG_LOCK) ?: return
            descriptor.use { pfd ->
                val bitmap = BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor) ?: return
                try {
                    FileOutputStream(backupFile).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                } finally {
                    bitmap.recycle()
                }
            }
        }
    }

    private fun resolveTargetSize(): Pair<Int, Int> {
        val (realW, realH) = resolveScreenSize()
        if (realW <= TARGET_MAX_WIDTH) return realW to realH
        val scaledH = ((realH.toFloat() / realW) * TARGET_MAX_WIDTH).toInt().coerceAtLeast(1)
        return TARGET_MAX_WIDTH to scaledH
    }

    private fun resolveScreenSize(): Pair<Int, Int> {
        val windowManager = context.getSystemService(WindowManager::class.java)
        if (windowManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bounds = windowManager.maximumWindowMetrics.bounds
                if (bounds.width() > 0 && bounds.height() > 0) {
                    return bounds.width() to bounds.height()
                }
            } else {
                val metrics = DisplayMetrics()
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay?.getRealMetrics(metrics)
                if (metrics.widthPixels > 0 && metrics.heightPixels > 0) {
                    return metrics.widthPixels to metrics.heightPixels
                }
            }
        }
        val fallback = context.resources.displayMetrics
        return fallback.widthPixels.coerceAtLeast(1080) to fallback.heightPixels.coerceAtLeast(2400)
    }

    private fun composeFullBleedBitmap(albumArt: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap {
        val output = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        val srcRect = centerCropRect(albumArt.width, albumArt.height, targetWidth.toFloat() / targetHeight)
        canvas.drawBitmap(albumArt, srcRect, Rect(0, 0, targetWidth, targetHeight), imagePaint)

        val topScrim = Color.argb((0.45f * 255).toInt(), 0x0B, 0x10, 0x10)
        val bottomScrim = Color.argb((0.85f * 255).toInt(), 0x0B, 0x10, 0x10)
        val gradient = LinearGradient(
            0f,
            0f,
            0f,
            targetHeight.toFloat(),
            intArrayOf(topScrim, Color.TRANSPARENT, Color.TRANSPARENT, bottomScrim),
            floatArrayOf(0f, 0.22f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = gradient }
        canvas.drawRect(0f, 0f, targetWidth.toFloat(), targetHeight.toFloat(), scrimPaint)
        return output
    }

    private fun centerCropRect(srcW: Int, srcH: Int, targetAspect: Float): Rect {
        val srcAspect = srcW.toFloat() / srcH.coerceAtLeast(1)
        return if (srcAspect > targetAspect) {
            val cropW = (srcH * targetAspect).toInt().coerceAtLeast(1)
            val left = (srcW - cropW) / 2
            Rect(left, 0, left + cropW, srcH)
        } else {
            val cropH = (srcW / targetAspect).toInt().coerceAtLeast(1)
            val top = (srcH - cropH) / 2
            Rect(0, top, srcW, top + cropH)
        }
    }

    private companion object {
        const val BACKUP_FILE_NAME = "original_lockscreen_backup.png"
        const val CACHE_CAPACITY = 2
        const val TARGET_MAX_WIDTH = 720
    }
}
