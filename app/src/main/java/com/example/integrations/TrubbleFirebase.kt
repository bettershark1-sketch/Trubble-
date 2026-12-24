package com.example.integrations

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.example.data.local.LocalTrackCatalogStore
import com.example.data.model.PlaylistRecord
import com.example.data.model.SavedPlaybackState
import com.example.data.model.Track
import com.example.data.model.UserPreferences
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.database.FirebaseDatabase
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import kotlin.coroutines.resume

data class DeviceSyncInfo(
    val deviceId: String,
    val ipAddress: String,
    val deviceModel: String,
    val manufacturer: String,
    val androidVersion: String,
    val createdAt: Long,
    val lastActiveAt: Long
)

data class CloudUserSnapshot(
    val likedTracks: List<Track> = emptyList(),
    val recentlyPlayed: List<Track> = emptyList(),
    val playlists: List<PlaylistRecord> = emptyList(),
    val lastPlayback: SavedPlaybackState? = null,
    val musicRemindersEnabled: Boolean? = null,
    val autoplayEnabled: Boolean? = null,
    val crossfadeSeconds: Int? = null
)

/**
 * Zero-Login Auto Device + IP Firebase Realtime Database Sync (`tournament-ki-maa`).
 *
 * - No login, no sign-up, no email verification, and no user accounts required.
 * - Generates a stable persistent `deviceId` (Android ID + SharedPreferences UUID fallback)
 *   and asynchronously resolves the public IP via `https://api.ipify.org?format=json`
 *   (fallback: `"unknown"`).
 * - Automatically registers `/users/{deviceId}/deviceInfo` and syncs `likedSongs`,
 *   `playlists`, `recentlyPlayed`, `lastPlayback`, and `settings` with offline persistence enabled.
 */
object TrubbleFirebase {

    private const val TAG = "TrubbleFirebase"
    private const val NAMED_APP = "trubble-firebase"
    private const val DEVICE_PREFS = "trubble_device_identity_v1"
    private const val KEY_DEVICE_ID = "persistent_device_id"
    private const val KEY_CREATED_AT = "device_created_at"
    private const val INVALID_ANDROID_ID = "9774d56d682e549c"

    // Provided Firebase project configuration (project: tournament-ki-maa)
    private const val API_KEY = "AIzaSyDkPylv2aoermTAzmehyrvmhYTSnIKLw1w"
    const val DATABASE_URL = "https://tournament-ki-maa-default-rtdb.firebaseio.com"
    private const val PROJECT_ID = "tournament-ki-maa"
    private const val STORAGE_BUCKET = "tournament-ki-maa.firebasestorage.app"
    private const val MESSAGING_SENDER_ID = "38207834585"
    private const val APP_ID = "1:38207834585:web:6534e724a77d4b40a2b1c8"

    @Volatile
    private var initializedApp: FirebaseApp? = null

    @Volatile
    private var rtdbPersistenceEnabled: Boolean = false

    @Volatile
    private var cachedDeviceId: String? = null

    private val ipClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(okhttp3.Dns.SYSTEM)
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val _deviceInfo = MutableStateFlow<DeviceSyncInfo?>(null)
    val deviceInfoFlow: StateFlow<DeviceSyncInfo?> = _deviceInfo.asStateFlow()

    fun initialize(context: Context): FirebaseApp? {
        val appContext = context.applicationContext
        ensureDeviceId(appContext)

        val appInstance = initializedApp ?: synchronized(this) {
            initializedApp ?: run {
                val options = FirebaseOptions.Builder()
                    .setApiKey(API_KEY)
                    .setApplicationId(APP_ID)
                    .setDatabaseUrl(DATABASE_URL)
                    .setProjectId(PROJECT_ID)
                    .setStorageBucket(STORAGE_BUCKET)
                    .setGcmSenderId(MESSAGING_SENDER_ID)
                    .build()

                val existing = FirebaseApp.getApps(appContext).firstOrNull { app ->
                    app.options.projectId == PROJECT_ID || app.name == NAMED_APP
                }
                val resolved = existing ?: runCatching {
                    val hasDefault = FirebaseApp.getApps(appContext)
                        .any { it.name == FirebaseApp.DEFAULT_APP_NAME }
                    if (hasDefault) {
                        FirebaseApp.initializeApp(appContext, options, NAMED_APP)
                    } else {
                        FirebaseApp.initializeApp(appContext, options)
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Firebase initialization fallback: ${err.message}")
                }.getOrNull()

                initializedApp = resolved
                resolved
            }
        }

        if (appInstance != null) {
            ensureDatabasePersistence(appInstance)
        }
        return appInstance
    }

    private fun ensureDatabasePersistence(firebaseApp: FirebaseApp) {
        if (rtdbPersistenceEnabled) return
        synchronized(this) {
            if (rtdbPersistenceEnabled) return
            runCatching {
                val db = FirebaseDatabase.getInstance(firebaseApp, DATABASE_URL)
                db.setPersistenceEnabled(true)
            }.onFailure { err ->
                Log.d(TAG, "RTDB persistence already enabled or skipped: ${err.message}")
            }
            rtdbPersistenceEnabled = true
        }
    }

    val database: FirebaseDatabase?
        get() = runCatching {
            val firebaseApp = initializedApp ?: return null
            FirebaseDatabase.getInstance(firebaseApp, DATABASE_URL)
        }.getOrNull()

    fun currentDeviceId(): String? = cachedDeviceId

    @SuppressLint("HardwareIds")
    fun ensureDeviceId(context: Context): String {
        cachedDeviceId?.let { return it }
        synchronized(this) {
            cachedDeviceId?.let { return it }
            val prefs = context.applicationContext.getSharedPreferences(DEVICE_PREFS, Context.MODE_PRIVATE)
            val saved = prefs.getString(KEY_DEVICE_ID, null)?.takeIf { it.isNotBlank() }
            if (saved != null) {
                cachedDeviceId = saved
                return saved
            }

            val androidId = runCatching {
                Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            }.getOrNull()?.trim()

            val baseId = if (!androidId.isNullOrBlank() && androidId != INVALID_ANDROID_ID && androidId.length >= 8) {
                "dev_${sanitizeRtdbKey(androidId)}"
            } else {
                "dev_${UUID.randomUUID().toString().replace("-", "").take(20)}"
            }

            val now = System.currentTimeMillis()
            prefs.edit()
                .putString(KEY_DEVICE_ID, baseId)
                .putLong(KEY_CREATED_AT, now)
                .apply()
            cachedDeviceId = baseId
            return baseId
        }
    }

    /**
     * Initializes Firebase, resolves public IP asynchronously, and registers/updates
     * `/users/{deviceId}/deviceInfo` on launch.
     */
    suspend fun initializeAndRegisterDevice(context: Context): DeviceSyncInfo = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        initialize(appContext)
        val deviceId = ensureDeviceId(appContext)
        val prefs = appContext.getSharedPreferences(DEVICE_PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val createdAt = prefs.getLong(KEY_CREATED_AT, 0L).takeIf { it > 0L } ?: now.also {
            prefs.edit().putLong(KEY_CREATED_AT, it).apply()
        }

        val ipAddress = fetchPublicIpAddress()
        val info = DeviceSyncInfo(
            deviceId = deviceId,
            ipAddress = ipAddress,
            deviceModel = Build.MODEL.orEmpty().ifBlank { "Android Device" },
            manufacturer = Build.MANUFACTURER.orEmpty().ifBlank { "Unknown" },
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            createdAt = createdAt,
            lastActiveAt = now
        )
        _deviceInfo.value = info
        syncDeviceInfo(info)
        info
    }

    private fun fetchPublicIpAddress(): String {
        return runCatching {
            val req = Request.Builder()
                .url("https://api.ipify.org?format=json")
                .header("Accept", "application/json")
                .build()
            ipClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use "unknown"
                val raw = resp.body?.string().orEmpty()
                JSONObject(raw).optString("ip").takeIf { it.isNotBlank() } ?: "unknown"
            }
        }.getOrDefault("unknown")
    }

    private fun syncDeviceInfo(info: DeviceSyncInfo) {
        runCatching {
            val ref = database?.getReference("users")?.child(info.deviceId)?.child("deviceInfo") ?: return
            val payload = mapOf(
                "deviceId" to info.deviceId,
                "ipAddress" to info.ipAddress,
                "deviceModel" to info.deviceModel,
                "manufacturer" to info.manufacturer,
                "androidVersion" to info.androidVersion,
                "createdAt" to info.createdAt,
                "lastActiveAt" to info.lastActiveAt
            )
            ref.updateChildren(payload)
        }.onFailure { Log.w(TAG, "syncDeviceInfo skipped: ${it.message}") }
    }

    // =========================================================================
    // Firebase Realtime Database Sync: /users/{deviceId}/
    // =========================================================================

    fun syncLikedSongs(tracks: List<Track>) {
        val deviceId = currentDeviceId() ?: return
        runCatching {
            val ref = database?.getReference("users")?.child(deviceId)?.child("likedSongs") ?: return
            val map = linkedMapOf<String, Any>()
            tracks.take(250).forEach { track ->
                val safeKey = sanitizeRtdbKey(track.id)
                map[safeKey] = LocalTrackCatalogStore.trackToJson(track).toString()
            }
            ref.setValue(map)
        }.onFailure { Log.w(TAG, "syncLikedSongs skipped: ${it.message}") }
    }

    fun syncPlaylists(playlists: List<PlaylistRecord>) {
        val deviceId = currentDeviceId() ?: return
        runCatching {
            val ref = database?.getReference("users")?.child(deviceId)?.child("playlists") ?: return
            val map = linkedMapOf<String, Any>()
            playlists.filter { !it.isEditorial }.take(60).forEach { pl ->
                val safeKey = sanitizeRtdbKey(pl.id)
                map[safeKey] = mapOf(
                    "id" to pl.id,
                    "title" to pl.title,
                    "description" to pl.description,
                    "ownerName" to pl.ownerName,
                    "isPublic" to pl.isPublic,
                    "artworkUri" to (pl.artworkUri ?: ""),
                    "trackIds" to pl.trackIds,
                    "updatedAt" to pl.updatedAt
                )
            }
            ref.setValue(map)
        }.onFailure { Log.w(TAG, "syncPlaylists skipped: ${it.message}") }
    }

    fun syncRecentlyPlayed(tracks: List<Track>) {
        val deviceId = currentDeviceId() ?: return
        runCatching {
            val ref = database?.getReference("users")?.child(deviceId)?.child("recentlyPlayed") ?: return
            val list = tracks.take(30).map { LocalTrackCatalogStore.trackToJson(it).toString() }
            ref.setValue(list)
        }.onFailure { Log.w(TAG, "syncRecentlyPlayed skipped: ${it.message}") }
    }

    fun syncLastPlayback(snapshot: SavedPlaybackState) {
        val deviceId = currentDeviceId() ?: return
        runCatching {
            val ref = database?.getReference("users")?.child(deviceId)?.child("lastPlayback") ?: return
            val payload = mapOf(
                "trackJson" to LocalTrackCatalogStore.trackToJson(snapshot.currentTrack).toString(),
                "positionMs" to snapshot.positionMs,
                "durationMs" to snapshot.durationMs,
                "playingFromLabel" to snapshot.playingFromLabel,
                "updatedAt" to System.currentTimeMillis()
            )
            ref.setValue(payload)
        }.onFailure { Log.w(TAG, "syncLastPlayback skipped: ${it.message}") }
    }

    fun syncSettings(prefs: UserPreferences) {
        val deviceId = currentDeviceId() ?: return
        runCatching {
            val ref = database?.getReference("users")?.child(deviceId)?.child("settings") ?: return
            val payload = mapOf(
                "audioQuality" to prefs.audioQuality.name,
                "autoplayEnabled" to prefs.autoplayEnabled,
                "crossfadeSeconds" to prefs.crossfadeSeconds,
                "gaplessPlayback" to prefs.gaplessPlayback,
                "automixEnabled" to prefs.automixEnabled,
                "audioNormalizationEnabled" to prefs.audioNormalizationEnabled,
                "normalizationLevel" to prefs.normalizationLevel,
                "monoAudioEnabled" to prefs.monoAudioEnabled,
                "wifiStreamingQuality" to prefs.wifiStreamingQuality,
                "cellularStreamingQuality" to prefs.cellularStreamingQuality,
                "autoAdjustQuality" to prefs.autoAdjustQuality,
                "dataSaverEnabled" to prefs.dataSaverEnabled,
                "showLocalAudioFiles" to prefs.showLocalAudioFiles,
                "autoFetchLyrics" to prefs.autoFetchLyrics,
                "musicRemindersEnabled" to prefs.musicRemindersEnabled,
                "eqEnabled" to prefs.eqEnabled,
                "equalizerPreset" to prefs.equalizerPreset.name,
                "updatedAt" to System.currentTimeMillis()
            )
            ref.updateChildren(payload)
        }.onFailure { Log.w(TAG, "syncSettings skipped: ${it.message}") }
    }

    suspend fun fetchUserCloudData(deviceId: String): CloudUserSnapshot? = withContext(Dispatchers.IO) {
        val ref = database?.getReference("users")?.child(deviceId) ?: return@withContext null
        suspendCancellableCoroutine { cont ->
            ref.get()
                .addOnSuccessListener { snap ->
                    if (!snap.exists()) {
                        if (cont.isActive) cont.resume(null)
                        return@addOnSuccessListener
                    }

                    val likedTracks = mutableListOf<Track>()
                    snap.child("likedSongs").children.forEach { child ->
                        val rawJson = child.getValue(String::class.java) ?: return@forEach
                        runCatching { LocalTrackCatalogStore.trackFromJson(JSONObject(rawJson)) }
                            .getOrNull()
                            ?.let { likedTracks.add(it) }
                    }

                    val recentTracks = mutableListOf<Track>()
                    snap.child("recentlyPlayed").children.forEach { child ->
                        val rawJson = child.getValue(String::class.java) ?: return@forEach
                        runCatching { LocalTrackCatalogStore.trackFromJson(JSONObject(rawJson)) }
                            .getOrNull()
                            ?.let { recentTracks.add(it) }
                    }

                    val playlists = mutableListOf<PlaylistRecord>()
                    snap.child("playlists").children.forEach { child ->
                        val id = child.child("id").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                            ?: return@forEach
                        val title = child.child("title").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                            ?: return@forEach
                        val desc = child.child("description").getValue(String::class.java).orEmpty()
                        val owner = child.child("ownerName").getValue(String::class.java).orEmpty().ifBlank { "You" }
                        val isPub = child.child("isPublic").getValue(Boolean::class.java) ?: true
                        val artUri = child.child("artworkUri").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                        val updatedAt = child.child("updatedAt").getValue(Long::class.java) ?: System.currentTimeMillis()
                        val trackIds = child.child("trackIds").children.mapNotNull { it.getValue(String::class.java) }
                        playlists.add(
                            PlaylistRecord(
                                id = id,
                                title = title,
                                description = desc,
                                ownerName = owner,
                                isPublic = isPub,
                                isEditorial = false,
                                artworkUri = artUri,
                                trackIds = trackIds,
                                updatedAt = updatedAt
                            )
                        )
                    }

                    val lastNode = snap.child("lastPlayback")
                    val lastTrackJson = lastNode.child("trackJson").getValue(String::class.java)
                    val lastPlayback = lastTrackJson?.let { raw ->
                        runCatching {
                            val track = LocalTrackCatalogStore.trackFromJson(JSONObject(raw))
                            if (track != null) {
                                SavedPlaybackState(
                                    currentTrack = track,
                                    queue = listOf(track),
                                    currentIndex = 0,
                                    playingFromLabel = lastNode.child("playingFromLabel").getValue(String::class.java).orEmpty(),
                                    positionMs = lastNode.child("positionMs").getValue(Long::class.java) ?: 0L,
                                    durationMs = lastNode.child("durationMs").getValue(Long::class.java) ?: track.durationMs,
                                    repeatMode = com.example.data.model.RepeatMode.OFF,
                                    shuffleEnabled = false
                                )
                            } else null
                        }.getOrNull()
                    }

                    val settingsNode = snap.child("settings")
                    val reminders = settingsNode.child("musicRemindersEnabled").getValue(Boolean::class.java)
                    val autoplay = settingsNode.child("autoplayEnabled").getValue(Boolean::class.java)
                    val crossfade = settingsNode.child("crossfadeSeconds").getValue(Int::class.java)

                    if (cont.isActive) {
                        cont.resume(
                            CloudUserSnapshot(
                                likedTracks = likedTracks,
                                recentlyPlayed = recentTracks,
                                playlists = playlists,
                                lastPlayback = lastPlayback,
                                musicRemindersEnabled = reminders,
                                autoplayEnabled = autoplay,
                                crossfadeSeconds = crossfade
                            )
                        )
                    }
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "fetchUserCloudData failed: ${e.message}")
                    if (cont.isActive) cont.resume(null)
                }
        }
    }

    private fun sanitizeRtdbKey(raw: String): String =
        raw.replace(Regex("[.#$\\[\\]/]"), "_").take(120)
}
