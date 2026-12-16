package com.casipong.worshiphim.music.core.audio

import com.casipong.worshiphim.music.WorshipHimApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

internal fun observeLockscreenWallpaper(
    app: WorshipHimApplication,
    wallpaperManager: LockscreenAlbumWallpaperManager,
    bitmapLoader: CoilMediaBitmapLoader,
    serviceScope: CoroutineScope
) {
    val audioController = app.container.audioController
    val wallpaperScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    var wallpaperJob: Job? = null
    serviceScope.launch {
        combine(
            app.container.settingsRepository.settingsFlow,
            audioController.currentTrack,
            audioController.isPlaying
        ) { settings, track, isPlaying ->
            Triple(settings.dynamicLockscreenWallpaper, track, isPlaying)
        }.collectLatest { (enabled, track, isPlaying) ->
            wallpaperJob?.cancel()
            wallpaperJob = wallpaperScope.launch {
                if (!enabled || track == null || !isPlaying) {
                    wallpaperManager.restoreOriginalWallpaper()
                } else if (track.artworkUrl.isNotBlank()) {
                    delay(450L)
                    val bitmap = bitmapLoader.loadBitmapSuspend(track.artworkUrl, preferMaxRes = true)
                    if (bitmap != null) {
                        wallpaperManager.applyForTrack(track, bitmap)
                    }
                }
            }
        }
    }
}
