package com.example.data.provider.ytmusic

import android.content.Context
import android.net.Uri
import android.os.Looper
import android.util.Log
import com.example.data.provider.TrubbleNetwork
import com.example.data.provider.ytmusic.InnerTubeParsers.arr
import com.example.data.provider.ytmusic.InnerTubeParsers.obj
import com.example.data.provider.ytmusic.InnerTubeParsers.path
import com.example.data.provider.ytmusic.InnerTubeParsers.runsText
import com.example.data.provider.ytmusic.InnerTubeParsers.str
import com.example.util.AppLogger
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Structured diagnostic entry for every single stream resolution attempt (each InnerTube client
 * and NewPipeExtractor), surfaced both in Logcat (`YtStreamDebug`) and in the in-app debug panel.
 */
data class StreamAttemptLog(
    val clientName: String,
    val videoId: String,
    val httpStatus: Int? = null,
    val playabilityStatus: String? = null,
    val playabilityReason: String? = null,
    val apiKeyInfo: String? = null,
    val formatSummary: String? = null,
    val probeResult: String? = null,
    val errorMessage: String? = null,
    val stackTrace: String? = null,
    val elapsedMs: Long = 0L,
    val succeeded: Boolean = false,
    val isBotOrLoginRequired: Boolean = false,
    val onMainThread: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis(),
) {
    fun formatPlainText(): String = buildString {
        val icon = if (succeeded) "OK" else if (isBotOrLoginRequired) "BOT/LOGIN" else "FAIL"
        append("[$icon] $clientName (${elapsedMs}ms)")
        if (onMainThread) append(" [MAIN_THREAD!]")
        appendLine()
        appendLine("  videoId: $videoId")
        if (httpStatus != null) appendLine("  HTTP: $httpStatus")
        if (!apiKeyInfo.isNullOrBlank()) appendLine("  key: $apiKeyInfo")
        if (!playabilityStatus.isNullOrBlank() || !playabilityReason.isNullOrBlank()) {
            appendLine("  playabilityStatus: ${playabilityStatus ?: "null"} | reason: ${playabilityReason ?: "none"}")
        }
        if (!formatSummary.isNullOrBlank()) appendLine("  formats: $formatSummary")
        if (!probeResult.isNullOrBlank()) appendLine("  probe: $probeResult")
        if (!errorMessage.isNullOrBlank()) appendLine("  error: $errorMessage")
        if (!stackTrace.isNullOrBlank()) appendLine("  trace: ${stackTrace.lineSequence().take(6).joinToString("\n         ")}")
    }
}

/**
 * Full InnerTube Music & Streaming client ported from CS Music:
 * - Feed, mood chips, genres, charts, new releases, podcasts, live suggestions, filtered search
 * - Album, Artist, Playlist (multi-page continuation) & Infinite Auto-Radio (`next`)
 * - Signed-in YouTube Music account (`SAPISIDHASH` auth) with two-way library & like sync
 * - Hedged multi-client direct stream resolver (ANDROID_VR, VISIONOS, ANDROID_TESTSUITE, TVHTML5, WEB_REMIX)
 *   racing against TeamNewPipe JS-cipher fallback + HTTP Range probe + stream URL caching.
 */
class InnerTubeClient(
    private val sessionProvider: () -> YtMusicSession = { YtMusicSession() },
) {
    private data class WebConfig(
        val apiKey: String = FALLBACK_WEB_KEY,
        val clientVersion: String = FALLBACK_WEB_VERSION,
        val visitorData: String = "",
        val sts: Int? = null,
        val fetchedAtMs: Long = 0L,
        val fetchSucceeded: Boolean = false,
    )

    private data class ClientSpec(
        val name: String,
        val id: String,
        val version: String,
        val apiKey: String,
        val userAgent: String,
        val osName: String? = null,
        val osVersion: String? = null,
        val deviceMake: String? = null,
        val deviceModel: String? = null,
        val androidSdkVersion: Int? = null,
        val useMusicOrigin: Boolean = false,
        val supportsCookies: Boolean = false,
    ) {
        val origin: String get() = if (useMusicOrigin) MUSIC_ORIGIN else YT_ORIGIN
        val referer: String get() = if (name == "TVHTML5") "$YT_ORIGIN/tv" else "$origin/"
        fun streamHeaders(): Map<String, String> = mapOf(
            "User-Agent" to userAgent,
            "Origin" to origin,
            "Referer" to referer,
        )
    }

    val http: OkHttpClient = TrubbleNetwork.sharedClient.newBuilder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    val streamHttp: OkHttpClient = TrubbleNetwork.sharedClient.newBuilder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val webConfig = AtomicReference(WebConfig())
    private val lastGoodClient = AtomicReference(persistedLastGoodClient)
    private val streamCache = ConcurrentHashMap<String, ResolvedAudioStream>()
    private val inFlightStreams = ConcurrentHashMap<String, Deferred<ResolvedAudioStream?>>()
    private val durationCacheMs = ConcurrentHashMap<String, Long>()
    private val durationFetchSemaphore = Semaphore(3)
    // Detached scope surviving caller/UI cancellation so in-flight videoId resolves complete cleanly.
    private val resolverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun clearStreamCache() {
        streamCache.clear()
    }

    /**
     * Background non-blocking warm-up: loads persisted lastGoodClient, fetches InnerTube web config
     * (visitorData/sts/clientVersion), and initializes NewPipe JS engine once.
     */
    fun warmUp(context: Context? = null) {
        context?.let { initPersistence(it) }
        lastGoodClient.set(persistedLastGoodClient)
        runCatching { ensureWebConfig() }
        runCatching { NewPipeStreamExtractor.ensureInit(http) }
    }

    // ------------------------------------------------------------------ Config & SAPISIDHASH

    private fun ensureWebConfig(): WebConfig {
        val cur = webConfig.get()
        val now = System.currentTimeMillis()
        // Short backoff (10s) on failed fetches so a transient error doesn't poison config for 30 minutes.
        val ttl = if (cur.fetchSucceeded) 30 * 60_000L else 10_000L
        if (cur.fetchedAtMs > 0L && now - cur.fetchedAtMs < ttl) return cur

        val reqBuilder = Request.Builder()
            .url("$MUSIC_ORIGIN/?hl=${langCode()}&gl=${countryCode()}")
            .header("User-Agent", WEB_UA)
            .header("Accept-Language", "${langCode()}-${countryCode()},${langCode()};q=0.9,en;q=0.8")
        val sess = sessionProvider()
        if (sess.isConnected) {
            reqBuilder.header("Cookie", sess.cookies)
            NewPipeStreamExtractor.setSessionCookies(sess.cookies)
        }
        val updated = try {
            http.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.e(DEBUG_TAG, "[WebConfig] HTTP ${resp.code} ${resp.message} fetching $MUSIC_ORIGIN")
                    return@use cur.copy(fetchedAtMs = now, fetchSucceeded = false)
                }
                val html = resp.body?.string().orEmpty()
                val key = API_KEY_RE.find(html)?.groupValues?.getOrNull(1) ?: cur.apiKey
                val ver = CLIENT_VER_RE.find(html)?.groupValues?.getOrNull(1) ?: cur.clientVersion
                val vis = VISITOR_RE.find(html)?.groupValues?.getOrNull(1) ?: cur.visitorData
                val sts = STS_RE.find(html)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: cur.sts
                Log.d(
                    DEBUG_TAG,
                    "[WebConfig] HTTP ${resp.code} OK (keyLen=${key.length}, ver=$ver, " +
                        "hasVisitor=${vis.isNotBlank()}, sts=$sts)",
                )
                WebConfig(key, ver, vis, sts, now, fetchSucceeded = true)
            }
        } catch (t: Throwable) {
            Log.e(DEBUG_TAG, "[WebConfig] Failed: ${t.javaClass.simpleName}: ${t.message}", t)
            cur.copy(fetchedAtMs = now, fetchSucceeded = false)
        }
        webConfig.set(updated)
        return updated
    }

    private fun updateVisitorFromResponse(root: JsonObject) {
        val vis = root.path("responseContext", "visitorData").str()?.takeIf { it.isNotBlank() } ?: return
        val cur = webConfig.get()
        if (cur.visitorData.isBlank()) webConfig.set(cur.copy(visitorData = vis))
    }

    private fun buildWebRemixContext(cfg: WebConfig, sess: YtMusicSession): JsonObject = buildJsonObject {
        put("client", buildJsonObject {
            put("clientName", "WEB_REMIX")
            put("clientVersion", cfg.clientVersion)
            put("hl", langCode())
            put("gl", countryCode())
            put("platform", "DESKTOP")
            if (cfg.visitorData.isNotBlank() && !sess.isConnected) {
                put("visitorData", cfg.visitorData)
            }
        })
        put("user", buildJsonObject { put("lockedSafetyMode", false) })
    }

    private fun postMusicApi(
        endpoint: String,
        authenticated: Boolean = true,
        buildBody: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit,
    ): JsonObject? {
        val cfg = ensureWebConfig()
        val sess = sessionProvider().takeIf { authenticated && it.isConnected } ?: YtMusicSession()
        val payload = buildJsonObject {
            put("context", buildWebRemixContext(cfg, sess))
            buildBody(this)
        }.toString()

        val req = Request.Builder()
            .url("$MUSIC_API/$endpoint?key=${cfg.apiKey}&prettyPrint=false")
            .post(payload.toRequestBody(JSON_MEDIA))
            .header("User-Agent", WEB_UA)
            .header("Origin", MUSIC_ORIGIN)
            .header("Referer", "$MUSIC_ORIGIN/")
            .header("X-YouTube-Client-Name", "67")
            .header("X-YouTube-Client-Version", cfg.clientVersion)
            .apply {
                if (cfg.visitorData.isNotBlank() && !sess.isConnected) {
                    header("X-Goog-Visitor-Id", cfg.visitorData)
                }
                if (sess.isConnected) applyAuthHeaders(this, sess, MUSIC_ORIGIN)
            }
            .build()

        return runCatching {
            http.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful || text.isEmpty()) {
                    val msg = "YouTube Music HTTP ${resp.code} on $endpoint"
                    _connectionStatus.value = "HTTP ${resp.code} Error"
                    _lastDiagnostic.value = msg
                    Log.e(DEBUG_TAG, "[MusicApi] $msg body=${text.take(240)}")
                    return@use null
                }
                val parsed = json.parseToJsonElement(text).obj()
                if (parsed != null) {
                    updateVisitorFromResponse(parsed)
                    _connectionStatus.value = "Active"
                    _lastDiagnostic.value = "HTTP ${resp.code} OK ($endpoint)"
                }
                parsed
            }
        }.onFailure {
            val msg = "YouTube Music $endpoint failed: ${it.javaClass.simpleName}: ${it.message}"
            _connectionStatus.value = "Connection Error"
            _lastDiagnostic.value = msg
            Log.e(DEBUG_TAG, "[MusicApi] $msg", it)
        }.getOrNull()
    }

    fun getCachedDurationMs(videoId: String): Long? =
        durationCacheMs[videoId.trim()]?.takeIf { it > 0L }

    fun cacheDurationMs(videoId: String, durationMs: Long) {
        val cleanId = videoId.trim()
        if (cleanId.isNotEmpty() && durationMs > 0L) {
            durationCacheMs[cleanId] = durationMs
        }
    }

    /**
     * Lightweight background duration lookup via InnerTube `player` metadata (cached per videoId).
     */
    suspend fun fetchVideoDurationMs(videoId: String): Long? = withContext(Dispatchers.IO) {
        val cleanId = videoId.trim()
        if (cleanId.isEmpty()) return@withContext null
        durationCacheMs[cleanId]?.let { return@withContext it }

        durationFetchSemaphore.withPermit {
            durationCacheMs[cleanId]?.let { return@withPermit it }
            val resp = withTimeoutOrNull(4_000L) {
                postMusicApi("player", authenticated = false) {
                    put("videoId", cleanId)
                }
            }
            val lengthSec = resp?.path("videoDetails", "lengthSeconds")?.str()?.toLongOrNull() ?: 0L
            if (lengthSec > 0L) {
                val ms = lengthSec * 1_000L
                durationCacheMs[cleanId] = ms
                return@withPermit ms
            }
            null
        }
    }

    private fun applyAuthHeaders(builder: Request.Builder, sess: YtMusicSession, origin: String) {
        val cookieMap = parseCookieMap(sess.cookies)
        val sapisid = cookieMap["SAPISID"] ?: cookieMap["__Secure-3PAPISID"] ?: cookieMap["__Secure-1PAPISID"] ?: return
        val ts = System.currentTimeMillis() / 1000L
        val parts = ArrayList<String>(3)
        parts.add("SAPISIDHASH ${ts}_${sha1Hex("$ts $sapisid $origin")}")
        cookieMap["__Secure-1PAPISID"]?.let { parts.add("SAPISID1PHASH ${ts}_${sha1Hex("$ts $it $origin")}") }
        cookieMap["__Secure-3PAPISID"]?.let { parts.add("SAPISID3PHASH ${ts}_${sha1Hex("$ts $it $origin")}") }
        builder.header("Cookie", sess.cookies)
        builder.header("Authorization", parts.joinToString(" "))
        builder.header("X-Origin", origin)
        builder.header("X-Goog-AuthUser", sess.authUser.ifBlank { "0" })
        if (sess.dataSyncId.isNotBlank()) {
            builder.header("X-Goog-PageId", sess.dataSyncId.substringBefore("||"))
        }
    }

    // ------------------------------------------------------------------ Feed, Explore, Moods, Charts, Podcasts

    suspend fun fetchHomeFeed(chipParams: String? = null): MusicHomeFeed = withContext(Dispatchers.IO) {
        val root = postMusicApi("browse") {
            put("browseId", "FEmusic_home")
            if (!chipParams.isNullOrBlank()) put("params", chipParams)
        } ?: return@withContext MusicHomeFeed()
        val first = InnerTubeParsers.parseHomeFeed(root)
        if (first.shelves.size < 5 && !first.continuation.isNullOrBlank()) {
            val second = fetchHomeContinuation(first.continuation)
            first.copy(
                shelves = first.shelves + second.shelves,
                continuation = second.continuation,
            )
        } else first
    }

    suspend fun fetchHomeContinuation(continuation: String): MusicHomeFeed = withContext(Dispatchers.IO) {
        val root = postMusicApi("browse") {
            put("continuation", continuation)
        } ?: return@withContext MusicHomeFeed()
        InnerTubeParsers.parseHomeFeed(root)
    }

    suspend fun fetchMoodsAndGenres(): List<MusicShelf> = withContext(Dispatchers.IO) {
        val root = postMusicApi("browse") { put("browseId", "FEmusic_moods_and_genres") }
            ?: return@withContext emptyList()
        val contents = root.path(
            "contents", "singleColumnBrowseResultsRenderer", "tabs", 0,
            "tabRenderer", "content", "sectionListRenderer", "contents",
        ).arr()
        InnerTubeParsers.parseSectionContents(contents)
    }

    suspend fun fetchBrowseShelves(browseId: String, params: String? = null): Pair<String, List<MusicShelf>> =
        withContext(Dispatchers.IO) {
            val root = postMusicApi("browse") {
                put("browseId", browseId)
                if (!params.isNullOrBlank()) put("params", params)
            } ?: return@withContext "" to emptyList()
            val title = runsText(root.path("header", "musicHeaderRenderer", "title"))
                .ifBlank { runsText(root.path("header", "musicDetailHeaderRenderer", "title")) }
            val contents = root.path(
                "contents", "singleColumnBrowseResultsRenderer", "tabs", 0,
                "tabRenderer", "content", "sectionListRenderer", "contents",
            ).arr()
            title to InnerTubeParsers.parseSectionContents(contents)
        }

    suspend fun fetchCharts(countryCode: String = countryCode()): List<MusicShelf> = withContext(Dispatchers.IO) {
        val code = countryCode.trim().uppercase(Locale.US).takeIf { it.length == 2 } ?: "ZZ"
        val root = postMusicApi("browse") {
            put("browseId", "FEmusic_charts")
            put("formData", buildJsonObject {
                put("selectedValues", buildJsonArray { add(JsonPrimitive(code)) })
            })
        } ?: return@withContext emptyList()
        val contents = root.path(
            "contents", "singleColumnBrowseResultsRenderer", "tabs", 0,
            "tabRenderer", "content", "sectionListRenderer", "contents",
        ).arr()
        InnerTubeParsers.parseSectionContents(contents)
    }

    suspend fun fetchNewReleases(): List<MusicShelf> = withContext(Dispatchers.IO) {
        fetchBrowseShelves("FEmusic_new_releases").second.ifEmpty {
            fetchBrowseShelves("FEmusic_new_releases_albums").second
        }
    }

    suspend fun fetchPodcasts(): List<MusicShelf> = withContext(Dispatchers.IO) {
        val shelves = fetchBrowseShelves("FEmusic_podcasts").second
        if (shelves.isNotEmpty()) return@withContext shelves
        val episodes = searchPodcasts("top podcasts music gaming tech")
        if (episodes.isNotEmpty()) listOf(MusicShelf("Featured Podcasts", tracks = episodes)) else emptyList()
    }

    // ------------------------------------------------------------------ Search & Live Suggestions

    suspend fun fetchSearchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()
        val root = postMusicApi("music/get_search_suggestions") { put("input", q) }
            ?: return@withContext emptyList()
        val out = LinkedHashSet<String>()
        root["contents"].arr()?.forEach { section ->
            section.obj()?.path("searchSuggestionsSectionRenderer", "contents").arr()?.forEach { item ->
                val sug = runsText(item.obj()?.path("searchSuggestionRenderer", "suggestion")).trim()
                if (sug.isNotEmpty()) out.add(sug)
            }
        }
        out.take(8)
    }

    suspend fun searchAll(query: String): MusicSearchResults = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext MusicSearchResults(q)
        coroutineScope {
            val songsDef = async { searchSongs(q) }
            val albumsDef = async { searchEntities(q, FILTER_ALBUMS, MusicEntityKind.ALBUM) }
            val artistsDef = async { searchEntities(q, FILTER_ARTISTS, MusicEntityKind.ARTIST) }
            val playlistsDef = async { searchEntities(q, FILTER_PLAYLISTS, MusicEntityKind.PLAYLIST) }
            val videosDef = async { searchTracksFiltered(q, FILTER_VIDEOS) }
            val podcastsDef = async { searchPodcasts(q) }
            MusicSearchResults(
                query = q,
                songs = songsDef.await(),
                videos = videosDef.await(),
                albums = albumsDef.await(),
                artists = artistsDef.await(),
                playlists = playlistsDef.await(),
                podcasts = podcastsDef.await(),
            )
        }
    }

    suspend fun searchSongs(query: String, limit: Int = 25): List<MusicTrack> =
        searchTracksFiltered(query, FILTER_SONGS, limit)

    suspend fun searchPodcasts(query: String, limit: Int = 20): List<MusicTrack> =
        searchTracksFiltered(query, FILTER_PODCASTS, limit).map { it.copy(isPodcast = true) }

    private suspend fun searchTracksFiltered(query: String, params: String, limit: Int = 25): List<MusicTrack> =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            if (q.isEmpty()) return@withContext emptyList()
            val root = postMusicApi("search") {
                put("query", q)
                put("params", params)
            } ?: return@withContext emptyList()
            InnerTubeParsers.collectAllTracks(root["contents"]).dedupeTracks().take(limit)
        }

    private suspend fun searchEntities(
        query: String,
        params: String,
        expectedKind: MusicEntityKind,
    ): List<MusicEntity> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()
        val root = postMusicApi("search") {
            put("query", q)
            put("params", params)
        } ?: return@withContext emptyList()
        InnerTubeParsers.collectAllEntities(root["contents"])
            .map { if (expectedKind == MusicEntityKind.PLAYLIST && it.kind == MusicEntityKind.PLAYLIST) it else it.copy(kind = expectedKind) }
            .distinctBy { it.id }
            .take(20)
    }

    // ------------------------------------------------------------------ Album, Artist, Playlist & Radio

    suspend fun fetchAlbum(browseId: String): MusicAlbumPage? = withContext(Dispatchers.IO) {
        val clean = browseId.trim()
        if (clean.startsWith("OLAK5uy_")) {
            val pl = fetchPlaylist(clean) ?: return@withContext null
            return@withContext MusicAlbumPage(
                browseId = clean,
                playlistId = clean,
                title = pl.title,
                artist = pl.author ?: pl.tracks.firstOrNull()?.artist ?: "Unknown Artist",
                artworkUrl = pl.coverUrl,
                tracks = pl.tracks,
            )
        }
        val root = postMusicApi("browse") { put("browseId", clean) } ?: return@withContext null
        InnerTubeParsers.parseAlbumPage(clean, root)
    }

    suspend fun fetchArtist(browseId: String): MusicArtistPage? = withContext(Dispatchers.IO) {
        val root = postMusicApi("browse") { put("browseId", browseId.trim()) } ?: return@withContext null
        val page = InnerTubeParsers.parseArtistPage(browseId.trim(), root)
        if (page.topSongs.size < 10 && !page.shufflePlaylistId.isNullOrBlank()) {
            val more = runCatching { fetchPlaylist(page.shufflePlaylistId, maxPages = 1)?.tracks }.getOrNull()
            if (!more.isNullOrEmpty() && more.size > page.topSongs.size) {
                return@withContext page.copy(topSongs = (page.topSongs + more).dedupeTracks().take(25))
            }
        }
        page
    }

    suspend fun fetchPlaylist(playlistId: String, maxPages: Int = 25): MusicPlaylist? = withContext(Dispatchers.IO) {
        val raw = playlistId.trim()
        val browseId = when {
            raw.startsWith("VL") || raw.startsWith("FE") || raw.startsWith("MPSP") || raw.startsWith("MPREb_") -> raw
            else -> "VL$raw"
        }
        val root = postMusicApi("browse") { put("browseId", browseId) } ?: return@withContext null
        val initial = InnerTubeParsers.parsePlaylistHeader(browseId, root)
        val allTracks = ArrayList<MusicTrack>(initial.tracks)
        var token = InnerTubeParsers.findDeepContinuation(root["contents"])
        val seenTokens = HashSet<String>()
        var page = 0
        while (!token.isNullOrBlank() && page < maxPages && seenTokens.add(token)) {
            page++
            val contRoot = postMusicApi("browse") { put("continuation", token) } ?: break
            val batch = InnerTubeParsers.collectAllTracks(contRoot)
            if (batch.isEmpty()) break
            allTracks.addAll(batch)
            token = InnerTubeParsers.findDeepContinuation(contRoot)
        }
        var finalTracks = allTracks.dedupeTracks()
        if (finalTracks.isEmpty()) {
            finalTracks = fetchRadioQueue(videoId = null, playlistId = raw.removePrefix("VL"))
        }
        initial.copy(
            tracks = finalTracks,
            artworkUrl = initial.artworkUrl ?: finalTracks.firstOrNull()?.artworkUrl,
        )
    }

    data class MusicRadioPage(
        val tracks: List<MusicTrack>,
        val continuation: String? = null,
    )

    suspend fun fetchRadioQueuePage(
        videoId: String?,
        playlistId: String? = null,
        continuation: String? = null,
    ): MusicRadioPage = withContext(Dispatchers.IO) {
        val root = postMusicApi("next") {
            if (!continuation.isNullOrBlank()) {
                put("continuation", continuation)
            } else {
                if (!videoId.isNullOrBlank()) put("videoId", videoId)
                val pl = playlistId?.takeIf { it.isNotBlank() }
                    ?: videoId?.takeIf { it.isNotBlank() }?.let { "RDAMVM$it" }
                if (pl != null) put("playlistId", pl)
                put("isAudioOnly", true)
                put("enablePersistentPlaylistPanel", true)
            }
        } ?: return@withContext MusicRadioPage(emptyList(), null)
        val tracks = InnerTubeParsers.collectAllTracks(root).dedupeTracks()
        val nextToken = InnerTubeParsers.findDeepContinuation(root)
        MusicRadioPage(tracks = tracks, continuation = nextToken)
    }

    suspend fun fetchRadioQueue(videoId: String?, playlistId: String? = null): List<MusicTrack> =
        fetchRadioQueuePage(videoId = videoId, playlistId = playlistId, continuation = null).tracks

    suspend fun fetchYouTubeLyrics(videoId: String): String? = withContext(Dispatchers.IO) {
        val nextRoot = postMusicApi("next") {
            put("videoId", videoId)
            put("isAudioOnly", true)
        } ?: return@withContext null
        val tabs = nextRoot.path(
            "contents", "singleColumnMusicWatchNextResultsRenderer", "tabbedRenderer",
            "watchNextTabbedResultsRenderer", "tabs",
        ).arr() ?: return@withContext null
        var lyricsBrowseId: String? = null
        for (tEl in tabs) {
            val tab = tEl.obj()?.get("tabRenderer").obj() ?: continue
            val title = tab["title"].str().orEmpty()
            val bId = tab.path("endpoint", "browseEndpoint", "browseId").str()
            if (!bId.isNullOrBlank() && (title.contains("Lyric", ignoreCase = true) || bId.startsWith("MPLYt"))) {
                lyricsBrowseId = bId
                break
            }
        }
        val bId = lyricsBrowseId ?: return@withContext null
        val browseRoot = postMusicApi("browse") { put("browseId", bId) } ?: return@withContext null
        val text = runsText(
            browseRoot.path("contents", "sectionListRenderer", "contents", 0, "musicDescriptionShelfRenderer", "description"),
        ).trim()
        text.takeIf { it.isNotEmpty() }
    }

    // ------------------------------------------------------------------ Stream Resolver (Direct Clients + NewPipe Race)

    fun invalidateStream(videoId: String) {
        streamCache.keys.removeIf { it.startsWith("$videoId|") }
    }

    fun getCachedStream(videoId: String): ResolvedAudioStream? {
        val exact = streamCache["$videoId|0"]
        return exact?.takeIf { it.isFresh() && !it.isHls }
    }

    /**
     * Resolves a direct (non-HLS) audio stream for offline downloads, preferring itag 251 (webm/opus)
     * or itag 140 (m4a). Supports [excludedClients] so throttled/403 clients can be swapped out.
     */
    suspend fun resolveDownloadStream(
        videoId: String,
        forceRefresh: Boolean = false,
        excludedClients: Set<String> = emptySet(),
    ): ResolvedAudioStream? = withContext(Dispatchers.IO) {
        val cacheKey = "$videoId|0"
        if (!forceRefresh) {
            val cached = streamCache[cacheKey]?.takeIf {
                it.isFresh() && !it.isHls && it.clientName !in excludedClients
            }
            if (cached != null) {
                Log.d("Download", "resolve cache HIT videoId=$videoId client=${cached.clientName} itag=${cached.itag} mime=${cached.mimeType} len=${cached.contentLength}")
                return@withContext cached
            }
        } else {
            invalidateStream(videoId)
        }

        val attemptLogs = CopyOnWriteArrayList<StreamAttemptLog>()
        val candidates = PLAYER_CLIENTS.filter { it.name !in excludedClients }
        val ordered = buildList {
            val pref = lastGoodClient.get().ifBlank { persistedLastGoodClient }
            candidates.firstOrNull { it.name == pref }?.let(::add)
            candidates.filterTo(this) { it.name != pref }
        }

        // Try direct InnerTube clients sequentially in priority order (fast, avoids wasted races when excluding clients)
        for (client in ordered) {
            val startMs = System.currentTimeMillis()
            val stream = runCatching {
                resolveWithInnerTubeClient(
                    client = client,
                    videoId = videoId,
                    maxBitrateBps = null,
                    attemptLogs = attemptLogs,
                    startMs = startMs,
                )
            }.getOrNull()
            if (stream != null && !stream.isHls) {
                streamCache[cacheKey] = stream
                Log.d("Download", "resolve OK videoId=$videoId client=${stream.clientName} itag=${stream.itag} mime=${stream.mimeType} len=${stream.contentLength}")
                return@withContext stream
            }
        }

        // Fallback to NewPipeExtractor if not excluded
        if ("NEWPIPE" !in excludedClients && ordered.all { it.name != "NEWPIPE" }) {
            val npRes = runCatching {
                NewPipeStreamExtractor.resolveAudioStreamDetailed(http, videoId, null)
            }.getOrNull()
            val s = npRes?.stream
            if (s != null && !s.isHls) {
                streamCache[cacheKey] = s
                Log.d("Download", "resolve OK videoId=$videoId client=${s.clientName} itag=${s.itag} mime=${s.mimeType} len=${s.contentLength}")
                return@withContext s
            }
        }

        Log.w("Download", "resolve FAILED videoId=$videoId excluded=$excludedClients logs=${attemptLogs.size}")
        null
    }

    suspend fun resolveStream(
        videoId: String,
        maxBitrateBps: Int? = null,
        forceRefresh: Boolean = false,
    ): ResolvedAudioStream? = withContext(Dispatchers.IO) {
        val onMain = Looper.myLooper() == Looper.getMainLooper()
        if (onMain) {
            Log.e(DEBUG_TAG, "WARNING: resolveStream($videoId) called on MAIN THREAD!")
        } else {
            Log.d(DEBUG_TAG, "=== resolveStream START videoId=$videoId forceRefresh=$forceRefresh thread=${Thread.currentThread().name} ===")
        }

        val cacheKey = "$videoId|${maxBitrateBps ?: 0}"
        if (forceRefresh) {
            invalidateStream(videoId)
            inFlightStreams.remove(cacheKey)?.cancel()
        } else {
            streamCache[cacheKey]?.takeIf { it.isFresh() }?.let {
                AppLogger.d(DEBUG_TAG, "Cache HIT for $videoId -> ${it.clientName} (${it.qualityBadge})")
                recordResolveDone(videoId, it.clientName, cacheHit = true)
                return@withContext it
            }
        }

        val existing = inFlightStreams[cacheKey]?.takeIf { it.isActive }
        val targetDeferred: Deferred<ResolvedAudioStream?> = if (existing != null) {
            Log.d(DEBUG_TAG, "Joining existing in-flight resolve for $videoId")
            existing
        } else {
            val createdRef = AtomicReference<Deferred<ResolvedAudioStream?>?>(null)
            val newDeferred = resolverScope.async {
                val attemptLogs = CopyOnWriteArrayList<StreamAttemptLog>()
                try {
                    val resolved = withTimeoutOrNull(28_000L) {
                        raceStreamResolvers(videoId, maxBitrateBps, attemptLogs)
                    }
                    val orderedLogs = attemptLogs.toList().sortedBy { it.timestampMs }
                    _lastAttemptLogs.value = orderedLogs
                    _lastAttemptVideoId.value = videoId

                    val anySucceeded = resolved != null || orderedLogs.any { it.succeeded }
                    val botDetected = !anySucceeded && orderedLogs.any { it.isBotOrLoginRequired }
                    _botBlockDetected.value = botDetected

                    if (resolved != null) {
                        if (streamCache.size > 80) streamCache.entries.removeIf { !it.value.isFresh() }
                        streamCache[cacheKey] = resolved
                        recordResolveDone(videoId, resolved.clientName, cacheHit = false)
                        val summary = "Stream via ${resolved.clientName} (${resolved.qualityBadge})"
                        _lastDiagnostic.value = summary
                        _connectionStatus.value = "Active"
                        AppLogger.d(DEBUG_TAG, "=== resolveStream SUCCESS videoId=$videoId -> $summary ===")
                    } else {
                        val summary = buildFailureSummary(videoId, orderedLogs)
                        _lastDiagnostic.value = summary
                        _connectionStatus.value = if (botDetected) "Bot/Login Blocked" else "Stream Error"
                        if (botDetected) {
                            AppLogger.w(DEBUG_TAG, "resolveStream blocked by YouTube bot/login check ($videoId): $summary")
                        } else {
                            AppLogger.w(DEBUG_TAG, "resolveStream failed ($videoId): $summary")
                        }
                    }
                    resolved
                } catch (e: CancellationException) {
                    // Never treat coroutine cancellation as a playback/stream failure.
                    throw e
                } catch (t: Throwable) {
                    val trace = Log.getStackTraceString(t)
                    attemptLogs.add(
                        StreamAttemptLog(
                            clientName = "RESOLVER",
                            videoId = videoId,
                            errorMessage = "${t.javaClass.simpleName}: ${t.message}",
                            stackTrace = trace,
                            succeeded = false,
                            onMainThread = Looper.myLooper() == Looper.getMainLooper(),
                        ),
                    )
                    _lastAttemptLogs.value = attemptLogs.toList()
                    _lastAttemptVideoId.value = videoId
                    val msg = "Stream resolve failed ($videoId): ${t.javaClass.simpleName}: ${t.message}"
                    _lastDiagnostic.value = msg
                    Log.e(DEBUG_TAG, msg, t)
                    null
                } finally {
                    createdRef.get()?.let { inFlightStreams.remove(cacheKey, it) }
                }
            }
            createdRef.set(newDeferred)
            val raced = inFlightStreams.putIfAbsent(cacheKey, newDeferred)
            if (raced != null && raced.isActive) {
                newDeferred.cancel()
                raced
            } else {
                newDeferred
            }
        }

        // Rethrow CancellationException cleanly if the *caller* stops waiting, leaving targetDeferred alive.
        try {
            targetDeferred.await()
        } catch (e: CancellationException) {
            throw e
        }
    }

    private fun buildFailureSummary(videoId: String, logs: List<StreamAttemptLog>): String {
        if (logs.isEmpty()) {
            return "No playable YouTube stream found for $videoId (all clients timed out or returned no response)"
        }
        val botLog = logs.firstOrNull { it.isBotOrLoginRequired }
        if (botLog != null) {
            val reason = botLog.playabilityReason ?: botLog.errorMessage ?: "LOGIN_REQUIRED"
            return "BOT CHECK / LOGIN_REQUIRED (IP blocked): $reason"
        }
        val compact = logs.joinToString(" | ") { log ->
            val part = when {
                log.playabilityStatus != null && log.playabilityStatus != "OK" ->
                    "${log.playabilityStatus}${log.playabilityReason?.let { ": ${it.take(40)}" }.orEmpty()}"
                log.httpStatus != null && log.httpStatus !in 200..299 ->
                    "HTTP ${log.httpStatus}"
                !log.errorMessage.isNullOrBlank() ->
                    log.errorMessage.take(48)
                !log.probeResult.isNullOrBlank() ->
                    "probe ${log.probeResult}"
                else -> "empty"
            }
            "${log.clientName}=$part"
        }
        return "No playable YouTube stream ($videoId): $compact"
    }

    private suspend fun raceStreamResolvers(
        videoId: String,
        maxBitrateBps: Int?,
        attemptLogs: CopyOnWriteArrayList<StreamAttemptLog>,
    ): ResolvedAudioStream? {
        val preferred = lastGoodClient.get().ifBlank { persistedLastGoodClient }
        val orderedClients = buildList {
            PLAYER_CLIENTS.firstOrNull { it.name == preferred }?.let(::add)
            PLAYER_CLIENTS.filterTo(this) { it.name != preferred }
        }

        val totalTasks = orderedClients.size + 1
        val resultsChannel = Channel<Pair<Deferred<ResolvedAudioStream?>, ResolvedAudioStream?>>(capacity = Channel.UNLIMITED)
        val jobs = ArrayList<Deferred<ResolvedAudioStream?>>(totalTasks)
        val winnerFound = java.util.concurrent.atomic.AtomicBoolean(false)

        // Launch ALL InnerTube clients simultaneously (zero stagger) for fastest song start.
        orderedClients.forEach { client ->
            val outcomeRef = AtomicReference<ResolvedAudioStream?>(null)
            val job = resolverScope.async {
                val startMs = System.currentTimeMillis()
                try {
                    val res = resolveWithInnerTubeClient(client, videoId, maxBitrateBps, attemptLogs, startMs)
                    outcomeRef.set(res)
                    if (res != null) winnerFound.set(true)
                    res
                } catch (e: CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    val trace = Log.getStackTraceString(t)
                    val msg = "${t.javaClass.simpleName}: ${t.message}"
                    val isBot = looksLikeBotOrLogin(msg)
                    AppLogger.e(DEBUG_TAG, "[${client.name}][$videoId] Uncaught exception: $msg", t)
                    attemptLogs.add(
                        StreamAttemptLog(
                            clientName = client.name,
                            videoId = videoId,
                            errorMessage = msg,
                            stackTrace = trace,
                            elapsedMs = System.currentTimeMillis() - startMs,
                            succeeded = false,
                            isBotOrLoginRequired = isBot,
                            onMainThread = Looper.myLooper() == Looper.getMainLooper(),
                        ),
                    )
                    null
                }
            }
            job.invokeOnCompletion { resultsChannel.trySend(job to outcomeRef.get()) }
            jobs.add(job)
        }

        // Keep NewPipe as a delayed fallback (~1200ms) so fast direct clients never contend with JS deciphering.
        val npOutcomeRef = AtomicReference<ResolvedAudioStream?>(null)
        val npJob = resolverScope.async {
            val startMs = System.currentTimeMillis()
            try {
                delay(1_200L)
                if (winnerFound.get()) return@async null
                val npRes = NewPipeStreamExtractor.resolveAudioStreamDetailed(http, videoId, maxBitrateBps)
                val s = npRes.stream
                val elapsed = System.currentTimeMillis() - startMs
                if (s != null) {
                    val isBot = looksLikeBotOrLogin(npRes.errorMessage) || looksLikeBotOrLogin(npRes.httpDetail)
                    val logEntry = StreamAttemptLog(
                        clientName = "NEWPIPE",
                        videoId = videoId,
                        httpStatus = npRes.httpStatus,
                        formatSummary = "audio=${npRes.audioStreamCount}, prog=${npRes.progressiveAudioCount}, hls=${npRes.hlsAvailable}, picked=${s.itag ?: "hls"}/${s.mimeType}",
                        probeResult = "skipped (fast start)",
                        elapsedMs = elapsed,
                        succeeded = true,
                        isBotOrLoginRequired = isBot,
                        onMainThread = Looper.myLooper() == Looper.getMainLooper(),
                    )
                    attemptLogs.add(logEntry)
                    AppLogger.d(DEBUG_TAG, logEntry.formatPlainText())
                    winnerFound.set(true)
                    npOutcomeRef.set(s)
                    s
                } else {
                    val isBot = looksLikeBotOrLogin(npRes.errorMessage) || looksLikeBotOrLogin(npRes.httpDetail)
                    val logEntry = StreamAttemptLog(
                        clientName = "NEWPIPE",
                        videoId = videoId,
                        httpStatus = npRes.httpStatus,
                        formatSummary = "audio=${npRes.audioStreamCount}, prog=${npRes.progressiveAudioCount}, hls=${npRes.hlsAvailable}",
                        errorMessage = npRes.errorMessage ?: npRes.httpDetail ?: "No stream returned",
                        stackTrace = npRes.stackTrace,
                        elapsedMs = elapsed,
                        succeeded = false,
                        isBotOrLoginRequired = isBot,
                        onMainThread = Looper.myLooper() == Looper.getMainLooper(),
                    )
                    attemptLogs.add(logEntry)
                    if (isBot) {
                        AppLogger.w(DEBUG_TAG, "[NEWPIPE][$videoId] IP/Session blocked: ${logEntry.errorMessage}")
                    } else {
                        AppLogger.w(DEBUG_TAG, logEntry.formatPlainText())
                    }
                    null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                val trace = Log.getStackTraceString(t)
                val msg = "${t.javaClass.simpleName}: ${t.message}"
                AppLogger.w(DEBUG_TAG, "[NEWPIPE][$videoId] Extractor error: $msg")
                attemptLogs.add(
                    StreamAttemptLog(
                        clientName = "NEWPIPE",
                        videoId = videoId,
                        errorMessage = msg,
                        stackTrace = trace,
                        elapsedMs = System.currentTimeMillis() - startMs,
                        succeeded = false,
                        isBotOrLoginRequired = looksLikeBotOrLogin(msg),
                        onMainThread = Looper.myLooper() == Looper.getMainLooper(),
                    ),
                )
                null
            }
        }
        npJob.invokeOnCompletion { resultsChannel.trySend(npJob to npOutcomeRef.get()) }
        jobs.add(npJob)

        val pending = jobs.toMutableSet()
        var winner: ResolvedAudioStream? = null
        try {
            while (pending.isNotEmpty() && winner == null) {
                val (finishedJob, stream) = resultsChannel.receive()
                pending.remove(finishedJob)
                if (stream != null) {
                    winner = stream
                    winnerFound.set(true)
                }
            }
        } finally {
            // Return the FIRST valid stream immediately; cancel losing sibling jobs without waiting.
            for (job in pending) job.cancel()
            resultsChannel.close()
        }
        winner?.clientName?.takeUnless { it.startsWith("NEWPIPE") }?.let { winningClient ->
            lastGoodClient.set(winningClient)
            saveLastGoodClient(winningClient)
        }
        return winner
    }

    private fun resolveWithInnerTubeClient(
        client: ClientSpec,
        videoId: String,
        maxBitrateBps: Int?,
        attemptLogs: CopyOnWriteArrayList<StreamAttemptLog>,
        startMs: Long,
        overrideApiKey: String? = null,
    ): ResolvedAudioStream? {
        val cfg = ensureWebConfig()
        val sess = sessionProvider().takeIf { client.supportsCookies && it.isConnected } ?: YtMusicSession()
        val apiBase = if (client.useMusicOrigin) MUSIC_API else YT_API
        val key = overrideApiKey ?: if (client.useMusicOrigin) cfg.apiKey else client.apiKey
        val version = if (client.name == "WEB_REMIX") cfg.clientVersion else client.version
        val keyInfo = "len=${key.length} (${if (overrideApiKey != null) "webFallback" else if (client.useMusicOrigin) "webCfg" else "clientSpec"})"

        val payload = buildJsonObject {
            put("context", buildJsonObject {
                put("client", buildJsonObject {
                    put("clientName", client.name)
                    put("clientVersion", version)
                    put("hl", "en")
                    put("gl", countryCode())
                    client.osName?.let { put("osName", it) }
                    client.osVersion?.let { put("osVersion", it) }
                    client.deviceMake?.let { put("deviceMake", it) }
                    client.deviceModel?.let { put("deviceModel", it) }
                    client.androidSdkVersion?.let { put("androidSdkVersion", it) }
                    if (cfg.visitorData.isNotBlank() && !sess.isConnected) put("visitorData", cfg.visitorData)
                })
                put("user", buildJsonObject { put("lockedSafetyMode", false) })
            })
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
            if (cfg.sts != null && (client.name == "TVHTML5" || client.name == "WEB_REMIX")) {
                put("playbackContext", buildJsonObject {
                    put("contentPlaybackContext", buildJsonObject {
                        put("signatureTimestamp", cfg.sts)
                    })
                })
            }
        }.toString()

        val req = Request.Builder()
            .url("$apiBase/player?key=$key&prettyPrint=false")
            .post(payload.toRequestBody(JSON_MEDIA))
            .header("User-Agent", client.userAgent)
            .header("Origin", client.origin)
            .header("Referer", client.referer)
            .header("X-YouTube-Client-Name", client.id)
            .header("X-YouTube-Client-Version", version)
            .apply {
                if (cfg.visitorData.isNotBlank() && !sess.isConnected) header("X-Goog-Visitor-Id", cfg.visitorData)
                if (sess.isConnected) applyAuthHeaders(this, sess, client.origin)
            }
            .build()

        var httpStatus: Int? = null
        val rawBody: String
        try {
            http.newCall(req).execute().use { resp ->
                httpStatus = resp.code
                rawBody = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val snippet = rawBody.replace("\n", " ").take(260)
                    val apiErrMsg = runCatching {
                        json.parseToJsonElement(rawBody).obj()?.path("error", "message").str()
                    }.getOrNull() ?: snippet
                    Log.e(
                        DEBUG_TAG,
                        "[${client.name}][$videoId] HTTP ${resp.code} ${resp.message} ($keyInfo): $apiErrMsg",
                    )

                    // If a client's hardcoded key is rejected/truncated (e.g. 33-char key), retry once with live web cfg.apiKey.
                    val isBadKey = (resp.code == 400 || resp.code == 403) &&
                        (apiErrMsg.contains("API key", ignoreCase = true) ||
                            snippet.contains("API_KEY_INVALID", ignoreCase = true))
                    if (isBadKey && overrideApiKey == null && cfg.apiKey.isNotBlank() && cfg.apiKey != key) {
                        Log.d(DEBUG_TAG, "[${client.name}][$videoId] Retrying with live web API key (len=${cfg.apiKey.length})")
                        attemptLogs.add(
                            StreamAttemptLog(
                                clientName = "${client.name} (key1)",
                                videoId = videoId,
                                httpStatus = resp.code,
                                apiKeyInfo = keyInfo,
                                errorMessage = apiErrMsg,
                                elapsedMs = System.currentTimeMillis() - startMs,
                                succeeded = false,
                                isBotOrLoginRequired = looksLikeBotOrLogin(apiErrMsg),
                            ),
                        )
                        return resolveWithInnerTubeClient(
                            client = client,
                            videoId = videoId,
                            maxBitrateBps = maxBitrateBps,
                            attemptLogs = attemptLogs,
                            startMs = startMs,
                            overrideApiKey = cfg.apiKey,
                        )
                    }

                    attemptLogs.add(
                        StreamAttemptLog(
                            clientName = client.name,
                            videoId = videoId,
                            httpStatus = resp.code,
                            apiKeyInfo = keyInfo,
                            errorMessage = apiErrMsg.ifBlank { "HTTP ${resp.code} ${resp.message}" },
                            elapsedMs = System.currentTimeMillis() - startMs,
                            succeeded = false,
                            isBotOrLoginRequired = resp.code == 429 || looksLikeBotOrLogin(apiErrMsg),
                            onMainThread = Looper.myLooper() == Looper.getMainLooper(),
                        ),
                    )
                    return null
                }
            }
        } catch (t: Throwable) {
            val trace = Log.getStackTraceString(t)
            val errMsg = "${t.javaClass.simpleName}: ${t.message}"
            Log.e(DEBUG_TAG, "[${client.name}][$videoId] Network/IO error ($keyInfo): $errMsg", t)
            attemptLogs.add(
                StreamAttemptLog(
                    clientName = client.name,
                    videoId = videoId,
                    httpStatus = httpStatus,
                    apiKeyInfo = keyInfo,
                    errorMessage = errMsg,
                    stackTrace = trace,
                    elapsedMs = System.currentTimeMillis() - startMs,
                    succeeded = false,
                    onMainThread = Looper.myLooper() == Looper.getMainLooper(),
                ),
            )
            return null
        }

        if (rawBody.isEmpty()) {
            val entry = StreamAttemptLog(
                clientName = client.name,
                videoId = videoId,
                httpStatus = httpStatus,
                apiKeyInfo = keyInfo,
                errorMessage = "Empty HTTP response body",
                elapsedMs = System.currentTimeMillis() - startMs,
            )
            attemptLogs.add(entry)
            Log.e(DEBUG_TAG, entry.formatPlainText())
            return null
        }

        val root = try {
            json.parseToJsonElement(rawBody).obj()
        } catch (t: Throwable) {
            val entry = StreamAttemptLog(
                clientName = client.name,
                videoId = videoId,
                httpStatus = httpStatus,
                apiKeyInfo = keyInfo,
                errorMessage = "JSON parse error: ${t.message}",
                stackTrace = Log.getStackTraceString(t),
                elapsedMs = System.currentTimeMillis() - startMs,
            )
            attemptLogs.add(entry)
            Log.e(DEBUG_TAG, entry.formatPlainText(), t)
            return null
        } ?: run {
            val entry = StreamAttemptLog(
                clientName = client.name,
                videoId = videoId,
                httpStatus = httpStatus,
                apiKeyInfo = keyInfo,
                errorMessage = "Response root was not a JSON object",
                elapsedMs = System.currentTimeMillis() - startMs,
            )
            attemptLogs.add(entry)
            Log.e(DEBUG_TAG, entry.formatPlainText())
            return null
        }

        val playStatus = root.path("playabilityStatus", "status").str()
        val playReason = root.path("playabilityStatus", "reason").str()
            ?: runsText(root.path("playabilityStatus", "errorScreen", "playerErrorMessageRenderer", "reason")).takeIf { it.isNotBlank() }
            ?: runsText(root.path("playabilityStatus", "errorScreen", "playerErrorMessageRenderer", "subreason")).takeIf { it.isNotBlank() }
        val isBot = playStatus.equals("LOGIN_REQUIRED", ignoreCase = true) ||
            looksLikeBotOrLogin(playReason) ||
            looksLikeBotOrLogin(playStatus)

        Log.d(
            DEBUG_TAG,
            "[${client.name}][$videoId] HTTP=$httpStatus ($keyInfo) playabilityStatus=$playStatus reason=${playReason ?: "none"}",
        )

        if (playStatus != "OK") {
            val entry = StreamAttemptLog(
                clientName = client.name,
                videoId = videoId,
                httpStatus = httpStatus,
                playabilityStatus = playStatus ?: "MISSING",
                playabilityReason = playReason,
                apiKeyInfo = keyInfo,
                errorMessage = if (isBot) "IP/Session blocked: ${playReason ?: playStatus}" else "Not playable: ${playReason ?: playStatus}",
                elapsedMs = System.currentTimeMillis() - startMs,
                isBotOrLoginRequired = isBot,
                onMainThread = Looper.myLooper() == Looper.getMainLooper(),
            )
            attemptLogs.add(entry)
            AppLogger.w(DEBUG_TAG, "[${client.name}][$videoId] ${entry.errorMessage}")
            return null
        }

        val streamingData = root["streamingData"].obj()
        if (streamingData == null) {
            val entry = StreamAttemptLog(
                clientName = client.name,
                videoId = videoId,
                httpStatus = httpStatus,
                playabilityStatus = playStatus,
                playabilityReason = playReason,
                apiKeyInfo = keyInfo,
                errorMessage = "playabilityStatus=OK but streamingData is missing",
                elapsedMs = System.currentTimeMillis() - startMs,
            )
            attemptLogs.add(entry)
            Log.e(DEBUG_TAG, entry.formatPlainText())
            return null
        }

        val expiresInSec = streamingData["expiresInSeconds"].str()?.toLongOrNull() ?: 21_500L
        val expiresAtMs = System.currentTimeMillis() + expiresInSec * 1000L
        val durationMs = root.path("videoDetails", "lengthSeconds").str()?.toLongOrNull()?.times(1000L)

        val adaptive = streamingData["adaptiveFormats"].arr().orEmpty()
        val muxed = streamingData["formats"].arr().orEmpty()
        val hls = streamingData["hlsManifestUrl"].str()?.takeIf {
            it.startsWith("https://") && !it.contains("youtube.com/watch", ignoreCase = true)
        }

        var audioDirectCount = 0
        var cipherOnlyCount = 0
        var iosSkippedCount = 0
        val audioCandidates = ArrayList<ResolvedAudioStream>()
        val muxedCandidates = ArrayList<ResolvedAudioStream>()

        fun parseFormatElement(el: kotlinx.serialization.json.JsonElement, isMuxed: Boolean) {
            val f = el.obj() ?: return
            val mimeRaw = f["mimeType"].str().orEmpty()
            val isAudioOnly = mimeRaw.startsWith("audio/", ignoreCase = true)
            // Never pick silent video-only adaptiveFormats!
            if (!isMuxed && !isAudioOnly) return

            val directUrl = f["url"].str()?.takeIf {
                it.startsWith("https://") && !it.contains("youtube.com/watch", ignoreCase = true)
            }
            if (directUrl == null) {
                if (f["signatureCipher"] != null || f["cipher"] != null) cipherOnlyCount++
                return
            }
            // Skip iOS streams without GVS PoToken (YouTube throttles/403s them at ~60s).
            if (directUrl.contains("c=IOS")) {
                iosSkippedCount++
                return
            }
            val isDrc = f["isDrc"]?.toString() == "true" ||
                f.path("audioTrack", "id").str()?.contains("drc", ignoreCase = true) == true
            if (isDrc) return

            val mime = mimeRaw.substringBefore(';').trim()
            val codec = CODEC_RE.find(mimeRaw)?.groupValues?.getOrNull(1)
            val bitrate = f["averageBitrate"]?.let { (it as? JsonPrimitive)?.intOrNull }
                ?: f["bitrate"]?.let { (it as? JsonPrimitive)?.intOrNull }
                ?: 0
            val sr = f["audioSampleRate"].str()?.toIntOrNull()
            val clen = f["contentLength"].str()?.toLongOrNull()
            val approxDur = f["approxDurationMs"].str()?.toLongOrNull() ?: durationMs
            val itag = f["itag"]?.let { (it as? JsonPrimitive)?.intOrNull }

            val stream = ResolvedAudioStream(
                videoId = videoId,
                url = directUrl,
                mimeType = mime,
                codec = codec,
                itag = itag,
                bitrateBps = bitrate,
                sampleRateHz = sr,
                durationMs = approxDur,
                contentLength = clen,
                clientName = client.name,
                userAgent = client.userAgent,
                requestHeaders = client.streamHeaders(),
                expiresAtMs = expiresAtMs,
                isHls = false,
            )
            if (isAudioOnly) {
                audioDirectCount++
                audioCandidates.add(stream)
            } else {
                muxedCandidates.add(stream)
            }
        }

        for (el in adaptive) parseFormatElement(el, isMuxed = false)
        for (el in muxed) parseFormatElement(el, isMuxed = true)

        val candidates = if (audioCandidates.isNotEmpty()) audioCandidates else muxedCandidates
        val fmtSummary = "adaptive=${adaptive.size}, audioDirect=$audioDirectCount, muxedDirect=${muxedCandidates.size}, " +
            "cipherOnly=$cipherOnlyCount, iosSkipped=$iosSkippedCount, hasHls=${hls != null}"
        Log.d(DEBUG_TAG, "[${client.name}][$videoId] formats: $fmtSummary")

        val sorted = if (maxBitrateBps == null) {
            candidates.sortedWith(maxAudioOrder.reversed())
        } else {
            candidates.sortedWith(
                compareByDescending<ResolvedAudioStream> { it.mimeType?.startsWith("audio/") == true }
                    .thenByDescending { s -> if (s.bitrateBps <= maxBitrateBps) 1 else 0 }
                    .thenByDescending { s ->
                        val opusBonus = if (s.codec?.contains("opus", ignoreCase = true) == true) 20_000 else 0
                        s.bitrateBps + opusBonus
                    },
            )
        }

        // Prefer audio/webm opus (itag 251) or m4a (itag 140) and return immediately without blocking range probes.
        val fastPicked = sorted.firstOrNull { it.itag == 251 }
            ?: sorted.firstOrNull { it.itag == 140 }
            ?: sorted.firstOrNull()
        if (fastPicked != null) {
            val entry = StreamAttemptLog(
                clientName = client.name,
                videoId = videoId,
                httpStatus = httpStatus,
                playabilityStatus = playStatus,
                playabilityReason = playReason,
                apiKeyInfo = keyInfo,
                formatSummary = "$fmtSummary -> picked itag=${fastPicked.itag}/${fastPicked.mimeType}",
                probeResult = "skipped (fast start)",
                elapsedMs = System.currentTimeMillis() - startMs,
                succeeded = true,
                onMainThread = Looper.myLooper() == Looper.getMainLooper(),
            )
            attemptLogs.add(entry)
            AppLogger.d(DEBUG_TAG, entry.formatPlainText())
            return fastPicked
        }

        // Check HLS manifest only if no direct adaptive stream succeeded.
        if (hls != null && maxBitrateBps == null) {
            val hlsStream = ResolvedAudioStream(
                videoId = videoId,
                url = hls,
                mimeType = "application/x-mpegURL",
                codec = "hls",
                itag = null,
                bitrateBps = 0,
                sampleRateHz = null,
                durationMs = durationMs,
                contentLength = null,
                clientName = client.name,
                userAgent = client.userAgent,
                requestHeaders = client.streamHeaders(),
                expiresAtMs = expiresAtMs,
                isHls = true,
            )
            val entry = StreamAttemptLog(
                clientName = client.name,
                videoId = videoId,
                httpStatus = httpStatus,
                playabilityStatus = playStatus,
                playabilityReason = playReason,
                apiKeyInfo = keyInfo,
                formatSummary = "$fmtSummary -> fallback HLS",
                probeResult = "Skipped (HLS)",
                elapsedMs = System.currentTimeMillis() - startMs,
                succeeded = true,
                onMainThread = Looper.myLooper() == Looper.getMainLooper(),
            )
            attemptLogs.add(entry)
            Log.d(DEBUG_TAG, entry.formatPlainText())
            return hlsStream
        }

        val failReason = when {
            cipherOnlyCount > 0 -> "Formats returned signatureCipher only (requires JS decipher)"
            else -> "No direct audio-only or HLS URLs in streamingData"
        }
        val entry = StreamAttemptLog(
            clientName = client.name,
            videoId = videoId,
            httpStatus = httpStatus,
            playabilityStatus = playStatus,
            playabilityReason = playReason,
            apiKeyInfo = keyInfo,
            formatSummary = fmtSummary,
            probeResult = null,
            errorMessage = failReason,
            elapsedMs = System.currentTimeMillis() - startMs,
            succeeded = false,
            onMainThread = Looper.myLooper() == Looper.getMainLooper(),
        )
        attemptLogs.add(entry)
        Log.e(DEBUG_TAG, entry.formatPlainText())
        return null
    }

    private fun looksLikeBotOrLogin(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val t = text.lowercase(Locale.US)
        return t.contains("login_required") ||
            t.contains("sign in to confirm") ||
            t.contains("not a bot") ||
            t.contains("recaptcha") ||
            t.contains("unusual traffic") ||
            t.contains("confirm your age")
    }

    // ------------------------------------------------------------------ Helpers

    private fun langCode(): String = Locale.getDefault().language.ifBlank { "en" }
    private fun countryCode(): String = Locale.getDefault().country.takeIf { it.length == 2 } ?: "US"

    companion object {
        const val DEBUG_TAG = "YtStreamDebug"
        const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"

        private val _connectionStatus = MutableStateFlow("Active")
        val connectionStatus: StateFlow<String> = _connectionStatus.asStateFlow()

        private val _lastDiagnostic = MutableStateFlow<String?>(null)
        val lastDiagnostic: StateFlow<String?> = _lastDiagnostic.asStateFlow()

        private val _lastAttemptLogs = MutableStateFlow<List<StreamAttemptLog>>(emptyList())
        val lastAttemptLogs: StateFlow<List<StreamAttemptLog>> = _lastAttemptLogs.asStateFlow()

        private val _lastAttemptVideoId = MutableStateFlow<String?>(null)
        val lastAttemptVideoId: StateFlow<String?> = _lastAttemptVideoId.asStateFlow()

        private val _botBlockDetected = MutableStateFlow(false)
        val botBlockDetected: StateFlow<Boolean> = _botBlockDetected.asStateFlow()

        private const val PREFS_NAME = "trubble_yt_prefs"
        private const val KEY_LAST_GOOD_CLIENT = "last_good_client"

        @Volatile
        private var appPrefs: android.content.SharedPreferences? = null

        @Volatile
        private var persistedLastGoodClient: String = "VISIONOS"

        fun initPersistence(context: Context) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            appPrefs = prefs
            val saved = prefs.getString(KEY_LAST_GOOD_CLIENT, null)
            if (!saved.isNullOrBlank()) {
                persistedLastGoodClient = saved
            }
        }

        private fun saveLastGoodClient(clientName: String) {
            if (persistedLastGoodClient == clientName) return
            persistedLastGoodClient = clientName
            appPrefs?.edit()?.putString(KEY_LAST_GOOD_CLIENT, clientName)?.apply()
        }

        data class StreamTimingSnapshot(
            val videoId: String = "",
            val tapMs: Long = 0L,
            val resolveStartMs: Long = 0L,
            val resolveDoneMs: Long = 0L,
            val firstFrameMs: Long = 0L,
            val clientName: String = "",
            val cacheHit: Boolean = false
        ) {
            fun summaryLine(): String {
                if (tapMs <= 0L) return "No timing recorded yet"
                val toResolveStart = (resolveStartMs - tapMs).coerceAtLeast(0L)
                val resolveDur = if (resolveDoneMs >= resolveStartMs && resolveStartMs > 0L) {
                    "${resolveDoneMs - resolveStartMs}ms"
                } else "..."
                val toFirstFrame = if (firstFrameMs >= tapMs && tapMs > 0L) {
                    "${firstFrameMs - tapMs}ms"
                } else "..."
                val hitLabel = if (cacheHit) " (cache hit)" else ""
                return "tap->resolveStart=${toResolveStart}ms | resolve=$resolveDur$hitLabel [$clientName] | tap->audio=$toFirstFrame"
            }
        }

        private val _lastTiming = MutableStateFlow(StreamTimingSnapshot())
        val lastTiming: StateFlow<StreamTimingSnapshot> = _lastTiming.asStateFlow()

        fun recordTap(videoId: String, nowMs: Long = System.currentTimeMillis()) {
            _lastTiming.value = StreamTimingSnapshot(videoId = videoId, tapMs = nowMs)
            AppLogger.d(DEBUG_TAG, "[Timing][$videoId] tap")
        }

        fun recordResolveStart(videoId: String, nowMs: Long = System.currentTimeMillis()) {
            val cur = _lastTiming.value
            val base = if (cur.videoId == videoId && cur.tapMs > 0L) cur else StreamTimingSnapshot(videoId = videoId, tapMs = nowMs)
            _lastTiming.value = base.copy(resolveStartMs = nowMs)
            AppLogger.d(DEBUG_TAG, "[Timing][$videoId] resolveStart (+${nowMs - base.tapMs}ms)")
        }

        fun recordResolveDone(videoId: String, clientName: String, cacheHit: Boolean, nowMs: Long = System.currentTimeMillis()) {
            val cur = _lastTiming.value
            val base = if (cur.videoId == videoId && cur.tapMs > 0L) cur else StreamTimingSnapshot(videoId = videoId, tapMs = nowMs, resolveStartMs = nowMs)
            _lastTiming.value = base.copy(resolveDoneMs = nowMs, clientName = clientName, cacheHit = cacheHit)
            AppLogger.d(DEBUG_TAG, "[Timing][$videoId] resolveDone via $clientName cacheHit=$cacheHit (+${nowMs - base.tapMs}ms)")
        }

        fun recordFirstAudioFrame(videoId: String, nowMs: Long = System.currentTimeMillis()) {
            val cur = _lastTiming.value
            if (cur.videoId == videoId && cur.firstFrameMs == 0L && cur.tapMs > 0L) {
                val updated = cur.copy(firstFrameMs = nowMs)
                _lastTiming.value = updated
                AppLogger.i(DEBUG_TAG, "[Timing][$videoId] ${updated.summaryLine()}")
            }
        }

        fun buildFullDebugReport(internetGranted: Boolean): String = buildString {
            appendLine("=== Trubble YouTube Stream Debug Report ===")
            appendLine("videoId: ${_lastAttemptVideoId.value ?: "none"}")
            appendLine("lastGoodClient: $persistedLastGoodClient")
            appendLine("timing: ${_lastTiming.value.summaryLine()}")
            appendLine("status: ${_connectionStatus.value}")
            appendLine("botOrLoginBlocked: ${_botBlockDetected.value}")
            appendLine("INTERNET permission: ${if (internetGranted) "GRANTED" else "MISSING"}")
            appendLine("NewPipe.init: ${if (NewPipeStreamExtractor.isInitialized()) "INITIALIZED" else "NOT YET / FAILED"}")
            NewPipeStreamExtractor.lastInitError?.let { appendLine("NewPipe.init error: $it") }
            appendLine("summary: ${_lastDiagnostic.value ?: "none"}")
            appendLine()
            val logs = _lastAttemptLogs.value
            if (logs.isEmpty()) {
                appendLine("(No stream resolution attempts recorded yet. Tap a YouTube Music song to test.)")
            } else {
                logs.forEach { appendLine(it.formatPlainText()) }
            }
        }

        private const val MUSIC_ORIGIN = "https://music.youtube.com"
        private const val YT_ORIGIN = "https://www.youtube.com"
        private const val MUSIC_API = "https://music.youtube.com/youtubei/v1"
        private const val YT_API = "https://www.youtube.com/youtubei/v1"
        private const val WEB_UA = USER_AGENT
        private const val FALLBACK_WEB_KEY = "AIzaSyC9XL3ZjWddXya6X74dJoCTL-WEYFDNX30"
        private const val FALLBACK_WEB_VERSION = "1.20260707.12.00"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

        private const val FILTER_SONGS = "EgWKAQIIAWoKEAkQBRAKEAMQBA=="
        private const val FILTER_VIDEOS = "EgWKAQIQAWoKEAkQBRAKEAMQBA=="
        private const val FILTER_ALBUMS = "EgWKAQIYAWoKEAkQBRAKEAMQBA=="
        private const val FILTER_ARTISTS = "EgWKAQIgAWoKEAkQBRAKEAMQBA=="
        private const val FILTER_PLAYLISTS = "EgeKAQQoADgBagwQDhAKEAMQBRAJEAQ="
        private const val FILTER_PODCASTS = "EgWKAQJIAWoSEBEQAxAQEAUQChAOEAkQBBAV"

        private val API_KEY_RE = Regex("\"INNERTUBE_API_KEY\"\\s*:\\s*\"([^\"]+)\"")
        private val CLIENT_VER_RE = Regex("\"INNERTUBE_CLIENT_VERSION\"\\s*:\\s*\"([^\"]+)\"")
        private val VISITOR_RE = Regex("\"VISITOR_DATA\"\\s*:\\s*\"([^\"]+)\"")
        private val STS_RE = Regex("\"STS\"\\s*:\\s*(\\d+)")
        private val CODEC_RE = Regex("codecs=\"([^\"]+)\"")

        // Exact CS Music DIRECT_FAST_CLIENT_ORDER clients (IOS excluded for audio to prevent 60s 403s).
        // Note: ANDROID_VR & ANDROID_TESTSUITE reference keys are 33 chars; if YouTube returns API_KEY_INVALID,
        // resolveWithInnerTubeClient automatically retries once using the live web INNERTUBE_API_KEY.
        private val PLAYER_CLIENTS = listOf(
            ClientSpec(
                name = "ANDROID_VR",
                id = "28",
                version = "1.60.19",
                apiKey = "AIzaSyD-p045F_WzU-vA_YgX20SCx4KAo",
                userAgent = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12; en_US; Quest 3; Build/SQ3A.220605.009.A1) gzip",
                osName = "Android",
                osVersion = "12",
                deviceMake = "Oculus",
                deviceModel = "Quest 3",
                androidSdkVersion = 32,
            ),
            ClientSpec(
                name = "VISIONOS",
                id = "101",
                version = "0.1",
                apiKey = "AIzaSyB-63vPrdThhKuerbB2N_l7Kwwcxj6yUAc",
                userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15",
                osName = "visionOS",
                osVersion = "1.3.21O771",
                deviceMake = "Apple",
                deviceModel = "RealityDevice14,1",
            ),
            ClientSpec(
                name = "ANDROID_TESTSUITE",
                id = "30",
                version = "1.9",
                apiKey = "AIzaSyD-p045F_WzU-vA_YgX20SCx4KAo",
                userAgent = "com.google.android.youtube/1.9 (Linux; U; Android 12) gzip",
                osName = "Android",
                osVersion = "12",
            ),
            ClientSpec(
                name = "TVHTML5",
                id = "7",
                version = "7.20260308.08.00",
                apiKey = "AIzaSyAO_FJ2SlqAz8GlBg1fA54p0wDE7Xk80mU",
                userAgent = "Mozilla/5.0 (SMART-TV; Linux; Tizen 6.0) AppleWebKit/537.36 (KHTML, like Gecko) SamsungBrowser/4.0 Chrome/76.0.3809.146 TV Safari/537.36",
                supportsCookies = true,
            ),
            ClientSpec(
                name = "WEB_REMIX",
                id = "67",
                version = FALLBACK_WEB_VERSION,
                apiKey = FALLBACK_WEB_KEY,
                userAgent = WEB_UA,
                useMusicOrigin = true,
                supportsCookies = true,
            ),
        )

        internal fun parseCookieMap(cookieHeader: String): Map<String, String> {
            val map = LinkedHashMap<String, String>()
            for (part in cookieHeader.split(';')) {
                val eq = part.indexOf('=')
                if (eq <= 0) continue
                val k = part.substring(0, eq).trim()
                val v = part.substring(eq + 1).trim()
                if (k.isNotEmpty() && v.isNotEmpty()) map[k] = v
            }
            return map
        }

        internal fun sha1Hex(input: String): String {
            val bytes = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
            val sb = StringBuilder(bytes.size * 2)
            for (b in bytes) {
                val v = b.toInt() and 0xFF
                sb.append(HEX[v ushr 4]).append(HEX[v and 0x0F])
            }
            return sb.toString()
        }

        private const val HEX = "0123456789abcdef"
    }
}
