package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ArtistProfile
import com.example.data.model.HeroChartCard
import com.example.data.model.PlayerUiState
import com.example.data.model.Track
import com.example.data.provider.OnlineMusicRepository
import com.example.data.provider.ytmusic.InnerTubeClient
import com.example.ui.components.AnimatedEqualizerBars
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.HomeBannerAction
import com.example.ui.components.HomeBannerCarousel
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassCircleButton
import com.example.ui.components.ShimmerTrackRow
import com.example.ui.components.TrackListItem
import com.example.ui.components.TrubbleArtwork
import com.example.ui.components.TrubbleLogoMark
import com.example.ui.components.formatDuration
import com.example.ui.components.tactilePressScale
import com.example.ui.components.trubbleTopSafePadding
import com.example.ui.theme.CharcoalSlate
import com.example.ui.theme.CoolZinc
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.IndigoBorder
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoGlowTint
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.PureSnow
import com.example.ui.theme.SoftGraphite
import com.example.ui.theme.VividViolet
import com.example.viewmodel.TrubbleUiState
import java.util.Calendar

/**
 * BloomeeTunes-Style Dark Home Screen styled in Trubble's Obsidian Black (#09090B)
 * + Charcoal Slate (#121216) + Deep Zinc (#1C1C22) + Electric Indigo (#6366F1) & Soft Violet (#8B5CF6).
 *
 * 6 Rich Multi-Song Sections (15-25 playable songs each with automatic full-list queueing on tap):
 * 1. Quick Picks / Jump Back In (2-column compact grid)
 * 2. Suggested For You (personalized horizontal song cards)
 * 3. Trending Now · India & Global (ranked chart list + See All)
 * 4. New Releases (latest albums & singles)
 * 5. Moods & Genres (Chill, Party, Workout, Hip-Hop, Punjabi, Lo-Fi — full multi-track playlists)
 * 6. Top Artists (circular artist cards opening full Artist Top Tracks)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: TrubbleUiState,
    playerState: PlayerUiState,
    isRefreshing: Boolean,
    isLoadingMore: Boolean = false,
    loadMoreError: String? = null,
    initialScrollIndex: Int = 0,
    initialScrollOffset: Int = 0,
    onSaveScrollPosition: (Int, Int) -> Unit = { _, _ -> },
    onLoadMore: () -> Unit = {},
    onRetryLoadMore: () -> Unit = {},
    onBannerClick: (String) -> Unit = {},
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onPlayHeroChart: (HeroChartCard) -> Unit,
    onSelectMoodChip: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenSeeAll: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshCatalogue: () -> Unit,
    onPullToRefresh: () -> Unit,
    onTrackOptions: (Track) -> Unit,
    onTriggerNotification: () -> Unit = {}
) {
    val home = uiState.homeFeed
    val selectedChip = uiState.selectedHomeMood
    val greeting = remember { resolveTimeGreeting() }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialScrollIndex,
        initialFirstVisibleItemScrollOffset = initialScrollOffset
    )
    DisposableEffect(listState) {
        onDispose {
            onSaveScrollPosition(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        }
    }

    val homeSections = remember(
        uiState.recentlyPlayed,
        home.trendingNow,
        home.songMixes,
        home.newReleases,
        home.indiasBiggestHits,
        home.punjabiHits,
        home.globalHits,
        home.lofiChill,
        home.lateNightVibes,
        home.workoutHits
    ) {
        val usedTrackIds = LinkedHashSet<String>()
        val usedKeys = LinkedHashSet<String>()

        fun claim(source: List<Track>, max: Int): List<Track> {
            val out = mutableListOf<Track>()
            for (t in source) {
                val normKey = "${t.title.lowercase().trim()}|${t.artistName.substringBefore(",").lowercase().trim()}"
                if (usedTrackIds.add(t.id) && usedKeys.add(normKey)) {
                    out.add(t)
                    if (out.size >= max) break
                }
            }
            return out
        }

        // 1) Trending Now (India & Global) — 26-30 fresh chart hits claimed first so top chart stays pure
        val trendingNow = claim(
            home.trendingNow + home.globalHits + home.punjabiHits + home.indiasBiggestHits,
            28
        )
        // 2) Quick Picks / Jump Back In (18 tracks in queue, top 6 featured in 2-col compact grid)
        val quickPicks = claim(
            uiState.recentlyPlayed + home.indiasBiggestHits + home.newReleases + home.songMixes,
            18
        )
        // 3) Suggested For You (18-20 personalized horizontal song cards)
        val suggestedForYou = claim(
            home.songMixes + home.lateNightVibes + home.globalHits + home.indiasBiggestHits,
            20
        )
        // 4) New Releases (18-20 latest releases)
        val newReleases = claim(
            home.newReleases + home.punjabiHits + home.globalHits,
            20
        )

        BloomeeHomeSections(
            quickPicks = quickPicks.ifEmpty { trendingNow.take(12) },
            suggestedForYou = suggestedForYou,
            trendingNow = trendingNow,
            newReleases = newReleases
        )
    }
    val hasAnyHomeTracks = homeSections.quickPicks.isNotEmpty() ||
        homeSections.trendingNow.isNotEmpty() ||
        homeSections.suggestedForYou.isNotEmpty() ||
        homeSections.newReleases.isNotEmpty()

    // Infinite scroll prefetch: trigger loadMore when the last 5 items become visible
    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 4 && lastVisible >= totalItems - 5
        }
    }
    LaunchedEffect(shouldLoadMore, selectedChip, hasAnyHomeTracks, isLoadingMore, loadMoreError) {
        if (shouldLoadMore && selectedChip == "All" && hasAnyHomeTracks && !isLoadingMore && loadMoreError == null) {
            onLoadMore()
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onPullToRefresh,
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_screen"),
            contentPadding = PaddingValues(bottom = 176.dp)
        ) {
            // Top BloomeeTunes-Style Header: Trubble Logo + Greeting + Brand Badge + Notifications + Settings
            item(key = "home_top_header") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ElectricIndigo.copy(alpha = 0.24f),
                                    VividViolet.copy(alpha = 0.10f),
                                    ObsidianBg
                                )
                            )
                        )
                        .statusBarsPadding()
                        .padding(top = 12.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                TrubbleLogoMark(size = 38.dp)
                                Column {
                                    Text(
                                        text = "Trubble",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.1.sp
                                        ),
                                        color = VividViolet
                                    )
                                    Text(
                                        text = greeting,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.4).sp
                                        ),
                                        color = PureSnow,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiquidGlassCircleButton(
                                    icon = Icons.Outlined.Notifications,
                                    contentDescription = "Notifications",
                                    onClick = onTriggerNotification,
                                    size = 42.dp,
                                    iconSize = 20.dp,
                                    testTag = "home_notifications_button"
                                )

                                LiquidGlassCircleButton(
                                    icon = Icons.Outlined.Settings,
                                    contentDescription = "Settings",
                                    onClick = onOpenSettings,
                                    size = 42.dp,
                                    iconSize = 20.dp,
                                    testTag = "home_settings_button"
                                )
                            }
                        }

                        // Horizontal Liquid Glass Mood & Genre Filter Pills
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(OnlineMusicRepository.homeMoodChips, key = { it }) { chip ->
                                val isSelected = chip == selectedChip
                                LiquidGlassChip(
                                    label = chip,
                                    selected = isSelected,
                                    onClick = { onSelectMoodChip(chip) },
                                    testTag = "home_chip_${chip.lowercase()}"
                                )
                            }
                        }
                    }
                }
            }

            // Hero Banner Carousel (inside LazyColumn with stable key so it scrolls seamlessly with the feed)
            if (selectedChip == "All") {
                item(key = "home_hero_banners") {
                    Spacer(Modifier.height(6.dp))
                    HomeBannerCarousel(
                        onBannerClick = { banner ->
                            val key = when (banner.action) {
                                HomeBannerAction.TRENDING -> "trending"
                                HomeBannerAction.MADE_FOR_YOU -> "daily_mixes"
                                HomeBannerAction.NEW_RELEASES -> "new_releases"
                            }
                            onBannerClick(key)
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }

            // Active Mood Playlist View when any Mood chip (Chill, Party, Workout, Hip-Hop, Punjabi, Lo-Fi) is selected
            if (selectedChip != "All") {
                val filtered = uiState.moodTracksCache[selectedChip].orEmpty()
                val isLoadingChip = uiState.loadingMood == selectedChip

                item(key = "chip_header_$selectedChip") {
                    EditorialSectionHeader(
                        title = "$selectedChip Playlist · ${filtered.size} songs",
                        actionLabel = "Back to Home",
                        onActionClick = { onSelectMoodChip("All") }
                    )
                }

                if (isLoadingChip && filtered.isEmpty()) {
                    item(key = "chip_shimmer") {
                        Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                            repeat(8) { ShimmerTrackRow() }
                        }
                    }
                } else if (filtered.isEmpty()) {
                    item(key = "chip_empty") {
                        EditorialEmptyState(
                            icon = Icons.Rounded.GraphicEq,
                            title = "Unable to load $selectedChip tracks",
                            subtitle = InnerTubeClient.lastDiagnostic.value
                                ?: "Pull down or tap retry to refresh.",
                            actionLabel = "Retry Now",
                            onAction = { onSelectMoodChip(selectedChip) }
                        )
                    }
                } else {
                    items(filtered, key = { "chip_${selectedChip}_${it.id}" }) { track ->
                        TrackListItem(
                            track = track,
                            isPlayingThis = playerState.currentTrack?.id == track.id,
                            isCurrentlyPlaying = playerState.isPlaying,
                            isLiked = uiState.likedTrackIds.contains(track.id),
                            onClick = { onPlayTrack(track, listOf(track), "$selectedChip · Trubble") },
                            onMoreClick = { onTrackOptions(track) }
                        )
                    }
                }
            } else {
                // Cold-Start Shimmer Skeletons
                if (home.isLoading && !hasAnyHomeTracks) {
                    item(key = "home_loading_grid") {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            repeat(3) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    repeat(2) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(60.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(CharcoalSlate)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item(key = "home_loading_row_1") {
                        Spacer(Modifier.height(14.dp))
                        BloomeeShimmerCardRow()
                    }
                    item(key = "home_loading_row_2") {
                        Spacer(Modifier.height(18.dp))
                        BloomeeShimmerCardRow()
                    }
                } else if (!hasAnyHomeTracks) {
                    item(key = "home_error_state") {
                        val fallbackReason = home.errorMessage
                            ?: InnerTubeClient.lastDiagnostic.value
                            ?: "YouTube Music returned 0 tracks."
                        EditorialEmptyState(
                            icon = Icons.Rounded.WifiOff,
                            title = "Unable to load music feed",
                            subtitle = fallbackReason,
                            diagnosticDetail = home.diagnosticDetail?.takeIf { it != fallbackReason },
                            actionLabel = "Retry Now",
                            onAction = onRefreshCatalogue
                        )
                    }
                } else {
                    // =========================================================
                    // SECTION 1: QUICK PICKS (2-Col Compact Grid)
                    // =========================================================
                    if (homeSections.quickPicks.isNotEmpty()) {
                        item(key = "section_quick_picks") {
                            Spacer(Modifier.height(8.dp))
                            EditorialSectionHeader(
                                title = "Quick Picks",
                                actionLabel = "Play all",
                                onActionClick = {
                                    homeSections.quickPicks.firstOrNull()?.let { first ->
                                        onPlayTrack(first, homeSections.quickPicks, "Quick Picks")
                                    }
                                }
                            )
                            Spacer(Modifier.height(8.dp))
                            QuickPicksCompactGrid(
                                tracks = homeSections.quickPicks,
                                currentTrackId = playerState.currentTrack?.id,
                                isPlaying = playerState.isPlaying,
                                onPlay = { track ->
                                    onPlayTrack(track, listOf(track), "Quick Picks")
                                }
                            )
                        }
                    }

                    // =========================================================
                    // SECTION 2: TRENDING NOW (YouTube Music InnerTube)
                    // =========================================================
                    if (homeSections.trendingNow.isNotEmpty()) {
                        item(key = "section_trending_header") {
                            Spacer(Modifier.height(22.dp))
                            EditorialSectionHeader(
                                title = "Trending Now",
                                actionLabel = "See all (${homeSections.trendingNow.size})",
                                onActionClick = { onOpenSeeAll("trending") }
                            )
                            Spacer(Modifier.height(8.dp))
                        }

                        itemsIndexed(
                            items = homeSections.trendingNow.take(10),
                            key = { _, t -> "trend_rank_${t.id}" }
                        ) { index, track ->
                            TrendingRankedRow(
                                rank = index + 1,
                                track = track,
                                isActive = playerState.currentTrack?.id == track.id,
                                isPlaying = playerState.isPlaying,
                                onClick = {
                                    onPlayTrack(track, listOf(track), "Trending Now")
                                },
                                onMoreClick = { onTrackOptions(track) }
                            )
                        }
                    }

                    // =========================================================
                    // SECTION 3: TOP ARTISTS (Circular Avatar Shelf)
                    // =========================================================
                    if (uiState.artists.isNotEmpty()) {
                        item(key = "section_top_artists") {
                            Spacer(Modifier.height(22.dp))
                            EditorialSectionHeader(title = "Top Artists")
                            Spacer(Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(uiState.artists.take(16), key = { "top_art_${it.id}" }) { artist ->
                                    BloomeeCircularArtistCard(
                                        artist = artist,
                                        onClick = { onOpenArtist(artist.id) }
                                    )
                                }
                            }
                        }
                    }

                    // =========================================================
                    // SECTION 3: SUGGESTED FOR YOU (Personalized Horizontal Cards)
                    // =========================================================
                    if (homeSections.suggestedForYou.isNotEmpty()) {
                        item(key = "section_suggested_for_you") {
                            Spacer(Modifier.height(24.dp))
                            EditorialSectionHeader(
                                title = "Suggested For You",
                                actionLabel = "Refresh",
                                onActionClick = onRefreshCatalogue
                            )
                            Spacer(Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(homeSections.suggestedForYou, key = { "sug_${it.id}" }) { track ->
                                    BloomeeSquareTrackCard(
                                        track = track,
                                        isCurrent = playerState.currentTrack?.id == track.id,
                                        isPlaying = playerState.isPlaying,
                                        badgeText = null,
                                        onClick = {
                                            onPlayTrack(track, listOf(track), "Suggested For You")
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // =========================================================
                    // SECTION 4: NEW RELEASES (Latest Albums & Singles)
                    // =========================================================
                    if (homeSections.newReleases.isNotEmpty()) {
                        item(key = "section_new_releases") {
                            Spacer(Modifier.height(24.dp))
                            EditorialSectionHeader(
                                title = "New Releases",
                                actionLabel = "See all",
                                onActionClick = { onOpenSeeAll("new_releases") }
                            )
                            Spacer(Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(homeSections.newReleases, key = { "new_${it.id}" }) { track ->
                                    BloomeeSquareTrackCard(
                                        track = track,
                                        isCurrent = playerState.currentTrack?.id == track.id,
                                        isPlaying = playerState.isPlaying,
                                        badgeText = track.releaseDate.takeIf { it.length == 4 },
                                        onClick = {
                                            onPlayTrack(track, listOf(track), "New Releases")
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // =========================================================
                    // SECTION 5: MOODS & GENRES (Full Multi-Track Playlists)
                    // =========================================================
                    item(key = "section_moods_genres") {
                        Spacer(Modifier.height(26.dp))
                        EditorialSectionHeader(
                            title = "Moods & Genres",
                            actionLabel = "Explore",
                            onActionClick = onOpenSearch
                        )
                        Spacer(Modifier.height(10.dp))
                        MoodsAndGenresGrid(
                            charts = OnlineMusicRepository.heroCharts,
                            heroChartTracks = home.heroChartTracks,
                            onOpenMood = { chart ->
                                // Select the matching mood chip so the user sees the full 20-track playlist immediately
                                // AND allow 1-tap play
                                onSelectMoodChip(chart.title)
                            },
                            onQuickPlayMood = { chart -> onPlayHeroChart(chart) }
                        )
                    }

                    // =========================================================
                    // INFINITE FEED SHELVES (Continuation + Rotation + Radio)
                    // =========================================================
                    if (home.extraShelves.isNotEmpty()) {
                        itemsIndexed(
                            items = home.extraShelves,
                            key = { _, shelf -> "inf_shelf_${shelf.id}" }
                        ) { shelfIdx, shelf ->
                            var visible by remember(shelf.id) { mutableStateOf(false) }
                            LaunchedEffect(shelf.id) { visible = true }
                            AnimatedVisibility(
                                visible = visible,
                                enter = fadeIn(animationSpec = tween(durationMillis = 320, delayMillis = (shelfIdx % 3) * 60)) +
                                    slideInVertically(
                                        animationSpec = tween(durationMillis = 320, delayMillis = (shelfIdx % 3) * 60),
                                        initialOffsetY = { it / 6 }
                                    )
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Spacer(Modifier.height(22.dp))
                                    EditorialSectionHeader(
                                        title = shelf.title,
                                        actionLabel = "Play all",
                                        onActionClick = {
                                            shelf.tracks.firstOrNull()?.let { first ->
                                                onPlayTrack(first, shelf.tracks, shelf.title)
                                            }
                                        }
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        items(
                                            items = shelf.tracks,
                                            key = { t -> "inf_${shelf.id}_${t.id}" }
                                        ) { track ->
                                            BloomeeSquareTrackCard(
                                                track = track,
                                                isCurrent = playerState.currentTrack?.id == track.id,
                                                isPlaying = playerState.isPlaying,
                                                badgeText = null,
                                                onClick = {
                                                    onPlayTrack(track, listOf(track), shelf.title)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom infinite feed shimmer/loader or non-blocking "Tap to retry" row
                    item(key = "home_infinite_footer") {
                        when {
                            isLoadingMore -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = Color(0xFF34D399),
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    BloomeeShimmerCardRow()
                                }
                            }

                            !loadMoreError.isNullOrBlank() -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable(onClick = onRetryLoadMore)
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                        .testTag("home_load_more_retry"),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Retry loading more songs",
                                        tint = Color(0xFF34D399),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Couldn't load more · Tap to retry",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = PureSnow
                                    )
                                }
                            }

                            else -> {
                                Spacer(Modifier.height(24.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable(onClick = onLoadMore)
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = CoolZinc,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Scroll for more music",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CoolZinc
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class BloomeeHomeSections(
    val quickPicks: List<Track>,
    val suggestedForYou: List<Track>,
    val trendingNow: List<Track>,
    val newReleases: List<Track>
)

private fun resolveTimeGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Good Morning"
        hour < 17 -> "Good Afternoon"
        else -> "Good Evening"
    }
}

/**
 * 2-Column Compact "Quick Picks" Grid (6 featured cards; tapping queues all 18 Quick Picks).
 */
@Composable
private fun QuickPicksCompactGrid(
    tracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onPlay: (Track) -> Unit
) {
    val rows = remember(tracks) { tracks.take(6).chunked(2) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { track ->
                    val isActive = track.id == currentTrackId
                    Surface(
                        onClick = { onPlay(track) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isActive) IndigoGlowTint else CharcoalSlate,
                        border = BorderStroke(
                            1.dp,
                            if (isActive) ElectricIndigo else ObsidianBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp)
                            .tactilePressScale(0.96f)
                            .testTag("quick_pick_${track.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrubbleArtwork(
                                artworkRes = track.artworkRes,
                                artworkUrl = track.artworkUrl,
                                contentDescription = track.title,
                                modifier = Modifier
                                    .size(60.dp)
                                    .fillMaxHeight(),
                                cornerRadius = 0.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 6.dp)
                            ) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 15.sp
                                    ),
                                    color = if (isActive) VividViolet else PureSnow,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artistName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoolZinc,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isActive && isPlaying) {
                                Box(modifier = Modifier.padding(end = 8.dp)) {
                                    AnimatedEqualizerBars(isPlaying = true, color = VividViolet)
                                }
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Ranked Trending Chart Row with Electric Indigo rank number, crisp cover art, and 3-dot options.
 */
@Composable
private fun TrendingRankedRow(
    rank: Int,
    track: Track,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) IndigoGlowTint.copy(alpha = 0.72f) else CharcoalSlate.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, if (isActive) ElectricIndigo.copy(alpha = 0.7f) else ObsidianBorder.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .tactilePressScale(0.98f)
            .testTag("trending_rank_${rank}_${track.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isTopThree = rank <= 3
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isTopThree) ElectricIndigo.copy(alpha = 0.18f) else SoftGraphite,
                border = if (isTopThree) BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.65f)) else null,
                modifier = Modifier.width(36.dp)
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.2).sp
                    ),
                    color = if (isTopThree) ElectricIndigo else CoolZinc,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.size(48.dp)) {
                TrubbleArtwork(
                    artworkRes = track.artworkRes,
                    artworkUrl = track.artworkUrl,
                    contentDescription = track.title,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 10.dp
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isActive) VividViolet else PureSnow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = track.artistName,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolZinc,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isActive && isPlaying) {
                AnimatedEqualizerBars(isPlaying = true, color = ElectricIndigo)
                Spacer(Modifier.width(6.dp))
            } else if (track.durationMs > 0L) {
                val totalSec = track.durationMs / 1000L
                val formattedDur = formatDuration(track.durationMs)
                if (totalSec > 0L) {
                    Text(
                        text = formattedDur,
                        style = MaterialTheme.typography.labelSmall,
                        color = CoolZinc,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
            }
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Track options",
                    tint = CoolZinc,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * 2-Column Moods & Genres Grid (Chill, Party, Workout, Hip-Hop, Punjabi, Lo-Fi).
 * Tapping a card opens the full 20-track mood playlist; tapping the Play circle starts it immediately.
 */
@Composable
private fun MoodsAndGenresGrid(
    charts: List<HeroChartCard>,
    heroChartTracks: Map<String, List<Track>>,
    onOpenMood: (HeroChartCard) -> Unit,
    onQuickPlayMood: (HeroChartCard) -> Unit
) {
    val rows = remember(charts) { charts.chunked(2) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { chart ->
                    val tracks = heroChartTracks[chart.id].orEmpty()
                    val artUrl = tracks.firstOrNull()?.artworkUrl
                    Surface(
                        onClick = { onOpenMood(chart) },
                        shape = RoundedCornerShape(16.dp),
                        color = CharcoalSlate,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(104.dp)
                            .tactilePressScale(0.96f)
                            .testTag("mood_card_${chart.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(chart.accentHex).copy(alpha = 0.85f),
                                            Color(chart.secondaryHex).copy(alpha = 0.96f)
                                        )
                                    )
                                )
                        ) {
                            if (!artUrl.isNullOrBlank()) {
                                TrubbleArtwork(
                                    artworkRes = com.example.R.drawable.img_trubble_editorial_vinyl,
                                    artworkUrl = artUrl,
                                    contentDescription = chart.title,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    cornerRadius = 10.dp
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = chart.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = PureSnow,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        onClick = { onQuickPlayMood(chart) },
                                        shape = CircleShape,
                                        color = ObsidianBg.copy(alpha = 0.55f),
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Play ${chart.title}",
                                                tint = PureSnow,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (tracks.isNotEmpty()) "${tracks.size} songs" else chart.eyebrow,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = PureSnow.copy(alpha = 0.85f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * BloomeeTunes-Style Square Track Card with smooth rounded corners and Electric Indigo active badge.
 */
@Composable
private fun BloomeeSquareTrackCard(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    badgeText: String?,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(150.dp)
            .tactilePressScale(0.96f)
            .clickable(onClick = onClick)
            .testTag("home_track_card_${track.id}")
    ) {
        Box(
            modifier = Modifier
                .size(150.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(CharcoalSlate)
        ) {
            TrubbleArtwork(
                artworkRes = track.artworkRes,
                artworkUrl = track.artworkUrl,
                contentDescription = track.title,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 14.dp
            )
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianBg.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = PureSnow,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
            if (isCurrent) {
                Surface(
                    shape = CircleShape,
                    color = ElectricIndigo,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isPlaying) {
                            AnimatedEqualizerBars(isPlaying = true, color = OnAccentDark)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Resume",
                                tint = OnAccentDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = if (isCurrent) VividViolet else PureSnow,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = track.artistName,
            style = MaterialTheme.typography.bodySmall,
            color = CoolZinc,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Circular Verified Top Artist Card with sleek Titanium ring and verified artist badge.
 */
@Composable
private fun BloomeeCircularArtistCard(
    artist: ArtistProfile,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(116.dp)
            .tactilePressScale(0.95f)
            .clickable(onClick = onClick)
            .testTag("home_artist_${artist.id}")
    ) {
        Box(modifier = Modifier.size(112.dp)) {
            Surface(
                shape = CircleShape,
                color = CharcoalSlate,
                border = BorderStroke(1.5.dp, ElectricIndigo.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxSize()
            ) {
                TrubbleArtwork(
                    artworkRes = artist.portraitRes,
                    artworkUrl = artist.portraitUrl,
                    contentDescription = artist.name,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 56.dp
                )
            }
            if (artist.isVerifiedIndependent) {
                Surface(
                    shape = CircleShape,
                    color = ObsidianBg,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Verified artist",
                            tint = ElectricIndigo,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = artist.name,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = PureSnow,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = artist.primaryGenre,
            style = MaterialTheme.typography.labelSmall,
            color = CoolZinc,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun BloomeeShimmerCardRow() {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(4) {
            Column(modifier = Modifier.width(150.dp)) {
                Box(
                    modifier = Modifier
                        .size(150.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(CharcoalSlate)
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.8f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(SoftGraphite)
                )
                Spacer(Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(11.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CharcoalSlate)
                )
            }
        }
    }
}
