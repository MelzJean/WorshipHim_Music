package com.casipong.worshiphim.music.core.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource

@OptIn(UnstableApi::class)
internal fun createWorshipSessionPlayer(
    exoPlayer: ExoPlayer,
    audioControllerProvider: () -> WorshipAudioController?
): Player = object : ForwardingPlayer(exoPlayer) {

    private val hasQueueNavigation: Boolean
        get() = (audioControllerProvider()?.queue?.value?.size ?: 0) > 1

    override fun getAvailableCommands(): Player.Commands {
        val base = super.getAvailableCommands()
        return if (!hasQueueNavigation) {
            base
        } else {
            base.buildUpon()
                .addAll(
                    Player.COMMAND_SEEK_TO_NEXT,
                    Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                    Player.COMMAND_SEEK_TO_PREVIOUS,
                    Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM
                )
                .build()
        }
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

    override fun play() {
        val controller = audioControllerProvider()
        if (exoPlayer.mediaItemCount == 0) {
            controller?.playPause()
            return
        }
        val state = exoPlayer.playbackState
        if (state == Player.STATE_IDLE || state == Player.STATE_ENDED) {
            val currentUri = exoPlayer.currentMediaItem?.localConfiguration?.uri?.toString().orEmpty()
            if (currentUri.isBlank() || WorshipStreamDataSource.isStreamPageUrl(currentUri)) {
                controller?.retryCurrentTrackFresh()
                return
            }
            if (state == Player.STATE_ENDED) {
                exoPlayer.seekTo(0L)
            }
            exoPlayer.prepare()
        }
        super.play()
    }

    override fun pause() {
        audioControllerProvider()?.onExternalPauseRequested()
        super.pause()
    }

    override fun seekToNext() {
        val controller = audioControllerProvider()
        val nextIdx = exoPlayer.nextMediaItemIndex
        if (nextIdx != C.INDEX_UNSET && controller?.shuffleEnabled?.value != true) {
            val queue = controller?.queue?.value.orEmpty()
            if (queue.isNotEmpty()) {
                val curIdx = queue.indexOfFirst { it.id == controller?.currentTrack?.value?.id }.coerceAtLeast(0)
                val expected = queue[(curIdx + 1) % queue.size]
                val nextItem = exoPlayer.getMediaItemAt(nextIdx)
                val nextUri = nextItem.localConfiguration?.uri?.toString().orEmpty()
                if (nextItem.mediaId == expected.id && nextUri.isNotBlank() && !WorshipStreamDataSource.isStreamPageUrl(nextUri)) {
                    super.seekTo(nextIdx, 0L)
                    if (!exoPlayer.playWhenReady) super.play()
                    return
                }
            }
        }
        controller?.skipNext()
    }

    override fun seekToNextMediaItem() {
        seekToNext()
    }

    override fun seekToPrevious() {
        audioControllerProvider()?.skipPrevious()
    }

    override fun seekToPreviousMediaItem() {
        seekToPrevious()
    }
}
