package com.example.data.provider

import android.content.Context
import com.example.data.model.AlbumRecord
import com.example.data.model.ArtistProfile
import com.example.data.model.HeroChartCard
import com.example.data.model.LyricLine
import com.example.data.model.Track
import com.example.data.provider.ytmusic.InnerTubeClient
import com.example.data.provider.ytmusic.MusicMoodChip
import com.example.data.provider.ytmusic.MusicShelf
import com.example.data.provider.ytmusic.toTrubbleAlbum
import com.example.data.provider.ytmusic.toTrubbleArtist
import com.example.data.provider.ytmusic.toTrubbleTrack
import com.example.util.AppLogger
import java.net.URLEncoder
import java.util.Collections
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

data class StreamCandidate(
    val url: String,
    val userAgent: String = InnerTubeClient.USER_AGENT,
    val headers: Map<String, String> = mapOf(
        "Accept" to "*/*",
        "Accept-Language" to "en-US,en;q=0.9"
    ),
    val sourceLabel: String = "ytmusic",
    val tierIndex: Int = 0,
    val isHls: Boolean = false
)

data class HomeShelfItem(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val tracks: List<Track>,
    val isRanked: Boolean = false
)

data class HomeFeedBundle(
    val featuredTrack: Track? = null,
    val heroChartTracks: Map<String, List<Track>> = emptyMap(),
    val newReleases: List<Track> = emptyList(),
    val trendingNow: List<Track> = emptyList(),
    val songMixes: List<Track> = emptyList(),
    val indiasBiggestHits: List<Track> = emptyList(),
    val punjabiHits: List<Track> = emptyList(),
    val globalHits: List<Track> = emptyList(),
    val lateNightVibes: List<Track> = emptyList(),
    val workoutHits: List<Track> = emptyList(),
    val lofiChill: List<Track> = emptyList(),
    val artists: List<ArtistProfile> = emptyList(),
    val albums: List<AlbumRecord> = emptyList(),
    val homeContinuation: String? = null,
    val moodChips: List<MusicMoodChip> = emptyList(),
    val extraShelves: List<HomeShelfItem> = emptyList(),
    val errorMessage: String? = null,
    val diagnosticDetail: String? = null
) {
    val allHomeTracks: List<Track>
        get() = (
            listOfNotNull(featuredTrack) +
                newReleases +
                trendingNow +
                indiasBiggestHits +
                punjabiHits +
                globalHits +
                songMixes +
                lateNightVibes +
                workoutHits +
                lofiChill +
                extraShelves.flatMap { it.tracks } +
                heroChartTracks.values.flatten()
            ).distinctBy { it.id }
}

data class HomeContinuationPage(
    val shelves: List<HomeShelfItem> = emptyList(),
    val nextContinuation: String? = null,
    val errorMessage: String? = null
)

data class OnlineSearchBundle(
    val songs: List<Track> = emptyList(),
    val artists: List<ArtistProfile> = emptyList(),
    val albums: List<AlbumRecord> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
    val diagnosticDetail: String? = null
)

data class SearchSuggestionsBundle(
    val songs: List<Track> = emptyList(),
    val artists: List<String> = emptyList()
)

data class SyncedLyricsResult(
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val sourceLabel: String
)

data class ResolvedFullAudio(
    val directAudioUrl: String?,
    val directAudioUrls: List<String> = listOfNotNull(directAudioUrl),
    val streamCandidates: List<StreamCandidate> = emptyList(),
    val sourceLabel: String = "ytmusic",
    val resolvedTier: Int = 0,
    val diagnosticDetail: String? = null
)

/**
 * Online Music Catalog, Search, Infinite Feed, Charts, Radio & Lyrics Repository powered exclusively
 * by **YouTube Music InnerTube (+ NewPipeExtractor)** and **LRCLIB** for time-synced lyrics.
 */
class OnlineMusicRepository(context: Context? = null) {

    companion object {
        private const val TAG = "OnlineMusicRepo"
        private const val LRCLIB_GET_URL = "https://lrclib.net/api/get"
        private const val LRCLIB_SEARCH_URL = "https://lrclib.net/api/search"

        val homeMoodChips: List<String> = listOf(
            "All",
            "Pop",
            "Hip-Hop/Rap",
            "Electronic",
            "Lo-Fi",
            "R&B/Soul",
            "House",
            "Rock",
            "Indie",
            "Acoustic"
        )

        val heroCharts: List<HeroChartCard> = listOf(
            HeroChartCard(
                id = "mood_electronic",
                title = "Electronic",
                subtitle = "Trending electronic, bass & synth anthems",
                eyebrow = "ELECTRONIC",
                query = "Electronic",
                accentHex = 0xFF3F3F46L,
                secondaryHex = 0xFF09090BL
            ),
            HeroChartCard(
                id = "mood_hiphop",
                title = "Hip-Hop/Rap",
                subtitle = "Fresh rap, trap & hip-hop releases",
                eyebrow = "HIP-HOP",
                query = "Hip-Hop/Rap",
                accentHex = 0xFF52525BL,
                secondaryHex = 0xFF18181BL
            ),
            HeroChartCard(
                id = "mood_pop",
                title = "Pop",
                subtitle = "Chart-topping pop vocals & upbeat singles",
                eyebrow = "POP",
                query = "Pop",
                accentHex = 0xFF475569L,
                secondaryHex = 0xFF18181BL
            ),
            HeroChartCard(
                id = "mood_lofi",
                title = "Lo-Fi",
                subtitle = "Late-night lofi beats, chillhop & study focus",
                eyebrow = "LO-FI",
                query = "Lo-Fi",
                accentHex = 0xFF27272AL,
                secondaryHex = 0xFF09090BL
            ),
            HeroChartCard(
                id = "mood_rnb",
                title = "R&B/Soul",
                subtitle = "Smooth vocals, neo-soul & midnight grooves",
                eyebrow = "R&B / SOUL",
                query = "R&B/Soul",
                accentHex = 0xFF334155L,
                secondaryHex = 0xFF0F172AL
            ),
            HeroChartCard(
                id = "mood_house",
                title = "House",
                subtitle = "Deep house, melodic club & dance floor cuts",
                eyebrow = "HOUSE",
                query = "House",
                accentHex = 0xFF374151L,
                secondaryHex = 0xFF09090BL
            )
        )
    }

    val innerTubeClient = InnerTubeClient()

    fun getCachedDurationMs(videoId: String): Long? = innerTubeClient.getCachedDurationMs(videoId)

    fun cacheDurationMs(videoId: String, durationMs: Long) = innerTubeClient.cacheDurationMs(videoId, durationMs)

    suspend fun fetchTrackDurationMs(track: Track): Long? {
        if (track.durationMs > 0L) return track.durationMs
        val vid = track.providerTrackId.trim().takeIf { it.length == 11 }
            ?: track.id.removePrefix("ytm_").removePrefix("yt_").trim().takeIf { it.length == 11 }
            ?: return null
        return innerTubeClient.fetchVideoDurationMs(vid)
    }

    private val lrclibClient: OkHttpClient = TrubbleNetwork.buildMobileHardenedClient(
        connectTimeoutSec = 10L,
        readTimeoutSec = 12L,
        writeTimeoutSec = 10L,
        retryOnFailure = true
    )

    private val lyricsCache = ConcurrentHashMap<String, SyncedLyricsResult>()
    private val artistTracksCache = ConcurrentHashMap<String, List<Track>>()

    fun clearCatalogCaches() {
        artistTracksCache.clear()
        innerTubeClient.clearStreamCache()
    }

    fun invalidateYouTubeStream(videoId: String) {
        innerTubeClient.invalidateStream(videoId)
    }

    // =========================================================================
    // 1. Home Feed & Infinite Pagination (YouTube Music InnerTube)
    // =========================================================================

    suspend fun fetchHomeFeed(shuffleSeed: Long = System.currentTimeMillis()): HomeFeedBundle =
        withContext(Dispatchers.IO) {
            coroutineScope {
                val ytHomeDef = async {
                    runCatching { innerTubeClient.fetchHomeFeed() }.getOrNull()
                }
                val chartsDef = async {
                    runCatching { innerTubeClient.fetchCharts(userCountryCode()) }.getOrDefault(emptyList())
                }
                val newRelDef = async {
                    runCatching { innerTubeClient.fetchNewReleases() }.getOrDefault(emptyList())
                }

                val ytHome = ytHomeDef.await()
                val chartShelves = chartsDef.await()
                val newRelShelves = newRelDef.await()

                val homeShelves = ytHome?.shelves.orEmpty()
                val homeTracks = homeShelves
                    .flatMap { shelf -> shelf.tracks.map { it.toTrubbleTrack(fallbackGenre = shelf.title.takeIf { t -> t.length <= 24 }) } }
                    .distinctBy { it.id }

                val chartTracks = chartShelves
                    .flatMap { shelf -> shelf.tracks.map { it.toTrubbleTrack(fallbackGenre = "Charts") } }
                    .distinctBy { it.id }

                val newRelTracks = newRelShelves
                    .flatMap { shelf -> shelf.tracks.map { it.toTrubbleTrack(fallbackGenre = "New Release") } }
                    .distinctBy { it.id }

                val usedIds = Collections.synchronizedSet(LinkedHashSet<String>())
                fun claimUnique(source: List<Track>, maxCount: Int): List<Track> {
                    val out = mutableListOf<Track>()
                    for (t in source) {
                        if (usedIds.add(t.id)) {
                            out.add(t)
                            if (out.size >= maxCount) break
                        }
                    }
                    return out
                }

                val trendingNow = claimUnique(chartTracks + homeTracks, 22)
                val newReleases = claimUnique(newRelTracks + homeTracks.drop(8), 20)
                var quickPicks = claimUnique(homeTracks + chartTracks, 18)
                val suggestedForYou = claimUnique(homeTracks.reversed() + newRelTracks, 20)

                val extraShelves = convertShelvesToHomeItems(
                    shelves = homeShelves,
                    prefix = "home_init",
                    excludeIds = emptySet()
                ).filter { it.tracks.isNotEmpty() }

                val allTracks = (
                    quickPicks +
                        trendingNow +
                        suggestedForYou +
                        newReleases +
                        extraShelves.flatMap { it.tracks }
                    ).distinctBy { it.id }

                if (quickPicks.isEmpty() && allTracks.isNotEmpty()) {
                    quickPicks = allTracks.take(12)
                }

                val artists = buildArtistProfilesFromTracks(allTracks)
                val albums = buildAlbumRecordsFromTracks(allTracks, newRelShelves)

                val heroMap = linkedMapOf<String, List<Track>>()
                if (trendingNow.isNotEmpty()) heroMap["mood_pop"] = trendingNow.take(20)
                if (newReleases.isNotEmpty()) heroMap["mood_electronic"] = newReleases.take(20)
                if (suggestedForYou.isNotEmpty()) heroMap["mood_rnb"] = suggestedForYou.take(20)

                val err: String?
                val diag: String?
                if (allTracks.isEmpty()) {
                    val reason = InnerTubeClient.lastDiagnostic.value
                        ?.takeIf { it.isNotBlank() }
                        ?: "YouTube Music returned 0 tracks. Check your internet connection."
                    AppLogger.e(TAG, "Home feed failed: $reason")
                    err = reason
                    diag = "InnerTube FEmusic_home / FEmusic_charts / FEmusic_new_releases"
                } else {
                    err = null
                    diag = null
                }

                HomeFeedBundle(
                    featuredTrack = trendingNow.firstOrNull() ?: newReleases.firstOrNull() ?: quickPicks.firstOrNull(),
                    heroChartTracks = heroMap,
                    newReleases = newReleases.ifEmpty { allTracks.take(12) },
                    trendingNow = trendingNow.ifEmpty { allTracks.take(12) },
                    songMixes = suggestedForYou,
                    indiasBiggestHits = quickPicks,
                    punjabiHits = trendingNow.take(12),
                    globalHits = chartTracks.take(18),
                    lateNightVibes = suggestedForYou.take(16),
                    workoutHits = quickPicks.take(12),
                    lofiChill = newReleases.take(12),
                    artists = artists,
                    albums = albums,
                    homeContinuation = ytHome?.continuation,
                    moodChips = ytHome?.chips.orEmpty(),
                    extraShelves = extraShelves.take(6),
                    errorMessage = err,
                    diagnosticDetail = diag
                )
            }
        }

    suspend fun fetchHomeContinuationPage(continuation: String): HomeContinuationPage =
        withContext(Dispatchers.IO) {
            runCatching {
                val page = innerTubeClient.fetchHomeContinuation(continuation)
                val items = convertShelvesToHomeItems(
                    shelves = page.shelves,
                    prefix = "cont_${continuation.hashCode()}",
                    excludeIds = emptySet()
                )
                if (items.isEmpty() && page.continuation.isNullOrBlank()) {
                    HomeContinuationPage(
                        shelves = emptyList(),
                        nextContinuation = null,
                        errorMessage = InnerTubeClient.lastDiagnostic.value
                    )
                } else {
                    HomeContinuationPage(
                        shelves = items,
                        nextContinuation = page.continuation
                    )
                }
            }.getOrElse { err ->
                HomeContinuationPage(
                    shelves = emptyList(),
                    nextContinuation = null,
                    errorMessage = "${err.javaClass.simpleName}: ${err.message}"
                )
            }
        }

    /**
     * Endless feed rotation when the InnerTube home continuation token runs out:
     * cycles through (a) mood chip home refreshes, (b) charts / new releases / moods & genres,
     * and (c) "More like <recent song>" shelves from `fetchRadioQueue`.
     */
    suspend fun fetchNextRotationShelves(
        step: Int,
        moodChips: List<MusicMoodChip>,
        recentSeedTrack: Track?,
        usedCategories: Set<String>
    ): HomeContinuationPage = withContext(Dispatchers.IO) {
        val mode = step % 4
        runCatching {
            when (mode) {
                0 -> {
                    // (a) Refresh home feed with a different mood chip / chipParams
                    val chip = moodChips.getOrNull(step % moodChips.size.coerceAtLeast(1))
                    if (chip != null && !chip.params.isNullOrBlank()) {
                        val feed = innerTubeClient.fetchHomeFeed(chipParams = chip.params)
                        val shelves = convertShelvesToHomeItems(
                            shelves = feed.shelves,
                            prefix = "mood_${chip.title.lowercase(Locale.US)}_$step",
                            excludeIds = emptySet()
                        )
                        HomeContinuationPage(
                            shelves = shelves,
                            nextContinuation = feed.continuation
                        )
                    } else {
                        val queryChip = homeMoodChips.drop(1).getOrElse(step % (homeMoodChips.size - 1)) { "Pop" }
                        val tracks = innerTubeClient.searchSongs("$queryChip music", limit = 20)
                            .map { it.toTrubbleTrack(fallbackGenre = queryChip) }
                        val shelf = if (tracks.isNotEmpty()) {
                            listOf(
                                HomeShelfItem(
                                    id = "rot_mood_${queryChip}_$step",
                                    title = "$queryChip Picks",
                                    tracks = tracks
                                )
                            )
                        } else emptyList()
                        HomeContinuationPage(shelves = shelf, nextContinuation = null)
                    }
                }

                1 -> {
                    // (c) "More like <recent song>" radio shelf
                    val seed = recentSeedTrack
                    if (seed != null && seed.providerTrackId.isNotBlank()) {
                        val radio = innerTubeClient.fetchRadioQueue(seed.providerTrackId)
                            .map { it.toTrubbleTrack(fallbackGenre = seed.genre) }
                            .filter { it.id != seed.id }
                        val shelves = if (radio.isNotEmpty()) {
                            listOf(
                                HomeShelfItem(
                                    id = "rot_radio_${seed.id}_$step",
                                    title = "More like ${seed.title}",
                                    subtitle = seed.artistName,
                                    tracks = radio.take(18)
                                )
                            )
                        } else emptyList()
                        HomeContinuationPage(shelves = shelves, nextContinuation = null)
                    } else {
                        val chartShelves = innerTubeClient.fetchCharts(userCountryCode())
                        HomeContinuationPage(
                            shelves = convertShelvesToHomeItems(chartShelves, "rot_charts_$step", emptySet())
                        )
                    }
                }

                2 -> {
                    // (b) New Releases & Charts shelves
                    val raw = if (step % 8 == 2) {
                        innerTubeClient.fetchCharts(userCountryCode())
                    } else {
                        innerTubeClient.fetchNewReleases()
                    }
                    HomeContinuationPage(
                        shelves = convertShelvesToHomeItems(raw, "rot_cat_$step", emptySet())
                    )
                }

                else -> {
                    // (b) Moods & Genres discovery shelves
                    val genreShelves = innerTubeClient.fetchMoodsAndGenres()
                    val candidateMoods = genreShelves
                        .flatMap { it.entities }
                        .filter { it.id.isNotBlank() && !usedCategories.contains(it.id) }
                    val picked = candidateMoods.getOrNull(step % candidateMoods.size.coerceAtLeast(1))
                    if (picked != null && picked.id.isNotBlank()) {
                        val (title, browsed) = innerTubeClient.fetchBrowseShelves(picked.id, picked.params)
                        val converted = convertShelvesToHomeItems(
                            shelves = browsed,
                            prefix = "rot_genre_${picked.id}_$step",
                            excludeIds = emptySet()
                        ).map { item ->
                            if (title.isNotBlank() && item.title.isBlank()) item.copy(title = title) else item
                        }
                        HomeContinuationPage(shelves = converted)
                    } else {
                        val fallbackGenre = listOf("Indie", "Rock", "Electronic", "Acoustic", "House", "Chill", "Workout", "Late Night")
                            .let { it[step % it.size] }
                        val songs = innerTubeClient.searchSongs("$fallbackGenre playlist", limit = 18)
                            .map { it.toTrubbleTrack(fallbackGenre = fallbackGenre) }
                        HomeContinuationPage(
                            shelves = if (songs.isNotEmpty()) {
                                listOf(
                                    HomeShelfItem(
                                        id = "rot_fallback_${fallbackGenre}_$step",
                                        title = "$fallbackGenre Essentials",
                                        tracks = songs
                                    )
                                )
                            } else emptyList()
                        )
                    }
                }
            }
        }.getOrElse { err ->
            HomeContinuationPage(errorMessage = "${err.javaClass.simpleName}: ${err.message}")
        }
    }

    suspend fun fetchTrendingChartsTracks(): List<Track> = withContext(Dispatchers.IO) {
        runCatching {
            val shelves = innerTubeClient.fetchCharts(userCountryCode())
            shelves.flatMap { shelf ->
                shelf.tracks.map { it.toTrubbleTrack(fallbackGenre = "Charts") }
            }.distinctBy { it.id }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchNewReleasesTracks(): List<Track> = withContext(Dispatchers.IO) {
        runCatching {
            val shelves = innerTubeClient.fetchNewReleases()
            shelves.flatMap { shelf ->
                shelf.tracks.map { it.toTrubbleTrack(fallbackGenre = "New Release") }
            }.distinctBy { it.id }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchDailyMixesTracks(seedTracks: List<Track>): List<Track> = withContext(Dispatchers.IO) {
        val validSeeds = seedTracks
            .filter { it.providerTrackId.isNotBlank() && !it.isLocalFile }
            .distinctBy { it.providerTrackId }
            .take(3)
        if (validSeeds.isEmpty()) {
            val home = runCatching { innerTubeClient.fetchHomeFeed() }.getOrNull()
            return@withContext home?.shelves.orEmpty()
                .flatMap { it.tracks }
                .distinctBy { it.videoId }
                .take(30)
                .map { it.toTrubbleTrack(fallbackGenre = "Made for You") }
        }
        coroutineScope {
            val defs = validSeeds.map { seed ->
                async {
                    runCatching { innerTubeClient.fetchRadioQueue(seed.providerTrackId) }
                        .getOrDefault(emptyList())
                        .map { it.toTrubbleTrack(fallbackGenre = seed.genre) }
                }
            }
            defs.flatMap { it.await() }.distinctBy { it.id }.take(40)
        }
    }

    suspend fun fetchTracksForMoodChip(chip: String): List<Track> = withContext(Dispatchers.IO) {
        val genreParam = if (chip.equals("All", ignoreCase = true)) null else chip
        if (genreParam == null) {
            runCatching { innerTubeClient.fetchHomeFeed() }.getOrNull()
                ?.shelves.orEmpty()
                .flatMap { it.tracks }
                .distinctBy { it.videoId }
                .take(25)
                .map { it.toTrubbleTrack() }
        } else {
            runCatching { innerTubeClient.searchSongs("$genreParam music", limit = 25) }
                .getOrDefault(emptyList())
                .map { it.toTrubbleTrack(fallbackGenre = genreParam) }
        }
    }

    suspend fun fetchTracksForChart(query: String, title: String): List<Track> = withContext(Dispatchers.IO) {
        val genreKey = query.ifBlank { title }
        runCatching { innerTubeClient.searchSongs("$genreKey hits", limit = 25) }
            .getOrDefault(emptyList())
            .map { it.toTrubbleTrack(fallbackGenre = genreKey) }
    }

    suspend fun fetchArtistTopTracks(artistName: String, artistId: String? = null, limit: Int = 22): List<Track> =
        withContext(Dispatchers.IO) {
            val clean = artistName.trim()
            if (clean.length < 2) return@withContext emptyList()
            val cacheKey = (artistId?.takeIf { it.isNotBlank() } ?: clean).lowercase(Locale.US)
            artistTracksCache[cacheKey]?.takeIf { it.size >= 5 }?.let { return@withContext it }

            val tracks = if (!artistId.isNullOrBlank() && artistId.startsWith("ytm_art_UC")) {
                val browseId = artistId.removePrefix("ytm_art_")
                runCatching { innerTubeClient.fetchArtist(browseId)?.topSongs.orEmpty() }
                    .getOrDefault(emptyList())
                    .map { it.toTrubbleTrack() }
            } else {
                runCatching { innerTubeClient.searchSongs(clean, limit = limit.coerceAtMost(25)) }
                    .getOrDefault(emptyList())
                    .map { it.toTrubbleTrack() }
            }.distinctBy { it.id }

            if (tracks.isNotEmpty()) {
                artistTracksCache[cacheKey] = tracks
            }
            tracks
        }

    // =========================================================================
    // 2. Live Search (YouTube Music InnerTube)
    // =========================================================================

    suspend fun fetchSearchSuggestions(query: String): SearchSuggestionsBundle = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext SearchSuggestionsBundle()
        coroutineScope {
            val ytSongsDef = async {
                runCatching { innerTubeClient.searchSongs(clean, limit = 6) }.getOrDefault(emptyList())
                    .map { it.toTrubbleTrack() }
            }
            val ytSugDef = async {
                runCatching { innerTubeClient.fetchSearchSuggestions(clean) }.getOrDefault(emptyList())
            }
            val songs = ytSongsDef.await().distinctBy { it.id }.take(8)
            val artists = (
                songs.map { it.artistName.substringBefore(",").trim() } + ytSugDef.await()
                ).filter { it.isNotBlank() }.distinct().take(6)
            SearchSuggestionsBundle(songs = songs, artists = artists)
        }
    }

    suspend fun searchCatalog(
        query: String,
        page: Int = 1,
        limit: Int = 25
    ): OnlineSearchBundle = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext OnlineSearchBundle()
        val ytRes = runCatching { innerTubeClient.searchAll(clean) }.getOrNull()
        val ytSongs = ytRes?.let { res ->
            (res.songs + res.videos.take(5))
                .distinctBy { it.videoId }
                .map { it.toTrubbleTrack() }
                .take(limit)
        }.orEmpty()
        val ytArtists = ytRes?.artists.orEmpty().map { it.toTrubbleArtist() }
        val ytAlbums = ytRes?.albums.orEmpty().map { it.toTrubbleAlbum() }
        val diag = if (ytSongs.isEmpty()) InnerTubeClient.lastDiagnostic.value else null

        OnlineSearchBundle(
            songs = ytSongs,
            artists = ytArtists,
            albums = ytAlbums,
            page = page,
            hasMore = false,
            errorMessage = if (ytSongs.isEmpty()) diag ?: "No tracks found for \"$clean\"" else null,
            diagnosticDetail = diag
        )
    }

    // =========================================================================
    // 3. Smart Autoplay / Song Radio (YouTube Music InnerTube)
    // =========================================================================

    data class RadioBatchResult(
        val tracks: List<Track>,
        val continuation: String?
    )

    suspend fun fetchRadioQueuePage(
        videoId: String?,
        playlistId: String? = null,
        continuation: String? = null
    ): RadioBatchResult = withContext(Dispatchers.IO) {
        val page = runCatching {
            innerTubeClient.fetchRadioQueuePage(
                videoId = videoId,
                playlistId = playlistId,
                continuation = continuation
            )
        }.getOrNull() ?: return@withContext RadioBatchResult(emptyList(), null)
        RadioBatchResult(
            tracks = page.tracks.map { it.toTrubbleTrack() },
            continuation = page.continuation
        )
    }

    suspend fun fetchRegionalTrendingWithFallback(): List<Track> = withContext(Dispatchers.IO) {
        val regional = runCatching {
            val code = userCountryCode()
            innerTubeClient.fetchCharts(code)
                .flatMap { shelf -> shelf.tracks.map { it.toTrubbleTrack(fallbackGenre = "Charts") } }
                .distinctBy { it.id }
        }.getOrDefault(emptyList())
        if (regional.size >= 8) return@withContext regional
        val global = runCatching {
            innerTubeClient.fetchCharts("ZZ")
                .flatMap { shelf -> shelf.tracks.map { it.toTrubbleTrack(fallbackGenre = "Global Charts") } }
                .distinctBy { it.id }
        }.getOrDefault(emptyList())
        (regional + global).distinctBy { it.id }
    }

    suspend fun fetchRelatedRadioTracks(
        seed: Track,
        limit: Int = 18,
        excludeTrackIds: Set<String> = emptySet(),
        excludeNormalizedKeys: Set<String> = emptySet()
    ): List<Track> = withContext(Dispatchers.IO) {
        val ytRadio = if (seed.providerTrackId.isNotBlank() && !seed.isLocalFile) {
            runCatching { innerTubeClient.fetchRadioQueue(seed.providerTrackId) }.getOrDefault(emptyList())
        } else {
            runCatching {
                innerTubeClient.searchSongs("${seed.artistName.substringBefore(",").trim()} ${seed.title}", limit = 20)
            }.getOrDefault(emptyList())
        }
        ytRadio
            .map { it.toTrubbleTrack() }
            .filter { tr ->
                val key = "${tr.title.lowercase(Locale.US).trim()}|${tr.artistName.lowercase(Locale.US).trim()}"
                tr.id != seed.id && tr.id !in excludeTrackIds && key !in excludeNormalizedKeys
            }
            .distinctBy { it.id }
            .take(limit)
    }

    // =========================================================================
    // 4. Stream Resolution (YouTube Music InnerTube + NewPipeExtractor)
    // =========================================================================

    fun warmUp(context: Context) {
        innerTubeClient.warmUp(context)
    }

    suspend fun preResolveStream(track: Track) = withContext(Dispatchers.IO) {
        if (InnerTubeClient.botBlockDetected.value) return@withContext
        val vid = track.providerTrackId.trim()
        if (vid.isBlank()) return@withContext
        runCatching {
            innerTubeClient.resolveStream(videoId = vid, maxBitrateBps = null, forceRefresh = false)
        }
    }

    suspend fun resolveDownloadAudio(
        videoId: String,
        forceRefresh: Boolean = false,
        excludedClients: Set<String> = emptySet()
    ): com.example.data.provider.ytmusic.ResolvedAudioStream? = withContext(Dispatchers.IO) {
        innerTubeClient.resolveDownloadStream(
            videoId = videoId,
            forceRefresh = forceRefresh,
            excludedClients = excludedClients
        )
    }

    fun getCachedDownloadStream(videoId: String): com.example.data.provider.ytmusic.ResolvedAudioStream? =
        innerTubeClient.getCachedStream(videoId)

    suspend fun resolveFullLengthAudio(
        track: Track,
        failedUrl: String? = null,
        forceRefresh: Boolean = false,
        startTier: Int = 0,
        onPrimaryStreamReady: (ResolvedFullAudio) -> Unit = {},
        onBackupStreamsReady: (List<StreamCandidate>) -> Unit = {}
    ): ResolvedFullAudio = withContext(Dispatchers.IO) {
        if (track.providerTrackId.isNotBlank()) {
            val resolvedStream = innerTubeClient.resolveStream(
                videoId = track.providerTrackId,
                maxBitrateBps = null,
                forceRefresh = forceRefresh
            )
            if (resolvedStream != null) {
                val candidate = StreamCandidate(
                    url = resolvedStream.url,
                    userAgent = resolvedStream.userAgent,
                    headers = resolvedStream.requestHeaders,
                    sourceLabel = "ytmusic:${resolvedStream.clientName}",
                    tierIndex = startTier,
                    isHls = resolvedStream.isHls
                )
                val resolved = ResolvedFullAudio(
                    directAudioUrl = resolvedStream.url,
                    directAudioUrls = listOf(resolvedStream.url),
                    streamCandidates = listOf(candidate),
                    sourceLabel = "ytmusic:${resolvedStream.clientName}",
                    resolvedTier = startTier,
                    diagnosticDetail = "${resolvedStream.clientName} · ${resolvedStream.qualityBadge}"
                )
                onPrimaryStreamReady(resolved)
                return@withContext resolved
            }
            return@withContext ResolvedFullAudio(
                directAudioUrl = null,
                sourceLabel = "ytmusic",
                resolvedTier = startTier,
                diagnosticDetail = InnerTubeClient.lastDiagnostic.value ?: "No playable YouTube Music stream found"
            )
        }

        val fallbackUrl = track.streamUrl?.trim()?.takeIf {
            (it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)) &&
                it != failedUrl
        }
        if (fallbackUrl != null) {
            val candidate = StreamCandidate(
                url = fallbackUrl,
                userAgent = InnerTubeClient.USER_AGENT,
                sourceLabel = "ytmusic",
                tierIndex = startTier
            )
            val resolved = ResolvedFullAudio(
                directAudioUrl = fallbackUrl,
                directAudioUrls = listOf(fallbackUrl),
                streamCandidates = listOf(candidate),
                sourceLabel = "ytmusic",
                resolvedTier = startTier,
                diagnosticDetail = "Direct stream"
            )
            onPrimaryStreamReady(resolved)
            return@withContext resolved
        }

        ResolvedFullAudio(
            directAudioUrl = null,
            sourceLabel = "ytmusic",
            resolvedTier = startTier,
            diagnosticDetail = "No playable YouTube Music stream found"
        )
    }

    // =========================================================================
    // 5. Synced Lyrics via LRCLIB
    // =========================================================================

    suspend fun fetchSyncedLyrics(
        trackName: String,
        artistName: String,
        forceRefresh: Boolean = false
    ): SyncedLyricsResult = withContext(Dispatchers.IO) {
        val cleanTitle = cleanTrackTitleForLyrics(trackName)
        val cleanArtist = artistName.substringBefore(",").substringBefore("&").trim()
        val cacheKey = "${cleanTitle.lowercase(Locale.US)}|${cleanArtist.lowercase(Locale.US)}"

        if (!forceRefresh) {
            lyricsCache[cacheKey]?.let { return@withContext it }
        }

        fetchFromLrclibExact(cleanTitle, cleanArtist)?.let { hit ->
            lyricsCache[cacheKey] = hit
            return@withContext hit
        }

        fetchFromLrclibSearch(cleanTitle, cleanArtist)?.let { hit ->
            lyricsCache[cacheKey] = hit
            return@withContext hit
        }

        SyncedLyricsResult(
            lines = emptyList(),
            isSynced = false,
            sourceLabel = "Unavailable"
        )
    }

    private fun fetchFromLrclibExact(title: String, artist: String): SyncedLyricsResult? {
        val url = "$LRCLIB_GET_URL?track_name=${URLEncoder.encode(title, "UTF-8")}&artist_name=${URLEncoder.encode(artist, "UTF-8")}"
        val body = getJsonBody(url) ?: return null
        return runCatching { parseLrclibObject(JSONObject(body)) }.getOrNull()
    }

    private fun fetchFromLrclibSearch(title: String, artist: String): SyncedLyricsResult? {
        val q = URLEncoder.encode("$title $artist", "UTF-8")
        val body = getJsonBody("$LRCLIB_SEARCH_URL?q=$q") ?: return null
        return runCatching {
            val arr = JSONArray(body)
            var plainFallback: SyncedLyricsResult? = null
            for (i in 0 until arr.length().coerceAtMost(8)) {
                val obj = arr.optJSONObject(i) ?: continue
                val parsed = parseLrclibObject(obj) ?: continue
                if (parsed.isSynced) return@runCatching parsed
                if (plainFallback == null) plainFallback = parsed
            }
            plainFallback
        }.getOrNull()
    }

    private fun parseLrclibObject(obj: JSONObject): SyncedLyricsResult? {
        val syncedRaw = obj.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
        if (syncedRaw != null) {
            val parsed = parseLrcLines(syncedRaw)
            if (parsed.isNotEmpty()) {
                return SyncedLyricsResult(
                    lines = parsed,
                    isSynced = true,
                    sourceLabel = "Synced Lyrics · LRCLIB"
                )
            }
        }
        val plainRaw = obj.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
        if (plainRaw != null) {
            val lines = plainRaw.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .mapIndexed { idx, line -> LyricLine(timestampMs = idx * 3_200L, text = line) }
            if (lines.isNotEmpty()) {
                return SyncedLyricsResult(
                    lines = lines,
                    isSynced = false,
                    sourceLabel = "Lyrics · LRCLIB"
                )
            }
        }
        return null
    }

    private fun parseLrcLines(raw: String): List<LyricLine> {
        val regex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]""")
        val result = mutableListOf<LyricLine>()
        raw.lines().forEach { line ->
            val matches = regex.findAll(line).toList()
            if (matches.isEmpty()) return@forEach
            val text = line.replace(regex, "").trim()
            if (text.isBlank()) return@forEach
            matches.forEach { m ->
                val min = m.groupValues[1].toLongOrNull() ?: 0L
                val sec = m.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = m.groupValues.getOrNull(3).orEmpty()
                val ms = when (fracRaw.length) {
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    3 -> fracRaw.toLongOrNull() ?: 0L
                    else -> 0L
                }
                result.add(LyricLine(timestampMs = min * 60_000L + sec * 1_000L + ms, text = text))
            }
        }
        return result.sortedBy { it.timestampMs }
    }

    private fun cleanTrackTitleForLyrics(raw: String): String {
        return raw
            .replace(Regex("""\s*\((?:feat\.|ft\.|official|lyric|audio|video|remix|slowed|reverb)[^)]*\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\[(?:official|lyric|audio|video|4k|hd)[^]]*]""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { raw.trim() }
    }

    private fun getJsonBody(url: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", InnerTubeClient.USER_AGENT)
                .header("Accept", "application/json")
                .build()
            lrclibClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()?.takeIf { it.isNotBlank() }
            }
        }.onFailure { err ->
            AppLogger.w(TAG, "LRCLIB GET failed: ${err.message}")
        }.getOrNull()
    }

    private fun userCountryCode(): String =
        Locale.getDefault().country.takeIf { it.length == 2 } ?: "US"

    private fun convertShelvesToHomeItems(
        shelves: List<MusicShelf>,
        prefix: String,
        excludeIds: Set<String>
    ): List<HomeShelfItem> {
        return shelves.mapIndexedNotNull { idx, shelf ->
            val converted = shelf.tracks
                .map { it.toTrubbleTrack(fallbackGenre = shelf.title.takeIf { t -> t.length <= 24 }) }
                .filter { it.id !in excludeIds }
                .distinctBy { it.id }
            if (converted.isEmpty()) return@mapIndexedNotNull null
            val cleanTitle = shelf.title.trim().ifBlank { "Recommended" }
            HomeShelfItem(
                id = "${prefix}_${idx}_${cleanTitle.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")}",
                title = cleanTitle,
                tracks = converted
            )
        }
    }

    private fun buildArtistProfilesFromTracks(tracks: List<Track>): List<ArtistProfile> {
        return tracks
            .groupBy { it.artistName.substringBefore(",").trim() }
            .entries
            .filter { it.key.isNotBlank() && !it.key.equals("Unknown Artist", ignoreCase = true) }
            .sortedByDescending { it.value.size }
            .take(18)
            .map { (name, artistTracks) ->
                val sample = artistTracks.first()
                ArtistProfile(
                    id = sample.artistId.ifBlank { "ytm_art_${name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")}" },
                    name = name,
                    primaryGenre = sample.genre.ifBlank { "Music" },
                    region = userCountryCode(),
                    biography = "$name · YouTube Music",
                    portraitRes = sample.artworkRes ?: com.example.R.drawable.img_trubble_artist_portrait,
                    portraitUrl = sample.artworkUrl,
                    isVerifiedIndependent = false
                )
            }
    }

    private fun buildAlbumRecordsFromTracks(
        tracks: List<Track>,
        newReleaseShelves: List<MusicShelf>
    ): List<AlbumRecord> {
        val fromShelves = newReleaseShelves
            .flatMap { it.entities }
            .filter { it.id.isNotBlank() && it.title.isNotBlank() }
            .map { item ->
                val sub = item.subtitle.orEmpty()
                AlbumRecord(
                    id = "ytm_alb_${item.id}",
                    title = item.title,
                    artistId = "",
                    artistName = sub.ifBlank { "Various Artists" },
                    releaseDate = sub.takeLast(4).takeIf { y -> y.toIntOrNull() != null }.orEmpty(),
                    genre = "New Release",
                    isSingle = false,
                    artworkRes = null,
                    artworkUrl = item.artworkUrl
                )
            }
        val fromTracks = tracks
            .filter { it.albumTitle.isNotBlank() && !it.albumTitle.equals("Single", ignoreCase = true) }
            .groupBy { "${it.albumTitle.lowercase(Locale.US)}|${it.artistName.substringBefore(",").lowercase(Locale.US)}" }
            .values
            .map { list ->
                val sample = list.first()
                AlbumRecord(
                    id = sample.albumId.ifBlank { "ytm_alb_${sample.id}" },
                    title = sample.albumTitle,
                    artistId = sample.artistId,
                    artistName = sample.artistName.substringBefore(",").trim(),
                    releaseDate = sample.releaseDate,
                    genre = sample.genre.ifBlank { "Music" },
                    isSingle = false,
                    artworkRes = sample.artworkRes,
                    artworkUrl = sample.artworkUrl
                )
            }
        return (fromShelves + fromTracks).distinctBy { it.id }.take(18)
    }
}
