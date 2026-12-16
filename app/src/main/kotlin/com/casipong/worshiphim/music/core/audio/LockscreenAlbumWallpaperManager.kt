package com.casipong.worshiphim.music.core.audio

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class LockscreenAlbumWallpaperManager(
    private val context: Context
) {
    private val wallpaperManager: WallpaperManager by lazy { WallpaperManager.getInstance(context) }
    private val backupFile = File(context.filesDir, BACKUP_FILE_NAME)
    private val mutex = Mutex()
    private var hasAppliedWallpaper = false
    private var lastAppliedAlbumKey: String? = null

    suspend fun applyForTrack(track: WorshipTrack, albumArt: Bitmap) = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return@withContext
        val albumKey = "${track.artist.trim()}|${track.subtitle.ifBlank { track.title }.trim()}"
        mutex.withLock {
            if (albumKey == lastAppliedAlbumKey) return@withLock
            if (!hasAppliedWallpaper && !backupFile.exists()) {
                snapshotOriginalWallpaper()
            }
            val composed = composeLockscreenBitmap(albumArt)
            try {
                wallpaperManager.setBitmap(composed, null, true, WallpaperManager.FLAG_LOCK)
                hasAppliedWallpaper = true
                lastAppliedAlbumKey = albumKey
            } finally {
                composed.recycle()
            }
        }
    }

    suspend fun restoreOriginalWallpaper() = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return@withContext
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
            lastAppliedAlbumKey = null
        }
    }

    private fun snapshotOriginalWallpaper() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        runCatching {
            val pfd = wallpaperManager.getWallpaperFile(WallpaperManager.FLAG_LOCK)
                ?: wallpaperManager.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)
                ?: return
            pfd.use { descriptor ->
                val bitmap = BitmapFactory.decodeFileDescriptor(descriptor.fileDescriptor) ?: return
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

    fun composeLockscreenBitmap(albumArt: Bitmap): Bitmap {
        val filterPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        val blurred = Bitmap.createBitmap(BLUR_WIDTH, BLUR_HEIGHT, Bitmap.Config.ARGB_8888)
        val output = Bitmap.createBitmap(TARGET_WIDTH, TARGET_HEIGHT, Bitmap.Config.ARGB_8888)
        try {
            val blurCanvas = Canvas(blurred)
            val srcRect = centerCropRect(albumArt.width, albumArt.height, BLUR_WIDTH.toFloat() / BLUR_HEIGHT)
            blurCanvas.drawBitmap(albumArt, srcRect, Rect(0, 0, BLUR_WIDTH, BLUR_HEIGHT), filterPaint)
            applyBoxBlur(blurred, radius = BLUR_RADIUS, passes = BLUR_PASSES)

            val outCanvas = Canvas(output)
            outCanvas.drawBitmap(
                blurred,
                Rect(0, 0, BLUR_WIDTH, BLUR_HEIGHT),
                Rect(0, 0, TARGET_WIDTH, TARGET_HEIGHT),
                filterPaint
            )
            outCanvas.drawColor(Color.argb(140, 8, 12, 16))
            drawSharpForegroundCard(outCanvas, albumArt)
        } finally {
            blurred.recycle()
        }
        return output
    }

    private fun drawSharpForegroundCard(canvas: Canvas, albumArt: Bitmap) {
        val aspect = albumArt.width.toFloat() / albumArt.height.coerceAtLeast(1)
        val maxW = if (aspect > 1.2f) 920f else 518f
        val maxH = 518f
        val (cardW, cardH) = if (aspect > maxW / maxH) maxW to (maxW / aspect) else (maxH * aspect) to maxH
        val left = (TARGET_WIDTH - cardW) / 2f
        val top = CARD_ZONE_CENTER_Y - cardH / 2f
        val cardRect = RectF(left, top, left + cardW, top + cardH)

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(200, 12, 16, 20)
            setShadowLayer(28f, 0f, 14f, Color.argb(150, 0, 0, 0))
        }
        canvas.drawRoundRect(cardRect, CARD_CORNER_RADIUS, CARD_CORNER_RADIUS, shadowPaint)

        val clipPath = Path().apply { addRoundRect(cardRect, CARD_CORNER_RADIUS, CARD_CORNER_RADIUS, Path.Direction.CW) }
        val sharpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawBitmap(albumArt, Rect(0, 0, albumArt.width, albumArt.height), cardRect, sharpPaint)
        canvas.restore()

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(45, 255, 255, 255)
        }
        canvas.drawRoundRect(cardRect, CARD_CORNER_RADIUS, CARD_CORNER_RADIUS, borderPaint)
    }

    private fun applyBoxBlur(bitmap: Bitmap, radius: Int, passes: Int) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        val temp = IntArray(w * h)
        val window = radius * 2 + 1
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        repeat(passes) {
            boxBlurHorizontal(pixels, temp, w, h, radius, window)
            boxBlurVertical(temp, pixels, w, h, radius, window)
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun boxBlurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int, window: Int) {
        for (y in 0 until h) {
            val row = y * w
            var r = 0; var g = 0; var b = 0
            for (i in -radius..radius) {
                val c = src[row + i.coerceIn(0, w - 1)]
                r += (c shr 16) and 0xFF; g += (c shr 8) and 0xFF; b += c and 0xFF
            }
            for (x in 0 until w) {
                dst[row + x] = (0xFF shl 24) or ((r / window) shl 16) or ((g / window) shl 8) or (b / window)
                val add = src[row + (x + radius + 1).coerceIn(0, w - 1)]
                val sub = src[row + (x - radius).coerceIn(0, w - 1)]
                r += ((add shr 16) and 0xFF) - ((sub shr 16) and 0xFF)
                g += ((add shr 8) and 0xFF) - ((sub shr 8) and 0xFF)
                b += (add and 0xFF) - (sub and 0xFF)
            }
        }
    }

    private fun boxBlurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int, window: Int) {
        for (x in 0 until w) {
            var r = 0; var g = 0; var b = 0
            for (i in -radius..radius) {
                val c = src[i.coerceIn(0, h - 1) * w + x]
                r += (c shr 16) and 0xFF; g += (c shr 8) and 0xFF; b += c and 0xFF
            }
            for (y in 0 until h) {
                dst[y * w + x] = (0xFF shl 24) or ((r / window) shl 16) or ((g / window) shl 8) or (b / window)
                val add = src[(y + radius + 1).coerceIn(0, h - 1) * w + x]
                val sub = src[(y - radius).coerceIn(0, h - 1) * w + x]
                r += ((add shr 16) and 0xFF) - ((sub shr 16) and 0xFF)
                g += ((add shr 8) and 0xFF) - ((sub shr 8) and 0xFF)
                b += (add and 0xFF) - (sub and 0xFF)
            }
        }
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
        const val TARGET_WIDTH = 1080
        const val TARGET_HEIGHT = 2400
        const val BLUR_WIDTH = 270
        const val BLUR_HEIGHT = 600
        const val BLUR_RADIUS = 14
        const val BLUR_PASSES = 3
        const val CARD_ZONE_CENTER_Y = 1680f
        const val CARD_CORNER_RADIUS = 36f
    }
}
