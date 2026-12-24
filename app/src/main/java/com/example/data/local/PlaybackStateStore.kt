package com.example.data.local

import android.content.Context
import com.example.data.model.RepeatMode
import com.example.data.model.SavedPlaybackState
import com.example.util.AppLogger
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Atomic background persistence for active playback state (current track, full queue,
 * queue index, repeat/shuffle state, and exact timestamp in ms).
 * Restores seamlessly on app launch in a paused state so users resume exactly where they left off.
 */
class PlaybackStateStore(private val context: Context) {

    private val writeMutex = Mutex()
    private val stateFile: File
        get() = File(context.filesDir, "trubble_playback_state_v1.json")

    suspend fun load(): SavedPlaybackState? = withContext(Dispatchers.IO) {
        try {
            val file = stateFile
            if (!file.exists() || file.length() == 0L) return@withContext null
            val raw = file.readText(Charsets.UTF_8)
            if (raw.isBlank()) return@withContext null
            val root = JSONObject(raw)

            val currentTrack = LocalTrackCatalogStore.trackFromJson(root.optJSONObject("currentTrack"))
                ?: return@withContext null
            val queueArr = root.optJSONArray("queue")
            val queue = mutableListOf<com.example.data.model.Track>()
            if (queueArr != null) {
                for (i in 0 until queueArr.length()) {
                    LocalTrackCatalogStore.trackFromJson(queueArr.optJSONObject(i))?.let { queue.add(it) }
                }
            }
            val safeQueue = if (queue.isEmpty()) listOf(currentTrack) else queue
            val savedIndex = root.optInt("currentIndex", 0).coerceIn(0, safeQueue.lastIndex)
            val resolvedIndex = if (safeQueue[savedIndex].id == currentTrack.id) {
                savedIndex
            } else {
                safeQueue.indexOfFirst { it.id == currentTrack.id }.coerceAtLeast(0)
            }
            val repeatMode = enumValues<RepeatMode>().firstOrNull { it.name == root.optString("repeatMode") }
                ?: RepeatMode.OFF
            val durationMs = root.optLong("durationMs", currentTrack.durationMs)
                .coerceAtLeast(currentTrack.durationMs.coerceAtLeast(1000L))
            val positionMs = root.optLong("positionMs", 0L).coerceIn(0L, durationMs)

            SavedPlaybackState(
                currentTrack = currentTrack,
                queue = safeQueue,
                currentIndex = resolvedIndex,
                playingFromLabel = root.optString("playingFromLabel").ifBlank { "Trubble" },
                positionMs = positionMs,
                durationMs = durationMs,
                repeatMode = repeatMode,
                shuffleEnabled = root.optBoolean("shuffleEnabled", false),
                savedAtMs = root.optLong("savedAtMs", System.currentTimeMillis())
            )
        } catch (e: Exception) {
            AppLogger.w(TAG, "Failed to load saved playback state: ${e.message}")
            null
        }
    }

    suspend fun save(state: SavedPlaybackState) = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            try {
                // Preserve full queue around current track (cap at 120 tracks to keep JSON tiny & ultra-fast)
                val cappedQueue = if (state.queue.size <= 120) {
                    state.queue
                } else {
                    val start = (state.currentIndex - 20).coerceAtLeast(0)
                    state.queue.subList(start, (start + 120).coerceAtMost(state.queue.size))
                }
                val newIdx = cappedQueue.indexOfFirst { it.id == state.currentTrack.id }
                    .takeIf { it >= 0 } ?: 0

                val root = JSONObject().apply {
                    put("version", 1)
                    put("savedAtMs", state.savedAtMs)
                    put("currentTrack", LocalTrackCatalogStore.trackToJson(state.currentTrack))
                    put("queue", JSONArray().apply {
                        cappedQueue.forEach { put(LocalTrackCatalogStore.trackToJson(it)) }
                    })
                    put("currentIndex", newIdx)
                    put("playingFromLabel", state.playingFromLabel)
                    put("positionMs", state.positionMs.coerceAtLeast(0L))
                    put("durationMs", state.durationMs.coerceAtLeast(0L))
                    put("repeatMode", state.repeatMode.name)
                    put("shuffleEnabled", state.shuffleEnabled)
                }
                LocalTrackCatalogStore.atomicWriteText(stateFile, root.toString())
            } catch (e: Exception) {
                AppLogger.w(TAG, "Failed to save playback state: ${e.message}")
            }
        }
    }

    /**
     * Best-effort synchronous save for Activity.onDestroy() / process teardown.
     */
    fun saveBlocking(state: SavedPlaybackState) {
        try {
            val cappedQueue = state.queue.take(120)
            val newIdx = cappedQueue.indexOfFirst { it.id == state.currentTrack.id }.coerceAtLeast(0)
            val root = JSONObject().apply {
                put("version", 1)
                put("savedAtMs", System.currentTimeMillis())
                put("currentTrack", LocalTrackCatalogStore.trackToJson(state.currentTrack))
                put("queue", JSONArray().apply {
                    cappedQueue.forEach { put(LocalTrackCatalogStore.trackToJson(it)) }
                })
                put("currentIndex", newIdx)
                put("playingFromLabel", state.playingFromLabel)
                put("positionMs", state.positionMs.coerceAtLeast(0L))
                put("durationMs", state.durationMs.coerceAtLeast(0L))
                put("repeatMode", state.repeatMode.name)
                put("shuffleEnabled", state.shuffleEnabled)
            }
            LocalTrackCatalogStore.atomicWriteText(stateFile, root.toString())
        } catch (e: Exception) {
            AppLogger.w(TAG, "Blocking playback save failed: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "PlaybackStateStore"
    }
}
