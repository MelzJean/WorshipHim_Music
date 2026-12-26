package com.casipong.worshiphim.music.core.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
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
    private var loudnessBoostEnabled: Boolean = true
    private var lockscreenWallpaperEnabled: Boolean = false
    private var lockscreenWallpaperManager: LockscreenWallpaperManager? = null
    private var wiredAudioGainHelper: WiredAudioGainHelper? = null
    private val pcmGainProcessor = PcmGainAudioProcessor()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build()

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

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(context: Context, enableFloatOutput: Boolean, enableAudioTrackPlaybackParams: Boolean): AudioSink {
                val minusOne = (application as? WorshipHimApplication)?.container?.minusOneDspProcessor
                return DefaultAudioSink.Builder(context).setAudioProcessors(listOfNotNull(minusOne, pcmGainProcessor).toTypedArray()).build()
            }
        }
        val exoPlayer = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        exoPlayer.volume = 1.0f
        exoPlayer.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                attachAudioEffects(audioSessionId)
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (playWhenReady) exoPlayer.volume = 1.0f
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && lockscreenWallpaperEnabled) {
                    val audioController = (application as? WorshipHimApplication)?.container?.audioController ?: return
                    val queue = audioController.queue.value
                    val currentId = audioController.currentTrack.value?.id ?: return
                    val nextTrack = queue.getOrNull(queue.indexOfFirst { it.id == currentId } + 1) ?: return
                    serviceScope.launch(Dispatchers.IO) {
                        runCatching { lockscreenWallpaperManager?.prefetchForTrack(nextTrack) }
                    }
                }
            }
        })
        player = exoPlayer
        wiredAudioGainHelper = WiredAudioGainHelper(this) { applyLoudnessBoost() }.also { it.register() }
        attachAudioEffects(exoPlayer.audioSessionId)

        val launchIntent = Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP }
        val pendingIntent = PendingIntent.getActivity(this, 0, launchIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        ensurePlaybackChannel()
        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(PLAYBACK_CHANNEL_ID)
            .setChannelName(R.string.playback_channel_name)
            .build()
            .apply { setSmallIcon(R.drawable.ic_stat_worshiphim) }
        setMediaNotificationProvider(notificationProvider)

        val sessionPlayer = createWorshipSessionPlayer(exoPlayer) {
            (application as? WorshipHimApplication)?.container?.audioController
        }
        val bitmapLoader = CoilMediaBitmapLoader(this)
        val wallpaperManager = LockscreenWallpaperManager(this, bitmapLoader).also {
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
            observeLockscreenWallpaper(app, wallpaperManager, serviceScope)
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
    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        val current = player
        val keepForeground = startInForegroundRequired || (
            current != null &&
                current.playWhenReady &&
                (current.playbackState == Player.STATE_BUFFERING || current.playbackState == Player.STATE_READY)
            )
        super.onUpdateNotification(session, keepForeground)
    }

    private fun observeSettings(exoPlayer: ExoPlayer) {
        val app = application as? WorshipHimApplication ?: return
        serviceScope.launch {
            app.container.settingsRepository.settingsFlow.collectLatest { settings ->
                exoPlayer.pauseAtEndOfMediaItems = !settings.gaplessEnabled
                loudnessBoostEnabled = settings.loudnessBoostEnabled
                pcmGainProcessor.uniformVolumeEnabled = settings.uniformVolumeEnabled
                lockscreenWallpaperEnabled = settings.dynamicLockscreenWallpaper
                applyLoudnessBoost()
                val eq = app.container.equalizerController
                eq.setEnabled(settings.equalizerEnabled)
                eq.setBandsFromString(settings.equalizerBands)
            }
        }
    }

    private fun applyLoudnessBoost() {
        val isHeadphone = wiredAudioGainHelper?.isHeadphoneConnected() == true
        pcmGainProcessor.gainLinear = when {
            !loudnessBoostEnabled -> 1.0f
            isHeadphone -> HEADPHONE_PCM_GAIN
            else -> SPEAKER_PCM_GAIN
        }
        val eq = (application as? WorshipHimApplication)?.container?.equalizerController
        eq?.apply { setWiredHeadphoneBoost(isHeadphone); setLoudnessBoostActive(loudnessBoostEnabled) }
    }

    private fun attachAudioEffects(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET) return
        val isHeadphone = wiredAudioGainHelper?.isHeadphoneConnected() == true
        pcmGainProcessor.gainLinear = if (!loudnessBoostEnabled) 1.0f else if (isHeadphone) HEADPHONE_PCM_GAIN else SPEAKER_PCM_GAIN
        val eq = (application as? WorshipHimApplication)?.container?.equalizerController
        eq?.apply { setWiredHeadphoneBoost(isHeadphone); setLoudnessBoostActive(loudnessBoostEnabled); attachToSession(audioSessionId) }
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
        lockscreenWallpaperManager?.let { m -> CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { m.restoreOriginalWallpaper() } }
        lockscreenWallpaperManager = null
        wiredAudioGainHelper?.unregister(); wiredAudioGainHelper = null
        (application as? WorshipHimApplication)?.container?.let { c ->
            c.equalizerController.release()
            CoroutineScope(SupervisorJob() + Dispatchers.Default).launch { c.onnxVocalSeparator.release() }
        }
        mediaSession?.run { player.release(); release() }
        mediaSession = null
        player = null
        super.onDestroy()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        (application as? WorshipHimApplication)?.container?.let { c ->
            CoroutineScope(SupervisorJob() + Dispatchers.Default).launch { c.onnxVocalSeparator.release() }
        }
    }

    private fun persistCleanExit() {
        val container = (application as? WorshipHimApplication)?.container ?: return
        val pos = player?.currentPosition?.coerceAtLeast(0L) ?: container.audioController.currentPositionMs.value
        container.audioController.saveCleanExitBlocking(pos)
    }

    private companion object {
        const val SPEAKER_PCM_GAIN = 3.0f
        const val HEADPHONE_PCM_GAIN = 5.5f
        const val PLAYBACK_CHANNEL_ID = "worshiphim_playback_v2"
        const val PLAYBACK_USER_AGENT = com.casipong.worshiphim.music.core.network.NewPipeDownloader.BROWSER_USER_AGENT
        val PLAYBACK_HEADERS = mapOf("Accept" to "*/*")
    }
}
