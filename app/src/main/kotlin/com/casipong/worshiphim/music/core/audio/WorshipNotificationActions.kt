package com.casipong.worshiphim.music.core.audio

import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionCommands
import androidx.media3.session.SessionResult
import com.casipong.worshiphim.music.R
import com.casipong.worshiphim.music.WorshipHimApplication
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

internal const val ACTION_TOGGLE_LIKE = "ACTION_TOGGLE_LIKE"
internal const val ACTION_CYCLE_REPEAT = "ACTION_CYCLE_REPEAT"

private val toggleLikeCommand = SessionCommand(ACTION_TOGGLE_LIKE, Bundle.EMPTY)
private val cycleRepeatCommand = SessionCommand(ACTION_CYCLE_REPEAT, Bundle.EMPTY)

internal fun buildNotificationSessionCommands(base: SessionCommands): SessionCommands =
    base.buildUpon()
        .add(toggleLikeCommand)
        .add(cycleRepeatCommand)
        .build()

@OptIn(UnstableApi::class)
internal fun buildNotificationCustomLayout(
    isLiked: Boolean,
    repeatMode: Int
): List<CommandButton> {
    val likeIcon = if (isLiked) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED
    val likeIconRes = if (isLiked) R.drawable.ic_notif_heart_filled else R.drawable.ic_notif_heart_outline
    val likeButton = CommandButton.Builder(likeIcon)
        .setSessionCommand(toggleLikeCommand)
        .setDisplayName(if (isLiked) "Unlike" else "Like")
        .setCustomIconResId(likeIconRes)
        .setEnabled(true)
        .build()

    val (repeatIcon, repeatIconRes, repeatLabel) = when (repeatMode) {
        Player.REPEAT_MODE_ONE -> Triple(
            CommandButton.ICON_REPEAT_ONE,
            R.drawable.ic_notif_repeat_one,
            "Repeat One"
        )
        Player.REPEAT_MODE_ALL -> Triple(
            CommandButton.ICON_REPEAT_ALL,
            R.drawable.ic_notif_repeat_all,
            "Repeat All"
        )
        else -> Triple(
            CommandButton.ICON_REPEAT_OFF,
            R.drawable.ic_notif_repeat_off,
            "Repeat Off"
        )
    }
    val repeatButton = CommandButton.Builder(repeatIcon)
        .setSessionCommand(cycleRepeatCommand)
        .setDisplayName(repeatLabel)
        .setCustomIconResId(repeatIconRes)
        .setEnabled(true)
        .build()

    return listOf(likeButton, repeatButton)
}

@OptIn(UnstableApi::class)
internal fun createNotificationSessionCallback(
    audioControllerProvider: () -> WorshipAudioController?
): MediaSession.Callback = object : MediaSession.Callback {

    override fun onConnect(
        session: MediaSession,
        controller: MediaSession.ControllerInfo
    ): MediaSession.ConnectionResult {
        val sessionCommands = buildNotificationSessionCommands(
            MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
        )
        return MediaSession.ConnectionResult.accept(
            sessionCommands,
            MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS
        )
    }

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle
    ): ListenableFuture<SessionResult> {
        val audioController = audioControllerProvider()
        return when (customCommand.customAction) {
            ACTION_TOGGLE_LIKE -> {
                audioController?.toggleLikeCurrentTrack()
                Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            ACTION_CYCLE_REPEAT -> {
                val nextMode = audioController?.cycleRepeatMode() ?: Player.REPEAT_MODE_OFF
                session.setCustomLayout(buildNotificationCustomLayout(isLiked = false, repeatMode = nextMode))
                Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            else -> super.onCustomCommand(session, controller, customCommand, args)
        }
    }
}

@OptIn(UnstableApi::class)
internal fun observeNotificationActions(
    app: WorshipHimApplication,
    mediaSession: MediaSession,
    serviceScope: CoroutineScope
) {
    val audioController = app.container.audioController
    val savedTrackDao = app.container.database.savedTrackDao()
    var latestLiked = false
    var latestRepeat = audioController.repeatMode.value

    fun pushLayout() {
        mediaSession.setCustomLayout(buildNotificationCustomLayout(latestLiked, latestRepeat))
    }

    pushLayout()
    audioController.onRepeatModeUpdated = { mode ->
        latestRepeat = mode
        pushLayout()
    }

    serviceScope.launch {
        audioController.repeatMode.collectLatest { mode ->
            latestRepeat = mode
            pushLayout()
    audioController.onRepeatModeUpdated = { mode ->
        latestRepeat = mode
        pushLayout()
    }
        }
    }

    serviceScope.launch {
        audioController.currentTrack.collectLatest { track ->
            if (track == null) {
                latestLiked = false
                pushLayout()
    audioController.onRepeatModeUpdated = { mode ->
        latestRepeat = mode
        pushLayout()
    }
            } else {
                savedTrackDao.observeById(track.id).collectLatest { saved ->
                    latestLiked = saved?.isFavorite ?: false
                    pushLayout()
    audioController.onRepeatModeUpdated = { mode ->
        latestRepeat = mode
        pushLayout()
    }
                }
            }
        }
    }
}
