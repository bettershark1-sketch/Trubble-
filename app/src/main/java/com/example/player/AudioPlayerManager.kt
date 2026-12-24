package com.example.player

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import java.nio.ByteBuffer
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionToken
import com.example.MainActivity
import com.example.util.AppLogger
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Snapshot of the current Media3 audio playback state exposed by [AudioPlayerManager].
 */
data class AudioPlaybackState(
    val isConnected: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val playbackState: Int = Player.STATE_IDLE,
    val currentPositionMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val currentMediaId: String? = null,
    val currentTitle: String? = null,
    val currentArtist: String? = null,
    val currentAlbum: String? = null,
    val currentArtworkUri: Uri? = null,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffleEnabled: Boolean = false,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Manages remote audio playback using Jetpack Media3 [ExoPlayer] and connects to a background
 * [MediaSessionService] via [MediaController] + [SessionToken] (Media3's replacement for the
 * legacy ExoPlayer 2 MediaSessionConnector).
 *
 * Supports two operating modes:
 * 1. **Background Service Mode (Default)**: Calls [connect] to bind a [MediaController] to
 *    [TrubblePlaybackService] (or any [MediaSessionService]), ensuring playback continues smoothly
 *    in the background with lock-screen controls, system media notifications, and headset buttons.
 * 2. **Standalone Local Session Mode**: Pass `useBackgroundService = false` if you need an
 *    in-process [ExoPlayer] directly bound to a local [MediaSession].
 */
class AudioPlayerManager(
    context: Context,
    private val serviceClass: Class<out MediaSessionService> = TrubblePlaybackService::class.java,
    private val useBackgroundService: Boolean = true
) {
    private val appContext: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _playbackState = MutableStateFlow(AudioPlaybackState())
    val playbackState: StateFlow<AudioPlaybackState> = _playbackState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    // Used only when useBackgroundService == false
    private var localExoPlayer: ExoPlayer? = null
    private var localMediaSession: MediaSession? = null

    private var progressJob: Job? = null
    private var pendingAction: ((Player) -> Unit)? = null

    private val activePlayer: Player?
        get() = mediaController ?: localExoPlayer

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncPlayerState()
            if (isPlaying) {
                startProgressUpdates()
            } else {
                stopProgressUpdates()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncPlayerState()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncPlayerState()
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            syncPlayerState()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncPlayerState()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncPlayerState()
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            syncPlayerState()
        }

        override fun onPlayerError(error: PlaybackException) {
            AppLogger.e(TAG, "Media3 playback error (${error.errorCodeName})", error)
            _playbackState.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    playbackState = Player.STATE_IDLE,
                    errorMessage = error.localizedMessage ?: "Playback failed (${error.errorCodeName})"
                )
            }
        }
    }

    init {
        connect()
    }

    /**
     * Connects this manager to the background [MediaSessionService] via Media3 [SessionToken] and
     * [MediaController], or initializes a local [ExoPlayer] + [MediaSession] pair when
     * [useBackgroundService] is false.
     */
    fun connect() {
        if (activePlayer != null || controllerFuture != null) return

        if (useBackgroundService) {
            val sessionToken = SessionToken(
                appContext,
                ComponentName(appContext, serviceClass)
            )
            val future = MediaController.Builder(appContext, sessionToken).buildAsync()
            controllerFuture = future
            future.addListener(
                {
                    try {
                        val controller = future.get()
                        mediaController = controller
                        controller.addListener(playerListener)
                        _playbackState.update { it.copy(isConnected = true, errorMessage = null) }
                        syncPlayerState()
                        if (controller.isPlaying) startProgressUpdates()
                        pendingAction?.let { action ->
                            pendingAction = null
                            action(controller)
                        }
                    } catch (e: Exception) {
                        AppLogger.e(TAG, "Failed to connect MediaController to ${serviceClass.simpleName}", e)
                        controllerFuture = null
                        _playbackState.update {
                            it.copy(
                                isConnected = false,
                                errorMessage = "Unable to connect to audio service: ${e.localizedMessage}"
                            )
                        }
                    }
                },
                ContextCompat.getMainExecutor(appContext)
            )
        } else {
            val exoPlayer = createBackgroundExoPlayer(appContext)
            val session = createMediaSession(appContext, exoPlayer)
            localExoPlayer = exoPlayer
            localMediaSession = session
            exoPlayer.addListener(playerListener)
            _playbackState.update { it.copy(isConnected = true, errorMessage = null) }
            syncPlayerState()
            pendingAction?.let { action ->
                pendingAction = null
                action(exoPlayer)
            }
        }
    }

    /**
     * Loads and plays a remote audio URL (HTTP/HTTPS progressive stream, HLS, or DASH) with rich
     * [MediaMetadata] for system notifications and lock-screen controls.
     */
    fun playUrl(
        url: String,
        title: String? = null,
        artist: String? = null,
        album: String? = null,
        artworkUrl: String? = null,
        mediaId: String = url,
        startPositionMs: Long = 0L,
        playWhenReady: Boolean = true
    ) {
        val trimmedUrl = url.trim().let { raw ->
            if (raw.startsWith("http://", ignoreCase = true)) "https://" + raw.substring(7) else raw
        }
        if (trimmedUrl.isEmpty()) {
            _playbackState.update { it.copy(errorMessage = "Media URL cannot be empty.") }
            return
        }

        val mediaItem = buildRemoteMediaItem(
            url = trimmedUrl,
            title = title,
            artist = artist,
            album = album,
            artworkUrl = artworkUrl,
            mediaId = mediaId
        )
        playMediaItem(mediaItem, startPositionMs, playWhenReady)
    }

    /**
     * Prepares and optionally starts playback of a single [MediaItem].
     */
    fun playMediaItem(
        mediaItem: MediaItem,
        startPositionMs: Long = 0L,
        playWhenReady: Boolean = true
    ) {
        withPlayer { player ->
            player.stop()
            player.clearMediaItems()
            player.setPlaybackParameters(PlaybackParameters(1.0f, 1.0f))
            player.setMediaItem(mediaItem, startPositionMs.coerceAtLeast(0L))
            player.prepare()
            player.playWhenReady = playWhenReady
            if (playWhenReady) {
                player.play()
            }
            _playbackState.update { it.copy(errorMessage = null) }
            syncPlayerState()
        }
    }

    /**
     * Loads a queue of remote [MediaItem]s and starts playback at [startIndex].
     */
    fun playMediaItems(
        mediaItems: List<MediaItem>,
        startIndex: Int = 0,
        startPositionMs: Long = 0L,
        playWhenReady: Boolean = true
    ) {
        if (mediaItems.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, mediaItems.lastIndex)
        withPlayer { player ->
            player.setMediaItems(mediaItems, safeIndex, startPositionMs.coerceAtLeast(0L))
            player.prepare()
            player.playWhenReady = playWhenReady
            if (playWhenReady) {
                player.play()
            }
            _playbackState.update { it.copy(errorMessage = null) }
            syncPlayerState()
        }
    }

    /** Starts or resumes playback. Re-prepares the player if it is idle or ended. */
    fun play() {
        withPlayer { player ->
            if (player.playbackState == Player.STATE_IDLE) {
                player.prepare()
            } else if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0L)
            }
            player.play()
        }
    }

    /** Pauses active playback while preserving the current timeline position. */
    fun pause() {
        withPlayer { player ->
            player.pause()
        }
    }

    /** Toggles between playing and paused states. */
    fun togglePlayPause() {
        withPlayer { player ->
            if (player.isPlaying) {
                player.pause()
            } else {
                if (player.playbackState == Player.STATE_IDLE) {
                    player.prepare()
                } else if (player.playbackState == Player.STATE_ENDED) {
                    player.seekTo(0L)
                }
                player.play()
            }
        }
    }

    /** Seeks to an absolute timestamp in milliseconds, clamped to valid media bounds. */
    fun seekTo(positionMs: Long) {
        withPlayer { player ->
            val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L }
            val targetMs = if (duration != null) {
                positionMs.coerceIn(0L, duration)
            } else {
                positionMs.coerceAtLeast(0L)
            }
            player.seekTo(targetMs)
            _playbackState.update { it.copy(currentPositionMs = targetMs) }
        }
    }

    /** Seeks forward by [incrementMs] milliseconds (default 10 seconds). */
    fun seekForward(incrementMs: Long = DEFAULT_SEEK_INCREMENT_MS) {
        val player = activePlayer ?: return
        seekTo(player.currentPosition + incrementMs)
    }

    /** Seeks backward by [incrementMs] milliseconds (default 10 seconds). */
    fun seekBack(incrementMs: Long = DEFAULT_SEEK_INCREMENT_MS) {
        val player = activePlayer ?: return
        seekTo(player.currentPosition - incrementMs)
    }

    /** Skips to the next item in the active playlist if available. */
    fun skipToNext() {
        withPlayer { player ->
            if (player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
                player.play()
            }
        }
    }

    /** Restarts the current track if past 3 seconds, or skips to the previous item. */
    fun skipToPrevious() {
        withPlayer { player ->
            if (player.currentPosition > PREVIOUS_RESTART_THRESHOLD_MS) {
                player.seekTo(0L)
            } else if (player.hasPreviousMediaItem()) {
                player.seekToPreviousMediaItem()
                player.play()
            } else {
                player.seekTo(0L)
            }
        }
    }

    /** Stops playback and clears the buffering/playing state without releasing the session. */
    fun stop() {
        withPlayer { player ->
            player.stop()
            stopProgressUpdates()
            syncPlayerState()
        }
    }

    /** Adjusts playback speed (clamped between 0.5x and 2.0x). */
    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        withPlayer { player ->
            player.setPlaybackSpeed(clamped)
            syncPlayerState()
        }
    }

    /** Configures Media3 repeat mode ([Player.REPEAT_MODE_OFF], [Player.REPEAT_MODE_ONE], [Player.REPEAT_MODE_ALL]). */
    fun setRepeatMode(@Player.RepeatMode repeatMode: Int) {
        withPlayer { player ->
            player.repeatMode = repeatMode
            syncPlayerState()
        }
    }

    /** Enables or disables playlist shuffle mode. */
    fun setShuffleModeEnabled(enabled: Boolean) {
        withPlayer { player ->
            player.shuffleModeEnabled = enabled
            syncPlayerState()
        }
    }

    /** Returns the active Media3 [Player] instance (either [MediaController] or local [ExoPlayer]). */
    fun getPlayer(): Player? = activePlayer

    /**
     * Releases the [MediaController] connection (and any standalone local [MediaSession]/[ExoPlayer])
     * and stops all background coroutines.
     */
    fun release() {
        stopProgressUpdates()
        pendingAction = null
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null

        localExoPlayer?.removeListener(playerListener)
        localMediaSession?.release()
        localMediaSession = null
        localExoPlayer?.release()
        localExoPlayer = null

        _playbackState.update { it.copy(isConnected = false, isPlaying = false, isBuffering = false) }
        scope.cancel()
    }

    private fun withPlayer(action: (Player) -> Unit) {
        val player = activePlayer
        if (player != null) {
            action(player)
        } else {
            pendingAction = action
            if (controllerFuture == null) {
                connect()
            }
        }
    }

    private fun startProgressUpdates() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive) {
                syncPlayerState()
                delay(PROGRESS_POLL_INTERVAL_MS)
            }
        }
    }

    private fun stopProgressUpdates() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun syncPlayerState() {
        val player = activePlayer ?: return
        val metadata = player.mediaMetadata
        val rawDuration = player.duration
        val durationMs = if (rawDuration != C.TIME_UNSET && rawDuration > 0L) rawDuration else 0L
        val currentPos = player.currentPosition.coerceAtLeast(0L)
        val bufferedPos = player.bufferedPosition.coerceAtLeast(0L)

        _playbackState.update { current ->
            current.copy(
                isConnected = true,
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                playbackState = player.playbackState,
                currentPositionMs = currentPos,
                bufferedPositionMs = bufferedPos,
                durationMs = durationMs,
                currentMediaId = player.currentMediaItem?.mediaId,
                currentTitle = metadata.title?.toString(),
                currentArtist = metadata.artist?.toString(),
                currentAlbum = metadata.albumTitle?.toString(),
                currentArtworkUri = metadata.artworkUri,
                playbackSpeed = player.playbackParameters.speed,
                repeatMode = player.repeatMode,
                shuffleEnabled = player.shuffleModeEnabled,
                hasNext = player.hasNextMediaItem(),
                hasPrevious = player.hasPreviousMediaItem(),
                errorMessage = if (player.playerError != null) current.errorMessage else null
            )
        }
    }

    companion object {
        private const val TAG = "AudioPlayerManager"
        private const val DEFAULT_SEEK_INCREMENT_MS = 10_000L
        private const val PREVIOUS_RESTART_THRESHOLD_MS = 3_000L
        private const val PROGRESS_POLL_INTERVAL_MS = 250L

        /**
         * Builds a remote [MediaItem] with [MediaMetadata] suitable for lock-screen and
         * system notification rendering.
         */
        fun buildRemoteMediaItem(
            url: String,
            title: String? = null,
            artist: String? = null,
            album: String? = null,
            artworkUrl: String? = null,
            mediaId: String = url
        ): MediaItem {
            val metadata = MediaMetadata.Builder()
                .apply {
                    if (!title.isNullOrBlank()) setTitle(title)
                    if (!artist.isNullOrBlank()) setArtist(artist)
                    if (!album.isNullOrBlank()) setAlbumTitle(album)
                    if (!artworkUrl.isNullOrBlank()) setArtworkUri(Uri.parse(artworkUrl))
                }
                .build()

            return MediaItem.Builder()
                .setMediaId(mediaId)
                .setUri(Uri.parse(url))
                .setMediaMetadata(metadata)
                .build()
        }

        /**
         * Creates a Media3 [ExoPlayer] configured for uninterrupted background audio streaming
         * with cross-protocol HTTPS redirects, reliable browser headers, generous network timeouts,
         * music [AudioAttributes], audio focus, noisy-output pausing, and network wake lock.
         */
        @OptIn(UnstableApi::class)
        fun createBackgroundExoPlayer(context: Context): ExoPlayer {
            val appContext = context.applicationContext
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()

            val defaultHeaders = linkedMapOf(
                "Accept" to "*/*",
                "Accept-Language" to "en-US,en;q=0.9"
            )
            val httpDataSourceFactory = DefaultHttpDataSource.Factory()
                .setUserAgent(com.example.data.provider.ytmusic.InnerTubeClient.USER_AGENT)
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(8_000)
                .setReadTimeoutMs(20_000)
                .setDefaultRequestProperties(defaultHeaders)

            val dataSourceFactory = DefaultDataSource.Factory(appContext, httpDataSourceFactory)
            val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
            val loadControl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 10_000,
                    /* maxBufferMs = */ 40_000,
                    /* bufferForPlaybackMs = */ 400,
                    /* bufferForPlaybackAfterRebufferMs = */ 1_500
                )
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()

            val renderersFactory = object : DefaultRenderersFactory(appContext) {
                override fun buildAudioSink(
                    context: Context,
                    enableFloatOutput: Boolean,
                    enableAudioTrackPlaybackParams: Boolean
                ): AudioSink {
                    return DefaultAudioSink.Builder(context)
                        .setEnableFloatOutput(enableFloatOutput)
                        .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                        .setAudioProcessors(arrayOf(monoMixAudioProcessor))
                        .build()
                }
            }

            return ExoPlayer.Builder(appContext, renderersFactory)
                .setMediaSourceFactory(mediaSourceFactory)
                .setLoadControl(loadControl)
                .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
                .setHandleAudioBecomingNoisy(true)
                .setWakeMode(C.WAKE_MODE_NETWORK)
                .build()
        }

        @UnstableApi
        val monoMixAudioProcessor: MonoMixAudioProcessor = MonoMixAudioProcessor()

        @androidx.annotation.OptIn(UnstableApi::class)
        fun setMonoAudioEnabled(enabled: Boolean) {
            monoMixAudioProcessor.monoEnabled = enabled
        }

        /**
         * Connects a Media3 [ExoPlayer] (or [Player]) to a [MediaSession] with a launch
         * [PendingIntent] so tapping the media notification reopens [MainActivity].
         */
        fun createMediaSession(
            context: Context,
            player: Player,
            sessionId: String? = null,
            callback: MediaSession.Callback = object : MediaSession.Callback {}
        ): MediaSession {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val sessionActivityPendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            return MediaSession.Builder(context, player)
                .setSessionActivity(sessionActivityPendingIntent)
                .setCallback(callback)
                .apply {
                    if (!sessionId.isNullOrBlank()) setId(sessionId)
                }
                .build()
        }
    }
}
