package com.example.integrations

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.example.data.local.DownloadEntity
import com.example.data.local.TrubbleDao
import com.example.data.local.TrubbleDatabase
import com.example.data.model.DownloadStatus
import com.example.data.model.Track
import com.example.data.provider.OnlineMusicRepository
import com.example.data.provider.TrubbleNetwork
import com.example.data.provider.ytmusic.InnerTubeClient
import com.example.data.provider.ytmusic.ResolvedAudioStream
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/**
 * Snapshot published to [TrubbleDownloadService] for the live foreground progress notification.
 */
data class DownloadNotificationSnapshot(
    val activeCount: Int = 0,
    val queuedCount: Int = 0,
    val currentTitle: String = "",
    val progressPercent: Int = 0,
    val speedBytesPerSec: Long = 0L,
    val isRunning: Boolean = false
)

private class StreamExpiredException(val httpCode: Int, message: String) : Exception(message)
private class StreamThrottledException(val clientName: String, message: String) : Exception(message)

/**
 * High-speed parallel offline download engine backed by [TrubbleNetwork.sharedClient] (HTTP/2 +
 * connection pooling), 1.5 MiB parallel Range chunks, positional `FileChannel` writes into
 * app-private `<videoId>.part`, atomic rename on exact size verification, resume metadata sidecar,
 * 403/410 re-resolution, throttle detection with client switching, and optional MediaStore copy.
 *
 * Designed as an app-scoped singleton so [TrubbleDownloadService] keeps downloads running even when
 * the Activity/ViewModel is backgrounded or swiped away.
 */
class TrubbleDownloadEngine private constructor(
    private val appContext: Context,
    private val dao: TrubbleDao
) {
    companion object {
        const val TAG = "Download"
        private const val CHUNK_SIZE_BYTES = 1_572_864L // 1.5 MiB
        private const val PARALLEL_CHUNKS_PER_SONG = 5
        private const val MAX_CONCURRENT_SONGS = 2
        private const val MAX_CHUNK_RETRIES = 3
        private const val THROTTLE_BYTES_PER_SEC = 300L * 1024L // ~300 KB/s
        private const val THROTTLE_WINDOW_MS = 3_000L
        private const val THROTTLE_WARMUP_MS = 2_000L
        private val RETRY_BACKOFF_MS = longArrayOf(350L, 800L, 1_500L)
        private val SAFE_ID_REGEX = Regex("[^A-Za-z0-9_-]")
        private val CONTENT_RANGE_TOTAL_REGEX = Regex("""bytes\s+\d+-\d+/(\d+)""", RegexOption.IGNORE_CASE)

        @Volatile
        private var INSTANCE: TrubbleDownloadEngine? = null

        fun getInstance(context: Context): TrubbleDownloadEngine {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: TrubbleDownloadEngine(
                    appContext = context.applicationContext,
                    dao = TrubbleDatabase.getInstance(context.applicationContext).dao()
                ).also { INSTANCE = it }
            }
        }
    }

    private val repo = OnlineMusicRepository(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Dedicated HTTP/2 pooled client derived from TrubbleNetwork.sharedClient
    private val downloadHttp: OkHttpClient = TrubbleNetwork.sharedClient.newBuilder()
        .connectTimeout(12L, TimeUnit.SECONDS)
        .readTimeout(25L, TimeUnit.SECONDS)
        .writeTimeout(15L, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val songSemaphore = Semaphore(MAX_CONCURRENT_SONGS)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val queuedTracks = ConcurrentHashMap<String, Track>()
    private val cancelledIds = CopyOnWriteArraySet<String>()
    private val lastProgressByTrack = ConcurrentHashMap<String, Pair<String, Pair<Int, Long>>>()

    @Volatile
    private var alsoSaveToMusicFolder: Boolean = false

    private val _notificationState = MutableStateFlow(DownloadNotificationSnapshot())
    val notificationState: StateFlow<DownloadNotificationSnapshot> = _notificationState.asStateFlow()

    val offlineDir: File
        get() {
            val ext = appContext.getExternalFilesDir("offline")
            val dir = ext ?: File(appContext.filesDir, "offline")
            if (!dir.exists()) dir.mkdirs()
            return dir
        }

    private val legacyCacheDir: File
        get() = File(appContext.filesDir, "trubble_offline_cache")

    fun setAlsoSaveToMusicFolder(enabled: Boolean) {
        alsoSaveToMusicFolder = enabled
    }

    /**
     * Deletes orphaned `.part`/`.chunks` files from earlier crashed/failed downloads (including
     * leftovers in the legacy `trubble_offline_cache` folder that previously caused stuck MB usage)
     * and fixes any DB rows left permanently in `DOWNLOADING`/`QUEUED` state on cold start.
     */
    fun cleanupOrphanFilesOnStartup() {
        scope.launch {
            runCatching {
                val activeRows = dao.getAllDownloads()
                val resumableVideoIds = activeRows
                    .filter { it.status == DownloadStatus.PAUSED.name || it.status == DownloadStatus.QUEUED.name }
                    .map { safeFileStem(it.videoId.ifBlank { extractVideoId(it.trackId) }) }
                    .toSet()

                var deletedBytes = 0L
                var deletedCount = 0

                // 1) Clean old legacy cache dir if it had partial files not tracked as COMPLETED
                if (legacyCacheDir.exists()) {
                    val completedLegacyPaths = activeRows
                        .filter { it.status == DownloadStatus.COMPLETED.name && it.localPath.isNotBlank() }
                        .map { it.localPath }
                        .toSet()
                    legacyCacheDir.listFiles()?.forEach { file ->
                        if (file.isFile && file.absolutePath !in completedLegacyPaths) {
                            deletedBytes += file.length()
                            if (file.delete()) deletedCount++
                        }
                    }
                }

                // 2) Clean orphan .part / .chunks files in externalFilesDir/offline
                offlineDir.listFiles()?.forEach { file ->
                    if (!file.isFile) return@forEach
                    val name = file.name
                    if (name.endsWith(".part") || name.endsWith(".chunks")) {
                        val stem = name.substringBeforeLast('.')
                        if (stem !in resumableVideoIds && stem !in activeJobs.keys.map { safeFileStem(extractVideoId(it)) }) {
                            deletedBytes += file.length()
                            if (file.delete()) deletedCount++
                        }
                    }
                }

                // 3) Reset stale DOWNLOADING/QUEUED rows from prior killed process to FAILED/PAUSED with message
                activeRows.forEach { row ->
                    val inMem = activeJobs.containsKey(row.trackId) || queuedTracks.containsKey(row.trackId)
                    if (!inMem && (row.status == DownloadStatus.DOWNLOADING.name || row.status == DownloadStatus.QUEUED.name)) {
                        val stem = safeFileStem(row.videoId.ifBlank { extractVideoId(row.trackId) })
                        val hasPart = File(offlineDir, "$stem.part").exists()
                        dao.upsertDownload(
                            row.copy(
                                status = if (hasPart) DownloadStatus.PAUSED.name else DownloadStatus.FAILED.name,
                                errorMessage = if (hasPart) "Interrupted · Tap Retry to resume" else "Interrupted before finishing",
                                speedBytesPerSec = 0L,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    } else if (row.status == DownloadStatus.COMPLETED.name &&
                        (row.localPath.isBlank() || !File(row.localPath).exists() || File(row.localPath).length() <= 0L)
                    ) {
                        Log.w(TAG, "cleanup removing stale completed DB row missing file: trackId=${row.trackId} path=${row.localPath}")
                        dao.deleteDownload(row.trackId)
                    }
                }

                if (deletedCount > 0) {
                    Log.d(TAG, "cleanupOrphanFiles removed $deletedCount file(s), freed $deletedBytes bytes")
                }
            }.onFailure { err ->
                Log.e(TAG, "cleanupOrphanFiles failed: ${err.message}", err)
            }
        }
    }

    fun enqueueDownload(track: Track) {
        enqueueAll(listOf(track))
    }

    fun enqueueAll(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val newOnes = mutableListOf<Track>()
        tracks.distinctBy { it.id }.forEach { track ->
            if (activeJobs[track.id]?.isActive == true) {
                Log.d(TAG, "enqueue skip already active trackId=${track.id}")
                return@forEach
            }
            cancelledIds.remove(track.id)
            queuedTracks[track.id] = track
            newOnes.add(track)
        }
        if (newOnes.isEmpty()) return

        TrubbleDownloadService.start(appContext)
        updateNotificationSnapshot()

        scope.launch {
            // Mark all newly queued items in DB immediately with full metadata
            val now = System.currentTimeMillis()
            newOnes.forEach { track ->
                val vid = extractVideoId(track)
                val existing = dao.getDownload(track.id)
                if (existing?.status == DownloadStatus.COMPLETED.name &&
                    existing.localPath.isNotBlank() &&
                    File(existing.localPath).exists() &&
                    File(existing.localPath).length() > 0L
                ) {
                    queuedTracks.remove(track.id)
                    return@forEach
                }
                dao.upsertDownload(
                    DownloadEntity(
                        trackId = track.id,
                        localPath = existing?.localPath.orEmpty(),
                        status = DownloadStatus.QUEUED.name,
                        progress = existing?.progress ?: 0f,
                        bytesSize = existing?.bytesSize ?: 0L,
                        updatedAt = now,
                        videoId = vid,
                        title = track.title,
                        artistName = track.artistName,
                        albumTitle = track.albumTitle,
                        artworkUrl = track.artworkUrl,
                        durationMs = track.durationMs,
                        ext = existing?.ext ?: "m4a",
                        mimeType = existing?.mimeType.orEmpty(),
                        totalBytes = existing?.totalBytes ?: 0L,
                        errorMessage = null,
                        speedBytesPerSec = 0L,
                        dateAdded = existing?.dateAdded?.takeIf { it > 0L } ?: now
                    )
                )
            }

            // Pre-resolve stream URLs for queued tracks in background so they start immediately
            newOnes.take(6).forEach { queued ->
                val vid = extractVideoId(queued)
                if (vid.length == 11 && queued.rawAudioRes == null && repo.getCachedDownloadStream(vid) == null) {
                    launch {
                        runCatching { repo.resolveDownloadAudio(vid, forceRefresh = false) }
                    }
                }
            }

            // Launch worker per track gated by songSemaphore (max 2 concurrent songs)
            newOnes.forEach { track ->
                if (!queuedTracks.containsKey(track.id)) return@forEach
                val job = scope.launch {
                    try {
                        songSemaphore.withPermit {
                            if (cancelledIds.contains(track.id)) return@withPermit
                            downloadTrackInternal(track)
                        }
                    } finally {
                        queuedTracks.remove(track.id)
                        activeJobs.remove(track.id)
                        lastProgressByTrack.remove(track.id)
                        updateNotificationSnapshot()
                        if (activeJobs.isEmpty() && queuedTracks.isEmpty()) {
                            TrubbleDownloadService.stopIfIdle(appContext)
                        }
                    }
                }
                activeJobs[track.id] = job
            }
            updateNotificationSnapshot()
        }
    }

    fun cancelDownload(trackId: String) {
        cancelledIds.add(trackId)
        queuedTracks.remove(trackId)
        activeJobs.remove(trackId)?.cancel()
        lastProgressByTrack.remove(trackId)
        scope.launch {
            val existing = dao.getDownload(trackId)
            val stem = safeFileStem(existing?.videoId?.ifBlank { extractVideoId(trackId) } ?: extractVideoId(trackId))
            File(offlineDir, "$stem.part").delete()
            File(offlineDir, "$stem.chunks").delete()
            dao.deleteDownload(trackId)
            updateNotificationSnapshot()
            if (activeJobs.isEmpty() && queuedTracks.isEmpty()) {
                TrubbleDownloadService.stopIfIdle(appContext)
            }
        }
    }

    fun cancelAllActive() {
        val ids = (activeJobs.keys + queuedTracks.keys).toSet()
        ids.forEach { cancelDownload(it) }
        Log.d(TAG, "cancelAllActive cancelled ${ids.size} download(s)")
    }

    fun pauseDownload(trackId: String) {
        cancelledIds.add(trackId)
        queuedTracks.remove(trackId)
        activeJobs.remove(trackId)?.cancel()
        lastProgressByTrack.remove(trackId)
        scope.launch {
            val existing = dao.getDownload(trackId)
            if (existing != null && existing.status != DownloadStatus.COMPLETED.name) {
                dao.upsertDownload(
                    existing.copy(
                        status = DownloadStatus.PAUSED.name,
                        errorMessage = "Paused · Tap Retry to resume",
                        speedBytesPerSec = 0L,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            updateNotificationSnapshot()
        }
    }

    fun removeDownload(trackId: String) {
        cancelledIds.add(trackId)
        queuedTracks.remove(trackId)
        activeJobs.remove(trackId)?.cancel()
        lastProgressByTrack.remove(trackId)
        scope.launch {
            val existing = dao.getDownload(trackId)
            val stem = safeFileStem(existing?.videoId?.ifBlank { extractVideoId(trackId) } ?: extractVideoId(trackId))
            if (!existing?.localPath.isNullOrBlank()) {
                runCatching { File(existing!!.localPath).delete() }
            }
            listOf("m4a", "webm", "opus", "ogg", "mp3", "mp4", "part", "chunks").forEach { ext ->
                File(offlineDir, "$stem.$ext").delete()
                File(legacyCacheDir, "$stem.$ext").delete()
                File(legacyCacheDir, "$trackId.$ext").delete()
            }
            dao.deleteDownload(trackId)
            updateNotificationSnapshot()
            Log.d(TAG, "removeDownload deleted trackId=$trackId stem=$stem")
        }
    }

    fun clearAllDownloads() {
        cancelAllActive()
        scope.launch {
            offlineDir.listFiles()?.forEach { runCatching { it.delete() } }
            legacyCacheDir.listFiles()?.forEach { runCatching { it.delete() } }
            dao.clearDownloads()
            updateNotificationSnapshot()
            Log.d(TAG, "clearAllDownloads cleared offlineDir and DB")
        }
    }

    fun completedBytesUsed(): Long {
        val dirSum = offlineDir.listFiles()
            ?.filter { it.isFile && !it.name.endsWith(".part") && !it.name.endsWith(".chunks") }
            ?.sumOf { it.length() } ?: 0L
        return dirSum
    }

    private suspend fun downloadTrackInternal(track: Track) {
        val videoId = extractVideoId(track)
        val stem = safeFileStem(videoId)
        val partFile = File(offlineDir, "$stem.part")
        val sidecarFile = File(offlineDir, "$stem.chunks")
        val startedAtMs = System.currentTimeMillis()

        Log.d(TAG, "START trackId=${track.id} videoId=$videoId title='${track.title}'")
        upsertStatus(
            track = track,
            videoId = videoId,
            status = DownloadStatus.DOWNLOADING,
            progress = 0f,
            bytesWritten = if (partFile.exists()) partFile.length() else 0L,
            totalBytes = 0L,
            ext = "m4a",
            mimeType = "",
            errorMessage = null,
            speedBps = 0L
        )
        lastProgressByTrack[track.id] = track.title to (0 to 0L)
        updateNotificationSnapshot()

        val lastWrittenBytes = AtomicLong(0L)
        var lastKnownTotalBytes = 0L
        var lastKnownExt = "m4a"
        var lastKnownMime = ""

        try {
            // Fast path: bundled raw resource
            if (track.rawAudioRes != null) {
                downloadRawResource(track, videoId, stem, partFile)
                return
            }

            val excludedClients = mutableSetOf<String>()
            var resolvedStream: ResolvedAudioStream? = null
            var clientSwitchCount = 0
            val maxClientSwitches = 4

            while (true) {
                if (cancelledIds.contains(track.id)) throw CancellationException("Cancelled by user")

                val forceRefresh = resolvedStream != null
                resolvedStream = if (videoId.length == 11) {
                    repo.resolveDownloadAudio(
                        videoId = videoId,
                        forceRefresh = forceRefresh,
                        excludedClients = excludedClients
                    )
                } else if (!track.streamUrl.isNullOrBlank()) {
                    ResolvedAudioStream(
                        videoId = videoId,
                        url = track.streamUrl.trim(),
                        mimeType = "audio/mp4",
                        codec = "mp4a",
                        itag = null,
                        bitrateBps = 0,
                        sampleRateHz = null,
                        durationMs = track.durationMs.takeIf { it > 0L },
                        contentLength = null,
                        clientName = "DIRECT",
                        userAgent = InnerTubeClient.USER_AGENT,
                        requestHeaders = mapOf("User-Agent" to InnerTubeClient.USER_AGENT),
                        isHls = false
                    )
                } else null

                if (resolvedStream == null) {
                    error("No direct audio stream available (tried excluding=$excludedClients)")
                }
                if (resolvedStream.isHls) {
                    excludedClients.add(resolvedStream.clientName)
                    if (++clientSwitchCount > maxClientSwitches) error("Only HLS stream returned (unsupported for fast download)")
                    continue
                }

                val ext = resolveExtension(resolvedStream.mimeType, resolvedStream.itag)
                val headers = buildStreamHeaders(resolvedStream)
                val totalBytes = resolvedStream.contentLength?.takeIf { it > 0L }
                    ?: probeTotalBytes(resolvedStream.url, headers)

                Log.d(
                    TAG,
                    "STREAM videoId=$videoId client=${resolvedStream.clientName} itag=${resolvedStream.itag} " +
                        "mime=${resolvedStream.mimeType} ext=$ext contentLength=$totalBytes partExists=${partFile.exists()} partLen=${partFile.length()}"
                )

                lastKnownTotalBytes = totalBytes
                lastKnownExt = ext
                lastKnownMime = resolvedStream.mimeType.orEmpty()

                if (totalBytes <= 0L) {
                    excludedClients.add(resolvedStream.clientName)
                    if (++clientSwitchCount > maxClientSwitches) {
                        error("Server did not return contentLength for direct audio stream")
                    }
                    continue
                }

                // Load or initialize resumable chunk state
                val completedChunks = loadOrResetChunkState(
                    sidecarFile = sidecarFile,
                    partFile = partFile,
                    totalBytes = totalBytes,
                    ext = ext,
                    itag = resolvedStream.itag
                )

                val chunkCount = ((totalBytes + CHUNK_SIZE_BYTES - 1L) / CHUNK_SIZE_BYTES).toInt()
                val remaining = (0 until chunkCount).filter { it !in completedChunks }

                // Ensure .part file is pre-allocated to exact expected size for positional writes
                RandomAccessFile(partFile, "rw").use { raf ->
                    if (raf.length() != totalBytes) {
                        raf.setLength(totalBytes)
                    }
                }

                val sidecarMutex = Mutex()
                val alreadyDoneBytes = completedChunks.sumOf { idx ->
                    val start = idx * CHUNK_SIZE_BYTES
                    val end = minOf(start + CHUNK_SIZE_BYTES - 1L, totalBytes - 1L)
                    end - start + 1L
                }
                val bytesWrittenAtomic = AtomicLong(alreadyDoneBytes)
                lastWrittenBytes.set(alreadyDoneBytes)
                val lastReportMs = AtomicLong(0L)
                val windowStartMs = AtomicLong(System.currentTimeMillis())
                val windowStartBytes = AtomicLong(alreadyDoneBytes)
                val lowSpeedSinceMs = AtomicLong(0L)
                val currentSpeedBps = AtomicLong(0L)
                val chunkSemaphore = Semaphore(PARALLEL_CHUNKS_PER_SONG)
                val streamStartMs = System.currentTimeMillis()
                val streamAttemptRef = AtomicInteger(0)

                val needReResolve = AtomicBoolean(false)
                val reResolveReason = AtomicReference<Exception?>(null)
                val attemptFinished = AtomicBoolean(false)

                suspend fun reportProgress(force: Boolean = false) {
                    if (attemptFinished.get() || cancelledIds.contains(track.id) || needReResolve.get()) return
                    val nowMs = System.currentTimeMillis()
                    val prev = lastReportMs.get()
                    if (!force && nowMs - prev < 180L) return
                    if (!force && !lastReportMs.compareAndSet(prev, nowMs)) return

                    val done = bytesWrittenAtomic.get().coerceIn(0L, totalBytes)
                    lastWrittenBytes.set(done)
                    val wStart = windowStartMs.get()
                    val dt = nowMs - wStart
                    if (dt >= 500L) {
                        val db = done - windowStartBytes.get()
                        val instSpeed = ((db.coerceAtLeast(0L) * 1000L) / dt).coerceAtLeast(0L)
                        currentSpeedBps.set(instSpeed)
                        windowStartMs.set(nowMs)
                        windowStartBytes.set(done)

                        // Detect sustained throttling after warmup
                        if (nowMs - streamStartMs > THROTTLE_WARMUP_MS && done < totalBytes) {
                            if (instSpeed < THROTTLE_BYTES_PER_SEC) {
                                val firstLow = lowSpeedSinceMs.compareAndSet(0L, nowMs)
                                if (!firstLow && nowMs - lowSpeedSinceMs.get() >= THROTTLE_WINDOW_MS) {
                                    Log.w(
                                        TAG,
                                        "THROTTLED videoId=$videoId client=${resolvedStream!!.clientName} speed=${formatSpeed(instSpeed)} for >=3s"
                                    )
                                    reResolveReason.compareAndSet(
                                        null,
                                        StreamThrottledException(
                                            resolvedStream!!.clientName,
                                            "Client ${resolvedStream!!.clientName} throttled (${formatSpeed(instSpeed)})"
                                        )
                                    )
                                    needReResolve.set(true)
                                    return
                                }
                            } else {
                                lowSpeedSinceMs.set(0L)
                            }
                        }
                    }

                    if (attemptFinished.get() || cancelledIds.contains(track.id) || needReResolve.get()) return
                    val prog = (done.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                    val pct = (prog * 100f).toInt().coerceIn(0, 100)
                    val spd = currentSpeedBps.get()
                    lastProgressByTrack[track.id] = track.title to (pct to spd)
                    updateNotificationSnapshot()
                    upsertStatus(
                        track = track,
                        videoId = videoId,
                        status = DownloadStatus.DOWNLOADING,
                        progress = prog,
                        bytesWritten = done,
                        totalBytes = totalBytes,
                        ext = ext,
                        mimeType = resolvedStream!!.mimeType.orEmpty(),
                        errorMessage = null,
                        speedBps = spd
                    )
                }

                try {
                    RandomAccessFile(partFile, "rw").use { raf ->
                        val channel = raf.channel
                        coroutineScope {
                            remaining.map { idx ->
                                async(Dispatchers.IO) {
                                    chunkSemaphore.withPermit {
                                        if (needReResolve.get() || cancelledIds.contains(track.id)) return@withPermit
                                        val start = idx * CHUNK_SIZE_BYTES
                                        val end = minOf(start + CHUNK_SIZE_BYTES - 1L, totalBytes - 1L)
                                        val expectedChunkLen = end - start + 1L
                                        val wrote = downloadChunkWithRetry(
                                            videoId = videoId,
                                            chunkIndex = idx,
                                            totalChunks = chunkCount,
                                            url = resolvedStream!!.url,
                                            headers = headers,
                                            rangeStart = start,
                                            rangeEnd = end,
                                            expectedLen = expectedChunkLen,
                                            channel = channel,
                                            shouldStop = { needReResolve.get() || cancelledIds.contains(track.id) },
                                            onBytes = { delta ->
                                                val updated = bytesWrittenAtomic.addAndGet(delta).coerceIn(0L, totalBytes)
                                                lastWrittenBytes.set(updated)
                                                scope.launch {
                                                    runCatching { reportProgress(force = false) }
                                                }
                                            },
                                            onExpired = { code ->
                                                reResolveReason.compareAndSet(
                                                    null,
                                                    StreamExpiredException(code, "HTTP $code expired URL")
                                                )
                                                needReResolve.set(true)
                                            }
                                        )
                                        if (needReResolve.get() || cancelledIds.contains(track.id)) return@withPermit
                                        if (wrote != expectedChunkLen) {
                                            error("Chunk $idx size mismatch: wrote=$wrote expected=$expectedChunkLen")
                                        }
                                        sidecarMutex.withLock {
                                            completedChunks.add(idx)
                                            saveChunkState(sidecarFile, totalBytes, ext, resolvedStream!!.itag, completedChunks)
                                        }
                                        streamAttemptRef.incrementAndGet()
                                        runCatching { reportProgress(force = false) }
                                    }
                                }
                            }.awaitAll()
                        }
                    }

                    attemptFinished.set(true)

                    // Check throttle or expiry signal raised by workers
                    if (needReResolve.get()) {
                        throw reResolveReason.get() ?: StreamExpiredException(403, "Stream URL expired")
                    }
                    if (cancelledIds.contains(track.id)) {
                        throw CancellationException("Cancelled by user")
                    }
                    // Verify all chunks completed
                    if (completedChunks.size != chunkCount) {
                        error("Incomplete chunks: ${completedChunks.size}/$chunkCount")
                    }

                    // Final size verification BEFORE rename
                    val actualFileLen = partFile.length()
                    val writtenTotal = bytesWrittenAtomic.get()
                    Log.d(
                        TAG,
                        "SIZE_CHECK videoId=$videoId writtenTotal=$writtenTotal partFileLen=$actualFileLen expectedTotal=$totalBytes"
                    )
                    if (actualFileLen != totalBytes) {
                        error("Final size mismatch: file=$actualFileLen expected=$totalBytes")
                    }

                    val finalFile = File(offlineDir, "$stem.$ext")
                    if (finalFile.exists()) finalFile.delete()
                    val renamed = partFile.renameTo(finalFile)
                    if (!renamed) {
                        Log.w(TAG, "renameTo failed for ${finalFile.absolutePath}, falling back to copy+verify")
                        partFile.copyTo(finalFile, overwrite = true)
                        if (finalFile.length() != totalBytes) {
                            finalFile.delete()
                            error("Fallback copy size mismatch: ${finalFile.length()} != $totalBytes")
                        }
                        partFile.delete()
                    }
                    sidecarFile.delete()

                    val elapsedSec = ((System.currentTimeMillis() - startedAtMs).coerceAtLeast(1L)) / 1000.0
                    val avgSpeedBps = (totalBytes / elapsedSec).toLong()
                    Log.d(
                        TAG,
                        "FINALIZED videoId=$videoId path=${finalFile.absolutePath} size=${finalFile.length()} " +
                            "elapsed=${String.format(Locale.US, "%.2f", elapsedSec)}s avgSpeed=${formatSpeed(avgSpeedBps)}"
                    )

                    val nowDone = System.currentTimeMillis()
                    dao.upsertDownload(
                        DownloadEntity(
                            trackId = track.id,
                            localPath = finalFile.absolutePath,
                            status = DownloadStatus.COMPLETED.name,
                            progress = 1f,
                            bytesSize = finalFile.length(),
                            updatedAt = nowDone,
                            videoId = videoId,
                            title = track.title,
                            artistName = track.artistName,
                            albumTitle = track.albumTitle,
                            artworkUrl = track.artworkUrl,
                            durationMs = track.durationMs,
                            ext = ext,
                            mimeType = resolvedStream.mimeType.orEmpty(),
                            totalBytes = totalBytes,
                            errorMessage = null,
                            speedBytesPerSec = avgSpeedBps,
                            dateAdded = nowDone
                        )
                    )

                    // Optional public copy to Music/Trubble (failure must NEVER mark download as failed)
                    if (alsoSaveToMusicFolder) {
                        copyToMediaStoreMusicFolder(track, finalFile, ext, resolvedStream.mimeType)
                    }
                    return
                } catch (expired: StreamExpiredException) {
                    attemptFinished.set(true)
                    Log.w(TAG, "EXPIRED videoId=$videoId code=${expired.httpCode} client=${resolvedStream.clientName} -> re-resolving")
                    if (++clientSwitchCount > maxClientSwitches) throw expired
                    // Keep .part and .chunks; re-resolve with forceRefresh
                    continue
                } catch (throttled: StreamThrottledException) {
                    attemptFinished.set(true)
                    excludedClients.add(throttled.clientName)
                    if (++clientSwitchCount > maxClientSwitches) {
                        throw Exception("All clients throttled or unavailable (${throttled.message})")
                    }
                    // Keep .part and .chunks; switch to another client
                    continue
                } finally {
                    attemptFinished.set(true)
                }
            }
        } catch (ce: CancellationException) {
            Log.d(TAG, "CANCELLED/PAUSED trackId=${track.id} videoId=$videoId")
            throw ce
        } catch (t: Throwable) {
            val reason = (t.message ?: t.javaClass.simpleName).take(140)
            Log.e(TAG, "FAILED trackId=${track.id} videoId=$videoId reason=$reason", t)
            val writtenSoFar = lastWrittenBytes.get().coerceAtLeast(0L)
            val failedProgress = if (lastKnownTotalBytes > 0L) {
                (writtenSoFar.toFloat() / lastKnownTotalBytes.toFloat()).coerceIn(0f, 1f)
            } else 0f
            upsertStatus(
                track = track,
                videoId = videoId,
                status = DownloadStatus.FAILED,
                progress = failedProgress,
                bytesWritten = writtenSoFar,
                totalBytes = lastKnownTotalBytes,
                ext = lastKnownExt,
                mimeType = lastKnownMime,
                errorMessage = reason,
                speedBps = 0L
            )
        }
    }

    private suspend fun downloadRawResource(
        track: Track,
        videoId: String,
        stem: String,
        partFile: File
    ) {
        val rawRes = track.rawAudioRes ?: return
        val startedAtMs = System.currentTimeMillis()
        var written = 0L
        appContext.resources.openRawResource(rawRes).use { input ->
            RandomAccessFile(partFile, "rw").use { raf ->
                raf.setLength(0L)
                val buf = ByteArray(32_768)
                var read: Int
                while (input.read(buf).also { read = it } != -1) {
                    raf.write(buf, 0, read)
                    written += read
                }
            }
        }
        val finalFile = File(offlineDir, "$stem.ogg")
        if (finalFile.exists()) finalFile.delete()
        if (!partFile.renameTo(finalFile)) {
            partFile.copyTo(finalFile, overwrite = true)
            partFile.delete()
        }
        val elapsedSec = ((System.currentTimeMillis() - startedAtMs).coerceAtLeast(1L)) / 1000.0
        val now = System.currentTimeMillis()
        dao.upsertDownload(
            DownloadEntity(
                trackId = track.id,
                localPath = finalFile.absolutePath,
                status = DownloadStatus.COMPLETED.name,
                progress = 1f,
                bytesSize = finalFile.length(),
                updatedAt = now,
                videoId = videoId,
                title = track.title,
                artistName = track.artistName,
                albumTitle = track.albumTitle,
                artworkUrl = track.artworkUrl,
                durationMs = track.durationMs,
                ext = "ogg",
                mimeType = "audio/ogg",
                totalBytes = finalFile.length(),
                errorMessage = null,
                speedBytesPerSec = (written / elapsedSec).toLong(),
                dateAdded = now
            )
        )
        Log.d(TAG, "FINALIZED RAW videoId=$videoId size=${finalFile.length()}")
    }

    private suspend fun downloadChunkWithRetry(
        videoId: String,
        chunkIndex: Int,
        totalChunks: Int,
        url: String,
        headers: Map<String, String>,
        rangeStart: Long,
        rangeEnd: Long,
        expectedLen: Long,
        channel: java.nio.channels.FileChannel,
        shouldStop: () -> Boolean,
        onBytes: (Long) -> Unit,
        onExpired: (Int) -> Unit
    ): Long {
        var lastError: Throwable? = null
        for (attempt in 0..MAX_CHUNK_RETRIES) {
            if (shouldStop()) return -1L
            var chunkWritten = 0L
            try {
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("Range", "bytes=$rangeStart-$rangeEnd")
                    .header("Accept", "*/*")
                    .header("Accept-Encoding", "identity")
                headers.forEach { (k, v) ->
                    if (v.isNotBlank()) reqBuilder.header(k, v)
                }
                val req = reqBuilder.build()
                downloadHttp.newCall(req).execute().use { resp ->
                    val code = resp.code
                    if (code == 403 || code == 410) {
                        Log.w(TAG, "CHUNK $chunkIndex/$totalChunks videoId=$videoId range=$rangeStart-$rangeEnd HTTP=$code (expired)")
                        onExpired(code)
                        throw StreamExpiredException(code, "HTTP $code")
                    }
                    if (code != 206 && code != 200) {
                        throw Exception("Chunk $chunkIndex HTTP $code ${resp.message}")
                    }
                    val body = resp.body ?: throw Exception("Chunk $chunkIndex empty body")
                    val buf = ByteArray(65_536)
                    var writeOffset = rangeStart
                    body.byteStream().use { input ->
                        while (chunkWritten < expectedLen) {
                            if (shouldStop()) return -1L
                            val toRead = minOf(buf.size.toLong(), expectedLen - chunkWritten).toInt()
                            val n = input.read(buf, 0, toRead)
                            if (n == -1) break
                            val bb = ByteBuffer.wrap(buf, 0, n)
                            while (bb.hasRemaining()) {
                                val w = channel.write(bb, writeOffset)
                                writeOffset += w
                            }
                            chunkWritten += n
                            onBytes(n.toLong())
                        }
                    }
                    Log.d(
                        TAG,
                        "CHUNK $chunkIndex/$totalChunks videoId=$videoId range=$rangeStart-$rangeEnd HTTP=$code bytes=$chunkWritten/$expectedLen attempt=${attempt + 1}"
                    )
                    if (chunkWritten != expectedLen) {
                        throw Exception("Chunk $chunkIndex short read: $chunkWritten/$expectedLen bytes")
                    }
                    return chunkWritten
                }
            } catch (expired: StreamExpiredException) {
                throw expired
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                // Roll back bytes counted in this failed attempt before retrying
                if (chunkWritten > 0L) onBytes(-chunkWritten)
                lastError = t
                Log.w(
                    TAG,
                    "CHUNK_RETRY $chunkIndex/$totalChunks videoId=$videoId attempt=${attempt + 1}/${MAX_CHUNK_RETRIES + 1} err=${t.message}"
                )
                if (attempt < MAX_CHUNK_RETRIES) {
                    delay(RETRY_BACKOFF_MS[attempt.coerceAtMost(RETRY_BACKOFF_MS.lastIndex)])
                }
            }
        }
        throw lastError ?: Exception("Chunk $chunkIndex failed after retries")
    }

    private fun probeTotalBytes(url: String, headers: Map<String, String>): Long {
        return runCatching {
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Range", "bytes=0-0")
                .header("Accept-Encoding", "identity")
            headers.forEach { (k, v) -> if (v.isNotBlank()) reqBuilder.header(k, v) }
            downloadHttp.newCall(reqBuilder.build()).execute().use { resp ->
                val cr = resp.header("Content-Range").orEmpty()
                CONTENT_RANGE_TOTAL_REGEX.find(cr)?.groupValues?.getOrNull(1)?.toLongOrNull()
                    ?: resp.header("Content-Length")?.toLongOrNull()
                    ?: -1L
            }
        }.onFailure { err ->
            Log.w(TAG, "probeTotalBytes failed: ${err.message}")
        }.getOrDefault(-1L)
    }

    private fun buildStreamHeaders(stream: ResolvedAudioStream): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        stream.requestHeaders.forEach { (k, v) -> if (v.isNotBlank()) map[k] = v }
        if (stream.userAgent.isNotBlank()) map["User-Agent"] = stream.userAgent
        return map
    }

    private fun resolveExtension(mimeType: String?, itag: Int?): String {
        val m = mimeType.orEmpty().lowercase(Locale.US)
        return when {
            itag == 251 || m.contains("webm") -> "webm"
            itag == 140 || m.contains("mp4") || m.contains("m4a") || m.contains("aac") -> "m4a"
            m.contains("opus") -> "opus"
            m.contains("ogg") -> "ogg"
            m.contains("mpeg") || m.contains("mp3") -> "mp3"
            else -> "m4a"
        }
    }

    private fun loadOrResetChunkState(
        sidecarFile: File,
        partFile: File,
        totalBytes: Long,
        ext: String,
        itag: Int?
    ): MutableSet<Int> {
        if (sidecarFile.exists() && partFile.exists() && partFile.length() == totalBytes) {
            runCatching {
                val obj = JSONObject(sidecarFile.readText())
                if (obj.optLong("totalBytes") == totalBytes &&
                    obj.optLong("chunkSize") == CHUNK_SIZE_BYTES &&
                    obj.optString("ext") == ext &&
                    obj.optInt("itag", -1) == (itag ?: -1)
                ) {
                    val arr = obj.optJSONArray("completed") ?: JSONArray()
                    val set = mutableSetOf<Int>()
                    for (i in 0 until arr.length()) set.add(arr.getInt(i))
                    Log.d(TAG, "RESUME sidecar loaded: ${set.size} completed chunks (${partFile.length()} bytes)")
                    return set
                }
            }.onFailure { err ->
                Log.w(TAG, "Sidecar parse failed, starting fresh: ${err.message}")
            }
        }
        if (sidecarFile.exists()) sidecarFile.delete()
        return mutableSetOf()
    }

    private fun saveChunkState(
        sidecarFile: File,
        totalBytes: Long,
        ext: String,
        itag: Int?,
        completed: Set<Int>
    ) {
        runCatching {
            val arr = JSONArray()
            completed.sorted().forEach { arr.put(it) }
            val obj = JSONObject()
                .put("totalBytes", totalBytes)
                .put("chunkSize", CHUNK_SIZE_BYTES)
                .put("ext", ext)
                .put("itag", itag ?: -1)
                .put("completed", arr)
            sidecarFile.writeText(obj.toString())
        }
    }

    private fun copyToMediaStoreMusicFolder(
        track: Track,
        sourceFile: File,
        ext: String,
        mimeType: String?
    ) {
        runCatching {
            val cleanTitle = track.title.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { sourceFile.nameWithoutExtension }
            val cleanArtist = track.artistName.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
            val displayName = if (cleanArtist.isNotBlank()) "$cleanArtist - $cleanTitle.$ext" else "$cleanTitle.$ext"
            val resolvedMime = when {
                !mimeType.isNullOrBlank() -> mimeType
                ext == "webm" -> "audio/webm"
                ext == "opus" -> "audio/opus"
                ext == "ogg" -> "audio/ogg"
                ext == "mp3" -> "audio/mpeg"
                else -> "audio/mp4"
            }

            val resolver = appContext.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Audio.Media.TITLE, track.title)
                put(MediaStore.Audio.Media.ARTIST, track.artistName)
                put(MediaStore.Audio.Media.ALBUM, track.albumTitle)
                put(MediaStore.Audio.Media.MIME_TYPE, resolvedMime)
                put(MediaStore.Audio.Media.IS_MUSIC, 1)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/Trubble")
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw Exception("MediaStore insert returned null")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out, bufferSize = 32_768)
                    }
                } ?: throw Exception("MediaStore openOutputStream returned null")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val doneValues = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
                    resolver.update(uri, doneValues, null, null)
                }
                Log.d(TAG, "MEDIASTORE_COPY OK uri=$uri name=$displayName")
            } catch (copyErr: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw copyErr
            }
        }.onFailure { err ->
            Log.w(TAG, "MEDIASTORE_COPY FAILED (offline download still COMPLETED): ${err.message}", err)
        }
    }

    private suspend fun upsertStatus(
        track: Track,
        videoId: String,
        status: DownloadStatus,
        progress: Float,
        bytesWritten: Long,
        totalBytes: Long,
        ext: String,
        mimeType: String,
        errorMessage: String?,
        speedBps: Long
    ) {
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            dao.upsertDownload(
                DownloadEntity(
                    trackId = track.id,
                    localPath = "",
                    status = status.name,
                    progress = progress,
                    bytesSize = bytesWritten,
                    updatedAt = now,
                    videoId = videoId,
                    title = track.title,
                    artistName = track.artistName,
                    albumTitle = track.albumTitle,
                    artworkUrl = track.artworkUrl,
                    durationMs = track.durationMs,
                    ext = ext,
                    mimeType = mimeType,
                    totalBytes = totalBytes,
                    errorMessage = errorMessage,
                    speedBytesPerSec = speedBps,
                    dateAdded = now
                )
            )
        }
    }

    private fun updateNotificationSnapshot() {
        val active = activeJobs.size.coerceAtMost(MAX_CONCURRENT_SONGS)
        val queued = (queuedTracks.size - active).coerceAtLeast(0)
        val lead = lastProgressByTrack.values.firstOrNull()
        val running = activeJobs.isNotEmpty() || queuedTracks.isNotEmpty()
        _notificationState.value = DownloadNotificationSnapshot(
            activeCount = active,
            queuedCount = queued,
            currentTitle = lead?.first ?: queuedTracks.values.firstOrNull()?.title.orEmpty(),
            progressPercent = lead?.second?.first ?: 0,
            speedBytesPerSec = lead?.second?.second ?: 0L,
            isRunning = running
        )
    }

    private fun extractVideoId(track: Track): String {
        val pId = track.providerTrackId.trim()
        if (pId.length == 11) return pId
        return extractVideoId(track.id)
    }

    private fun extractVideoId(trackId: String): String {
        val stripped = trackId.removePrefix("ytm_").removePrefix("yt_").trim()
        return stripped.ifBlank { trackId }
    }

    private fun safeFileStem(raw: String): String =
        SAFE_ID_REGEX.replace(raw, "_").take(64).ifBlank { "track" }

    private fun formatSpeed(bps: Long): String {
        if (bps <= 0L) return "0 MB/s"
        val mbps = bps / (1024.0 * 1024.0)
        return if (mbps >= 0.1) String.format(Locale.US, "%.1f MB/s", mbps)
        else String.format(Locale.US, "%d KB/s", bps / 1024L)
    }
}
