package com.example.player

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.core.content.IntentCompat
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class TrubblePlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val sessionIdListener = object : Player.Listener {
        @OptIn(UnstableApi::class)
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            onAudioSessionChangedCallback?.invoke(audioSessionId)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            Log.d(TAG, "onMediaItemTransition id=${mediaItem?.mediaId} title=${mediaItem?.mediaMetadata?.title} reason=$reason")
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            Log.d(TAG, "onMediaMetadataChanged title=${mediaMetadata.title} artist=${mediaMetadata.artist}")
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            Log.d(TAG, "onIsPlayingChanged isPlaying=$isPlaying")
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            Log.d(TAG, "onPlaybackStateChanged state=$playbackState")
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val exoPlayer = AudioPlayerManager.createBackgroundExoPlayer(this)
        exoPlayer.addListener(sessionIdListener)
        activeExoPlayer = exoPlayer

        val forwarding = object : ForwardingPlayer(exoPlayer) {
            override fun getAvailableCommands(): Player.Commands =
                super.getAvailableCommands().buildUpon()
                    .add(Player.COMMAND_SEEK_TO_NEXT)
                    .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .add(Player.COMMAND_PLAY_PAUSE)
                    .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                    .build()

            override fun isCommandAvailable(command: Int): Boolean = when (command) {
                Player.COMMAND_SEEK_TO_NEXT,
                Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                Player.COMMAND_SEEK_TO_PREVIOUS,
                Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                Player.COMMAND_PLAY_PAUSE,
                Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM -> true
                else -> super.isCommandAvailable(command)
            }

            override fun hasNextMediaItem(): Boolean = true
            override fun hasPreviousMediaItem(): Boolean = true

            override fun seekToNext() {
                Log.d(TAG, "ForwardingPlayer.seekToNext() callbackPresent=${onSkipNextCallback != null}")
                runOnMain {
                    val cb = onSkipNextCallback
                    if (cb != null) {
                        serviceScope.launch { cb() }
                    } else {
                        Log.w(TAG, "seekToNext(): no controller callback registered")
                    }
                }
            }

            override fun seekToNextMediaItem() {
                Log.d(TAG, "ForwardingPlayer.seekToNextMediaItem() callbackPresent=${onSkipNextCallback != null}")
                runOnMain {
                    val cb = onSkipNextCallback
                    if (cb != null) {
                        serviceScope.launch { cb() }
                    } else {
                        Log.w(TAG, "seekToNextMediaItem(): no controller callback registered")
                    }
                }
            }

            override fun seekToPrevious() {
                Log.d(TAG, "ForwardingPlayer.seekToPrevious() callbackPresent=${onSkipPreviousCallback != null}")
                runOnMain {
                    val cb = onSkipPreviousCallback
                    if (cb != null) {
                        serviceScope.launch { cb() }
                    } else {
                        Log.w(TAG, "seekToPrevious(): no controller callback registered")
                    }
                }
            }

            override fun seekToPreviousMediaItem() {
                Log.d(TAG, "ForwardingPlayer.seekToPreviousMediaItem() callbackPresent=${onSkipPreviousCallback != null}")
                runOnMain {
                    val cb = onSkipPreviousCallback
                    if (cb != null) {
                        serviceScope.launch { cb() }
                    } else {
                        Log.w(TAG, "seekToPreviousMediaItem(): no controller callback registered")
                    }
                }
            }

            override fun play() {
                Log.d(TAG, "ForwardingPlayer.play() mediaItems=${exoPlayer.mediaItemCount} state=${exoPlayer.playbackState}")
                runOnMain {
                    val handled = onResumeCallback?.invoke() == true
                    if (!handled) {
                        if (exoPlayer.playbackState == Player.STATE_IDLE) {
                            exoPlayer.prepare()
                        } else if (exoPlayer.playbackState == Player.STATE_ENDED) {
                            exoPlayer.seekTo(0L)
                        }
                        super.play()
                        onPlayStateSyncCallback?.invoke(true)
                    }
                }
            }

            override fun pause() {
                Log.d(TAG, "ForwardingPlayer.pause()")
                runOnMain {
                    super.pause()
                    onPlayStateSyncCallback?.invoke(false)
                }
            }

            override fun setPlayWhenReady(playWhenReady: Boolean) {
                Log.d(TAG, "ForwardingPlayer.setPlayWhenReady($playWhenReady) mediaItems=${exoPlayer.mediaItemCount}")
                runOnMain {
                    if (playWhenReady) {
                        val handled = onResumeCallback?.invoke() == true
                        if (!handled) {
                            if (exoPlayer.playbackState == Player.STATE_IDLE) {
                                exoPlayer.prepare()
                            } else if (exoPlayer.playbackState == Player.STATE_ENDED) {
                                exoPlayer.seekTo(0L)
                            }
                            super.setPlayWhenReady(true)
                            onPlayStateSyncCallback?.invoke(true)
                        }
                    } else {
                        super.setPlayWhenReady(false)
                        onPlayStateSyncCallback?.invoke(false)
                    }
                }
            }
        }

        val callback = object : MediaSession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo
            ): MediaSession.ConnectionResult {
                val base = super.onConnect(session, controller)
                val playerCommands = base.availablePlayerCommands.buildUpon()
                    .add(Player.COMMAND_SEEK_TO_NEXT)
                    .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .add(Player.COMMAND_PLAY_PAUSE)
                    .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                    .build()
                Log.d(TAG, "onConnect pkg=${controller.packageName}")
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(base.availableSessionCommands)
                    .setAvailablePlayerCommands(playerCommands)
                    .build()
            }

            override fun onPlayerCommandRequest(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                playerCommand: Int
            ): Int {
                Log.d(TAG, "onPlayerCommandRequest pkg=${controller.packageName} cmd=$playerCommand")
                return super.onPlayerCommandRequest(session, controller, playerCommand)
            }

            @OptIn(UnstableApi::class)
            override fun onMediaButtonEvent(
                session: MediaSession,
                controllerInfo: MediaSession.ControllerInfo,
                intent: Intent
            ): Boolean {
                val keyEvent = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                Log.d(
                    TAG,
                    "onMediaButtonEvent pkg=${controllerInfo.packageName} action=${keyEvent?.action} keyCode=${keyEvent?.keyCode}"
                )
                return super.onMediaButtonEvent(session, controllerInfo, intent)
            }
        }

        Log.d(TAG, "Building MediaSession with ${forwarding.javaClass.superclass?.simpleName} wrapping ${exoPlayer.javaClass.simpleName}")
        mediaSession = AudioPlayerManager.createMediaSession(
            context = this,
            player = forwarding,
            callback = callback
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        Log.d(TAG, "onTaskRemoved playWhenReady=${player?.playWhenReady} state=${player?.playbackState}")
        if (player == null || (!player.playWhenReady && player.playbackState != Player.STATE_BUFFERING) || player.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        Log.d(TAG, "onDestroy")
        serviceScope.cancel()
        activeExoPlayer?.removeListener(sessionIdListener)
        activeExoPlayer = null
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    companion object {
        private const val TAG = "MediaSession"

        @Volatile
        var activeExoPlayer: ExoPlayer? = null

        @Volatile
        var onAudioSessionChangedCallback: ((Int) -> Unit)? = null

        @Volatile
        var onSkipNextCallback: (() -> Unit)? = null

        @Volatile
        var onSkipPreviousCallback: (() -> Unit)? = null

        @Volatile
        var onResumeCallback: (() -> Boolean)? = null

        @Volatile
        var onPlayStateSyncCallback: ((Boolean) -> Unit)? = null
    }
}
