package com.casipong.worshiphim.music.core.audio

import com.casipong.worshiphim.music.WorshipHimApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun observeLockscreenWallpaper(
    app: WorshipHimApplication,
    wallpaperManager: LockscreenWallpaperManager,
    serviceScope: CoroutineScope
) {
    val audioController = app.container.audioController
    serviceScope.launch {
        combine(
            app.container.settingsRepository.settingsFlow,
            audioController.currentTrack,
            audioController.isPlaying
        ) { settings, track, isPlaying ->
            Triple(settings.dynamicLockscreenWallpaper, track, isPlaying)
        }.distinctUntilChanged().collectLatest { (enabled, track, isPlaying) ->
            if (!enabled || track == null || !isPlaying || track.artworkUrl.isBlank()) {
                withContext(Dispatchers.IO) {
                    wallpaperManager.restoreOriginalWallpaper()
                }
            } else {
                delay(250L)
                withContext(Dispatchers.IO) {
                    wallpaperManager.updateForTrack(track)
                }
            }
        }
    }
}
