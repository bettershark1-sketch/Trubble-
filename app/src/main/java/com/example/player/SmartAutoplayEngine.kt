package com.example.player

import com.example.data.model.AutoplayVariety
import com.example.data.model.Track
import com.example.data.provider.OnlineMusicRepository
import com.example.util.AppLogger
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Dedicated YouTube Music radio-backed autoplay engine.
 *
 * - Mixes ~60% similar radio songs, ~20% same-artist songs, ~20% personal/regional discovery
 *   (scaled by [AutoplayVariety]).
 * - Preserves language/region feel of the current seed song while keeping variety.
 * - Dedupes against the last 100 played songs (videoId AND normalized title+artist) and active queue.
 * - Limits consecutive tracks by the same primary artist to <= 2.
 * - Filters podcasts, shorts, live streams, mixes/compilations > 8 minutes, and non-music videos.
 * - Adapts artist penalty weights when skipped within 15s and boosts liked / completed seeds.
 * - Guards refills with a [Mutex] so concurrent requests never double-fill the queue.
 */
class SmartAutoplayEngine(
    private val onlineMusicRepo: OnlineMusicRepository
) {
    companion object {
        private const val TAG = "Autoplay"
        private const val MAX_PLAYED_HISTORY = 100
        private const val MAX_DURATION_MS = 8 * 60 * 1000L
        private const val MIN_DURATION_MS = 45_000L
        private const val MAX_ARTIST_STREAK = 2
        private const val DEFAULT_BATCH_SIZE = 12
        private const val MAX_DEBUG_LOGS = 20

        private val _latestSummary = MutableStateFlow("No autoplay batches yet.")
        val latestSummary: StateFlow<String> = _latestSummary.asStateFlow()

        private val _latestLogs = MutableStateFlow<List<String>>(emptyList())
        val latestLogs: StateFlow<List<String>> = _latestLogs.asStateFlow()

        private val TITLE_NOISE_REGEX = Regex(
            "\\s*[\\(\\[]\\s*(official|lyric|lyrics|audio|video|music video|full song|full video|hd|4k|hq|visualizer|slowed|reverb|bass boosted|explicit|clean|remix|cover|live|acoustic|prod\\.?|feat\\.?|ft\\.?).*?[\\)\\]]",
            RegexOption.IGNORE_CASE
        )
        private val FEAT_SUFFIX_REGEX = Regex("\\s+(feat\\.|ft\\.|featuring)\\s+.*$", RegexOption.IGNORE_CASE)
        private val NON_ALNUM_REGEX = Regex("[^\\p{L}\\p{N}\\s]+")
        private val MULTI_SPACE_REGEX = Regex("\\s+")

        private val PODCAST_MARKERS = listOf(
            "podcast", "episode", "ep.", "ep ", "audiobook", "interview", "talk show",
            "full speech", "monologue", "storytime", "news bulletin", "qa session", "q&a"
        )
        private val SHORTS_MARKERS = listOf("#shorts", "#short", "youtube shorts", "(short)", "[short]")
        private val LIVE_MARKERS = listOf(
            "live stream", "livestream", "live now", "live concert", "full concert",
            "live session", "live performance", "live at ", "live from "
        )
        private val MIX_MARKERS = listOf(
            "jukebox", "non-stop", "nonstop", "full album", "1 hour", "2 hour", "3 hour",
            "compilation", "megamix", "mashup mix", "lofi radio", "study mix", "best of ",
            "top 50", "top 20", "top 10", "back to back", "back-to-back", "playlist mix"
        )
        private val NON_MUSIC_MARKERS = listOf(
            "reaction", "reacts to", "tutorial", "how to ", "trailer", "teaser", "vlog",
            "gameplay", "walkthrough", "unboxing", "review", "comedy", "prank", "stand up",
            "stand-up", "whatsapp status", "status video", "ringtone", "karaoke",
            "behind the scenes", "making of", "promo", "announcement", "breakdown", "explained"
        )

        private val INDIC_ROMAN_KEYWORDS = setOf(
            "alfaaz", "pyaar", "pyar", "dil", "ishq", "tera", "mera", "meri", "tere", "tum",
            "tumhara", "tumse", "jaan", "rab", "rabba", "yaar", "yaari", "mohabbat", "khuda",
            "shukriya", "zindagi", "bewafa", "saath", "humnava", "nasha", "sajna", "sajni",
            "jatt", "mundeya", "kudi", "mahia", "mahiya", "qawwali", "ghazal", "bollywood",
            "punjabi", "hindi", "urdu", "desi", "tujhe", "mujhe", "kya", "nahi", "kabhi",
            "sanam", "wafa", "dost", "raat", "khwaab", "khwab", "sapna", "duniya", "rooh",
            "haq", "dua", "salam", "bebaak", "chahat", "junoon", "sukoon", "barsaat", "maahi",
            "heer", "ranjha", "akh", "sohni", "ve", "oh", "tera", "tuhi", "tu", "mein", "main",
            "humsafar", "mehfil", "nazm", "shayari", "intezaar", "khushi", "gham", "aansoo",
            "aankhein", "dhadkan", "saanson", "husn", "pal", "kal", "aaj", "subah", "shaam",
            "arijit", "atif", "dhillon", "diljit", "aujla", "sidhu", "moose", "anuv", "prateek",
            "kuhad", "talha", "anjum", "yunus", "young stunners", "jubin", "shreya", "sonu",
            "nusrat", "rahat", "darshan", "armaan", "pritam", "mithoon", "rahman", "badshah",
            "honey singh", "yo yo", "shaan", "mohit", "kk", "neha", "sunidhi", "b praak",
            "jaani", "hardy", "shubh", "talwiinder", "hasan", "raheem", "aditya", "riza", "kaifi",
            "mitraz", "king", "mc stan", "divine", "raftaar", "krsna", "seedhe maut"
        )

        private val DEVANAGARI_RANGE = '\u0900'..'\u097F'
        private val GURMUKHI_RANGE = '\u0A00'..'\u0A7F'
        private val ARABIC_URDU_RANGE = '\u0600'..'\u06FF'
        private val TAMIL_RANGE = '\u0B80'..'\u0BFF'
        private val TELUGU_RANGE = '\u0C00'..'\u0C7F'
        private val BENGALI_RANGE = '\u0980'..'\u09FF'
        private val HANGUL_RANGE = '\uAC00'..'\uD7AF'
        private val KANA_RANGE = '\u3040'..'\u30FF'
    }

    private enum class RegionFeel {
        SOUTH_ASIAN_HINDI_URDU_PUNJABI,
        TAMIL,
        TELUGU,
        BENGALI,
        KOREAN,
        JAPANESE,
        GLOBAL_LATIN
    }

    private val refillMutex = Mutex()
    private val historyLock = Any()

    private val lastPlayedVideoIds = ArrayDeque<String>(MAX_PLAYED_HISTORY)
    private val lastPlayedKeys = ArrayDeque<String>(MAX_PLAYED_HISTORY)
    private val recentSeeds = ArrayDeque<Track>(6)

    // Lower weight when skipped in < 15s (1.0f default, clamped 0.15f..1.0f)
    private val artistWeights = ConcurrentHashMap<String, Float>()
    // Higher count when liked or completed naturally
    private val positiveSeedScores = ConcurrentHashMap<String, Int>()
    private val positiveSeedTracks = ConcurrentHashMap<String, Track>()
    // Radio continuation tokens per seed videoId
    private val radioContinuations = ConcurrentHashMap<String, String>()
    private var rotatingBatchCounter = 0

    @Volatile
    private var cachedRegionalTrending: List<Track> = emptyList()

    @Volatile
    private var cachedRegionalTrendingAtMs: Long = 0L

    private val _lastSummary = MutableStateFlow("No autoplay batches yet.")
    val lastSummary: StateFlow<String> = _lastSummary.asStateFlow()

    private val _recentLogs = MutableStateFlow<List<String>>(emptyList())
    val recentLogs: StateFlow<List<String>> = _recentLogs.asStateFlow()

    fun primaryArtist(track: Track): String {
        val raw = track.artistName
            .substringBefore(",")
            .substringBefore("&")
            .substringBefore(" x ")
            .substringBefore(" X ")
            .substringBefore(" feat.")
            .substringBefore(" ft.")
            .trim()
        return raw.ifBlank { track.artistName.trim() }
    }

    fun normalizedArtistKey(track: Track): String =
        NON_ALNUM_REGEX.replace(primaryArtist(track).lowercase(Locale.US), " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()

    fun trackVideoKey(track: Track): String =
        track.providerTrackId.trim().ifBlank { track.id.removePrefix("yt_").removePrefix("ytmusic_").trim() }

    fun normalizeSongKey(track: Track): String {
        var t = track.title.lowercase(Locale.US)
        t = TITLE_NOISE_REGEX.replace(t, " ")
        t = FEAT_SUFFIX_REGEX.replace(t, "")
        t = NON_ALNUM_REGEX.replace(t, " ")
        t = MULTI_SPACE_REGEX.replace(t, " ").trim()
        val a = normalizedArtistKey(track)
        return "$t|$a"
    }

    fun recordTrackPlayed(track: Track) {
        val vid = trackVideoKey(track)
        val key = normalizeSongKey(track)
        synchronized(historyLock) {
            if (vid.isNotBlank()) {
                lastPlayedVideoIds.remove(vid)
                lastPlayedVideoIds.addLast(vid)
                while (lastPlayedVideoIds.size > MAX_PLAYED_HISTORY) lastPlayedVideoIds.removeFirst()
            }
            if (key.isNotBlank() && key != "|") {
                lastPlayedKeys.remove(key)
                lastPlayedKeys.addLast(key)
                while (lastPlayedKeys.size > MAX_PLAYED_HISTORY) lastPlayedKeys.removeFirst()
            }
            if (!track.isLocalFile && track.providerTrackId.isNotBlank()) {
                recentSeeds.removeAll { it.id == track.id }
                recentSeeds.addLast(track)
                while (recentSeeds.size > 5) recentSeeds.removeFirst()
            }
        }
    }

    fun recordEarlySkip(track: Track) {
        val artistKey = normalizedArtistKey(track)
        if (artistKey.isBlank()) return
        val prev = artistWeights[artistKey] ?: 1.0f
        val next = (prev * 0.45f).coerceIn(0.15f, 1.0f)
        artistWeights[artistKey] = next
        val msg = "Early skip (<15s): '${track.title}' by '${primaryArtist(track)}' -> artist weight ${"%.2f".format(prev)} -> ${"%.2f".format(next)}"
        appendLog(msg)
    }

    fun recordPositiveSignal(track: Track, reason: String) {
        if (track.isLocalFile || track.providerTrackId.isBlank()) return
        val id = track.id
        positiveSeedTracks[id] = track
        val score = (positiveSeedScores[id] ?: 0) + if (reason == "like") 3 else 2
        positiveSeedScores[id] = score
        val artistKey = normalizedArtistKey(track)
        if (artistKey.isNotBlank()) {
            val prev = artistWeights[artistKey] ?: 1.0f
            artistWeights[artistKey] = (prev + 0.15f).coerceAtMost(1.0f)
        }
        appendLog("Positive signal ($reason): '${track.title}' -> seed score=$score")
    }

    suspend fun fetchNextAutoplayBatch(
        currentSeed: Track,
        variety: AutoplayVariety,
        activeQueue: List<Track>,
        likedTracks: List<Track>,
        recentlyPlayed: List<Track>,
        fallbackPool: List<Track>,
        desiredCount: Int = DEFAULT_BATCH_SIZE
    ): List<Track> = refillMutex.withLock {
        if (currentSeed.isLocalFile || currentSeed.providerTrackId.isBlank()) {
            appendLog("Skipped autoplay refill: seed '${currentSeed.title}' is local or has no videoId")
            return@withLock emptyList()
        }

        val batchNo = ++rotatingBatchCounter
        val rotatingSeed = chooseRotatingSeed(currentSeed, batchNo)
        val regionFeel = detectRegionFeel(currentSeed)
        val primarySeedArtist = primaryArtist(currentSeed)

        val filterCounts = LinkedHashMap<String, Int>()
        fun bump(reason: String) {
            filterCounts[reason] = (filterCounts[reason] ?: 0) + 1
        }

        val playedIdsSnapshot: Set<String>
        val playedKeysSnapshot: Set<String>
        synchronized(historyLock) {
            playedIdsSnapshot = lastPlayedVideoIds.toSet()
            playedKeysSnapshot = lastPlayedKeys.toSet()
        }
        val queueIds = activeQueue.map { trackVideoKey(it) }.filter { it.isNotBlank() }.toMutableSet()
        val queueKeys = activeQueue.map { normalizeSongKey(it) }.filter { it.isNotBlank() && it != "|" }.toMutableSet()
        queueIds.add(trackVideoKey(currentSeed))
        queueKeys.add(normalizeSongKey(currentSeed))

        // Track last 2 artists already at the tail of the queue so we never exceed 2 in a row
        val recentArtistTail = activeQueue.takeLast(2).map { normalizedArtistKey(it) }.toMutableList()

        // Fetch 3 buckets concurrently:
        //  (1) Similar radio for rotating seed (RDAMVM + videoId, or continuation token)
        //  (2) Same artist top songs
        //  (3) Discovery from taste (liked / recently played radio) + regional trending (global fallback)
        val (radioCandidates, artistCandidates, discoveryCandidates) = coroutineScope {
            val radioDef = async {
                val seedVid = rotatingSeed.providerTrackId.trim()
                val existingCont = radioContinuations[seedVid]
                val firstPage = onlineMusicRepo.fetchRadioQueuePage(
                    videoId = if (existingCont == null) seedVid else null,
                    playlistId = if (existingCont == null) "RDAMVM$seedVid" else null,
                    continuation = existingCont
                )
                if (!firstPage.continuation.isNullOrBlank()) {
                    radioContinuations[seedVid] = firstPage.continuation
                } else {
                    radioContinuations.remove(seedVid)
                }
                val collected = ArrayList(firstPage.tracks)
                // If continuation ran dry or returned too few, also pull direct RDAMVM radio for currentSeed
                if (collected.size < 10) {
                    val fresh = onlineMusicRepo.fetchRadioQueuePage(
                        videoId = currentSeed.providerTrackId.trim(),
                        playlistId = "RDAMVM${currentSeed.providerTrackId.trim()}",
                        continuation = null
                    )
                    if (!fresh.continuation.isNullOrBlank()) {
                        radioContinuations[currentSeed.providerTrackId.trim()] = fresh.continuation
                    }
                    collected.addAll(fresh.tracks)
                }
                collected.distinctBy { trackVideoKey(it) }
            }

            val artistDef = async {
                runCatching {
                    onlineMusicRepo.fetchArtistTopTracks(
                        artistName = primarySeedArtist,
                        artistId = currentSeed.artistId.takeIf { it.startsWith("ytm_art_UC") },
                        limit = 20
                    )
                }.getOrDefault(emptyList())
            }

            val discoveryDef = async {
                val tasteSeed = pickTasteDiscoverySeed(
                    currentSeed = currentSeed,
                    likedTracks = likedTracks,
                    recentlyPlayed = recentlyPlayed
                )
                val tasteRadio = if (tasteSeed != null) {
                    onlineMusicRepo.fetchRadioQueuePage(
                        videoId = tasteSeed.providerTrackId.trim(),
                        playlistId = "RDAMVM${tasteSeed.providerTrackId.trim()}"
                    ).tracks
                } else {
                    emptyList()
                }
                val regional = getRegionalTrendingCached()
                (tasteRadio + regional + fallbackPool).distinctBy { trackVideoKey(it) }
            }

            Triple(radioDef.await(), artistDef.await(), discoveryDef.await())
        }

        val totalRaw = radioCandidates.size + artistCandidates.size + discoveryCandidates.size

        fun filterAndRank(pool: List<Track>, applyArtistWeightDrop: Boolean): List<Track> {
            val kept = ArrayList<Track>()
            for (tr in pool) {
                val reason = checkHardFilter(tr, playedIdsSnapshot, playedKeysSnapshot, queueIds, queueKeys)
                if (reason != null) {
                    bump(reason)
                    continue
                }
                val aKey = normalizedArtistKey(tr)
                val weight = artistWeights[aKey] ?: 1.0f
                if (applyArtistWeightDrop && weight < 0.35f && (batchNo % 2 != 0)) {
                    bump("low_artist_weight")
                    continue
                }
                kept.add(tr)
            }
            // Prefer matching language/region feel first while preserving variety
            return kept.sortedByDescending { tr ->
                val feelMatch = if (detectRegionFeel(tr) == regionFeel) 2.0f else 0.0f
                val w = artistWeights[normalizedArtistKey(tr)] ?: 1.0f
                val jitter = (kotlin.math.abs((tr.id.hashCode() * 31 + batchNo * 17)) % 100) / 100f * 0.9f
                feelMatch + w + jitter
            }
        }

        val filteredRadio = filterAndRank(radioCandidates, applyArtistWeightDrop = true)
        val filteredArtist = filterAndRank(artistCandidates, applyArtistWeightDrop = true)
        val filteredDiscovery = filterAndRank(discoveryCandidates, applyArtistWeightDrop = true)

        val targetSimilar = kotlin.math.round(desiredCount * variety.similarWeight).toInt().coerceAtLeast(1)
        val targetArtist = kotlin.math.round(desiredCount * variety.artistWeight).toInt().coerceAtLeast(1)
        val targetDiscovery = (desiredCount - targetSimilar - targetArtist).coerceAtLeast(1)

        val picked = ArrayList<Track>(desiredCount)
        val pickedIds = HashSet<String>()
        val pickedKeys = HashSet<String>()

        fun canAppendWithArtistRule(tr: Track): Boolean {
            val aKey = normalizedArtistKey(tr)
            if (aKey.isBlank()) return true
            val streak = recentArtistTail.takeLast(MAX_ARTIST_STREAK)
            return !(streak.size == MAX_ARTIST_STREAK && streak.all { it == aKey })
        }

        fun tryTake(from: List<Track>, limit: Int, enforceStreak: Boolean = true): Int {
            var added = 0
            for (tr in from) {
                if (added >= limit || picked.size >= desiredCount) break
                val vid = trackVideoKey(tr)
                val key = normalizeSongKey(tr)
                if (vid in pickedIds || key in pickedKeys || vid in queueIds || key in queueKeys) continue
                if (enforceStreak && !canAppendWithArtistRule(tr)) {
                    bump("artist_streak_cap")
                    continue
                }
                picked.add(tr)
                pickedIds.add(vid)
                pickedKeys.add(key)
                queueIds.add(vid)
                queueKeys.add(key)
                val aKey = normalizedArtistKey(tr)
                recentArtistTail.add(aKey)
                while (recentArtistTail.size > MAX_ARTIST_STREAK) recentArtistTail.removeAt(0)
                added++
            }
            return added
        }

        // Interleave buckets for a natural varied flow rather than grouping same artist together
        val radioIter = filteredRadio.iterator()
        val artistIter = filteredArtist.iterator()
        val discIter = filteredDiscovery.iterator()
        var tookR = 0
        var tookA = 0
        var tookD = 0

        fun tryAppendSingle(tr: Track): Boolean {
            val vid = trackVideoKey(tr)
            val key = normalizeSongKey(tr)
            if (vid in pickedIds || key in pickedKeys || vid in queueIds || key in queueKeys) return false
            if (!canAppendWithArtistRule(tr)) {
                bump("artist_streak_cap")
                return false
            }
            picked.add(tr)
            pickedIds.add(vid)
            pickedKeys.add(key)
            queueIds.add(vid)
            queueKeys.add(key)
            recentArtistTail.add(normalizedArtistKey(tr))
            while (recentArtistTail.size > MAX_ARTIST_STREAK) recentArtistTail.removeAt(0)
            return true
        }

        while (picked.size < desiredCount && (radioIter.hasNext() || artistIter.hasNext() || discIter.hasNext())) {
            if (tookR < targetSimilar && radioIter.hasNext()) {
                if (tryAppendSingle(radioIter.next())) tookR++
            }
            if (tookR < targetSimilar && radioIter.hasNext() && picked.size < desiredCount) {
                if (tryAppendSingle(radioIter.next())) tookR++
            }
            if (tookA < targetArtist && artistIter.hasNext() && picked.size < desiredCount) {
                if (tryAppendSingle(artistIter.next())) tookA++
            }
            if (tookD < targetDiscovery && discIter.hasNext() && picked.size < desiredCount) {
                if (tryAppendSingle(discIter.next())) tookD++
            }
            if (tookR >= targetSimilar && tookA >= targetArtist && tookD >= targetDiscovery) break
        }

        // Top up from remaining pools if any bucket was short
        if (picked.size < desiredCount) tryTake(filteredRadio, desiredCount - picked.size)
        if (picked.size < desiredCount) tryTake(filteredDiscovery, desiredCount - picked.size)
        if (picked.size < desiredCount) tryTake(filteredArtist, desiredCount - picked.size)
        // Final fallback without streak cap only if genuinely starving
        if (picked.isEmpty()) tryTake(filteredRadio + filteredDiscovery + filteredArtist, desiredCount, enforceStreak = false)

        val filterSummary = if (filterCounts.isEmpty()) "none" else filterCounts.entries.joinToString(", ") { "${it.key}=${it.value}" }
        val summaryLine = "seed='${currentSeed.title}' (rot='${rotatingSeed.title}') | mode=${variety.label} | feel=$regionFeel | raw=$totalRaw (R=${radioCandidates.size}, A=${artistCandidates.size}, D=${discoveryCandidates.size}) | kept=${picked.size} (R=$tookR, A=$tookA, D=$tookD) | filtered=[$filterSummary]"
        _lastSummary.value = summaryLine
        _latestSummary.value = summaryLine
        appendLog(summaryLine)

        picked
    }

    private fun chooseRotatingSeed(currentSeed: Track, batchNo: Int): Track {
        val seeds = synchronized(historyLock) {
            if (recentSeeds.isEmpty()) listOf(currentSeed) else recentSeeds.takeLast(3)
        }
        val boostedPool = positiveSeedTracks.values.filter { !it.isLocalFile && it.providerTrackId.isNotBlank() }
        // Occasionally inject a high-score liked/completed seed while keeping mood anchored to last 3 plays
        if (boostedPool.isNotEmpty() && batchNo % 4 == 0) {
            val top = boostedPool.maxByOrNull { positiveSeedScores[it.id] ?: 0 }
            if (top != null && top.id != currentSeed.id && detectRegionFeel(top) == detectRegionFeel(currentSeed)) {
                return top
            }
        }
        return seeds[batchNo % seeds.size]
    }

    private fun pickTasteDiscoverySeed(
        currentSeed: Track,
        likedTracks: List<Track>,
        recentlyPlayed: List<Track>
    ): Track? {
        val feel = detectRegionFeel(currentSeed)
        val candidates = (positiveSeedTracks.values + likedTracks + recentlyPlayed)
            .filter { !it.isLocalFile && it.providerTrackId.isNotBlank() && it.id != currentSeed.id }
            .distinctBy { it.id }
        if (candidates.isEmpty()) return null
        val sameFeel = candidates.filter { detectRegionFeel(it) == feel }
        val pool = if (sameFeel.isNotEmpty()) sameFeel else candidates
        return pool.maxByOrNull { (positiveSeedScores[it.id] ?: 0) * 10 + (if (it.id == pool.first().id) 1 else 0) }
            ?: pool.random()
    }

    private suspend fun getRegionalTrendingCached(): List<Track> {
        val now = System.currentTimeMillis()
        val cached = cachedRegionalTrending
        if (cached.isNotEmpty() && (now - cachedRegionalTrendingAtMs) < 15 * 60_000L) {
            return cached
        }
        val fresh = runCatching { onlineMusicRepo.fetchRegionalTrendingWithFallback() }.getOrDefault(emptyList())
        if (fresh.isNotEmpty()) {
            cachedRegionalTrending = fresh
            cachedRegionalTrendingAtMs = now
        }
        return fresh
    }

    private fun checkHardFilter(
        tr: Track,
        playedIds: Set<String>,
        playedKeys: Set<String>,
        queueIds: Set<String>,
        queueKeys: Set<String>
    ): String? {
        if (!tr.isAvailable) return "unavailable"
        val vid = trackVideoKey(tr)
        val key = normalizeSongKey(tr)
        if (vid.isBlank()) return "missing_id"
        if (vid in playedIds || vid in queueIds) return "duplicate_id"
        if (key in playedKeys || key in queueKeys) return "duplicate_key"

        val titleLower = tr.title.lowercase(Locale.US)
        val combined = "$titleLower ${tr.genre.lowercase(Locale.US)} ${tr.description.lowercase(Locale.US)} ${tr.albumTitle.lowercase(Locale.US)}"

        if (PODCAST_MARKERS.any { combined.contains(it) }) return "podcast"
        if (SHORTS_MARKERS.any { combined.contains(it) }) return "short"
        if (tr.durationMs in 1L until MIN_DURATION_MS) return "short"
        if (LIVE_MARKERS.any { titleLower.contains(it) }) return "live"
        if (MIX_MARKERS.any { titleLower.contains(it) }) return "mix_compilation"
        if (tr.durationMs > MAX_DURATION_MS) return "over_8m"
        if (NON_MUSIC_MARKERS.any { titleLower.contains(it) }) return "non_music"
        return null
    }

    private fun detectRegionFeel(track: Track): RegionFeel {
        val text = "${track.title} ${track.artistName} ${track.albumTitle} ${track.language} ${track.genre}"
        if (text.any { it in DEVANAGARI_RANGE || it in GURMUKHI_RANGE || it in ARABIC_URDU_RANGE }) {
            return RegionFeel.SOUTH_ASIAN_HINDI_URDU_PUNJABI
        }
        if (text.any { it in TAMIL_RANGE }) return RegionFeel.TAMIL
        if (text.any { it in TELUGU_RANGE }) return RegionFeel.TELUGU
        if (text.any { it in BENGALI_RANGE }) return RegionFeel.BENGALI
        if (text.any { it in HANGUL_RANGE }) return RegionFeel.KOREAN
        if (text.any { it in KANA_RANGE }) return RegionFeel.JAPANESE

        val lower = text.lowercase(Locale.US)
        if (lower.contains("hindi") || lower.contains("urdu") || lower.contains("punjabi") ||
            lower.contains("bollywood") || lower.contains("desi") || lower.contains("bhangra") ||
            lower.contains("ghazal") || lower.contains("qawwali") || lower.contains("sufi")
        ) {
            return RegionFeel.SOUTH_ASIAN_HINDI_URDU_PUNJABI
        }
        val tokens = NON_ALNUM_REGEX.replace(lower, " ").split(" ").filter { it.length >= 2 }
        if (tokens.any { it in INDIC_ROMAN_KEYWORDS } ||
            INDIC_ROMAN_KEYWORDS.any { it.contains(" ") && lower.contains(it) }
        ) {
            return RegionFeel.SOUTH_ASIAN_HINDI_URDU_PUNJABI
        }
        return RegionFeel.GLOBAL_LATIN
    }

    private fun appendLog(line: String) {
        AppLogger.d(TAG, line)
        val current = _recentLogs.value
        val updated = (current + line).takeLast(MAX_DEBUG_LOGS)
        _recentLogs.value = updated
        _latestLogs.value = updated
    }
}
