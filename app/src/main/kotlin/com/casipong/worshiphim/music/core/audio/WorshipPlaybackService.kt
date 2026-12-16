package com.casipong.worshiphim.music.core.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.casipong.worshiphim.music.MainActivity
import com.casipong.worshiphim.music.R
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.network.NewPipeDownloader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class WorshipPlaybackService : MediaSessionService() {

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var loudnessBoostEnabled: Boolean = true
    private var lockscreenWallpaperManager: LockscreenAlbumWallpaperManager? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val playbackClient = NewPipeDownloader.playbackOkHttpClient().newBuilder()
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
        val httpDataSourceFactory = OkHttpDataSource.Factory(playbackClient)
            .setUserAgent(PLAYBACK_USER_AGENT)
            .setDefaultRequestProperties(PLAYBACK_HEADERS)
        val dataSourceFactory = DefaultDataSource.Factory(this, httpDataSourceFactory)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 50_000, 500, 1_500)
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        exoPlayer.volume = 1.0f
        exoPlayer.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                attachAudioEffects(audioSessionId)
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (playWhenReady) exoPlayer.volume = 1.0f
            }
        })
        player = exoPlayer

        val launchIntent = Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP }
        val pendingIntent = PendingIntent.getActivity(this, 0, launchIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        ensurePlaybackChannel()
        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(PLAYBACK_CHANNEL_ID)
            .setChannelName(R.string.playback_channel_name)
            .build()
            .apply { setSmallIcon(R.drawable.ic_stat_worshiphim) }
        setMediaNotificationProvider(notificationProvider)

        val sessionPlayer = createSessionPlayer(exoPlayer)
        val bitmapLoader = CoilMediaBitmapLoader(this)
        val wallpaperManager = LockscreenAlbumWallpaperManager(this).also {
            lockscreenWallpaperManager = it
        }
        val callback = createNotificationSessionCallback {
            (application as? WorshipHimApplication)?.container?.audioController
        }
        val session = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(pendingIntent)
            .setBitmapLoader(bitmapLoader)
            .setCallback(callback)
            .build()
        mediaSession = session

        (application as? WorshipHimApplication)?.let { app ->
            observeNotificationActions(app, session, serviceScope)
            observeLockscreenWallpaper(app, wallpaperManager, bitmapLoader, serviceScope)
        }
        observeSettings(exoPlayer)
    }

    private fun ensurePlaybackChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            PLAYBACK_CHANNEL_ID,
            getString(R.string.playback_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    @OptIn(UnstableApi::class)
    private fun createSessionPlayer(exoPlayer: ExoPlayer): Player = object : ForwardingPlayer(exoPlayer) {
        private val hasQueueNavigation: Boolean
            get() = ((application as? WorshipHimApplication)?.container?.audioController?.queue?.value?.size ?: 0) > 1

        override fun getAvailableCommands(): Player.Commands {
            val base = super.getAvailableCommands()
            return if (!hasQueueNavigation) base else base.buildUpon()
                .addAll(
                    Player.COMMAND_SEEK_TO_NEXT,
                    Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                    Player.COMMAND_SEEK_TO_PREVIOUS,
                    Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM
                )
                .build()
        }

        override fun isCommandAvailable(command: Int): Boolean = when (command) {
            Player.COMMAND_SEEK_TO_NEXT,
            Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_PREVIOUS,
            Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> hasQueueNavigation || super.isCommandAvailable(command)
            else -> super.isCommandAvailable(command)
        }

        override fun hasNextMediaItem(): Boolean = hasQueueNavigation || super.hasNextMediaItem()
        override fun hasPreviousMediaItem(): Boolean = hasQueueNavigation || super.hasPreviousMediaItem()
        override fun seekToNext() { (application as? WorshipHimApplication)?.container?.audioController?.skipNext() }
        override fun seekToNextMediaItem() { seekToNext() }
        override fun seekToPrevious() { (application as? WorshipHimApplication)?.container?.audioController?.skipPrevious() }
        override fun seekToPreviousMediaItem() { seekToPrevious() }
    }

    private fun observeSettings(exoPlayer: ExoPlayer) {
        val app = application as? WorshipHimApplication ?: return
        serviceScope.launch {
            app.container.settingsRepository.settingsFlow.collectLatest { settings ->
                exoPlayer.pauseAtEndOfMediaItems = !settings.gaplessEnabled
                loudnessBoostEnabled = settings.loudnessBoostEnabled
                applyLoudnessBoost()
                val eq = app.container.equalizerController
                eq.setEnabled(settings.equalizerEnabled)
                eq.setBandsFromString(settings.equalizerBands)
            }
        }
    }

    private fun applyLoudnessBoost() {
        runCatching {
            val safeGain = LOUDNESS_GAIN_MB.coerceAtMost(MAX_LOUDNESS_GAIN_MB)
            loudnessEnhancer?.enabled = loudnessBoostEnabled
            if (loudnessBoostEnabled) loudnessEnhancer?.setTargetGain(safeGain)
        }
        (application as? WorshipHimApplication)?.container?.equalizerController?.setLoudnessBoostActive(loudnessBoostEnabled)
    }

    private fun attachAudioEffects(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET) return
        runCatching {
            val safeGain = LOUDNESS_GAIN_MB.coerceAtMost(MAX_LOUDNESS_GAIN_MB)
            loudnessEnhancer?.release()
            loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                enabled = loudnessBoostEnabled
                if (loudnessBoostEnabled) setTargetGain(safeGain)
            }
        }
        val app = application as? WorshipHimApplication ?: return
        app.container.equalizerController.setLoudnessBoostActive(loudnessBoostEnabled)
        app.container.equalizerController.attachToSession(audioSessionId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        persistCleanExit()
        val exoPlayer = player
        if (exoPlayer == null || !exoPlayer.playWhenReady || exoPlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        persistCleanExit()
        serviceScope.cancel()
        lockscreenWallpaperManager?.let { manager ->
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                manager.restoreOriginalWallpaper()
            }
        }
        lockscreenWallpaperManager = null
        (application as? WorshipHimApplication)?.container?.equalizerController?.release()
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        player = null
        super.onDestroy()
    }

    private fun persistCleanExit() {
        val container = (application as? WorshipHimApplication)?.container ?: return
        val pos = player?.currentPosition?.coerceAtLeast(0L) ?: container.audioController.currentPositionMs.value
        container.audioController.saveCleanExitBlocking(pos)
    }

    private companion object {
        const val MAX_LOUDNESS_GAIN_MB = 300
        const val LOUDNESS_GAIN_MB = 300
        const val PLAYBACK_CHANNEL_ID = "worshiphim_playback_v2"
        const val PLAYBACK_USER_AGENT = "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        val PLAYBACK_HEADERS = mapOf("Accept" to "*/*", "Origin" to "https://www.youtube.com", "Referer" to "https://www.youtube.com/")
    }
}
