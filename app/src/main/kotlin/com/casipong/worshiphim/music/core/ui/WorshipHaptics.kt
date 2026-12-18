package com.casipong.worshiphim.music.core.ui

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Hardware vibrator helper using media-usage attributes so tactile feedback works
 * even when system touch-feedback is disabled.
 */
object WorshipHaptics {

    fun longPress(context: Context) = vibrate(context, durationMs = 55L, amplitude = VibrationEffect.DEFAULT_AMPLITUDE)

    fun tap(context: Context) = vibrate(context, durationMs = 22L, amplitude = 170)

    fun tick(context: Context) = vibrate(context, durationMs = 28L, amplitude = 180)

    private fun vibrate(context: Context, durationMs: Long, amplitude: Int) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vibrator.hasVibrator()) return

            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                    val amp = if (amplitude == VibrationEffect.DEFAULT_AMPLITUDE || !vibrator.hasAmplitudeControl()) {
                        VibrationEffect.DEFAULT_AMPLITUDE
                    } else {
                        amplitude.coerceIn(1, 255)
                    }
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_MEDIA)
                        .build()
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amp), attrs)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                    val amp = if (amplitude == VibrationEffect.DEFAULT_AMPLITUDE || !vibrator.hasAmplitudeControl()) {
                        VibrationEffect.DEFAULT_AMPLITUDE
                    } else {
                        amplitude.coerceIn(1, 255)
                    }
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amp), attrs)
                }
                else -> {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
            }
        }
    }
}
