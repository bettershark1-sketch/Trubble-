package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.FollowedArtistEntity
import com.example.data.local.LikedTrackEntity
import com.example.data.local.ListeningHistoryEntity
import com.example.data.local.LocalTrackCatalogStore
import com.example.data.local.ModerationReportEntity
import com.example.data.local.PlaybackStateStore
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.SavedAlbumEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.TrubbleDatabase
import com.example.data.local.TrubblePreferencesStore
import com.example.data.model.AlbumRecord
import com.example.data.model.ArtistProfile
import com.example.data.model.AudioQualityTier
import com.example.data.model.DownloadRecord
import com.example.data.model.DownloadStatus
import com.example.data.model.EqualizerPreset
import com.example.data.model.HeroChartCard
import com.example.data.model.ListeningStats
import com.example.data.model.MoodCategory
import com.example.data.model.PlayerUiState
import com.example.data.model.PlaylistRecord
import com.example.data.model.StreamingRightsStatus
import com.example.data.model.AutoplayVariety
import com.example.data.model.Track
import com.example.data.model.UserPreferences
import com.example.data.model.UserProfile
import com.example.data.provider.ytmusic.InnerTubeClient
import com.example.data.provider.AuthorizedDemoCatalogueProvider
import com.example.data.provider.HomeFeedBundle
import com.example.data.provider.HomeShelfItem
import com.example.data.provider.OnlineMusicRepository
import com.example.data.provider.OnlineSearchBundle
import com.example.data.local.LocalAudioScanner
import com.example.integrations.DeviceSyncInfo
import com.example.integrations.TrubbleDownloadEngine
import com.example.integrations.TrubbleFirebase
import com.example.integrations.TrubbleRecommendationEngine
import com.example.notifications.MusicReminderScheduler
import com.example.notifications.TrubbleReminderNotifications
import com.example.player.SmartAutoplayEngine
import com.example.player.TrubblePlayerController
import com.example.util.NetworkMonitor
import java.util.Calendar
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class HomeFeedState(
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
    val extraShelves: List<HomeShelfItem> = emptyList(),
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val loadMoreError: String? = null,
    val errorMessage: String? = null,
    val diagnosticDetail: String? = null
)

data class SearchUiState(
    val query: String = "",
    val debouncedQuery: String = "",
    val songs: List<Track> = emptyList(),
    val artists: List<ArtistProfile> = emptyList(),
    val albums: List<AlbumRecord> = emptyList(),
    val suggestionSongs: List<Track> = emptyList(),
    val suggestionArtists: List<String> = emptyList(),
    val isLoadingSuggestions: Boolean = false,
    val page: Int = 1,
    val hasMore: Boolean = false,
    val isSearching: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val diagnosticDetail: String? = null
)

data class TrubbleUiState(
    val homeFeed: HomeFeedState = HomeFeedState(),
    val tracks: List<Track> = emptyList(),
    val localTracks: List<Track> = emptyList(),
    val artists: List<ArtistProfile> = emptyList(),
    val albums: List<AlbumRecord> = emptyList(),
    val editorialPlaylists: List<PlaylistRecord> = emptyList(),
    val userPlaylists: List<PlaylistRecord> = emptyList(),
    val likedTrackIds: Set<String> = emptySet(),
    val followedArtistIds: Set<String> = emptySet(),
    val savedAlbumIds: Set<String> = emptySet(),
    val recentlyPlayed: List<Track> = emptyList(),
    val madeForYou: List<Track> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val downloads: Map<String, DownloadRecord> = emptyMap(),
    val downloadBytesUsed: Long = 0L,
    val userProfile: UserProfile = UserProfile(),
    val preferences: UserPreferences = UserPreferences(),
    val stats: ListeningStats = ListeningStats(),
    val isLoadingOnlineCatalogue: Boolean = false,
    val selectedHomeMood: String = "All",
    val moodTracksCache: Map<String, List<Track>> = emptyMap(),
    val loadingMood: String? = null,
    val isLoadingChart: Boolean = false,
    val isImportingSmartPlaylist: Boolean = false,
    val isOnline: Boolean = true
)

@OptIn(FlowPreview::class)
class TrubbleViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = TrubbleDatabase.getInstance(application).dao()
    private val prefsStore = TrubblePreferencesStore(application)
    private val catalogStore = LocalTrackCatalogStore(application)
    private val playbackStateStore = PlaybackStateStore(application)
    private val demoProvider = AuthorizedDemoCatalogueProvider()
    private val onlineMusicRepo = OnlineMusicRepository(application)
    private val downloadEngine = TrubbleDownloadEngine.getInstance(application)
    private val networkMonitor = NetworkMonitor(application)
    private val autoplayEngine = SmartAutoplayEngine(onlineMusicRepo)
    private var catalogSaveJob: kotlinx.coroutines.Job? = null
    private var autoplayPrefetchJob: kotlinx.coroutines.Job? = null
    private val sessionPlayedTrackIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val sessionPlayedKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    val ytMusicStatus: StateFlow<String> = InnerTubeClient.connectionStatus

    val playerController: TrubblePlayerController = TrubblePlayerController(
        context = application,
        onTrackStarted = { track -> handleTrackStarted(track) },
        onTrackCompleted = { track -> autoplayEngine.recordPositiveSignal(track, "complete") },
        onTrackSkipped = { track, playedMs ->
            if (playedMs in 1_000L..14_999L) {
                autoplayEngine.recordEarlySkip(track)
            }
        },
        onQueueEndedForAutoplay = { lastTrack -> handleAutoplayRadio(lastTrack) },
        onPersistPlaybackState = { snapshot ->
            viewModelScope.launch(Dispatchers.IO) {
                playbackStateStore.save(snapshot)
                TrubbleFirebase.syncLastPlayback(snapshot)
            }
        },
        onPlaybackStateBroadcast = { _, _, _, _ -> },
        onPlaybackNotice = { msg -> showMessage(msg) },
        onPrefetchNextTracks = { nextTracks ->
            viewModelScope.launch(Dispatchers.IO) {
                nextTracks.take(2).forEach { next ->
                    onlineMusicRepo.preResolveStream(next)
                }
            }
        },
        onResolveFullAudio = { track, failedUrl, forceRefresh, startTier, onPrimaryStreamReady, onBackupStreamsReady ->
            onlineMusicRepo.resolveFullLengthAudio(
                track = track,
                failedUrl = failedUrl,
                forceRefresh = forceRefresh,
                startTier = startTier,
                onPrimaryStreamReady = onPrimaryStreamReady,
                onBackupStreamsReady = onBackupStreamsReady
            )
        }
    )

    val playerState: StateFlow<PlayerUiState> = playerController.state
    val playbackPositionMs: StateFlow<Long> = playerController.positionMs

    val deviceSyncInfo: StateFlow<DeviceSyncInfo?> = TrubbleFirebase.deviceInfoFlow

    private val _isInitialUiReady = MutableStateFlow(false)
    val isInitialUiReady: StateFlow<Boolean> = _isInitialUiReady.asStateFlow()

    private val _isRefreshingHome = MutableStateFlow(false)
    val isRefreshingHome: StateFlow<Boolean> = _isRefreshingHome.asStateFlow()

    private val _isScanningLocalAudio = MutableStateFlow(false)
    val isScanningLocalAudio: StateFlow<Boolean> = _isScanningLocalAudio.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val debouncedSearchQuery: StateFlow<String> = _searchQuery
        .debounce(350L)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "")

    // STRICTLY ISOLATED Home Feed state — NEVER modified by Search tab queries
    private val _homeFeedBundle = MutableStateFlow(HomeFeedBundle())
    private val _isLoadingOnline = MutableStateFlow(true)
    private val _isLoadingMoreHome = MutableStateFlow(false)
    val isLoadingMoreHome: StateFlow<Boolean> = _isLoadingMoreHome.asStateFlow()
    private val _homeLoadMoreError = MutableStateFlow<String?>(null)
    val homeLoadMoreError: StateFlow<String?> = _homeLoadMoreError.asStateFlow()
    private val _homeContinuation = MutableStateFlow<String?>(null)
    private val _homeSeenTrackIds = java.util.Collections.synchronizedSet(LinkedHashSet<String>())
    private val _homeUsedCategories = java.util.Collections.synchronizedSet(LinkedHashSet<String>())
    private var homeRotationStep = 0
    private var homeAutoRetryUsed = false
    private var homeLoadMoreJob: kotlinx.coroutines.Job? = null
    // Saved Home LazyColumn scroll position so returning from song/album/banner pages preserves scroll
    var savedHomeScrollIndex: Int = 0
    var savedHomeScrollOffset: Int = 0

    // Banner destination caches (Trending Charts, Daily Mixes, New Releases)
    private val _dailyMixesTracks = MutableStateFlow<List<Track>>(emptyList())
    val dailyMixesTracks: StateFlow<List<Track>> = _dailyMixesTracks.asStateFlow()
    private val _chartsFullTracks = MutableStateFlow<List<Track>>(emptyList())
    val chartsFullTracks: StateFlow<List<Track>> = _chartsFullTracks.asStateFlow()
    private val _newReleasesFullTracks = MutableStateFlow<List<Track>>(emptyList())
    val newReleasesFullTracks: StateFlow<List<Track>> = _newReleasesFullTracks.asStateFlow()

    private val _selectedHomeMood = MutableStateFlow("All")
    private val _moodCache = MutableStateFlow<Map<String, List<Track>>>(emptyMap())
    private val _loadingMood = MutableStateFlow<String?>(null)
    private val _isLoadingChart = MutableStateFlow(false)
    private val _isImportingSmartPlaylist = MutableStateFlow(false)
    private val _localTracks = MutableStateFlow<List<Track>>(emptyList())

    // Hidden metadata cache ONLY for resolving Likes/Playlists/History/Player/Details
    private val _discoveredTracks = MutableStateFlow<Map<String, Track>>(emptyMap())
    private val _discoveredArtists = MutableStateFlow<Map<String, ArtistProfile>>(emptyMap())
    private val _discoveredAlbums = MutableStateFlow<Map<String, AlbumRecord>>(emptyMap())

    // STRICTLY ISOLATED Search state
    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _onlineSearch = MutableStateFlow(OnlineSearchBundle())
    val onlineSearch: StateFlow<OnlineSearchBundle> = _onlineSearch.asStateFlow()

    private val _isSearchingOnline = MutableStateFlow(false)
    val isSearchingOnline: StateFlow<Boolean> = _isSearchingOnline.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        TrubbleFirebase.initialize(application)
        restoreLocalPersistedState()
        refreshOnlineCatalogue()
        observePlayerPreferences()
        observeLiveSearchSuggestions()
        observeLiveOnlineSearch()
        registerDeviceAndSyncCloud(application)
        if (LocalAudioScanner.hasAudioPermission(application)) {
            scanLocalPhoneAudio(showToast = false)
        }
    }

    private fun registerDeviceAndSyncCloud(app: Application) {
        viewModelScope.launch {
            val info = TrubbleFirebase.initializeAndRegisterDevice(app)
            pullCloudUserData(info.deviceId)
        }
    }

    private suspend fun pullCloudUserData(deviceId: String) {
        val snap = TrubbleFirebase.fetchUserCloudData(deviceId) ?: return
        val cloudTracks = (snap.likedTracks + snap.recentlyPlayed + listOfNotNull(snap.lastPlayback?.currentTrack))
            .distinctBy { it.id }
        if (cloudTracks.isNotEmpty()) {
            registerDiscovered(cloudTracks)
        }
        val now = System.currentTimeMillis()
        snap.likedTracks.forEach { tr ->
            dao.likeTrack(LikedTrackEntity(tr.id, now))
        }
        snap.playlists.forEach { pl ->
            dao.upsertPlaylist(
                PlaylistEntity(
                    id = pl.id,
                    title = pl.title,
                    description = pl.description,
                    ownerName = pl.ownerName.ifBlank { "You" },
                    isPublic = pl.isPublic,
                    artworkUri = pl.artworkUri,
                    createdAt = pl.updatedAt,
                    updatedAt = pl.updatedAt
                )
            )
            if (pl.trackIds.isNotEmpty()) {
                dao.upsertPlaylistTracks(
                    pl.trackIds.mapIndexed { idx, tid -> PlaylistTrackEntity(pl.id, tid, idx, now) }
                )
            }
        }
        snap.lastPlayback?.let { saved ->
            if (playerState.value.currentTrack == null) {
                playerController.restoreSavedPlaybackState(saved)
            }
        }
        snap.musicRemindersEnabled?.let { prefsStore.setMusicRemindersEnabled(it) }
        snap.autoplayEnabled?.let { prefsStore.setAutoplay(it) }
        snap.crossfadeSeconds?.let { prefsStore.setCrossfade(it) }
    }

    fun scanLocalPhoneAudio(showToast: Boolean = false) {
        val app = getApplication<Application>()
        if (!LocalAudioScanner.hasAudioPermission(app)) return
        viewModelScope.launch {
            _isScanningLocalAudio.value = true
            val scanned = LocalAudioScanner.scanDeviceAudio(app)
            _localTracks.update { existing ->
                val manualSaf = existing.filterNot { it.id.startsWith("local_ms_") }
                (scanned + manualSaf).distinctBy { it.id }
            }
            if (scanned.isNotEmpty()) {
                registerDiscovered(scanned)
            }
            _isScanningLocalAudio.value = false
            if (showToast) {
                showMessage(
                    if (scanned.isNotEmpty()) "Found ${scanned.size} audio file${if (scanned.size == 1) "" else "s"} on your phone"
                    else "No audio files (15s+) found on device"
                )
            }
        }
    }

    fun triggerWelcomeNotificationIfReady() {
        TrubbleReminderNotifications.triggerWelcomeNotificationIfNeeded(getApplication())
    }

    fun sendTestReminderNotification() {
        val ok = TrubbleReminderNotifications.showNextReminder(getApplication())
        showMessage(
            if (ok) "Reminder notification sent!"
            else "Enable notification permission in Android settings first"
        )
    }

    private fun restoreLocalPersistedState() {
        viewModelScope.launch {
            val restoredCatalog = catalogStore.load()
            if (restoredCatalog.discoveredTracks.isNotEmpty()) {
                _discoveredTracks.update { current ->
                    val merged = restoredCatalog.discoveredTracks.associateBy { it.id }.toMutableMap()
                    merged.putAll(current)
                    merged
                }
            }
            if (restoredCatalog.localTracks.isNotEmpty()) {
                _localTracks.update { current ->
                    (current + restoredCatalog.localTracks).distinctBy { it.id }
                }
            }
            if (restoredCatalog.artists.isNotEmpty()) {
                _discoveredArtists.update { current ->
                    val merged = restoredCatalog.artists.associateBy { it.id }.toMutableMap()
                    merged.putAll(current)
                    merged
                }
            }
            if (restoredCatalog.albums.isNotEmpty()) {
                _discoveredAlbums.update { current ->
                    val merged = restoredCatalog.albums.associateBy { it.id }.toMutableMap()
                    merged.putAll(current)
                    merged
                }
            }

            val savedPlayback = playbackStateStore.load()
            if (savedPlayback != null) {
                registerDiscovered(listOf(savedPlayback.currentTrack) + savedPlayback.queue, scheduleSave = false)
                playerController.restoreSavedPlaybackState(savedPlayback)
            }
            _isInitialUiReady.value = true
        }
    }

    fun persistPlaybackStateNow() {
        val snapshot = playerController.buildPlaybackSnapshot() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            playbackStateStore.save(snapshot)
        }
    }

    private fun scheduleCatalogPersist() {
        catalogSaveJob?.cancel()
        catalogSaveJob = viewModelScope.launch(Dispatchers.IO) {
            kotlinx.coroutines.delay(400L)
            catalogStore.save(
                discoveredTracks = _discoveredTracks.value.values.toList(),
                localTracks = _localTracks.value,
                artists = _discoveredArtists.value.values.toList(),
                albums = _discoveredAlbums.value.values.toList()
            )
        }
    }

    fun retryConnectivity() {
        networkMonitor.refresh()
        if (networkMonitor.isOnline.value) {
            refreshOnlineCatalogue()
            if (_searchQuery.value.trim().length >= 2) {
                retrySearch()
            }
            showMessage("Back online · Refreshing music...")
        } else {
            showMessage("Still offline · Downloads & Local Music still work")
        }
    }

    fun refreshOnlineCatalogue(isPullToRefresh: Boolean = false) {
        homeLoadMoreJob?.cancel()
        viewModelScope.launch {
            if (isPullToRefresh) {
                _isRefreshingHome.value = true
                savedHomeScrollIndex = 0
                savedHomeScrollOffset = 0
            } else {
                _isLoadingOnline.value = true
            }
            homeRotationStep = 0
            homeAutoRetryUsed = false
            _homeLoadMoreError.value = null
            _homeSeenTrackIds.clear()
            _homeUsedCategories.clear()
            val feed = onlineMusicRepo.fetchHomeFeed(shuffleSeed = System.currentTimeMillis())
            feed.allHomeTracks.forEach { _homeSeenTrackIds.add(it.id) }
            _homeContinuation.value = feed.homeContinuation
            _homeFeedBundle.value = feed
            if (feed.allHomeTracks.isNotEmpty()) {
                registerDiscovered(feed.allHomeTracks)
                registerDiscoveredMeta(feed.artists, feed.albums)
                requestMissingDurations(feed.trendingNow + feed.newReleases + feed.songMixes)
            }
            _isLoadingOnline.value = false
            _isRefreshingHome.value = false
            _isInitialUiReady.value = true
        }
    }

    private val requestedDurationVideoIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    private fun extractYtVideoId(track: Track): String? =
        track.providerTrackId.trim().takeIf { it.length == 11 }
            ?: track.id.removePrefix("ytm_").removePrefix("yt_").trim().takeIf { it.length == 11 }

    fun requestMissingDurations(tracks: List<Track>) {
        val pending = tracks.asSequence()
            .filter { it.durationMs <= 0L && it.providerId == "ytmusic" }
            .mapNotNull { tr ->
                val vid = extractYtVideoId(tr) ?: return@mapNotNull null
                if (onlineMusicRepo.getCachedDurationMs(vid) != null) {
                    tr to vid
                } else if (requestedDurationVideoIds.add(vid)) {
                    tr to vid
                } else {
                    null
                }
            }
            .distinctBy { it.second }
            .take(16)
            .toList()
        if (pending.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            val resolved = java.util.concurrent.ConcurrentHashMap<String, Long>()
            for ((tr, vid) in pending) {
                val ms = onlineMusicRepo.getCachedDurationMs(vid)
                    ?: onlineMusicRepo.fetchTrackDurationMs(tr)
                if (ms != null && ms > 0L) {
                    resolved[vid] = ms
                }
            }
            if (resolved.isNotEmpty()) {
                applyResolvedDurations(resolved)
            }
        }
    }

    private fun applyResolvedDurations(byVideoId: Map<String, Long>) {
        fun patchList(list: List<Track>): List<Track> = list.map { tr ->
            if (tr.durationMs > 0L) tr
            else {
                val vid = extractYtVideoId(tr)
                val dur = vid?.let { byVideoId[it] }
                if (dur != null && dur > 0L) tr.copy(durationMs = dur) else tr
            }
        }

        _discoveredTracks.update { map ->
            val next = map.toMutableMap()
            var changed = false
            for ((id, tr) in map) {
                if (tr.durationMs <= 0L) {
                    val vid = extractYtVideoId(tr)
                    val dur = vid?.let { byVideoId[it] }
                    if (dur != null && dur > 0L) {
                        next[id] = tr.copy(durationMs = dur)
                        changed = true
                    }
                }
            }
            if (changed) next else map
        }

        val cur = _homeFeedBundle.value
        _homeFeedBundle.value = cur.copy(
            featuredTrack = cur.featuredTrack?.let { ft ->
                if (ft.durationMs > 0L) ft
                else extractYtVideoId(ft)?.let { byVideoId[it] }?.let { ft.copy(durationMs = it) } ?: ft
            },
            newReleases = patchList(cur.newReleases),
            trendingNow = patchList(cur.trendingNow),
            songMixes = patchList(cur.songMixes),
            indiasBiggestHits = patchList(cur.indiasBiggestHits),
            punjabiHits = patchList(cur.punjabiHits),
            globalHits = patchList(cur.globalHits),
            lateNightVibes = patchList(cur.lateNightVibes),
            workoutHits = patchList(cur.workoutHits),
            lofiChill = patchList(cur.lofiChill),
            heroChartTracks = cur.heroChartTracks.mapValues { (_, list) -> patchList(list) },
            extraShelves = cur.extraShelves.map { shelf -> shelf.copy(tracks = patchList(shelf.tracks)) }
        )
    }

    /**
     * Infinite Home Feed loader: fetches InnerTube continuation first, then seamlessly rotates
     * across mood chip refreshes, charts, new releases, moods & genres, and radio queues.
     * Deduplicates across everything already shown and caps extra shelves at ~300 total tracks.
     */
    fun loadMoreHomeFeed(manualRetry: Boolean = false) {
        if (_isLoadingMoreHome.value || _isLoadingOnline.value || _selectedHomeMood.value != "All") return
        if (manualRetry) {
            homeAutoRetryUsed = false
        }
        _homeLoadMoreError.value = null
        homeLoadMoreJob = viewModelScope.launch {
            _isLoadingMoreHome.value = true
            try {
                val currentBundle = _homeFeedBundle.value
                val cont = _homeContinuation.value
                val page = if (!cont.isNullOrBlank()) {
                    onlineMusicRepo.fetchHomeContinuationPage(cont)
                } else {
                    val recentSeed = uiState.value.recentlyPlayed.firstOrNull()
                        ?: uiState.value.tracks.firstOrNull { it.id in uiState.value.likedTrackIds }
                        ?: currentBundle.featuredTrack
                    val step = homeRotationStep++
                    onlineMusicRepo.fetchNextRotationShelves(
                        step = step,
                        moodChips = currentBundle.moodChips,
                        recentSeedTrack = recentSeed,
                        usedCategories = _homeUsedCategories.toSet()
                    )
                }

                // Deduplicate against already shown tracks across all shelves
                val freshShelves = page.shelves.mapNotNull { shelf ->
                    val unique = shelf.tracks.filter { tr ->
                        tr.providerTrackId.isNotBlank() && _homeSeenTrackIds.add(tr.id)
                    }
                    if (unique.isEmpty()) null else shelf.copy(tracks = unique)
                }

                if (freshShelves.isEmpty() && !page.errorMessage.isNullOrBlank()) {
                    if (!homeAutoRetryUsed) {
                        homeAutoRetryUsed = true
                        _homeContinuation.value = null
                        _isLoadingMoreHome.value = false
                        loadMoreHomeFeed(manualRetry = false)
                        return@launch
                    }
                    _homeLoadMoreError.value = page.errorMessage
                } else {
                    homeAutoRetryUsed = false
                    _homeContinuation.value = page.nextContinuation
                    if (freshShelves.isNotEmpty()) {
                        val allNewTracks = freshShelves.flatMap { it.tracks }
                        registerDiscovered(allNewTracks)
                        _homeFeedBundle.update { bundle ->
                            val combined = (bundle.extraShelves + freshShelves).toMutableList()
                            // Memory cap: keep at most ~300 tracks across home shelves (drop oldest extra shelves first)
                            val baseTrackCount = (bundle.trendingNow.size + bundle.newReleases.size + bundle.indiasBiggestHits.size)
                            var extraCount = combined.sumOf { it.tracks.size }
                            while (baseTrackCount + extraCount > 300 && combined.size > 4) {
                                val removed = combined.removeAt(0)
                                extraCount -= removed.tracks.size
                            }
                            bundle.copy(extraShelves = combined)
                        }
                    } else if (cont != null) {
                        // Continuation returned only duplicates -> clear token so next scroll rotates cleanly
                        _homeContinuation.value = null
                    }
                }
            } finally {
                _isLoadingMoreHome.value = false
            }
        }
    }

    fun prepareBannerDestination(sectionKey: String) {
        viewModelScope.launch {
            when (sectionKey) {
                "trending" -> {
                    val fresh = onlineMusicRepo.fetchTrendingChartsTracks()
                    if (fresh.isNotEmpty()) {
                        registerDiscovered(fresh)
                        _chartsFullTracks.value = fresh
                    }
                }
                "new_releases" -> {
                    val fresh = onlineMusicRepo.fetchNewReleasesTracks()
                    if (fresh.isNotEmpty()) {
                        registerDiscovered(fresh)
                        _newReleasesFullTracks.value = fresh
                    }
                }
                "daily_mixes" -> {
                    val seeds = (uiState.value.recentlyPlayed + uiState.value.tracks.filter {
                        it.id in uiState.value.likedTrackIds
                    }).distinctBy { it.id }
                    val fresh = onlineMusicRepo.fetchDailyMixesTracks(seeds)
                    if (fresh.isNotEmpty()) {
                        registerDiscovered(fresh)
                        _dailyMixesTracks.value = fresh
                    }
                }
            }
        }
    }

    fun selectHomeMood(chip: String) {
        _selectedHomeMood.value = chip
        if (chip == "All") return
        if (_moodCache.value.containsKey(chip)) return
        viewModelScope.launch {
            _loadingMood.value = chip
            val fetched = onlineMusicRepo.fetchTracksForMoodChip(chip)
            if (fetched.isNotEmpty()) {
                registerDiscovered(fetched)
                _moodCache.update { it + (chip to fetched) }
            }
            _loadingMood.value = null
        }
    }

    fun playHeroChart(chart: HeroChartCard) {
        val preloaded = _homeFeedBundle.value.heroChartTracks[chart.id].orEmpty()
        if (preloaded.isNotEmpty()) {
            playerController.playQueue(
                tracks = preloaded,
                startIndex = 0,
                shuffle = false,
                playingFrom = chart.title
            )
            return
        }
        viewModelScope.launch {
            _isLoadingChart.value = true
            val fetched = onlineMusicRepo.fetchTracksForChart(chart.query, chart.title)
            _isLoadingChart.value = false
            if (fetched.isNotEmpty()) {
                registerDiscovered(fetched)
                _homeFeedBundle.update { current ->
                    current.copy(heroChartTracks = current.heroChartTracks + (chart.id to fetched))
                }
                playerController.playQueue(
                    tracks = fetched,
                    startIndex = 0,
                    shuffle = false,
                    playingFrom = chart.title
                )
            } else {
                val fallback = uiState.value.homeFeed.trendingNow
                if (fallback.isNotEmpty()) {
                    playerController.playQueue(fallback, 0, shuffle = true, playingFrom = chart.title)
                } else {
                    showMessage("Unable to load ${chart.title} right now.")
                }
            }
        }
    }

    fun loadArtistTopTracks(artistId: String) {
        val artist = uiState.value.artists.firstOrNull { it.id == artistId } ?: return
        val existingCount = uiState.value.tracks.count {
            it.artistId == artistId || it.artistName.contains(artist.name, ignoreCase = true)
        }
        if (existingCount >= 12) return
        viewModelScope.launch {
            val fetched = onlineMusicRepo.fetchArtistTopTracks(artist.name, artistId = artist.id, limit = 22)
            if (fetched.isNotEmpty()) {
                val tagged = fetched.map { t ->
                    if (t.artistName.contains(artist.name, ignoreCase = true)) {
                        t.copy(artistId = artistId)
                    } else t
                }
                registerDiscovered(tagged)
            }
        }
    }

    fun startRadioFromTrack(seed: Track) {
        viewModelScope.launch {
            showMessage("Starting Radio from \"${seed.title}\"")
            val related = onlineMusicRepo.fetchRelatedRadioTracks(seed, limit = 20)
            val radioPool = (listOf(seed) + related + uiState.value.tracks.filter {
                it.genre.equals(seed.genre, ignoreCase = true) || it.mood == seed.mood
            }).distinctBy { it.id }.take(24)
            registerDiscovered(radioPool)
            playerController.playQueue(
                tracks = radioPool,
                startIndex = 0,
                shuffle = false,
                playingFrom = "Radio · ${seed.title}"
            )
        }
    }

    private fun normalizedSessionKey(track: Track): String =
        "${track.title.lowercase().trim()}|${track.artistName.lowercase().trim()}"

    private fun handleAutoplayRadio(lastTrack: Track) {
        if (!uiState.value.preferences.autoplayEnabled) return
        TrubblePlayerController.persistentPlaybackScope.launch {
            playerController.setAutoplayLoading(true)
            val st = playerState.value
            val liked = uiState.value.tracks.filter { it.id in uiState.value.likedTrackIds }
            val nextCandidates = autoplayEngine.fetchNextAutoplayBatch(
                currentSeed = lastTrack,
                variety = uiState.value.preferences.autoplayVariety,
                activeQueue = st.queue,
                likedTracks = liked,
                recentlyPlayed = uiState.value.recentlyPlayed,
                fallbackPool = uiState.value.homeFeed.trendingNow,
                desiredCount = 12
            )
            playerController.setAutoplayLoading(false)
            if (nextCandidates.isNotEmpty()) {
                registerDiscovered(nextCandidates)
                playerController.playQueue(
                    tracks = nextCandidates,
                    startIndex = 0,
                    shuffle = false,
                    playingFrom = "Autoplay · ${lastTrack.artistName}",
                    initialAutoplayIds = nextCandidates.map { it.id }.toSet()
                )
                nextCandidates.take(2).forEach { next ->
                    TrubblePlayerController.persistentPlaybackScope.launch(Dispatchers.IO) {
                        onlineMusicRepo.preResolveStream(next)
                    }
                }
            }
        }
    }

    private fun prefetchSmartAutoplayQueue(seed: Track) {
        if (!uiState.value.preferences.autoplayEnabled || seed.isLocalFile) return
        if (autoplayPrefetchJob?.isActive == true) return
        autoplayPrefetchJob = viewModelScope.launch {
            playerController.setAutoplayLoading(true)
            try {
                val st = playerState.value
                val liked = uiState.value.tracks.filter { it.id in uiState.value.likedTrackIds }
                val freshTracks = autoplayEngine.fetchNextAutoplayBatch(
                    currentSeed = seed,
                    variety = uiState.value.preferences.autoplayVariety,
                    activeQueue = st.queue,
                    likedTracks = liked,
                    recentlyPlayed = uiState.value.recentlyPlayed,
                    fallbackPool = uiState.value.homeFeed.trendingNow,
                    desiredCount = 12
                )
                if (freshTracks.isNotEmpty() && uiState.value.preferences.autoplayEnabled) {
                    registerDiscovered(freshTracks)
                    playerController.appendAutoplayTracks(freshTracks)
                    val after = playerState.value
                    after.queue.drop(after.currentIndex + 1).take(2).forEach { next ->
                        launch(Dispatchers.IO) { onlineMusicRepo.preResolveStream(next) }
                    }
                }
            } finally {
                playerController.setAutoplayLoading(false)
            }
        }
    }

    private fun handleTrackStarted(track: Track) {
        sessionPlayedTrackIds.add(track.id)
        sessionPlayedKeys.add(normalizedSessionKey(track))
        autoplayEngine.recordTrackPlayed(track)
        recordTrackPlay(track)
        if (!uiState.value.preferences.privateSession) {
            TrubbleReminderNotifications.saveLastPlayedTrack(
                context = getApplication(),
                title = track.title,
                artist = track.artistName
            )
        }
        // Keep stored speed/slowed-reverb UI prefs synced with the strict 1.0x default on every new track
        val currentPrefs = uiState.value.preferences
        if (currentPrefs.playbackSpeed != 1.0f || currentPrefs.playbackPitch != 1.0f || currentPrefs.slowedReverbEnabled) {
            viewModelScope.launch {
                prefsStore.setAudioFx(slowedReverb = false, speed = 1.0f, pitch = 1.0f)
            }
        }
        // Keep queue filled: whenever 3 songs or fewer remain, fetch next radio autoplay batch in background
        val st = playerState.value
        val remainingAfterCurrent = (st.queue.size - 1 - st.currentIndex).coerceAtLeast(0)
        if (currentPrefs.autoplayEnabled && !track.isLocalFile && remainingAfterCurrent <= 3) {
            prefetchSmartAutoplayQueue(track)
        }
        if (uiState.value.preferences.autoFetchLyrics && !track.isLocalFile) {
            if (track.lyrics.isNotEmpty()) {
                val synced = track.lyrics.any { it.timestampMs >= 0L } && track.lyricsSource.contains("Synced", ignoreCase = true)
                playerController.updateCurrentTrackLyrics(track.id, track.lyrics, synced, track.lyricsSource)
            } else {
                fetchLyricsForTrack(track, forceRefresh = false)
            }
        }
    }

    private fun fetchLyricsForTrack(track: Track, forceRefresh: Boolean) {
        viewModelScope.launch {
            playerController.setLyricsLoadingState(loading = true, error = null)
            val result = onlineMusicRepo.fetchSyncedLyrics(
                trackName = track.title,
                artistName = track.artistName,
                forceRefresh = forceRefresh
            )
            if (playerState.value.currentTrack?.id == track.id) {
                playerController.updateCurrentTrackLyrics(
                    trackId = track.id,
                    lines = result.lines,
                    isSynced = result.isSynced,
                    sourceLabel = result.sourceLabel
                )
            }
            if (result.lines.isNotEmpty()) {
                _discoveredTracks.update { map ->
                    val existing = map[track.id] ?: track
                    map + (track.id to existing.copy(lyrics = result.lines, lyricsSource = result.sourceLabel))
                }
            } else if (forceRefresh) {
                showMessage("Lyrics not available for this track")
            }
        }
    }

    fun refreshLyricsForCurrentTrack() {
        val current = playerState.value.currentTrack ?: return
        fetchLyricsForTrack(current, forceRefresh = true)
    }

    private fun registerDiscovered(items: List<Track>, scheduleSave: Boolean = true) {
        if (items.isEmpty()) return
        _discoveredTracks.update { current ->
            val next = current.toMutableMap()
            items.forEach { t -> next[t.id] = t }
            next
        }
        if (scheduleSave) {
            scheduleCatalogPersist()
        }
    }

    private fun registerDiscoveredMeta(artists: List<ArtistProfile>, albums: List<AlbumRecord>) {
        if (artists.isNotEmpty()) {
            _discoveredArtists.update { current ->
                val next = current.toMutableMap()
                artists.forEach { a -> next[a.id] = a }
                next
            }
        }
        if (albums.isNotEmpty()) {
            _discoveredAlbums.update { current ->
                val next = current.toMutableMap()
                albums.forEach { a -> next[a.id] = a }
                next
            }
        }
        if (artists.isNotEmpty() || albums.isNotEmpty()) {
            scheduleCatalogPersist()
        }
    }

    private fun observeLiveSearchSuggestions() {
        viewModelScope.launch {
            debouncedSearchQuery.collect { raw ->
                val clean = raw.trim()
                if (clean.length < 2) {
                    _searchState.update {
                        it.copy(
                            suggestionSongs = emptyList(),
                            suggestionArtists = emptyList(),
                            isLoadingSuggestions = false
                        )
                    }
                    return@collect
                }
                _searchState.update { it.copy(isLoadingSuggestions = true) }
                val bundle = onlineMusicRepo.fetchSearchSuggestions(clean)
                if (_searchQuery.value.trim() != clean) return@collect
                if (bundle.songs.isNotEmpty()) {
                    registerDiscovered(bundle.songs)
                }
                _searchState.update {
                    it.copy(
                        suggestionSongs = bundle.songs,
                        suggestionArtists = bundle.artists,
                        isLoadingSuggestions = false
                    )
                }
            }
        }
    }

    private fun observeLiveOnlineSearch() {
        viewModelScope.launch {
            debouncedSearchQuery.collect { raw ->
                performLiveSearch(raw.trim())
            }
        }
    }

    fun retrySearch() {
        val clean = _searchQuery.value.trim()
        if (clean.length < 2) return
        viewModelScope.launch {
            performLiveSearch(clean)
        }
    }

    private suspend fun performLiveSearch(clean: String) {
        if (clean.length < 2) {
            val empty = OnlineSearchBundle()
            _onlineSearch.value = empty
            _isSearchingOnline.value = false
            _searchState.update {
                it.copy(
                    debouncedQuery = clean,
                    songs = emptyList(),
                    artists = emptyList(),
                    albums = emptyList(),
                    suggestionSongs = emptyList(),
                    suggestionArtists = emptyList(),
                    isLoadingSuggestions = false,
                    page = 1,
                    hasMore = false,
                    isSearching = false,
                    isLoadingMore = false,
                    errorMessage = null,
                    diagnosticDetail = null
                )
            }
            return
        }
        _isSearchingOnline.value = true
        _searchState.update {
            it.copy(
                debouncedQuery = clean,
                isSearching = true,
                isLoadingMore = false,
                page = 1,
                errorMessage = null,
                diagnosticDetail = null
            )
        }
        val bundle = onlineMusicRepo.searchCatalog(query = clean, page = 1, limit = 25)
        if (_searchQuery.value.trim() != clean) return
        registerDiscovered(bundle.songs)
        registerDiscoveredMeta(bundle.artists, bundle.albums)
        _onlineSearch.value = bundle
        _isSearchingOnline.value = false
        _searchState.update {
            it.copy(
                debouncedQuery = clean,
                songs = bundle.songs,
                artists = bundle.artists,
                albums = bundle.albums,
                page = 1,
                hasMore = bundle.hasMore,
                isSearching = false,
                isLoadingMore = false,
                errorMessage = bundle.errorMessage,
                diagnosticDetail = bundle.diagnosticDetail
            )
        }
    }

    fun loadMoreSearchResults() {
        val current = _searchState.value
        val clean = current.debouncedQuery.trim()
        if (clean.length < 2 || current.isSearching || current.isLoadingMore || !current.hasMore) return

        val nextPage = current.page + 1
        viewModelScope.launch {
            _searchState.update { it.copy(isLoadingMore = true) }
            val nextBundle = onlineMusicRepo.searchCatalog(query = clean, page = nextPage, limit = 25)
            if (nextBundle.songs.isNotEmpty()) {
                registerDiscovered(nextBundle.songs)
                registerDiscoveredMeta(nextBundle.artists, nextBundle.albums)
            }
            _searchState.update { st ->
                if (st.debouncedQuery.trim() != clean) return@update st
                val mergedSongs = (st.songs + nextBundle.songs).distinctBy { it.providerTrackId }
                val mergedArtists = (st.artists + nextBundle.artists).distinctBy { it.name.lowercase() }
                val mergedAlbums = (st.albums + nextBundle.albums).distinctBy { it.id }
                val addedNew = mergedSongs.size > st.songs.size
                st.copy(
                    songs = mergedSongs,
                    artists = mergedArtists,
                    albums = mergedAlbums,
                    page = nextPage,
                    hasMore = nextBundle.hasMore && addedNew,
                    isLoadingMore = false
                )
            }
            _onlineSearch.update { prev ->
                val mergedSongs = (prev.songs + nextBundle.songs).distinctBy { it.providerTrackId }
                prev.copy(
                    songs = mergedSongs,
                    page = nextPage,
                    hasMore = nextBundle.hasMore
                )
            }
        }
    }

    private fun observePlayerPreferences() {
        viewModelScope.launch {
            prefsStore.preferencesFlow.collect { prefs ->
                playerController.setCrossfadeSeconds(prefs.crossfadeSeconds)
                playerController.setAutomixEnabled(prefs.automixEnabled)
                playerController.setGaplessPlayback(prefs.gaplessPlayback)
                playerController.setAutoplayRadio(prefs.autoplayEnabled)
                playerController.applyNormalizationAndMono(
                    normalizationEnabled = prefs.audioNormalizationEnabled,
                    normalizationLevel = prefs.normalizationLevel,
                    monoEnabled = prefs.monoAudioEnabled
                )
                // NEVER push stored playbackSpeed or slowedReverb on preference emissions —
                // speed always starts strictly at 1.0x per song and changes only on explicit tap!
                playerController.applySpatialAndBassFx(
                    reverbMix = prefs.reverbMix,
                    bassBoost = prefs.bassBoostLevel,
                    virtualizer = prefs.virtualizerLevel
                )
                playerController.applyEqualizerSettings(
                    eqEnabled = prefs.eqEnabled,
                    preset = prefs.equalizerPreset,
                    customBands = prefs.customEqBands,
                    bassBoost = prefs.bassBoostLevel,
                    virtualizer = prefs.virtualizerLevel
                )
                MusicReminderScheduler.syncSchedule(
                    context = getApplication(),
                    enabled = prefs.musicRemindersEnabled
                )
                downloadEngine.setAlsoSaveToMusicFolder(prefs.alsoSaveToMusicFolder)
                TrubbleFirebase.syncSettings(prefs)
            }
        }
        viewModelScope.launch {
            dao.observeDownloads().collect { entities ->
                val map = entities
                    .filter { it.status == DownloadStatus.COMPLETED.name && it.localPath.isNotBlank() }
                    .associate { it.trackId to it.localPath }
                playerController.updateOfflinePaths(map)
            }
        }
        viewModelScope.launch {
            playerState.collect { st ->
                val tr = st.currentTrack ?: return@collect
                val realDur = st.durationMs
                if (realDur > 0L && tr.providerId == "ytmusic") {
                    val vid = extractYtVideoId(tr)
                    if (vid != null && onlineMusicRepo.getCachedDurationMs(vid) == null) {
                        onlineMusicRepo.cacheDurationMs(vid, realDur)
                        applyResolvedDurations(mapOf(vid to realDur))
                    }
                }
            }
        }
    }

    private val libraryFlow = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistTracks(),
        dao.observeLikedTracks(),
        dao.observeFollowedArtists(),
        dao.observeSavedAlbums()
    ) { playlists, playlistTracks, likes, follows, saves ->
        val tracksByPlaylist = playlistTracks.groupBy { it.playlistId }
        val userPlaylists = playlists.map { p ->
            PlaylistRecord(
                id = p.id,
                title = p.title,
                description = p.description,
                ownerName = p.ownerName,
                isPublic = p.isPublic,
                isEditorial = false,
                artworkUri = p.artworkUri,
                trackIds = tracksByPlaylist[p.id]?.sortedBy { it.position }?.map { it.trackId }.orEmpty(),
                updatedAt = p.updatedAt
            )
        }
        LibraryData(
            playlists = userPlaylists,
            likedIds = likes.map { it.trackId }.toSet(),
            followedIds = follows.map { it.artistId }.toSet(),
            savedAlbumIds = saves.map { it.albumId }.toSet()
        )
    }

    private val activityFlow = combine(
        dao.observeListeningHistory(),
        dao.observeSearchHistory(),
        dao.observeDownloads(),
        prefsStore.preferencesFlow
    ) { history, searches, downloads, prefs ->
        ActivityData(
            history = history,
            searchQueries = searches.map { it.query },
            downloads = downloads.associate { d ->
                val status = enumValues<DownloadStatus>().firstOrNull { it.name == d.status }
                    ?: DownloadStatus.NOT_DOWNLOADED
                d.trackId to DownloadRecord(
                    trackId = d.trackId,
                    localPath = d.localPath,
                    status = status,
                    progress = d.progress,
                    bytesSize = d.bytesSize,
                    totalBytes = d.totalBytes,
                    errorMessage = d.errorMessage,
                    speedBytesPerSec = d.speedBytesPerSec,
                    videoId = d.videoId,
                    title = d.title,
                    artistName = d.artistName,
                    albumTitle = d.albumTitle,
                    artworkUrl = d.artworkUrl,
                    durationMs = d.durationMs,
                    ext = d.ext,
                    mimeType = d.mimeType,
                    dateAdded = d.dateAdded,
                    updatedAt = d.updatedAt
                )
            },
            preferences = prefs
        )
    }

    private val dynamicUiFlow = combine(
        _selectedHomeMood,
        _moodCache,
        _loadingMood,
        _localTracks,
        _discoveredTracks
    ) { selectedMood, moodCache, loadingMood, localTracks, discovered ->
        DynamicUiData(selectedMood, moodCache, loadingMood, localTracks, discovered)
    }

    private val loadingFlagsFlow = combine(
        _isLoadingOnline,
        _isLoadingChart,
        _isImportingSmartPlaylist,
        networkMonitor.isOnline
    ) { loadingOnline, loadingChart, importing, isOnline ->
        LoadingAndNetworkFlags(loadingOnline, loadingChart, importing, isOnline)
    }

    val uiState: StateFlow<TrubbleUiState> = combine(
        libraryFlow,
        activityFlow,
        dynamicUiFlow,
        _homeFeedBundle,
        loadingFlagsFlow
    ) { lib, act, dyn, homeBundle, flags ->
        val allowExplicit = act.preferences.allowExplicitContent
        fun List<Track>.filterExplicit(): List<Track> =
            if (allowExplicit) this else filter { !it.isExplicit }

        val isolatedHomeFeed = HomeFeedState(
            featuredTrack = homeBundle.featuredTrack?.takeIf { allowExplicit || !it.isExplicit },
            heroChartTracks = homeBundle.heroChartTracks.mapValues { (_, list) -> list.filterExplicit() },
            newReleases = homeBundle.newReleases.filterExplicit(),
            trendingNow = homeBundle.trendingNow.filterExplicit(),
            songMixes = homeBundle.songMixes.filterExplicit(),
            indiasBiggestHits = homeBundle.indiasBiggestHits.filterExplicit(),
            punjabiHits = homeBundle.punjabiHits.filterExplicit(),
            globalHits = homeBundle.globalHits.filterExplicit(),
            lateNightVibes = homeBundle.lateNightVibes.filterExplicit(),
            workoutHits = homeBundle.workoutHits.filterExplicit(),
            lofiChill = homeBundle.lofiChill.filterExplicit(),
            extraShelves = homeBundle.extraShelves.mapNotNull { shelf ->
                val filtered = shelf.tracks.filterExplicit()
                if (filtered.isEmpty()) null else shelf.copy(tracks = filtered)
            },
            isLoading = flags.isLoadingOnline,
            isLoadingMore = _isLoadingMoreHome.value,
            loadMoreError = _homeLoadMoreError.value,
            errorMessage = homeBundle.errorMessage,
            diagnosticDetail = homeBundle.diagnosticDetail
        )

        val homeTracksRaw = homeBundle.allHomeTracks
        val lookupTracksRaw = (homeTracksRaw + dyn.moodCache.values.flatten() + dyn.discovered.values)
            .distinctBy { it.id }
        val allTracks = (if (lookupTracksRaw.isNotEmpty()) lookupTracksRaw else demoProvider.fetchTracks(0, 12).tracks)
            .filterExplicit()

        val allArtists = (homeBundle.artists + _discoveredArtists.value.values)
            .ifEmpty { demoProvider.fetchArtists() }
            .distinctBy { it.name.lowercase() }
        val allAlbums = (homeBundle.albums + _discoveredAlbums.value.values)
            .ifEmpty { demoProvider.fetchAlbums() }
            .distinctBy { it.id }

        val dynamicEditorialPlaylists = buildList {
            if (homeBundle.indiasBiggestHits.isNotEmpty() || homeBundle.trendingNow.isNotEmpty()) {
                val indiaList = homeBundle.indiasBiggestHits.ifEmpty { homeBundle.trendingNow }.take(12)
                if (indiaList.isNotEmpty()) {
                    add(
                        PlaylistRecord(
                            id = "ed_top_india",
                            title = "Top 50 India",
                            description = "Arijit Singh, Pritam & chart-topping hits.",
                            ownerName = "Made For You",
                            isPublic = true,
                            isEditorial = true,
                            artworkUri = indiaList.first().artworkUrl,
                            artworkRes = R.drawable.img_trubble_studio_acoustic,
                            trackIds = indiaList.map { it.id }
                        )
                    )
                }
                val punjabiList = homeBundle.punjabiHits.take(12)
                if (punjabiList.isNotEmpty()) {
                    add(
                        PlaylistRecord(
                            id = "ed_punjabi_pulse",
                            title = "Punjabi Hits",
                            description = "Diljit Dosanjh, Karan Aujla, AP Dhillon & Shubh.",
                            ownerName = "Made For You",
                            isPublic = true,
                            isEditorial = true,
                            artworkUri = punjabiList.first().artworkUrl,
                            artworkRes = R.drawable.img_trubble_editorial_vinyl,
                            trackIds = punjabiList.map { it.id }
                        )
                    )
                }
                val globalList = homeBundle.globalHits.take(12)
                if (globalList.isNotEmpty()) {
                    add(
                        PlaylistRecord(
                            id = "ed_global_viral",
                            title = "Global Viral",
                            description = "The Weeknd, Billie Eilish, Sabrina Carpenter & more.",
                            ownerName = "Made For You",
                            isPublic = true,
                            isEditorial = true,
                            artworkUri = globalList.first().artworkUrl,
                            artworkRes = R.drawable.img_trubble_editorial_vinyl,
                            trackIds = globalList.map { it.id }
                        )
                    )
                }
                val lofiList = homeBundle.lofiChill.ifEmpty { homeBundle.lateNightVibes }.take(12)
                if (lofiList.isNotEmpty()) {
                    add(
                        PlaylistRecord(
                            id = "ed_lofi_chill",
                            title = "Lo-Fi & Late Night",
                            description = "Smooth acoustic, lo-fi & late-night vibes.",
                            ownerName = "Made For You",
                            isPublic = true,
                            isEditorial = true,
                            artworkUri = lofiList.first().artworkUrl,
                            artworkRes = R.drawable.img_trubble_ambient_architecture,
                            trackIds = lofiList.map { it.id }
                        )
                    )
                }
            } else {
                addAll(demoProvider.fetchEditorialPlaylists())
            }
        }

        val trackMap = (allTracks + dyn.localTracks).associateBy { it.id }

        val recentlyPlayed = act.history
            .mapNotNull { trackMap[it.trackId] }
            .distinctBy { it.id }
            .take(18)

        val dev = TrubbleFirebase.deviceInfoFlow.value
        val userProfile = UserProfile(
            uid = dev?.deviceId ?: "device",
            displayName = dev?.deviceModel ?: "Trubble Listener",
            username = dev?.deviceId?.take(12) ?: "trubble",
            email = "",
            photoUri = null,
            accountMode = "Device Auto-Sync"
        )

        val madeForYou = TrubbleRecommendationEngine.buildMadeForYou(
            catalogue = allTracks,
            likedIds = lib.likedIds,
            followedArtistIds = lib.followedIds,
            favoriteGenres = userProfile.favoriteGenres,
            history = act.history
        )

        val playCounts = act.history.groupingBy { it.trackId }.eachCount()
        val topTracks = playCounts.entries
            .sortedByDescending { it.value }
            .mapNotNull { (id, count) -> trackMap[id]?.let { it to count } }
            .take(5)

        val topArtists = act.history
            .mapNotNull { trackMap[it.trackId]?.artistName }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
            .take(5)

        val genreCounts = act.history
            .mapNotNull { trackMap[it.trackId]?.genre }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }

        val discoveredArtists = act.history
            .mapNotNull { trackMap[it.trackId]?.artistId }
            .distinct()
            .size
        val totalMs = act.history.sumOf { it.durationListenedMs }

        val stats = ListeningStats(
            totalPlays = act.history.size,
            totalMinutes = (totalMs / 60_000L).toInt(),
            topGenre = genreCounts.firstOrNull()?.first ?: "Pop",
            topArtistName = topArtists.firstOrNull()?.first ?: "—",
            topTracks = topTracks,
            topArtists = topArtists,
            genreBreakdown = genreCounts,
            likedCount = lib.likedIds.size,
            playlistCount = lib.playlists.size,
            offlineCount = act.downloads.values.count { it.status == DownloadStatus.COMPLETED },
            videosWatchedCount = 0,
            discoveredArtistsCount = discoveredArtists,
            streakDays = computeListeningStreakDays(act.history),
            mostActiveTimeOfDay = computeMostActiveTimeOfDay(act.history)
        )

        TrubbleUiState(
            homeFeed = isolatedHomeFeed,
            tracks = allTracks,
            localTracks = if (act.preferences.showLocalAudioFiles) dyn.localTracks else emptyList(),
            artists = allArtists,
            albums = allAlbums,
            editorialPlaylists = dynamicEditorialPlaylists,
            userPlaylists = lib.playlists,
            likedTrackIds = lib.likedIds,
            followedArtistIds = lib.followedIds,
            savedAlbumIds = lib.savedAlbumIds,
            recentlyPlayed = recentlyPlayed,
            madeForYou = madeForYou,
            searchHistory = act.searchQueries,
            downloads = act.downloads,
            downloadBytesUsed = act.downloads.values
                .filter { it.status == DownloadStatus.COMPLETED && it.localPath.isNotBlank() }
                .sumOf { rec ->
                    val f = java.io.File(rec.localPath)
                    if (f.exists()) f.length() else 0L
                },
            userProfile = userProfile,
            preferences = act.preferences,
            stats = stats,
            isLoadingOnlineCatalogue = flags.isLoadingOnline,
            selectedHomeMood = dyn.selectedMood,
            moodTracksCache = dyn.moodCache,
            loadingMood = dyn.loadingMood,
            isLoadingChart = flags.isLoadingChart,
            isImportingSmartPlaylist = flags.isImportingSmartPlaylist,
            isOnline = flags.isOnline
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = TrubbleUiState()
    )

    private fun computeListeningStreakDays(history: List<ListeningHistoryEntity>): Int {
        if (history.isEmpty()) return 1
        val cal = Calendar.getInstance()
        val uniqueDays = history.map { item ->
            cal.timeInMillis = item.playedAt
            cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        }.distinct().sortedDescending()
        var streak = 1
        for (i in 0 until uniqueDays.lastIndex) {
            if (uniqueDays[i] - uniqueDays[i + 1] <= 1) streak++ else break
        }
        return streak.coerceAtLeast(1)
    }

    private fun computeMostActiveTimeOfDay(history: List<ListeningHistoryEntity>): String {
        if (history.isEmpty()) return "Evening"
        val cal = Calendar.getInstance()
        val buckets = history.groupingBy { item ->
            cal.timeInMillis = item.playedAt
            when (cal.get(Calendar.HOUR_OF_DAY)) {
                in 5..11 -> "Morning"
                in 12..16 -> "Afternoon"
                in 17..21 -> "Evening"
                else -> "Late Night"
            }
        }.eachCount()
        return buckets.maxByOrNull { it.value }?.key ?: "Evening"
    }

    // 100% Full-Length Audio-Only Playback (resolved silently by TrubblePlayerController)
    fun playTrack(
        track: Track,
        contextQueue: List<Track> = uiState.value.tracks,
        playingFrom: String = "Trubble"
    ) {
        if (!track.isAvailable) {
            showMessage("\"${track.title}\" is unavailable right now.")
            return
        }
        registerDiscovered(listOf(track))
        playerController.playTrack(track, contextQueue, playingFrom = playingFrom)
    }

    fun playQueue(
        tracks: List<Track>,
        startIndex: Int = 0,
        shuffle: Boolean = false,
        playingFrom: String = "Trubble"
    ) {
        registerDiscovered(tracks)
        playerController.playQueue(tracks, startIndex, shuffle, playingFrom = playingFrom)
    }

    private fun recordTrackPlay(track: Track) {
        if (uiState.value.preferences.privateSession) return
        viewModelScope.launch {
            dao.insertHistory(
                ListeningHistoryEntity(
                    trackId = track.id,
                    playedAt = System.currentTimeMillis(),
                    durationListenedMs = track.durationMs
                )
            )
            val updatedRecent = (listOf(track) + uiState.value.recentlyPlayed).distinctBy { it.id }.take(30)
            TrubbleFirebase.syncRecentlyPlayed(updatedRecent)
        }
    }

    // Local Device Audio Import via Android SAF
    fun importLocalAudioUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val app = getApplication<Application>()
            val imported = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    runCatching {
                        runCatching {
                            app.contentResolver.takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        }
                        val retriever = MediaMetadataRetriever()
                        retriever.setDataSource(app, uri)
                        val metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                        val metaArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                        val metaAlbum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                        val metaDuration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 180_000L
                        val metaGenre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                        retriever.release()

                        var fileName = "Local Audio"
                        app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                if (idx >= 0) fileName = cursor.getString(idx).substringBeforeLast(".")
                            }
                        }

                        val title = metaTitle?.takeIf { it.isNotBlank() } ?: fileName
                        val artist = metaArtist?.takeIf { it.isNotBlank() } ?: "Local Device"
                        val album = metaAlbum?.takeIf { it.isNotBlank() } ?: "Device Storage"
                        val id = "local_${uri.toString().hashCode()}"

                        Track(
                            id = id,
                            providerTrackId = id,
                            providerId = "device_local",
                            title = title,
                            artistId = "art_local_${artist.hashCode()}",
                            artistName = artist,
                            albumId = "alb_local_${album.hashCode()}",
                            albumTitle = album,
                            genre = metaGenre?.takeIf { it.isNotBlank() } ?: "Local",
                            language = "Local",
                            mood = MoodCategory.CHILL,
                            durationMs = metaDuration.coerceAtLeast(1000L),
                            releaseDate = "Device",
                            bpm = 100,
                            artworkRes = R.drawable.img_trubble_editorial_vinyl,
                            streamUrl = uri.toString(),
                            isLocalFile = true,
                            qualityBadge = "",
                            rightsStatus = StreamingRightsStatus.APPROVED_INDEPENDENT,
                            lyricsSource = ""
                        )
                    }.getOrNull()
                }
            }
            if (imported.isNotEmpty()) {
                _localTracks.update { existing -> (imported + existing).distinctBy { it.id } }
                registerDiscovered(imported)
                showMessage("Added ${imported.size} local song${if (imported.size > 1) "s" else ""}")
            } else {
                showMessage("Could not read selected audio files.")
            }
        }
    }

    fun removeLocalTrack(trackId: String) {
        _localTracks.update { list -> list.filterNot { it.id == trackId } }
        scheduleCatalogPersist()
        showMessage("Removed from Local")
    }

    // Playlist Import via Song List (matched cleanly against YouTube Music catalog)
    fun importPlaylistFromText(playlistTitle: String, rawText: String) {
        val trimmedInput = rawText.trim()
        if (trimmedInput.isEmpty()) {
            showMessage("Enter song names one per line to import")
            return
        }
        viewModelScope.launch {
            _isImportingSmartPlaylist.value = true
            val queries = trimmedInput.lines().map { it.trim() }.filter { it.length >= 2 }.take(25)
            if (queries.isEmpty()) {
                _isImportingSmartPlaylist.value = false
                showMessage("Enter song names to import")
                return@launch
            }
            val matchedTracks = mutableListOf<Track>()
            for (q in queries) {
                val res = onlineMusicRepo.searchCatalog(query = q, page = 1, limit = 5)
                res.songs.firstOrNull()?.let { matchedTracks.add(it) }
            }
            val unique = matchedTracks.distinctBy { it.id }
            if (unique.isEmpty()) {
                _isImportingSmartPlaylist.value = false
                showMessage("Could not match songs from that list")
                return@launch
            }
            registerDiscovered(unique)
            val now = System.currentTimeMillis()
            val id = "pl_${UUID.randomUUID().toString().take(8)}"
            val finalTitle = playlistTitle.trim().ifBlank { "Imported Playlist" }
            dao.upsertPlaylist(
                PlaylistEntity(
                    id = id,
                    title = finalTitle,
                    description = "${unique.size} songs",
                    ownerName = "You",
                    isPublic = true,
                    artworkUri = unique.first().artworkUrl,
                    createdAt = now,
                    updatedAt = now
                )
            )
            dao.upsertPlaylistTracks(
                unique.mapIndexed { idx, track ->
                    PlaylistTrackEntity(id, track.id, idx, now)
                }
            )
            _isImportingSmartPlaylist.value = false
            showMessage("Imported \"$finalTitle\" (${unique.size} songs)")
        }
    }

    // Export / Import Library Backup
    fun exportLibraryJson(): String {
        val state = uiState.value
        val root = JSONObject().apply {
            put("app", "Trubble")
            put("version", 5)
            put("exportedAt", System.currentTimeMillis())
            put("likedTrackIds", JSONArray(state.likedTrackIds.toList()))
            val playlistsArr = JSONArray()
            state.userPlaylists.forEach { pl ->
                playlistsArr.put(
                    JSONObject().apply {
                        put("id", pl.id)
                        put("title", pl.title)
                        put("description", pl.description)
                        put("trackIds", JSONArray(pl.trackIds))
                    }
                )
            }
            put("playlists", playlistsArr)
        }
        return root.toString(2)
    }

    fun importLibraryJson(jsonString: String) {
        viewModelScope.launch {
            runCatching {
                val root = JSONObject(jsonString)
                val now = System.currentTimeMillis()
                val likedArr = root.optJSONArray("likedTrackIds")
                if (likedArr != null) {
                    for (i in 0 until likedArr.length()) {
                        val tid = likedArr.optString(i)
                        if (tid.isNotBlank()) dao.likeTrack(LikedTrackEntity(tid, now))
                    }
                }
                val plArr = root.optJSONArray("playlists")
                if (plArr != null) {
                    for (i in 0 until plArr.length()) {
                        val obj = plArr.optJSONObject(i) ?: continue
                        val id = obj.optString("id").ifBlank { "pl_${UUID.randomUUID().toString().take(8)}" }
                        val title = obj.optString("title").ifBlank { "Restored Playlist" }
                        val desc = obj.optString("description")
                        dao.upsertPlaylist(PlaylistEntity(id, title, desc, "You", true, null, now, now))
                        val tids = obj.optJSONArray("trackIds")
                        if (tids != null) {
                            val entries = (0 until tids.length()).mapNotNull { idx ->
                                tids.optString(idx).takeIf { it.isNotBlank() }?.let { tid ->
                                    PlaylistTrackEntity(id, tid, idx, now)
                                }
                            }
                            dao.upsertPlaylistTracks(entries)
                        }
                    }
                }
                showMessage("Backup restored")
            }.onFailure {
                showMessage("Invalid backup file")
            }
        }
    }

    // Search
    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
        _searchState.update { it.copy(query = q) }
    }

    fun commitSearchQuery(q: String) {
        val clean = q.trim()
        _searchQuery.value = clean
        _searchState.update { it.copy(query = clean) }
        if (clean.isNotEmpty()) {
            viewModelScope.launch {
                dao.insertSearchQuery(SearchHistoryEntity(clean, System.currentTimeMillis()))
            }
        }
    }

    fun removeSearchHistory(q: String) {
        viewModelScope.launch { dao.deleteSearchQuery(q) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { dao.clearSearchHistory() }
    }

    // Likes, Follows, Albums
    fun toggleLikeTrack(trackId: String) {
        viewModelScope.launch {
            val currentLikes = uiState.value.likedTrackIds
            val nextLikes = if (trackId in currentLikes) {
                dao.unlikeTrack(trackId)
                showMessage("Removed from Liked Songs")
                currentLikes - trackId
            } else {
                dao.likeTrack(LikedTrackEntity(trackId, System.currentTimeMillis()))
                showMessage("Added to Liked Songs")
                val likedTrack = (_discoveredTracks.value[trackId] ?: uiState.value.tracks.firstOrNull { it.id == trackId })
                likedTrack?.let { autoplayEngine.recordPositiveSignal(it, "like") }
                currentLikes + trackId
            }
            val lookup = (_discoveredTracks.value + uiState.value.tracks.associateBy { it.id })
            val likedTrackObjects = nextLikes.mapNotNull { lookup[it] }
            TrubbleFirebase.syncLikedSongs(likedTrackObjects)
        }
    }

    fun toggleFollowArtist(artistId: String) {
        viewModelScope.launch {
            if (artistId in uiState.value.followedArtistIds) {
                dao.unfollowArtist(artistId)
                showMessage("Unfollowed artist")
            } else {
                dao.followArtist(FollowedArtistEntity(artistId, System.currentTimeMillis()))
                showMessage("Following artist")
            }
        }
    }

    fun toggleSaveAlbum(albumId: String) {
        viewModelScope.launch {
            if (albumId in uiState.value.savedAlbumIds) {
                dao.unsaveAlbum(albumId)
                showMessage("Removed album")
            } else {
                dao.saveAlbum(SavedAlbumEntity(albumId, System.currentTimeMillis()))
                showMessage("Saved album to Library")
            }
        }
    }

    // Playlists
    fun createPlaylist(title: String, description: String, isPublic: Boolean, artworkUri: String?, initialTrackId: String? = null) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            showMessage("Playlist title cannot be empty")
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val id = "pl_${UUID.randomUUID().toString().take(8)}"
            dao.upsertPlaylist(
                PlaylistEntity(id, cleanTitle, description.trim(), "You", isPublic, artworkUri, now, now)
            )
            if (initialTrackId != null) {
                dao.upsertPlaylistTrack(PlaylistTrackEntity(id, initialTrackId, 0, now))
            }
            showMessage("Created playlist \"$cleanTitle\"")
            syncCurrentPlaylistsToCloud()
        }
    }

    fun updatePlaylist(playlistId: String, title: String, description: String, isPublic: Boolean, artworkUri: String?) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            val existing = uiState.value.userPlaylists.firstOrNull { it.id == playlistId } ?: return@launch
            dao.upsertPlaylist(
                PlaylistEntity(
                    id = playlistId,
                    title = cleanTitle,
                    description = description.trim(),
                    ownerName = existing.ownerName,
                    isPublic = isPublic,
                    artworkUri = artworkUri ?: existing.artworkUri,
                    createdAt = existing.updatedAt,
                    updatedAt = System.currentTimeMillis()
                )
            )
            showMessage("Updated \"$cleanTitle\"")
            syncCurrentPlaylistsToCloud()
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            dao.clearTracksForPlaylist(playlistId)
            dao.deletePlaylist(playlistId)
            showMessage("Playlist deleted")
            syncCurrentPlaylistsToCloud()
        }
    }

    fun addTrackToPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            val existing = dao.getTracksForPlaylist(playlistId)
            if (existing.any { it.trackId == trackId }) {
                showMessage("Already in this playlist")
                return@launch
            }
            dao.upsertPlaylistTrack(PlaylistTrackEntity(playlistId, trackId, existing.size, System.currentTimeMillis()))
            showMessage("Added to playlist")
            syncCurrentPlaylistsToCloud()
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            dao.removeTrackFromPlaylist(playlistId, trackId)
            val remaining = dao.getTracksForPlaylist(playlistId)
            dao.clearTracksForPlaylist(playlistId)
            dao.upsertPlaylistTracks(remaining.mapIndexed { i, item -> item.copy(position = i) })
            showMessage("Removed from playlist")
            syncCurrentPlaylistsToCloud()
        }
    }

    private fun syncCurrentPlaylistsToCloud() {
        viewModelScope.launch(Dispatchers.IO) {
            kotlinx.coroutines.delay(250L)
            TrubbleFirebase.syncPlaylists(uiState.value.userPlaylists)
        }
    }

    fun reorderPlaylistTrack(playlistId: String, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            val list = dao.getTracksForPlaylist(playlistId).toMutableList()
            if (fromIndex !in list.indices || toIndex !in list.indices) return@launch
            val moved = list.removeAt(fromIndex)
            list.add(toIndex, moved)
            dao.clearTracksForPlaylist(playlistId)
            dao.upsertPlaylistTracks(list.mapIndexed { i, item -> item.copy(position = i) })
        }
    }

    // Offline Downloads: parallel HTTP/2 chunked queue with foreground service
    fun startDownload(track: Track) {
        registerDiscovered(listOf(track))
        downloadEngine.enqueueDownload(track)
        showMessage("Queued \"${track.title}\" for offline download")
    }

    fun downloadAllTracks(tracks: List<Track>, label: String = "Playlist") {
        val unique = tracks.distinctBy { it.id }
        if (unique.isEmpty()) {
            showMessage("No songs to download")
            return
        }
        registerDiscovered(unique)
        downloadEngine.enqueueAll(unique)
        showMessage("Downloading ${unique.size} songs from $label")
    }

    fun cancelDownload(trackId: String) {
        downloadEngine.cancelDownload(trackId)
        showMessage("Download cancelled")
    }

    fun retryDownload(track: Track) {
        registerDiscovered(listOf(track))
        downloadEngine.enqueueDownload(track)
        showMessage("Retrying \"${track.title}\"")
    }

    fun removeDownload(trackId: String) {
        downloadEngine.removeDownload(trackId)
        showMessage("Removed from Downloads")
    }

    fun clearAllDownloads() {
        downloadEngine.clearAllDownloads()
        showMessage("Downloads cleared")
    }

    fun setAlsoSaveToMusicFolder(enabled: Boolean) {
        downloadEngine.setAlsoSaveToMusicFolder(enabled)
        viewModelScope.launch {
            prefsStore.setAlsoSaveToMusicFolder(enabled)
            showMessage(
                if (enabled) "Downloads will also be copied to Music/Trubble"
                else "Downloads saved inside app offline storage only"
            )
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            dao.clearListeningHistory()
            showMessage("Listening history cleared")
        }
    }

    // Preferences & Audio FX
    fun setAudioQuality(tier: AudioQualityTier) {
        viewModelScope.launch {
            prefsStore.setAudioQuality(tier)
            showMessage("Audio quality: ${tier.label}")
        }
    }

    fun setAutoFetchLyrics(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setAutoFetchLyrics(enabled)
            showMessage(if (enabled) "Auto lyrics on" else "Auto lyrics off")
        }
    }

    fun setMusicRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setMusicRemindersEnabled(enabled)
            MusicReminderScheduler.syncSchedule(getApplication(), enabled)
            showMessage(
                if (enabled) "Music reminders enabled" else "Music reminders turned off"
            )
        }
    }

    fun markNotificationPermissionAsked() {
        viewModelScope.launch {
            prefsStore.markNotificationPermissionAsked()
        }
    }

    fun setEqEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setEqEnabled(enabled)
        }
    }

    fun setEqualizerPreset(preset: EqualizerPreset, customBands: List<Int>? = null) {
        viewModelScope.launch { prefsStore.setEqualizer(preset, customBands) }
    }

    fun setCustomEqBand(bandIndex: Int, valueDb: Int) {
        val currentPrefs = uiState.value.preferences
        val baseBands = if (currentPrefs.equalizerPreset == EqualizerPreset.CUSTOM) {
            currentPrefs.customEqBands
        } else {
            currentPrefs.equalizerPreset.bandLevels
        }.let { if (it.size == 5) it.toMutableList() else MutableList(5) { 0 } }
        if (bandIndex !in 0..4) return
        baseBands[bandIndex] = valueDb.coerceIn(-12, 12)
        viewModelScope.launch {
            prefsStore.setEqualizer(EqualizerPreset.CUSTOM, baseBands)
        }
    }

    fun setSlowedReverb(enabled: Boolean) {
        playerController.setSlowedReverbForCurrentTrack(enabled)
        viewModelScope.launch {
            val targetSpeed = if (enabled) 0.85f else 1.0f
            val targetPitch = if (enabled) 0.88f else 1.0f
            prefsStore.setAudioFx(slowedReverb = enabled, speed = targetSpeed, pitch = targetPitch)
            showMessage(if (enabled) "Slowed + Reverb on (0.85x · Hall Reverb)" else "Slowed + Reverb off")
        }
    }


    fun setBassBoost(level: Float) {
        viewModelScope.launch { prefsStore.setAudioFx(bassBoost = level) }
    }

    fun setVirtualizer(level: Float) {
        viewModelScope.launch { prefsStore.setAudioFx(virtualizer = level) }
    }

    fun setCrossfade(seconds: Int) {
        viewModelScope.launch { prefsStore.setCrossfade(seconds) }
    }

    fun setGaplessPlayback(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setGapless(enabled)
            showMessage(if (enabled) "Gapless playback enabled" else "Gapless playback disabled")
        }
    }

    fun setAutoplay(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setAutoplay(enabled)
            if (!enabled) {
                autoplayPrefetchJob?.cancel()
                playerController.stopAutoplay()
            } else {
                playerState.value.currentTrack?.let { cur ->
                    val st = playerState.value
                    val remaining = (st.queue.size - 1 - st.currentIndex).coerceAtLeast(0)
                    if (!cur.isLocalFile && remaining <= 3) prefetchSmartAutoplayQueue(cur)
                }
            }
        }
    }

    fun setAutoplayVariety(variety: AutoplayVariety) {
        viewModelScope.launch {
            prefsStore.setAutoplayVariety(variety)
            showMessage("Autoplay variety: ${variety.label}")
        }
    }

    fun stopAutoplay() {
        autoplayPrefetchJob?.cancel()
        playerController.stopAutoplay()
        showMessage("Autoplay stopped & cleared")
    }

    fun setAutomixEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setAutomixEnabled(enabled)
            showMessage(if (enabled) "Automix enabled" else "Automix disabled")
        }
    }

    fun setAudioNormalization(enabled: Boolean, level: String? = null) {
        viewModelScope.launch {
            prefsStore.setAudioNormalization(enabled, level)
        }
    }

    fun setMonoAudioEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setMonoAudioEnabled(enabled)
            showMessage(if (enabled) "Mono audio enabled" else "Stereo audio restored")
        }
    }

    fun setWifiStreamingQuality(quality: String) {
        viewModelScope.launch {
            prefsStore.setWifiStreamingQuality(quality)
            val tier = when (quality) {
                "Low" -> AudioQualityTier.LOW
                "Normal" -> AudioQualityTier.STANDARD
                else -> AudioQualityTier.HIGH
            }
            prefsStore.setAudioQuality(tier)
            showMessage("Wi-Fi streaming: $quality")
        }
    }

    fun setCellularStreamingQuality(quality: String) {
        viewModelScope.launch {
            prefsStore.setCellularStreamingQuality(quality)
            showMessage("Cellular streaming: $quality")
        }
    }

    fun setAutoAdjustQuality(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setAutoAdjustQuality(enabled)
        }
    }

    fun setDataSaverEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setDataSaverEnabled(enabled)
            showMessage(if (enabled) "Data Saver enabled (lower bitrate on cellular)" else "Data Saver turned off")
        }
    }

    fun setShowLocalAudioFiles(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setShowLocalAudioFiles(enabled)
            if (enabled) {
                scanLocalPhoneAudio(showToast = false)
            }
            showMessage(if (enabled) "Showing local audio files" else "Local audio files hidden")
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        playerController.setSleepTimerMinutes(minutes)
        showMessage(
            if (minutes <= 0) "Sleep timer off"
            else "Sleep timer set for ${minutes}m with 10s fade-out"
        )
    }

    fun setSleepTimerEndOfTrack() {
        playerController.setSleepTimerEndOfTrack()
        showMessage("Sleep timer set to end of track")
    }

    fun cancelSleepTimer() {
        playerController.cancelSleepTimer()
        showMessage("Sleep timer cancelled")
    }

    fun clearAppCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            runCatching {
                app.cacheDir?.listFiles()?.forEach { it.deleteRecursively() }
                app.externalCacheDir?.listFiles()?.forEach { it.deleteRecursively() }
            }
            showMessage("Cache cleared successfully")
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val safeSpeed = speed.coerceIn(0.5f, 2.0f)
        playerController.setPlaybackSpeed(safeSpeed)
        viewModelScope.launch { prefsStore.setPlaybackSpeed(safeSpeed) }
    }

    fun setPlaybackPitch(pitch: Float) {
        val safePitch = pitch.coerceIn(0.75f, 1.25f)
        playerController.setPlaybackPitch(safePitch)
        viewModelScope.launch { prefsStore.setPlaybackPitch(safePitch) }
    }

    fun resetSpeedAndPitch() {
        playerController.resetSpeedAndPitch()
        viewModelScope.launch {
            prefsStore.setAudioFx(slowedReverb = false, speed = 1.0f, pitch = 1.0f)
            showMessage("Speed & pitch reset to 1.0x")
        }
    }

    fun extendSleepTimer(extraMinutes: Int) {
        playerController.extendSleepTimerMinutes(extraMinutes)
        showMessage("Sleep timer extended by +${extraMinutes}m")
    }

    fun setSleepTimerDurationMs(totalMs: Long) {
        playerController.setSleepTimerDurationMs(totalMs)
        val mins = (totalMs / 60_000L).coerceAtLeast(1L)
        showMessage("Sleep timer set for ${mins}m with 10s fade-out")
    }

    fun submitModerationReport(contentId: String, contentTitle: String, reason: String) {
        if (reason.isBlank()) return
        viewModelScope.launch {
            dao.upsertReport(
                ModerationReportEntity(
                    id = "rep_${UUID.randomUUID().toString().take(8)}",
                    contentId = contentId,
                    contentTitle = contentTitle,
                    reason = reason.trim(),
                    status = "SUBMITTED",
                    createdAt = System.currentTimeMillis()
                )
            )
            showMessage("Report submitted")
        }
    }

    fun setLiquidGlassIntensity(intensity: Float) {
        viewModelScope.launch {
            prefsStore.setLiquidGlassIntensity(intensity)
        }
    }

    fun setAccentColorPreset(preset: com.example.data.model.AccentColorPreset) {
        viewModelScope.launch {
            prefsStore.setAccentColorPreset(preset)
        }
    }

    fun setBackgroundThemeMode(mode: com.example.data.model.BackgroundThemeMode) {
        viewModelScope.launch {
            prefsStore.setBackgroundThemeMode(mode)
        }
    }

    fun setNowPlayingArtworkStyle(style: com.example.data.model.NowPlayingArtworkStyle) {
        viewModelScope.launch {
            prefsStore.setNowPlayingArtworkStyle(style)
        }
    }

    fun setDynamicAmbientGlow(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setDynamicAmbientGlow(enabled)
        }
    }

    fun setSharp4kCoverMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setSharp4kCoverMode(enabled)
        }
    }

    fun setListDensity(density: com.example.data.model.ListDensityMode) {
        viewModelScope.launch {
            prefsStore.setListDensity(density)
        }
    }

    fun setButtonShape(shape: com.example.data.model.ButtonShapeMode) {
        viewModelScope.launch {
            prefsStore.setButtonShape(shape)
        }
    }

    fun setAllowExplicitContent(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setAllowExplicit(enabled)
            showMessage(if (enabled) "Explicit tracks allowed" else "Explicit tracks filtered")
        }
    }

    fun setPrivateSession(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.updatePrivacy(privateSession = enabled, personalizedAds = null, wifiOnly = null)
            showMessage(if (enabled) "Private Session active · History paused" else "Private Session turned off")
        }
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    override fun onCleared() {
        playerController.buildPlaybackSnapshot()?.let { playbackStateStore.saveBlocking(it) }
        super.onCleared()
        autoplayPrefetchJob?.cancel()
        // Keep singleton downloadEngine alive so TrubbleDownloadService completes active downloads!
        playerController.release()
        networkMonitor.release()
    }
}

private data class LibraryData(
    val playlists: List<PlaylistRecord>,
    val likedIds: Set<String>,
    val followedIds: Set<String>,
    val savedAlbumIds: Set<String>
)

private data class ActivityData(
    val history: List<ListeningHistoryEntity>,
    val searchQueries: List<String>,
    val downloads: Map<String, DownloadRecord>,
    val preferences: UserPreferences
)

private data class DynamicUiData(
    val selectedMood: String,
    val moodCache: Map<String, List<Track>>,
    val loadingMood: String?,
    val localTracks: List<Track>,
    val discovered: Map<String, Track>
)

private data class LoadingAndNetworkFlags(
    val isLoadingOnline: Boolean,
    val isLoadingChart: Boolean,
    val isImportingSmartPlaylist: Boolean,
    val isOnline: Boolean
)
