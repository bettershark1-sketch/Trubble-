package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.model.EqualizerPreset
import com.example.data.model.LyricLine
import com.example.data.model.PlayerUiState
import com.example.data.model.RepeatMode
import com.example.data.model.SavedPlaybackState
import com.example.data.model.Track
import com.example.data.provider.ResolvedFullAudio
import com.example.data.provider.StreamCandidate
import com.example.data.provider.ytmusic.InnerTubeClient
import com.example.util.AppLogger
import com.example.widget.TrubblePlayerWidgetProvider
import com.google.common.util.concurrent.ListenableFuture
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Pure Media3 **ExoPlayer** Playback Controller (`TrubblePlaybackService`) for:
 * - **YouTube Music InnerTube + NewPipeExtractor** direct audio/HLS streams via
 *   `DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true)`
 * - Local device audio files and offline downloaded tracks.
 *
 * When a stream is unavailable, displays a clean non-crashing status message
 * while keeping Next/Previous/Queue controls active.
 */
class TrubblePlayerController(
    private val context: Context,
    private val onTrackStarted: (Track) -> Unit,
    private val onTrackCompleted: (Track) -> Unit = {},
    private val onTrackSkipped: (track: Track, playedMs: Long) -> Unit = { _, _ -> },
    private val onQueueEndedForAutoplay: (Track) -> Unit = {},
    private val onPersistPlaybackState: (SavedPlaybackState) -> Unit = {},
    private val onPlaybackStateBroadcast: (track: Track?, isPlaying: Boolean, positionMs: Long, durationMs: Long) -> Unit = { _, _, _, _ -> },
    private val onPlaybackNotice: (String) -> Unit = {},
    private val onPrefetchNextTracks: (List<Track>) -> Unit = {},
    private val onResolveFullAudio: suspend (
        track: Track,
        failedUrl: String?,
        forceRefresh: Boolean,
        startTier: Int,
        onPrimaryStreamReady: (ResolvedFullAudio) -> Unit,
        onBackupStreamsReady: (List<StreamCandidate>) -> Unit
    ) -> ResolvedFullAudio = { _, _, _, _, _, _ -> ResolvedFullAudio(null) }
) {
    companion object {
        private const val PREVIEW_UNAVAILABLE_MSG = "Preview unavailable for this track"
        internal val persistentPlaybackScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    }

    private val scope: CoroutineScope get() = persistentPlaybackScope
    private val activeRequestId = AtomicLong(0L)

    private val audioEffectsManager = TrubbleAudioEffectsManager()

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    // Isolated high-frequency position flow so 300ms progress ticks NEVER recompose full screens
    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var pendingExoPlay: Triple<Track, Int, Long>? = null
    private var activeQueue: MutableList<Track> = mutableListOf()
    private val autoplayTrackIds: MutableSet<String> = mutableSetOf()
    private var offlinePaths: Map<String, String> = emptyMap()
    private var crossfadeSec: Int = 2
    private var automixEnabled: Boolean = true
    private var gaplessEnabled: Boolean = true
    private var autoplayRadioEnabled: Boolean = true
    private var hasPendingRestoredResume: Boolean = false

    // Persisted AudioFX configuration re-applied automatically whenever audio starts or session changes
    private var configuredEqEnabled: Boolean = true
    private var configuredEqPreset: EqualizerPreset = EqualizerPreset.FLAT
    private var configuredCustomBands: List<Int> = List(5) { 0 }
    private var configuredBassBoost: Float = 0.25f
    private var configuredVirtualizer: Float = 0.0f
    private var configuredReverbMix: Float = 0.45f
    private var configuredNormalizationEnabled: Boolean = true
    private var configuredNormalizationLevel: String = "Normal"

    private var sleepTimerJob: Job? = null
    private var tickerJob: Job? = null
    private var resolveJob: Job? = null
    private var activeResolveTrackId: String? = null
    private var autoRetryOnCancelTrackId: String? = null
    private var bufferingWatchdogJob: Job? = null
    private var sleepFadeMultiplier: Float = 1f
    private var lastPeriodicPersistMs: Long = 0L
    private var lastWidgetPushMs: Long = 0L

    private val candidateStreamsByTrackId = ConcurrentHashMap<String, List<StreamCandidate>>()
    private val streamUrlIndexByTrackId = ConcurrentHashMap<String, Int>()
    private val lastTierErrorsByTrackId = ConcurrentHashMap<String, MutableList<String>>()
    private val ytReResolveAttemptsByTrackId = ConcurrentHashMap<String, Int>()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                bufferingWatchdogJob?.cancel()
                _state.value.currentTrack?.let { tr ->
                    lastTierErrorsByTrackId.remove(tr.id)
                    ytReResolveAttemptsByTrackId.remove(tr.id)
                    if (tr.providerTrackId.isNotBlank()) {
                        InnerTubeClient.recordFirstAudioFrame(tr.providerTrackId)
                    }
                }
                reapplyAudioEffects()
            } else {
                emitPersistSnapshot()
            }
            _state.update {
                it.copy(
                    isPlaying = isPlaying,
                    isBuffering = if (isPlaying || it.playbackError != null) false else it.isBuffering,
                    playbackError = if (isPlaying) null else it.playbackError,
                    playbackErrorDetail = if (isPlaying) null else it.playbackErrorDetail
                )
            }
            pushExternalPlaybackUpdate(force = true)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val controller = mediaController ?: return
            val dur = controller.duration.takeIf { it > 0 }
                ?: _state.value.currentTrack?.durationMs
                ?: 0L
            if (playbackState == Player.STATE_ENDED) {
                bufferingWatchdogJob?.cancel()
                handleCurrentTrackEnded()
                return
            }
            if (playbackState == Player.STATE_READY) {
                bufferingWatchdogJob?.cancel()
                reapplyAudioEffects()
            }
            if (playbackState == Player.STATE_IDLE) {
                bufferingWatchdogJob?.cancel()
            }
            val shouldSpin = playbackState == Player.STATE_BUFFERING && _state.value.playbackError == null
            _state.update {
                it.copy(
                    isBuffering = shouldSpin,
                    durationMs = dur,
                    isPlaying = controller.isPlaying,
                    playbackError = if (playbackState == Player.STATE_READY) null else it.playbackError,
                    playbackErrorDetail = if (playbackState == Player.STATE_READY) null else it.playbackErrorDetail
                )
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            bufferingWatchdogJob?.cancel()
            val currentTrack = _state.value.currentTrack ?: return
            val currentIdx = _state.value.currentIndex
            val httpCause = error.cause as? androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
            val httpInfo = if (httpCause != null) "HTTP ${httpCause.responseCode}" else error.errorCodeName
            val causeName = error.cause?.javaClass?.simpleName ?: error.errorCodeName
            val diagnosticCode = "$httpInfo ($causeName)"

            AppLogger.e(
                "TrubblePlayer",
                "ExoPlayer playback error for '${currentTrack.title}' [$diagnosticCode, url=${currentTrack.streamUrl}]: " +
                    "code=${error.errorCodeName}(${error.errorCode}), msg=${error.message}",
                error
            )

            val history = lastTierErrorsByTrackId.getOrPut(currentTrack.id) { mutableListOf() }
            history.add(httpInfo)

            val streamCandidates = candidateStreamsByTrackId[currentTrack.id].orEmpty()
            val nextStreamIdx = (streamUrlIndexByTrackId[currentTrack.id] ?: 0) + 1
            if (nextStreamIdx in streamCandidates.indices) {
                streamUrlIndexByTrackId[currentTrack.id] = nextStreamIdx
                val nextCandidate = streamCandidates[nextStreamIdx]
                val updated = currentTrack.copy(streamUrl = nextCandidate.url)
                if (currentIdx in activeQueue.indices) activeQueue[currentIdx] = updated
                val reqId = activeRequestId.get()
                persistentPlaybackScope.launch(Dispatchers.Main.immediate) {
                    if (reqId != activeRequestId.get()) return@launch
                    playWithExoPlayer(
                        track = updated,
                        index = currentIdx,
                        resumePosMs = _state.value.positionMs,
                        requestId = reqId,
                        candidate = nextCandidate
                    )
                }
                return
            }

            // Auto re-resolve expired / HTTP 403 / 410 YouTube Music streams and resume from the same position
            val httpCode = httpCause?.responseCode ?: 0
            val isRecoverableYtError = currentTrack.providerId == "ytmusic" && (
                httpCode == 403 ||
                    httpCode == 410 ||
                    httpCode == 404 ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE
                )
            val reResolveAttempts = ytReResolveAttemptsByTrackId[currentTrack.id] ?: 0
            if (isRecoverableYtError && reResolveAttempts < 2) {
                ytReResolveAttemptsByTrackId[currentTrack.id] = reResolveAttempts + 1
                val resumePos = (mediaController?.currentPosition?.takeIf { it > 0L } ?: _positionMs.value)
                    .coerceAtLeast(0L)
                AppLogger.w(
                    "TrubblePlayer",
                    "YouTube stream $httpInfo for '${currentTrack.title}' — force re-resolving at ${resumePos}ms " +
                        "(attempt ${reResolveAttempts + 1}/2)"
                )
                resolveAndStartTrack(
                    track = currentTrack,
                    index = currentIdx,
                    failedUrl = currentTrack.streamUrl,
                    forceRefresh = true,
                    resumePosMs = resumePos
                )
                return
            }

            val fullReason = sanitizeErrorDetail(history.distinct().joinToString(" · "))
                ?: sanitizeErrorDetail(diagnosticCode)
                ?: "Playback stream error"
            val errorHeadline = if (currentTrack.providerId == "ytmusic") {
                "Couldn't play YouTube Music stream"
            } else {
                PREVIEW_UNAVAILABLE_MSG
            }
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    playbackError = errorHeadline,
                    playbackErrorDetail = fullReason
                )
            }
            pushExternalPlaybackUpdate(force = true)
        }
    }

    init {
        TrubblePlaybackService.onAudioSessionChangedCallback = { sessionId ->
            scope.launch { reapplyAudioEffects(explicitSessionId = sessionId) }
        }
        TrubblePlaybackService.onSkipNextCallback = {
            scope.launch { nextTrack() }
        }
        TrubblePlaybackService.onSkipPreviousCallback = {
            scope.launch { previousTrack() }
        }
        TrubblePlaybackService.onResumeCallback = {
            handleExternalResume()
        }
        TrubblePlaybackService.onPlayStateSyncCallback = { isPlayingNow ->
            _state.update {
                it.copy(
                    isPlaying = isPlayingNow,
                    isBuffering = if (isPlayingNow) it.isBuffering else false
                )
            }
            pushExternalPlaybackUpdate(force = true)
        }
        TrubblePlayerWidgetProvider.onWidgetAction = { action ->
            scope.launch {
                when (action) {
                    TrubblePlayerWidgetProvider.WidgetAction.PLAY_PAUSE -> togglePlayPause()
                    TrubblePlayerWidgetProvider.WidgetAction.NEXT -> nextTrack()
                    TrubblePlayerWidgetProvider.WidgetAction.PREVIOUS -> previousTrack()
                }
            }
        }
        connectToService()
        startPositionTicker()
    }

    private fun pushExternalPlaybackUpdate(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastWidgetPushMs < 1_000L) return
        lastWidgetPushMs = now
        val st = _state.value
        val track = st.currentTrack
        val pos = _positionMs.value.coerceAtLeast(0L)
        val dur = st.durationMs.coerceAtLeast(track?.durationMs ?: 0L)
        TrubblePlayerWidgetProvider.updateAllWidgets(
            context = context,
            track = track,
            isPlaying = st.isPlaying,
            positionMs = pos,
            durationMs = dur
        )
        onPlaybackStateBroadcast(track, st.isPlaying, pos, dur)
    }

    private fun connectToService() {
        val token = SessionToken(
            context.applicationContext,
            ComponentName(context.applicationContext, TrubblePlaybackService::class.java)
        )
        val future = MediaController.Builder(context.applicationContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    applyCurrentPlaybackParameters()
                    reapplyAudioEffects()
                    pendingExoPlay?.let { (track, index, resumePosMs) ->
                        pendingExoPlay = null
                        if (_state.value.currentTrack?.id == track.id) {
                            playWithExoPlayer(track, index, resumePosMs, activeRequestId.get())
                        }
                    }
                } catch (e: Exception) {
                    AppLogger.e("TrubblePlayer", "MediaController connection error: ${e.message}", e)
                    pendingExoPlay = null
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            playbackError = "Couldn't connect to audio engine. Tap retry.",
                            playbackErrorDetail = "${e.javaClass.simpleName}: ${e.message}"
                        )
                    }
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun restoreSavedPlaybackState(saved: SavedPlaybackState) {
        if (_state.value.currentTrack != null) return
        activeQueue = saved.queue.toMutableList()
        val safeIdx = saved.currentIndex.coerceIn(0, activeQueue.lastIndex.coerceAtLeast(0))
        val target = activeQueue.getOrNull(safeIdx) ?: saved.currentTrack
        hasPendingRestoredResume = true
        val clampedPos = saved.positionMs.coerceIn(0L, saved.durationMs.coerceAtLeast(1L))
        _positionMs.value = clampedPos
        _state.update {
            it.copy(
                currentTrack = target,
                playingFromLabel = saved.playingFromLabel,
                queue = activeQueue.toList(),
                currentIndex = safeIdx,
                isPlaying = false,
                isBuffering = false,
                positionMs = clampedPos,
                durationMs = saved.durationMs.coerceAtLeast(target.durationMs),
                repeatMode = saved.repeatMode,
                shuffleEnabled = saved.shuffleEnabled,
                playbackError = null,
                playbackErrorDetail = null
            )
        }
        pushExternalPlaybackUpdate(force = true)
    }

    fun buildPlaybackSnapshot(): SavedPlaybackState? {
        val st = _state.value
        val track = st.currentTrack ?: return null
        val queueSnapshot = if (activeQueue.isNotEmpty()) activeQueue.toList() else listOf(track)
        val livePos = if (!hasPendingRestoredResume) {
            mediaController?.currentPosition?.takeIf { it >= 0L } ?: _positionMs.value
        } else {
            _positionMs.value
        }
        val dur = st.durationMs.coerceAtLeast(track.durationMs)
        return SavedPlaybackState(
            currentTrack = track,
            queue = queueSnapshot,
            currentIndex = st.currentIndex.coerceIn(0, queueSnapshot.lastIndex),
            playingFromLabel = st.playingFromLabel,
            positionMs = livePos.coerceIn(0L, dur.coerceAtLeast(1L)),
            durationMs = dur,
            repeatMode = st.repeatMode,
            shuffleEnabled = st.shuffleEnabled,
            savedAtMs = System.currentTimeMillis()
        )
    }

    private fun emitPersistSnapshot() {
        val snapshot = buildPlaybackSnapshot() ?: return
        lastPeriodicPersistMs = System.currentTimeMillis()
        onPersistPlaybackState(snapshot)
    }

    private fun maybePersistPeriodically() {
        if (!_state.value.isPlaying) return
        val now = System.currentTimeMillis()
        if (now - lastPeriodicPersistMs >= 5_000L) {
            emitPersistSnapshot()
        }
    }

    fun updateOfflinePaths(paths: Map<String, String>) {
        offlinePaths = paths
    }

    fun setCrossfadeSeconds(seconds: Int) {
        crossfadeSec = seconds.coerceIn(0, 12)
    }

    fun setAutomixEnabled(enabled: Boolean) {
        automixEnabled = enabled
    }

    fun setGaplessPlayback(enabled: Boolean) {
        gaplessEnabled = enabled
    }

    fun setAutoplayRadio(enabled: Boolean) {
        autoplayRadioEnabled = enabled
    }

    fun setAutoplayLoading(loading: Boolean) {
        _state.update { it.copy(isAutoplayLoading = loading) }
    }

    fun applyNormalizationAndMono(
        normalizationEnabled: Boolean,
        normalizationLevel: String,
        monoEnabled: Boolean
    ) {
        configuredNormalizationEnabled = normalizationEnabled
        configuredNormalizationLevel = normalizationLevel
        AudioPlayerManager.setMonoAudioEnabled(monoEnabled)
        reapplyAudioEffects()
    }

    fun setLyricsLoadingState(loading: Boolean, isSynced: Boolean? = null, error: String? = null) {
        _state.update {
            it.copy(
                isLoadingLyrics = loading,
                lyricsIsSynced = isSynced ?: it.lyricsIsSynced,
                lyricsError = error
            )
        }
    }

    fun updateCurrentTrackLyrics(trackId: String, lines: List<LyricLine>, isSynced: Boolean, sourceLabel: String) {
        val current = _state.value.currentTrack ?: return
        if (current.id != trackId) return
        val updated = current.copy(lyrics = lines, lyricsSource = sourceLabel)
        val idx = _state.value.currentIndex
        if (idx in activeQueue.indices) {
            activeQueue[idx] = updated
        }
        _state.update {
            it.copy(
                currentTrack = updated,
                queue = activeQueue.toList(),
                isLoadingLyrics = false,
                lyricsIsSynced = isSynced,
                lyricsError = if (lines.isEmpty()) "Lyrics not available for this track" else null
            )
        }
    }

    fun playTrack(
        track: Track,
        contextQueue: List<Track> = listOf(track),
        playingFrom: String = "Trubble"
    ) {
        val list = if (contextQueue.any { it.id == track.id }) contextQueue else listOf(track) + contextQueue
        val startIndex = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        playQueue(list, startIndex, shuffle = false, playingFrom = playingFrom)
    }

    fun playQueue(
        tracks: List<Track>,
        startIndex: Int = 0,
        shuffle: Boolean = false,
        playingFrom: String = "Trubble",
        initialAutoplayIds: Set<String> = emptySet()
    ) {
        if (tracks.isEmpty()) return
        val ordered = if (shuffle) tracks.shuffled() else tracks
        val safeIdx = startIndex.coerceIn(0, ordered.lastIndex)
        activeQueue = ordered.toMutableList()
        autoplayTrackIds.clear()
        autoplayTrackIds.addAll(initialAutoplayIds)
        val target = ordered[safeIdx]
        hasPendingRestoredResume = false
        lastTierErrorsByTrackId.remove(target.id)
        ytReResolveAttemptsByTrackId.remove(target.id)
        streamUrlIndexByTrackId[target.id] = 0

        _state.update {
            it.copy(
                currentTrack = target,
                playingFromLabel = playingFrom,
                queue = activeQueue.toList(),
                autoplayTrackIds = autoplayTrackIds.toSet(),
                currentIndex = safeIdx,
                shuffleEnabled = shuffle,
                durationMs = target.durationMs,
                positionMs = 0L,
                isBuffering = true,
                isPlaying = false,
                isVideoMode = false,
                playbackSpeed = 1.0f,
                playbackPitch = 1.0f,
                slowedReverbEnabled = false,
                lyricsIsSynced = false,
                lyricsError = null,
                playbackError = null,
                playbackErrorDetail = null
            )
        }
        if (target.providerTrackId.isNotBlank()) {
            InnerTubeClient.recordTap(target.providerTrackId)
        }
        emitPersistSnapshot()
        pushExternalPlaybackUpdate(force = true)
        onTrackStarted(target)
        startTrackAtIndex(safeIdx)
        val upcoming = activeQueue.drop(safeIdx + 1).take(2).filter { it.providerTrackId.isNotBlank() }
        if (upcoming.isNotEmpty()) {
            onPrefetchNextTracks(upcoming)
        }
    }

    private fun stopPlaybackBackend() {
        pendingExoPlay = null
        bufferingWatchdogJob?.cancel()
        mediaController?.let { controller ->
            controller.stop()
            controller.clearMediaItems()
            controller.setPlaybackParameters(PlaybackParameters(1.0f, 1.0f))
        }
    }

    private fun startTrackAtIndex(index: Int, resumePosMs: Long = 0L) {
        val track = activeQueue.getOrNull(index) ?: return
        if (resolveJob?.isActive == true && activeResolveTrackId == track.id && track.providerId == "ytmusic") {
            return
        }
        val requestId = activeRequestId.incrementAndGet()
        resolveJob?.cancel()
        activeResolveTrackId = null
        autoRetryOnCancelTrackId = null
        hasPendingRestoredResume = false
        sleepFadeMultiplier = 1f
        _positionMs.value = resumePosMs.coerceAtLeast(0L)
        _state.update {
            it.copy(
                playbackSpeed = 1.0f,
                playbackPitch = 1.0f,
                slowedReverbEnabled = false,
                positionMs = resumePosMs.coerceAtLeast(0L),
                playbackError = null,
                playbackErrorDetail = null
            )
        }
        stopPlaybackBackend()

        // 1) Offline downloaded file, local device audio, or raw resource -> play immediately via ExoPlayer
        val offlineFile = offlinePaths[track.id]?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
        if (offlineFile != null || track.isLocalFile || track.rawAudioRes != null) {
            playWithExoPlayer(track, index, resumePosMs, requestId)
            return
        }

        // 2) YouTube Music tracks always resolve through InnerTubeClient (returns cached fresh URL + headers immediately)
        if (track.providerId == "ytmusic") {
            resolveAndStartTrack(
                track = track,
                index = index,
                failedUrl = null,
                forceRefresh = false,
                resumePosMs = resumePosMs
            )
            return
        }

        // 3) Direct stream URL already on track -> play immediately via ExoPlayer
        val directPreview = track.streamUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
        }
        if (directPreview != null) {
            val candidate = StreamCandidate(
                url = normalizeRemoteStreamUrl(directPreview),
                userAgent = InnerTubeClient.USER_AGENT,
                sourceLabel = track.providerId.ifBlank { "ytmusic" },
                tierIndex = 0
            )
            candidateStreamsByTrackId[track.id] = listOf(candidate)
            streamUrlIndexByTrackId[track.id] = 0
            playWithExoPlayer(track, index, resumePosMs, requestId, candidate)
            return
        }

        // 4) Resolve YouTube Music stream via InnerTube / NewPipeExtractor
        resolveAndStartTrack(
            track = track,
            index = index,
            failedUrl = null,
            forceRefresh = false,
            resumePosMs = resumePosMs
        )
    }

    private fun resolveAndStartTrack(
        track: Track,
        index: Int,
        failedUrl: String?,
        forceRefresh: Boolean,
        resumePosMs: Long,
        startTier: Int = 0
    ) {
        if (!forceRefresh && resolveJob?.isActive == true && activeResolveTrackId == track.id) {
            return
        }
        val requestId = activeRequestId.incrementAndGet()
        resolveJob?.cancel()
        activeResolveTrackId = track.id
        stopPlaybackBackend()

        _state.update {
            it.copy(
                isBuffering = true,
                isPlaying = false,
                playbackError = null,
                playbackErrorDetail = null
            )
        }

        val startedPlayback = AtomicBoolean(false)
        if (track.providerTrackId.isNotBlank()) {
            InnerTubeClient.recordResolveStart(track.providerTrackId)
        }

        resolveJob = persistentPlaybackScope.launch(Dispatchers.Main.immediate) {
            val resolved = try {
                onResolveFullAudio(
                    track,
                    failedUrl,
                    forceRefresh,
                    startTier,
                    { primaryResolved ->
                        persistentPlaybackScope.launch(Dispatchers.Main.immediate) {
                            if (requestId != activeRequestId.get()) return@launch
                            if (_state.value.currentTrack?.id != track.id) return@launch
                            val candidates = extractCandidatesFromResolved(primaryResolved)
                            val firstCandidate = candidates.firstOrNull() ?: return@launch

                            if (startedPlayback.compareAndSet(false, true)) {
                                candidateStreamsByTrackId[track.id] = candidates
                                streamUrlIndexByTrackId[track.id] = 0
                                val updated = track.copy(streamUrl = firstCandidate.url)
                                if (index in activeQueue.indices) activeQueue[index] = updated
                                _state.update { it.copy(currentTrack = updated, queue = activeQueue.toList()) }
                                emitPersistSnapshot()
                                playWithExoPlayer(updated, index, resumePosMs, requestId, firstCandidate)
                            }
                        }
                    },
                    { backupCandidates ->
                        persistentPlaybackScope.launch(Dispatchers.Main.immediate) {
                            if (requestId != activeRequestId.get()) return@launch
                            if (_state.value.currentTrack?.id != track.id) return@launch
                            val validBackup = backupCandidates
                                .filter { it.url.startsWith("https://", ignoreCase = true) || it.url.startsWith("http://", ignoreCase = true) }
                                .distinctBy { it.url }
                            if (validBackup.isNotEmpty()) {
                                val existing = candidateStreamsByTrackId[track.id].orEmpty()
                                candidateStreamsByTrackId[track.id] = (existing + validBackup).distinctBy { it.url }
                            }
                        }
                    }
                )
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    ResolvedFullAudio(null, diagnosticDetail = "Stream resolution timed out")
                } else {
                    if (activeResolveTrackId == track.id) activeResolveTrackId = null
                    // If unexpectedly cancelled while this track is still current, retry once automatically.
                    if (requestId == activeRequestId.get() &&
                        _state.value.currentTrack?.id == track.id &&
                        autoRetryOnCancelTrackId != track.id
                    ) {
                        autoRetryOnCancelTrackId = track.id
                        persistentPlaybackScope.launch(Dispatchers.Main.immediate) {
                            if (_state.value.currentTrack?.id == track.id && !startedPlayback.get()) {
                                resolveAndStartTrack(track, index, failedUrl, forceRefresh = false, resumePosMs = resumePosMs, startTier = startTier)
                            }
                        }
                    }
                    throw e
                }
            } catch (e: Exception) {
                AppLogger.e("TrubblePlayer", "Stream resolve failed for '${track.title}': ${e.message}", e)
                ResolvedFullAudio(
                    directAudioUrl = null,
                    diagnosticDetail = sanitizeErrorDetail("${e.javaClass.simpleName}: ${e.message}")
                )
            } finally {
                if (activeResolveTrackId == track.id) activeResolveTrackId = null
            }

            if (requestId != activeRequestId.get()) return@launch
            if (_state.value.currentTrack?.id != track.id) return@launch

            val allCandidates = extractCandidatesFromResolved(resolved)
            if (startedPlayback.get()) {
                if (allCandidates.isNotEmpty()) {
                    val existing = candidateStreamsByTrackId[track.id].orEmpty()
                    candidateStreamsByTrackId[track.id] = (existing + allCandidates).distinctBy { it.url }
                }
                return@launch
            }

            val firstCandidate = allCandidates.firstOrNull()
            if (firstCandidate != null) {
                candidateStreamsByTrackId[track.id] = allCandidates
                streamUrlIndexByTrackId[track.id] = 0
                val updated = track.copy(streamUrl = firstCandidate.url)
                if (index in activeQueue.indices) activeQueue[index] = updated
                _state.update { it.copy(currentTrack = updated, queue = activeQueue.toList()) }
                emitPersistSnapshot()
                if (startedPlayback.compareAndSet(false, true)) {
                    playWithExoPlayer(updated, index, resumePosMs, requestId, firstCandidate)
                }
            } else {
                candidateStreamsByTrackId.remove(track.id)
                streamUrlIndexByTrackId.remove(track.id)
                val isYt = track.providerId == "ytmusic"
                val detail = sanitizeErrorDetail(resolved.diagnosticDetail)
                val botBlocked = isYt && (
                    InnerTubeClient.botBlockDetected.value ||
                        detail?.contains("LOGIN_REQUIRED", ignoreCase = true) == true ||
                        detail?.contains("not a bot", ignoreCase = true) == true
                    )
                val headline = when {
                    botBlocked -> "Sign in / bot check (IP blocked)"
                    isYt -> "No playable YouTube stream found"
                    else -> PREVIEW_UNAVAILABLE_MSG
                }
                val toastMsg = if (isYt && !detail.isNullOrBlank()) {
                    "$headline — ${detail.take(120)}"
                } else {
                    headline
                }
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        playbackError = headline,
                        playbackErrorDetail = detail
                    )
                }
                onPlaybackNotice(toastMsg)
                pushExternalPlaybackUpdate(force = true)
            }
        }
    }

    private fun extractCandidatesFromResolved(resolved: ResolvedFullAudio): List<StreamCandidate> {
        if (resolved.streamCandidates.isNotEmpty()) {
            return resolved.streamCandidates
                .filter {
                    it.url.startsWith("https://", ignoreCase = true) || it.url.startsWith("http://", ignoreCase = true)
                }
                .distinctBy { it.url }
        }
        val urls = (resolved.directAudioUrls + listOfNotNull(resolved.directAudioUrl))
            .map { normalizeRemoteStreamUrl(it) }
            .filter {
                it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
            }
            .distinct()
        return urls.map { url ->
            StreamCandidate(
                url = url,
                userAgent = InnerTubeClient.USER_AGENT,
                sourceLabel = resolved.sourceLabel.ifBlank { "ytmusic" },
                tierIndex = resolved.resolvedTier
            )
        }
    }

    private fun sanitizeErrorDetail(raw: String?): String? {
        val text = raw?.trim().orEmpty()
        if (text.isBlank()) return null
        if (text.contains("JobCancellationException", ignoreCase = true) ||
            text.contains("StandaloneCoroutine", ignoreCase = true) ||
            text.contains("was cancelled", ignoreCase = true)
        ) {
            return null
        }
        return text
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    private fun playWithExoPlayer(
        track: Track,
        index: Int,
        resumePosMs: Long,
        requestId: Long,
        candidate: StreamCandidate? = null
    ) {
        if (requestId != activeRequestId.get()) return
        val controller: Player? = mediaController ?: TrubblePlaybackService.activeExoPlayer
        val item = buildMediaItem(track)
        if (controller == null) {
            if (item != null) {
                pendingExoPlay = Triple(track, index, resumePosMs)
                return
            }
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    playbackError = PREVIEW_UNAVAILABLE_MSG,
                    playbackErrorDetail = "Audio service not connected"
                )
            }
            return
        }
        if (item == null) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    playbackError = PREVIEW_UNAVAILABLE_MSG,
                    playbackErrorDetail = null
                )
            }
            return
        }

        val offlineFile = offlinePaths[track.id]?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
        val isRemoteHttp = offlineFile == null &&
            !track.isLocalFile &&
            track.rawAudioRes == null &&
            !track.streamUrl.isNullOrBlank() &&
            track.streamUrl.startsWith("http", ignoreCase = true)

        val exoPlayer = TrubblePlaybackService.activeExoPlayer
        if (isRemoteHttp && exoPlayer != null) {
            val defaultUa = InnerTubeClient.USER_AGENT
            val activeCandidate = candidate
                ?: candidateStreamsByTrackId[track.id]?.getOrNull(streamUrlIndexByTrackId[track.id] ?: 0)
                ?: StreamCandidate(
                    url = normalizeRemoteStreamUrl(track.streamUrl),
                    userAgent = defaultUa,
                    sourceLabel = track.providerId
                )

            val mergedHeaders = activeCandidate.headers
                .filterKeys { !it.equals("User-Agent", ignoreCase = true) }
            val resolvedUa = activeCandidate.userAgent.ifBlank { defaultUa }

            if (track.providerId == "ytmusic") {
                val lowerUrl = activeCandidate.url.lowercase()
                if (lowerUrl.contains("youtube.com/watch") || lowerUrl.contains("youtu.be/")) {
                    Log.e(
                        InnerTubeClient.DEBUG_TAG,
                        "[ExoPlayer] ABORTED: received page URL instead of audio stream URL: ${activeCandidate.url}"
                    )
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            playbackError = "Invalid YouTube stream URL",
                            playbackErrorDetail = "Received watch page URL instead of direct audio stream"
                        )
                    }
                    return
                }
                val host = runCatching { Uri.parse(activeCandidate.url).host }.getOrNull().orEmpty()
                val itag = runCatching { Uri.parse(activeCandidate.url).getQueryParameter("itag") }.getOrNull()
                Log.d(
                    InnerTubeClient.DEBUG_TAG,
                    "[ExoPlayer] Playing ${activeCandidate.sourceLabel} host=$host itag=${itag ?: "hls"} " +
                        "isHls=${activeCandidate.isHls} ua=${resolvedUa.take(40)} headers=${mergedHeaders.keys}"
                )
            }

            val httpDataSourceFactory = DefaultHttpDataSource.Factory()
                .setUserAgent(resolvedUa)
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(10_000)
                .setReadTimeoutMs(25_000)
                .apply {
                    if (mergedHeaders.isNotEmpty()) {
                        setDefaultRequestProperties(mergedHeaders)
                    }
                }
            val isHlsStream = activeCandidate.isHls ||
                activeCandidate.url.contains(".m3u8", ignoreCase = true) ||
                activeCandidate.url.contains("hls_variant", ignoreCase = true)
            val mediaSource = if (isHlsStream) {
                HlsMediaSource.Factory(httpDataSourceFactory).createMediaSource(item)
            } else {
                ProgressiveMediaSource.Factory(httpDataSourceFactory).createMediaSource(item)
            }

            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            exoPlayer.volume = if (crossfadeSec > 0 && resumePosMs == 0L) 0.35f else 1f
            applyCurrentPlaybackParameters()
            exoPlayer.setMediaSource(mediaSource, resumePosMs.coerceAtLeast(0L))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            exoPlayer.play()
        } else {
            if (isRemoteHttp && track.providerId == "ytmusic") {
                Log.e(
                    InnerTubeClient.DEBUG_TAG,
                    "[ExoPlayer] WARNING: activeExoPlayer was null; MediaController fallback cannot attach YouTube headers/UA!"
                )
            }
            controller.stop()
            controller.clearMediaItems()
            controller.volume = if (crossfadeSec > 0 && resumePosMs == 0L) 0.35f else 1f
            applyCurrentPlaybackParameters()
            controller.setMediaItem(item, resumePosMs.coerceAtLeast(0L))
            controller.prepare()
            controller.playWhenReady = true
            controller.play()
        }
        reapplyAudioEffects()

        _state.update {
            it.copy(
                currentTrack = track,
                currentIndex = index,
                durationMs = track.durationMs,
                positionMs = resumePosMs.coerceAtLeast(0L),
                isBuffering = true,
                playbackError = null,
                playbackErrorDetail = null
            )
        }

        bufferingWatchdogJob?.cancel()
        bufferingWatchdogJob = persistentPlaybackScope.launch {
            delay(14_000L)
            if (requestId != activeRequestId.get()) return@launch
            val st = _state.value
            if (st.currentTrack?.id == track.id && st.isBuffering && !st.isPlaying) {
                AppLogger.w("TrubblePlayer", "Buffering timeout (14s) for '${track.title}'")
                mediaController?.stop()
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        playbackError = PREVIEW_UNAVAILABLE_MSG,
                        playbackErrorDetail = "Stream buffer timeout (14s)"
                    )
                }
                pushExternalPlaybackUpdate(force = true)
            }
        }
    }

    private fun handleCurrentTrackEnded() {
        val st = _state.value
        if (st.sleepTimerEndOfTrack) {
            sleepFadeMultiplier = 1f
            mediaController?.volume = 1f
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    sleepTimerEndOfTrack = false,
                    sleepTimerRemainingMs = 0L
                )
            }
            emitPersistSnapshot()
            return
        }

        st.currentTrack?.let { onTrackCompleted(it) }
        when (st.repeatMode) {
            RepeatMode.ONE -> {
                startTrackAtIndex(st.currentIndex, resumePosMs = 0L)
            }
            RepeatMode.ALL -> {
                val nextIdx = if (activeQueue.isEmpty()) 0 else (st.currentIndex + 1) % activeQueue.size
                jumpToIndex(nextIdx)
            }
            RepeatMode.OFF -> {
                if (st.currentIndex + 1 < activeQueue.size) {
                    jumpToIndex(st.currentIndex + 1)
                } else if (autoplayRadioEnabled && st.currentTrack != null) {
                    onQueueEndedForAutoplay(st.currentTrack)
                } else {
                    _state.update { it.copy(isPlaying = false, isBuffering = false) }
                    emitPersistSnapshot()
                }
            }
        }
    }

    private fun jumpToIndex(index: Int) {
        val target = activeQueue.getOrNull(index) ?: return
        hasPendingRestoredResume = false
        lastTierErrorsByTrackId.remove(target.id)
        ytReResolveAttemptsByTrackId.remove(target.id)
        streamUrlIndexByTrackId[target.id] = 0
        _positionMs.value = 0L
        _state.update {
            it.copy(
                currentTrack = target,
                currentIndex = index,
                durationMs = target.durationMs,
                positionMs = 0L,
                isBuffering = true,
                isPlaying = false,
                playbackSpeed = 1.0f,
                playbackPitch = 1.0f,
                slowedReverbEnabled = false,
                lyricsIsSynced = false,
                lyricsError = null,
                playbackError = null,
                playbackErrorDetail = null
            )
        }
        emitPersistSnapshot()
        onTrackStarted(target)
        startTrackAtIndex(index)
    }

    fun addToQueue(track: Track) {
        if (activeQueue.isEmpty()) {
            playTrack(track)
            return
        }
        // User-added tracks ALWAYS stay BEFORE any upcoming autoplay tracks
        autoplayTrackIds.remove(track.id)
        val curIdx = _state.value.currentIndex.coerceAtLeast(0)
        val firstAutoplayAfterCurrent = ((curIdx + 1) until activeQueue.size)
            .firstOrNull { activeQueue[it].id in autoplayTrackIds }
        val insertIdx = firstAutoplayAfterCurrent ?: activeQueue.size
        activeQueue.add(insertIdx, track)
        _state.update {
            it.copy(
                queue = activeQueue.toList(),
                autoplayTrackIds = autoplayTrackIds.toSet()
            )
        }
        emitPersistSnapshot()
    }

    fun appendTracksToQueue(tracks: List<Track>, playingFromLabelOverride: String? = null) {
        if (tracks.isEmpty()) return
        if (activeQueue.isEmpty()) {
            playQueue(tracks, startIndex = 0, shuffle = false, playingFrom = playingFromLabelOverride ?: "Up Next")
            return
        }
        val existingIds = activeQueue.map { it.id }.toHashSet()
        val existingKeys = activeQueue.map { "${it.title.lowercase().trim()}|${it.artistName.lowercase().trim()}" }.toHashSet()
        val fresh = tracks.filter { tr ->
            val key = "${tr.title.lowercase().trim()}|${tr.artistName.lowercase().trim()}"
            tr.id !in existingIds && key !in existingKeys
        }
        if (fresh.isEmpty()) return
        activeQueue.addAll(fresh)
        _state.update { st ->
            st.copy(
                queue = activeQueue.toList(),
                autoplayTrackIds = autoplayTrackIds.toSet(),
                playingFromLabel = playingFromLabelOverride ?: st.playingFromLabel
            )
        }
        emitPersistSnapshot()
    }

    fun appendAutoplayTracks(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val existingIds = activeQueue.map { it.id }.toHashSet()
        val existingKeys = activeQueue.map { "${it.title.lowercase().trim()}|${it.artistName.lowercase().trim()}" }.toHashSet()
        val fresh = tracks.filter { tr ->
            val key = "${tr.title.lowercase().trim()}|${tr.artistName.lowercase().trim()}"
            tr.id !in existingIds && key !in existingKeys
        }
        if (fresh.isEmpty()) return
        activeQueue.addAll(fresh)
        fresh.forEach { autoplayTrackIds.add(it.id) }
        _state.update { st ->
            st.copy(
                queue = activeQueue.toList(),
                autoplayTrackIds = autoplayTrackIds.toSet(),
                isAutoplayLoading = false
            )
        }
        emitPersistSnapshot()
    }

    fun stopAutoplay() {
        val cur = _state.value.currentIndex
        val removedIds = mutableSetOf<String>()
        for (i in activeQueue.lastIndex downTo (cur + 1).coerceAtLeast(0)) {
            if (activeQueue[i].id in autoplayTrackIds) {
                removedIds.add(activeQueue[i].id)
                activeQueue.removeAt(i)
            }
        }
        autoplayTrackIds.removeAll(removedIds)
        _state.update {
            it.copy(
                queue = activeQueue.toList(),
                autoplayTrackIds = autoplayTrackIds.toSet(),
                isAutoplayLoading = false
            )
        }
        emitPersistSnapshot()
    }

    fun playNext(track: Track) {
        if (activeQueue.isEmpty()) {
            playTrack(track)
            return
        }
        autoplayTrackIds.remove(track.id)
        val insertIdx = (_state.value.currentIndex + 1).coerceIn(0, activeQueue.size)
        activeQueue.add(insertIdx, track)
        _state.update {
            it.copy(
                queue = activeQueue.toList(),
                autoplayTrackIds = autoplayTrackIds.toSet()
            )
        }
        emitPersistSnapshot()
    }

    fun removeFromQueue(index: Int) {
        if (index !in activeQueue.indices || activeQueue.size <= 1) return
        val cur = _state.value.currentIndex
        if (index == cur) return
        val removed = activeQueue.removeAt(index)
        if (activeQueue.none { it.id == removed.id }) {
            autoplayTrackIds.remove(removed.id)
        }
        val newCur = if (index < cur) (cur - 1).coerceAtLeast(0) else cur
        _state.update {
            it.copy(
                queue = activeQueue.toList(),
                autoplayTrackIds = autoplayTrackIds.toSet(),
                currentIndex = newCur
            )
        }
        emitPersistSnapshot()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        if (fromIndex !in activeQueue.indices || toIndex !in activeQueue.indices || fromIndex == toIndex) return
        val curTrackId = _state.value.currentTrack?.id
        val item = activeQueue.removeAt(fromIndex)
        activeQueue.add(toIndex, item)
        val newCur = activeQueue.indexOfFirst { it.id == curTrackId }.coerceAtLeast(0)
        // If user moves an autoplay item before another user item, promote it out of autoplay section
        val firstAutoplayAfterCur = ((newCur + 1) until activeQueue.size)
            .firstOrNull { activeQueue[it].id in autoplayTrackIds }
        if (firstAutoplayAfterCur != null && toIndex < firstAutoplayAfterCur) {
            autoplayTrackIds.remove(item.id)
        }
        _state.update {
            it.copy(
                queue = activeQueue.toList(),
                autoplayTrackIds = autoplayTrackIds.toSet(),
                currentIndex = newCur
            )
        }
        emitPersistSnapshot()
    }

    fun skipToQueueIndex(index: Int) {
        if (index !in activeQueue.indices) return
        val outgoing = _state.value.currentTrack
        val playedMs = _positionMs.value
        if (outgoing != null && index != _state.value.currentIndex) {
            onTrackSkipped(outgoing, playedMs)
        }
        jumpToIndex(index)
    }

    fun togglePlayPause() {
        val st = _state.value
        val currentTrack = st.currentTrack ?: return

        if (!st.playbackError.isNullOrBlank()) {
            retryPlayback()
            return
        }

        if (hasPendingRestoredResume) {
            val savedPos = _positionMs.value.coerceAtLeast(0L)
            val idx = st.currentIndex.coerceIn(0, activeQueue.lastIndex.coerceAtLeast(0))
            hasPendingRestoredResume = false
            onTrackStarted(currentTrack)
            startTrackAtIndex(idx, resumePosMs = savedPos)
            return
        }

        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
            emitPersistSnapshot()
        } else {
            if (controller.mediaItemCount == 0) {
                val idx = st.currentIndex.coerceIn(0, activeQueue.lastIndex.coerceAtLeast(0))
                startTrackAtIndex(idx, resumePosMs = _positionMs.value)
                return
            }
            if (controller.playbackState == Player.STATE_IDLE || controller.playbackState == Player.STATE_ENDED) {
                controller.prepare()
            }
            sleepFadeMultiplier = 1f
            controller.volume = 1f
            controller.play()
            reapplyAudioEffects()
        }
    }

    fun pausePlayback() {
        mediaController?.pause()
        _state.update { it.copy(isPlaying = false, isBuffering = false) }
        emitPersistSnapshot()
    }

    private fun handleExternalResume(): Boolean {
        val st = _state.value
        val currentTrack = st.currentTrack ?: return false
        if (hasPendingRestoredResume) {
            val savedPos = _positionMs.value.coerceAtLeast(0L)
            val idx = st.currentIndex.coerceIn(0, activeQueue.lastIndex.coerceAtLeast(0))
            hasPendingRestoredResume = false
            scope.launch {
                onTrackStarted(currentTrack)
                startTrackAtIndex(idx, resumePosMs = savedPos)
            }
            return true
        }
        val exo = TrubblePlaybackService.activeExoPlayer
        if (exo != null && exo.mediaItemCount == 0) {
            val idx = st.currentIndex.coerceIn(0, activeQueue.lastIndex.coerceAtLeast(0))
            scope.launch { startTrackAtIndex(idx, resumePosMs = _positionMs.value) }
            return true
        }
        return false
    }

    fun nextTrack() {
        val outgoing = _state.value.currentTrack
        val playedMs = _positionMs.value
        if (outgoing != null) {
            onTrackSkipped(outgoing, playedMs)
        }
        if (activeQueue.isEmpty()) {
            if (autoplayRadioEnabled && outgoing != null) {
                onQueueEndedForAutoplay(outgoing)
            }
            return
        }
        val cur = _state.value.currentIndex
        if (_state.value.shuffleEnabled && activeQueue.size > 1) {
            val nextIdx = activeQueue.indices.filter { it != cur }.random()
            jumpToIndex(nextIdx)
        } else if (cur + 1 < activeQueue.size) {
            jumpToIndex(cur + 1)
        } else if (autoplayRadioEnabled && outgoing != null) {
            onQueueEndedForAutoplay(outgoing)
        } else {
            jumpToIndex(0)
        }
    }

    fun previousTrack() {
        if (activeQueue.isEmpty()) return
        if (_positionMs.value > 3000L) {
            seekTo(0L)
            return
        }
        val cur = _state.value.currentIndex
        val prevIdx = if (cur - 1 >= 0) cur - 1 else activeQueue.lastIndex
        jumpToIndex(prevIdx)
    }

    fun seekTo(positionMs: Long) {
        val maxDur = _state.value.durationMs.coerceAtLeast(1L)
        val safe = positionMs.coerceIn(0L, maxDur)
        _positionMs.value = safe
        if (hasPendingRestoredResume) {
            _state.update { it.copy(positionMs = safe) }
            emitPersistSnapshot()
            return
        }
        mediaController?.seekTo(safe)
        emitPersistSnapshot()
        pushExternalPlaybackUpdate(force = true)
    }

    fun seekRelative(deltaMs: Long) {
        seekTo(_positionMs.value + deltaMs)
    }

    fun toggleShuffle() {
        val next = !_state.value.shuffleEnabled
        _state.update { it.copy(shuffleEnabled = next) }
        emitPersistSnapshot()
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _state.update { it.copy(repeatMode = next) }
        emitPersistSnapshot()
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _state.update {
            it.copy(
                playbackSpeed = clamped,
                slowedReverbEnabled = if (clamped == 1.0f && it.playbackPitch == 1.0f) false else it.slowedReverbEnabled
            )
        }
        applyCurrentPlaybackParameters()
        reapplyAudioEffects()
    }

    fun setPlaybackPitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.75f, 1.25f)
        _state.update {
            it.copy(
                playbackPitch = clamped,
                slowedReverbEnabled = if (clamped == 1.0f && it.playbackSpeed == 1.0f) false else it.slowedReverbEnabled
            )
        }
        applyCurrentPlaybackParameters()
        reapplyAudioEffects()
    }

    fun setSlowedReverbForCurrentTrack(enabled: Boolean) {
        val targetSpeed = if (enabled) 0.85f else 1.0f
        val targetPitch = if (enabled) 0.88f else 1.0f
        _state.update {
            it.copy(
                slowedReverbEnabled = enabled,
                playbackSpeed = targetSpeed,
                playbackPitch = targetPitch
            )
        }
        applyCurrentPlaybackParameters()
        reapplyAudioEffects()
    }

    fun resetSpeedAndPitch() {
        _state.update {
            it.copy(
                playbackSpeed = 1.0f,
                playbackPitch = 1.0f,
                slowedReverbEnabled = false
            )
        }
        applyCurrentPlaybackParameters()
        reapplyAudioEffects()
    }

    fun applySpatialAndBassFx(
        reverbMix: Float,
        bassBoost: Float,
        virtualizer: Float = configuredVirtualizer
    ) {
        configuredReverbMix = reverbMix.coerceIn(0f, 1f)
        configuredBassBoost = bassBoost.coerceIn(0f, 1f)
        configuredVirtualizer = virtualizer.coerceIn(0f, 1f)
        _state.update {
            it.copy(
                reverbMix = configuredReverbMix,
                bassBoostLevel = configuredBassBoost,
                virtualizerLevel = configuredVirtualizer
            )
        }
        reapplyAudioEffects()
    }

    fun applyEqualizerSettings(
        eqEnabled: Boolean,
        preset: EqualizerPreset,
        customBands: List<Int>,
        bassBoost: Float,
        virtualizer: Float
    ) {
        configuredEqEnabled = eqEnabled
        configuredEqPreset = preset
        configuredCustomBands = if (customBands.size == 5) customBands else List(5) { 0 }
        configuredBassBoost = bassBoost.coerceIn(0f, 1f)
        configuredVirtualizer = virtualizer.coerceIn(0f, 1f)
        _state.update {
            it.copy(
                eqEnabled = eqEnabled,
                bassBoostLevel = configuredBassBoost,
                virtualizerLevel = configuredVirtualizer
            )
        }
        reapplyAudioEffects()
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    private fun reapplyAudioEffects(explicitSessionId: Int? = null) {
        val sessionId = explicitSessionId ?: (TrubblePlaybackService.activeExoPlayer?.audioSessionId ?: 0)
        if (sessionId <= 0) return
        val st = _state.value
        audioEffectsManager.applyAll(
            audioSessionId = sessionId,
            eqEnabled = configuredEqEnabled,
            preset = configuredEqPreset,
            customBands = configuredCustomBands,
            bassBoostLevel = configuredBassBoost,
            virtualizerLevel = configuredVirtualizer,
            slowedReverbEnabled = st.slowedReverbEnabled,
            reverbMix = configuredReverbMix,
            audioNormalizationEnabled = configuredNormalizationEnabled,
            normalizationLevel = configuredNormalizationLevel
        )
    }

    private fun applyCurrentPlaybackParameters() {
        val st = _state.value
        val speed = st.playbackSpeed.coerceIn(0.5f, 2.0f)
        val pitch = st.playbackPitch.coerceIn(0.75f, 1.25f)
        mediaController?.setPlaybackParameters(PlaybackParameters(speed, pitch))
    }

    fun setSleepTimerMinutes(minutes: Int) {
        if (minutes <= 0) {
            cancelSleepTimer()
            return
        }
        setSleepTimerDurationMs(minutes * 60_000L)
    }

    fun extendSleepTimerMinutes(extraMinutes: Int) {
        val current = _state.value.sleepTimerRemainingMs
        val addedMs = extraMinutes.coerceAtLeast(1) * 60_000L
        setSleepTimerDurationMs(current + addedMs)
    }

    fun setSleepTimerDurationMs(totalMs: Long) {
        sleepTimerJob?.cancel()
        sleepFadeMultiplier = 1f
        if (totalMs <= 0L) {
            cancelSleepTimer()
            return
        }
        val fadeDurationMs = 10_000L
        _state.update { it.copy(sleepTimerRemainingMs = totalMs, sleepTimerEndOfTrack = false) }
        sleepTimerJob = scope.launch {
            var remaining = totalMs
            while (remaining > 0L && isActive) {
                delay(250L)
                remaining = (remaining - 250L).coerceAtLeast(0L)
                if (remaining in 1L..fadeDurationMs) {
                    sleepFadeMultiplier = (remaining.toFloat() / fadeDurationMs.toFloat()).coerceIn(0.02f, 1f)
                    mediaController?.volume = sleepFadeMultiplier
                } else if (remaining > fadeDurationMs && sleepFadeMultiplier < 1f) {
                    sleepFadeMultiplier = 1f
                    mediaController?.volume = 1f
                }
                _state.update { it.copy(sleepTimerRemainingMs = remaining) }
            }
            if (isActive) {
                mediaController?.pause()
                mediaController?.volume = 1f
                sleepFadeMultiplier = 1f
                _state.update { it.copy(isPlaying = false, isBuffering = false, sleepTimerRemainingMs = 0L) }
                emitPersistSnapshot()
            }
        }
    }

    fun setSleepTimerEndOfTrack() {
        sleepTimerJob?.cancel()
        sleepFadeMultiplier = 1f
        mediaController?.volume = 1f
        _state.update { it.copy(sleepTimerRemainingMs = 0L, sleepTimerEndOfTrack = true) }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepFadeMultiplier = 1f
        mediaController?.volume = 1f
        _state.update { it.copy(sleepTimerRemainingMs = 0L, sleepTimerEndOfTrack = false) }
    }

    fun retryPlayback() {
        val current = _state.value.currentTrack ?: return
        hasPendingRestoredResume = false
        lastTierErrorsByTrackId.remove(current.id)
        ytReResolveAttemptsByTrackId.remove(current.id)
        candidateStreamsByTrackId.remove(current.id)
        streamUrlIndexByTrackId.remove(current.id)

        val resumePos = if (_state.value.positionMs > 1500L) _state.value.positionMs else 0L
        val idx = _state.value.currentIndex.coerceAtLeast(0)
        _state.update {
            it.copy(
                playbackSpeed = 1.0f,
                playbackPitch = 1.0f,
                slowedReverbEnabled = false,
                playbackError = null,
                playbackErrorDetail = null
            )
        }
        if (current.providerId == "ytmusic") {
            resolveAndStartTrack(
                track = current,
                index = idx,
                failedUrl = current.streamUrl,
                forceRefresh = true,
                resumePosMs = resumePos
            )
        } else {
            startTrackAtIndex(idx, resumePosMs = resumePos)
        }
    }

    private fun normalizeRemoteStreamUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        return when {
            trimmed.startsWith("//") -> "https:$trimmed"
            else -> trimmed
        }
    }

    private fun buildMediaItem(track: Track): MediaItem? {
        val offlineFile = offlinePaths[track.id]?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
        val uri: Uri = when {
            offlineFile != null -> Uri.fromFile(offlineFile)
            !track.streamUrl.isNullOrBlank() -> Uri.parse(normalizeRemoteStreamUrl(track.streamUrl))
            track.rawAudioRes != null -> Uri.parse("android.resource://${context.packageName}/${track.rawAudioRes}")
            else -> return null
        }

        val cleanArtist = track.artistName.trim().ifBlank { "Unknown Artist" }
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(cleanArtist)
            .setAlbumTitle(track.albumTitle)
            .setGenre(track.genre)
            .apply {
                track.artworkUrl?.takeIf { it.startsWith("http") || it.startsWith("content://") }
                    ?.let { setArtworkUri(Uri.parse(it)) }
            }
            .build()

        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun startPositionTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (!hasPendingRestoredResume && controller != null && _state.value.currentTrack != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0 }
                        ?: _state.value.currentTrack?.durationMs
                        ?: 0L

                    var targetVol = sleepFadeMultiplier
                    val effectiveFadeSec = if (crossfadeSec > 0) crossfadeSec else if (automixEnabled) 2 else 0
                    if (effectiveFadeSec > 0 && controller.isPlaying && dur > effectiveFadeSec * 2500L) {
                        val fadeWindow = effectiveFadeSec * 1000L
                        val remaining = dur - pos
                        val cfVol = when {
                            pos < fadeWindow / 2 -> (pos.toFloat() / (fadeWindow / 2f)).coerceIn(0.35f, 1f)
                            remaining in 1..fadeWindow -> (remaining.toFloat() / fadeWindow.toFloat()).coerceIn(0.18f, 1f)
                            else -> 1f
                        }
                        targetVol *= cfVol
                    }

                    val clampedVol = targetVol.coerceIn(0.02f, 1f)
                    if (kotlin.math.abs(controller.volume - clampedVol) > 0.02f) {
                        controller.volume = clampedVol
                    }

                    _positionMs.value = pos

                    val playingNow = controller.isPlaying
                    val cur = _state.value
                    val stuckBuffer = cur.isBuffering && (
                        cur.playbackError != null ||
                            controller.playbackState == Player.STATE_READY ||
                            controller.playbackState == Player.STATE_IDLE ||
                            controller.playbackState == Player.STATE_ENDED
                        )
                    if (cur.durationMs != dur || cur.isPlaying != playingNow || stuckBuffer) {
                        _state.update {
                            it.copy(
                                durationMs = dur,
                                isPlaying = playingNow,
                                isBuffering = if (stuckBuffer) false else it.isBuffering
                            )
                        }
                    }
                    maybePersistPeriodically()
                    pushExternalPlaybackUpdate(force = false)
                }
                delay(300L)
            }
        }
    }

    fun release() {
        emitPersistSnapshot()
        val serviceStillActive = TrubblePlaybackService.activeExoPlayer?.let {
            it.isPlaying || it.playWhenReady || it.mediaItemCount > 0
        } == true
        if (!serviceStillActive) {
            activeRequestId.incrementAndGet()
            TrubblePlaybackService.onAudioSessionChangedCallback = null
            TrubblePlaybackService.onSkipNextCallback = null
            TrubblePlaybackService.onSkipPreviousCallback = null
            TrubblePlaybackService.onResumeCallback = null
            TrubblePlaybackService.onPlayStateSyncCallback = null
            TrubblePlayerWidgetProvider.onWidgetAction = null
            resolveJob?.cancel()
            bufferingWatchdogJob?.cancel()
            sleepTimerJob?.cancel()
            audioEffectsManager.release()
        }
        tickerJob?.cancel()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }
}
