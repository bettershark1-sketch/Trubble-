package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.DownloadStatus
import com.example.data.model.MoodCategory
import com.example.data.model.Track
import com.example.notifications.TrubbleReminderNotifications
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalLiquidGlassIntensity
import com.example.ui.components.ReportIssueDialog
import com.example.ui.components.ShareTrackBottomSheet
import com.example.ui.components.TrackOptionsSheet
import com.example.ui.components.TrubbleLogoMark
import com.example.ui.components.TrubbleMiniPlayer
import com.example.ui.components.trubbleTopSafePadding
import com.example.ui.navigation.TrubbleMainTabs
import com.example.ui.navigation.TrubbleRoutes
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.CreateEditPlaylistScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.FullPlayerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LikedSongsScreen
import com.example.ui.screens.ListeningHistoryScreen
import com.example.ui.screens.ListeningStatsScreen
import com.example.ui.screens.LocalTracksScreen
import com.example.ui.screens.LyricsScreen
import com.example.ui.screens.MoodPlaylistsScreen
import com.example.ui.screens.OfflineTabScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SectionSeeAllScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SleepTimerBottomSheet
import com.example.ui.screens.SleepTimerScreen
import com.example.ui.theme.CharcoalSlate
import com.example.ui.theme.CloudBlue
import com.example.ui.theme.CloudBlueBorder
import com.example.ui.theme.CloudBlueDeep
import com.example.ui.theme.CloudBlueTint
import com.example.ui.theme.CloudHairline
import com.example.ui.theme.CloudNavBarBg
import com.example.ui.theme.CloudWhiteBg
import com.example.ui.theme.CoolZinc
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.ObsidianDivider
import com.example.ui.theme.ObsidianNavBarBg
import com.example.ui.theme.PureSnow
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SlateCoolGrey
import com.example.ui.theme.SlateInk
import com.example.ui.theme.TrubbleTheme
import com.example.ui.theme.VividViolet
import com.example.viewmodel.TrubbleViewModel

@Composable
fun TrubbleApp(
    viewModel: TrubbleViewModel
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val deviceSyncInfo by viewModel.deviceSyncInfo.collectAsStateWithLifecycle()
    val isRefreshingHome by viewModel.isRefreshingHome.collectAsStateWithLifecycle()
    val isScanningLocalAudio by viewModel.isScanningLocalAudio.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    var optionsTrack by remember { mutableStateOf<Track?>(null) }
    var addToPlaylistTrack by remember { mutableStateOf<Track?>(null) }
    var reportTrack by remember { mutableStateOf<Track?>(null) }
    var shareSheetTrack by remember { mutableStateOf<Track?>(null) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Smooth one-time notification permission request + Instant Welcome Notification on Home
    val oneTimeNotifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.markNotificationPermissionAsked()
        if (granted) {
            viewModel.setMusicRemindersEnabled(true)
            viewModel.triggerWelcomeNotificationIfReady()
        } else {
            viewModel.setMusicRemindersEnabled(false)
        }
    }
    LaunchedEffect(currentRoute, uiState.preferences.notificationPermissionAsked, uiState.preferences.musicRemindersEnabled) {
        if (currentRoute == TrubbleRoutes.HOME) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (TrubbleReminderNotifications.hasNotificationPermission(context)) {
                    if (!uiState.preferences.notificationPermissionAsked) {
                        viewModel.markNotificationPermissionAsked()
                    }
                    viewModel.triggerWelcomeNotificationIfReady()
                } else if (uiState.preferences.musicRemindersEnabled && !uiState.preferences.notificationPermissionAsked) {
                    viewModel.markNotificationPermissionAsked()
                    oneTimeNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            } else {
                viewModel.triggerWelcomeNotificationIfReady()
            }
        }
    }

    val primaryRoutes = remember { TrubbleMainTabs.map { it.route }.toSet() }
    val showBottomNav = currentRoute in primaryRoutes
    val hideMiniPlayerRoutes = remember {
        setOf(
            TrubbleRoutes.PLAYER,
            TrubbleRoutes.LYRICS,
            TrubbleRoutes.QUEUE,
            TrubbleRoutes.SLEEP_TIMER,
            TrubbleRoutes.EQUALIZER
        )
    }
    val showMiniPlayer = playerState.currentTrack != null && currentRoute !in hideMiniPlayerRoutes

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    TrubbleTheme(preferences = uiState.preferences) {
    CompositionLocalProvider(LocalLiquidGlassIntensity provides uiState.preferences.liquidGlassIntensity) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CloudWhiteBg)
    ) {
        val isWideScreen = maxWidth >= 700.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isWideScreen && showBottomNav) {
                NavigationRail(
                    containerColor = PureWhiteSurface,
                    contentColor = SlateInk,
                    header = {
                        Box(modifier = Modifier.padding(vertical = 16.dp)) {
                            TrubbleLogoMark(size = 44.dp)
                        }
                    },
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(Modifier.height(12.dp))
                    TrubbleMainTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = CloudBlueDeep,
                                selectedTextColor = CloudBlueDeep,
                                unselectedIconColor = SlateCoolGrey,
                                unselectedTextColor = SlateCoolGrey,
                                indicatorColor = CloudBlueTint
                            )
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                val tabIndexMap = remember {
                    TrubbleMainTabs.mapIndexed { idx, tab -> tab.route to idx }.toMap()
                }

                NavHost(
                    navController = navController,
                    startDestination = TrubbleRoutes.HOME,
                    modifier = Modifier.fillMaxSize(),
                    enterTransition = {
                        val fromIdx = tabIndexMap[initialState.destination.route]
                        val toIdx = tabIndexMap[targetState.destination.route]
                        if (fromIdx != null && toIdx != null && fromIdx != toIdx) {
                            val dir = if (toIdx > fromIdx) 1 else -1
                            slideInHorizontally(
                                initialOffsetX = { fullW -> dir * (fullW / 5) },
                                animationSpec = tween(260, easing = FastOutSlowInEasing)
                            ) + fadeIn(tween(240))
                        } else {
                            fadeIn(tween(220, easing = FastOutSlowInEasing))
                        }
                    },
                    exitTransition = {
                        val fromIdx = tabIndexMap[initialState.destination.route]
                        val toIdx = tabIndexMap[targetState.destination.route]
                        if (fromIdx != null && toIdx != null && fromIdx != toIdx) {
                            val dir = if (toIdx > fromIdx) -1 else 1
                            slideOutHorizontally(
                                targetOffsetX = { fullW -> dir * (fullW / 5) },
                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                            ) + fadeOut(tween(180))
                        } else {
                            fadeOut(tween(180, easing = FastOutSlowInEasing))
                        }
                    }
                ) {
                    composable(TrubbleRoutes.HOME) {
                        HomeScreen(
                            uiState = uiState,
                            playerState = playerState,
                            isRefreshing = isRefreshingHome,
                            isLoadingMore = viewModel.isLoadingMoreHome.collectAsStateWithLifecycle().value,
                            loadMoreError = viewModel.homeLoadMoreError.collectAsStateWithLifecycle().value,
                            initialScrollIndex = viewModel.savedHomeScrollIndex,
                            initialScrollOffset = viewModel.savedHomeScrollOffset,
                            onSaveScrollPosition = { index, offset ->
                                viewModel.savedHomeScrollIndex = index
                                viewModel.savedHomeScrollOffset = offset
                            },
                            onLoadMore = { viewModel.loadMoreHomeFeed(manualRetry = false) },
                            onRetryLoadMore = { viewModel.loadMoreHomeFeed(manualRetry = true) },
                            onBannerClick = { sectionKey ->
                                viewModel.prepareBannerDestination(sectionKey)
                                navController.navigate(TrubbleRoutes.sectionSeeAll(sectionKey))
                            },
                            onPlayTrack = { track, queue, label ->
                                viewModel.playTrack(track, queue, playingFrom = label)
                            },
                            onPlayHeroChart = { chart ->
                                viewModel.playHeroChart(chart)
                            },
                            onSelectMoodChip = viewModel::selectHomeMood,
                            onOpenAlbum = { navController.navigate(TrubbleRoutes.albumDetail(it)) },
                            onOpenArtist = { navController.navigate(TrubbleRoutes.artistDetail(it)) },
                            onOpenPlaylist = { navController.navigate(TrubbleRoutes.playlistDetail(it)) },
                            onOpenSeeAll = { navController.navigate(TrubbleRoutes.sectionSeeAll(it)) },
                            onOpenSearch = { navigateToTab(TrubbleRoutes.SEARCH) },
                            onOpenSleepTimer = { showSleepTimerSheet = true },
                            onOpenStats = { navController.navigate(TrubbleRoutes.LISTENING_STATS) },
                            onOpenSettings = { navigateToTab(TrubbleRoutes.SETTINGS) },
                            onRefreshCatalogue = { viewModel.refreshOnlineCatalogue(isPullToRefresh = false) },
                            onPullToRefresh = { viewModel.refreshOnlineCatalogue(isPullToRefresh = true) },
                            onTrackOptions = { optionsTrack = it },
                            onTriggerNotification = viewModel::sendTestReminderNotification
                        )
                    }

                    composable(TrubbleRoutes.SEARCH) {
                        SearchScreen(
                            query = searchQuery,
                            searchState = searchState,
                            uiState = uiState,
                            playerState = playerState,
                            onQueryChange = viewModel::updateSearchQuery,
                            onCommitQuery = viewModel::commitSearchQuery,
                            onRetrySearch = viewModel::retrySearch,
                            onLoadMoreResults = viewModel::loadMoreSearchResults,
                            onRemoveHistory = viewModel::removeSearchHistory,
                            onClearHistory = viewModel::clearSearchHistory,
                            onPlayTrack = { track, queue, label ->
                                viewModel.playTrack(track, queue, playingFrom = label)
                            },
                            onOpenArtist = { navController.navigate(TrubbleRoutes.artistDetail(it)) },
                            onOpenAlbum = { navController.navigate(TrubbleRoutes.albumDetail(it)) },
                            onOpenPlaylist = { navController.navigate(TrubbleRoutes.playlistDetail(it)) },
                            onTrackOptions = { optionsTrack = it },
                            onVoiceUnavailable = { viewModel.showMessage("Voice search is unavailable on this device") },
                            onOpenEqualizer = { navController.navigate(TrubbleRoutes.EQUALIZER) }
                        )
                    }

                    composable(TrubbleRoutes.LIBRARY) {
                        LibraryScreen(
                            uiState = uiState,
                            playerState = playerState,
                            isScanningLocalAudio = isScanningLocalAudio,
                            onScanLocalAudio = { viewModel.scanLocalPhoneAudio(showToast = true) },
                            onOpenSearch = { navigateToTab(TrubbleRoutes.SEARCH) },
                            onOpenLikedSongs = { navController.navigate(TrubbleRoutes.LIKED_SONGS) },
                            onOpenOfflineDownloads = { navController.navigate(TrubbleRoutes.OFFLINE) },
                            onOpenLocalMusic = { navController.navigate(TrubbleRoutes.LOCAL) },
                            onOpenHistory = { navController.navigate(TrubbleRoutes.LISTENING_HISTORY) },
                            onOpenStats = { navController.navigate(TrubbleRoutes.LISTENING_STATS) },
                            onOpenSettings = { navigateToTab(TrubbleRoutes.SETTINGS) },
                            onOpenCreatePlaylist = { navController.navigate(TrubbleRoutes.CREATE_PLAYLIST) },
                            onImportPlaylistText = viewModel::importPlaylistFromText,
                            onOpenPlaylist = { navController.navigate(TrubbleRoutes.playlistDetail(it)) },
                            onOpenAlbum = { navController.navigate(TrubbleRoutes.albumDetail(it)) },
                            onOpenArtist = { navController.navigate(TrubbleRoutes.artistDetail(it)) },
                            onPlayTrack = { track, queue, label ->
                                viewModel.playTrack(track, queue, playingFrom = label)
                            },
                            onTrackOptions = { optionsTrack = it }
                        )
                    }

                    composable(TrubbleRoutes.LOCAL) {
                        LocalTracksScreen(
                            uiState = uiState,
                            playerState = playerState,
                            isScanningLocalAudio = isScanningLocalAudio,
                            onScanLocalAudio = { viewModel.scanLocalPhoneAudio(showToast = true) },
                            showBackButton = true,
                            onBack = { navController.popBackStack() },
                            onImportUris = viewModel::importLocalAudioUris,
                            onRemoveLocalTrack = viewModel::removeLocalTrack,
                            onPlayTrack = { track, queue, label ->
                                viewModel.playTrack(track, queue, playingFrom = label)
                            },
                            onTrackOptions = { optionsTrack = it }
                        )
                    }

                    composable(TrubbleRoutes.OFFLINE) {
                        OfflineTabScreen(
                            uiState = uiState,
                            playerState = playerState,
                            showBackButton = true,
                            onBack = { navController.popBackStack() },
                            onPlayTrack = { track, queue, label ->
                                viewModel.playTrack(track, queue, playingFrom = label)
                            },
                            onStartDownload = viewModel::startDownload,
                            onCancelDownload = viewModel::cancelDownload,
                            onRetryDownload = viewModel::retryDownload,
                            onRemoveDownload = viewModel::removeDownload,
                            onClearAllDownloads = viewModel::clearAllDownloads,
                            onTrackOptions = { optionsTrack = it }
                        )
                    }

                    // Full-Screen Now Playing with Hero-like Flutter Spring Expansion
                    composable(
                        route = TrubbleRoutes.PLAYER,
                        enterTransition = {
                            slideInVertically(
                                initialOffsetY = { it / 2 },
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                            ) + fadeIn(tween(260)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260))
                        },
                        exitTransition = {
                            slideOutVertically(
                                targetOffsetY = { it / 2 },
                                animationSpec = tween(240, easing = FastOutSlowInEasing)
                            ) + fadeOut(tween(200)) + scaleOut(targetScale = 0.95f, animationSpec = tween(200))
                        }
                    ) {
                        val currentTrack = playerState.currentTrack
                        FullPlayerScreen(
                            playerState = playerState,
                            positionMsFlow = viewModel.playbackPositionMs,
                            preferences = uiState.preferences,
                            isLiked = currentTrack != null && currentTrack.id in uiState.likedTrackIds,
                            downloadStatus = currentTrack?.let { uiState.downloads[it.id]?.status } ?: DownloadStatus.NOT_DOWNLOADED,
                            onBack = { navController.popBackStack() },
                            onPlayPause = viewModel.playerController::togglePlayPause,
                            onNext = viewModel.playerController::nextTrack,
                            onPrevious = viewModel.playerController::previousTrack,
                            onSeek = viewModel.playerController::seekTo,
                            onSeekRelative = viewModel.playerController::seekRelative,
                            onToggleShuffle = viewModel.playerController::toggleShuffle,
                            onCycleRepeat = viewModel.playerController::cycleRepeatMode,
                            onToggleLike = { currentTrack?.let { viewModel.toggleLikeTrack(it.id) } },
                            onDownloadOrRemove = {
                                currentTrack?.let { tr ->
                                    if (uiState.downloads[tr.id]?.status == DownloadStatus.COMPLETED) {
                                        viewModel.removeDownload(tr.id)
                                    } else {
                                        viewModel.startDownload(tr)
                                    }
                                }
                            },
                            onSetPlaybackSpeed = viewModel::setPlaybackSpeed,
                            onSetPlaybackPitch = viewModel::setPlaybackPitch,
                            onResetSpeedAndPitch = viewModel::resetSpeedAndPitch,
                            onToggleSlowedReverb = viewModel::setSlowedReverb,
                            onToggleAutoplay = viewModel::setAutoplay,
                            onStopAutoplay = viewModel::stopAutoplay,
                            onSkipToQueueIndex = viewModel.playerController::skipToQueueIndex,
                            onMoveQueueItem = viewModel.playerController::moveQueueItem,
                            onRemoveQueueItem = viewModel.playerController::removeFromQueue,
                            onOpenLyrics = { navController.navigate(TrubbleRoutes.LYRICS) },
                            onOpenSleepTimer = { showSleepTimerSheet = true },
                            onOpenEqualizer = { navController.navigate(TrubbleRoutes.EQUALIZER) },
                            onShareTrack = { shareSheetTrack = it },
                            onOpenArtist = { navController.navigate(TrubbleRoutes.artistDetail(it)) },
                            onRetryPlayback = viewModel.playerController::retryPlayback,
                            onOpenOptions = { optionsTrack = it }
                        )
                    }

                    composable(
                        route = TrubbleRoutes.LYRICS,
                        enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Up, tween(280)) + fadeIn(tween(220)) },
                        exitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Down, tween(240)) + fadeOut(tween(180)) }
                    ) {
                        LyricsScreen(
                            playerState = playerState,
                            positionMsFlow = viewModel.playbackPositionMs,
                            onBack = { navController.popBackStack() },
                            onSeek = viewModel.playerController::seekTo,
                            onRefreshLyrics = viewModel::refreshLyricsForCurrentTrack,
                            onShowMessage = viewModel::showMessage,
                            onPlayPause = viewModel.playerController::togglePlayPause,
                            onNext = viewModel.playerController::nextTrack,
                            onPrevious = viewModel.playerController::previousTrack,
                            onToggleShuffle = viewModel.playerController::toggleShuffle,
                            onCycleRepeat = viewModel.playerController::cycleRepeatMode
                        )
                    }

                    composable(TrubbleRoutes.SLEEP_TIMER) {
                        SleepTimerScreen(
                            playerState = playerState,
                            onBack = { navController.popBackStack() },
                            onSetMinutes = { mins ->
                                viewModel.playerController.setSleepTimerMinutes(mins)
                                viewModel.showMessage("Sleep timer set for ${mins}m with 10s fade-out")
                            },
                            onSetCustomDurationMs = viewModel::setSleepTimerDurationMs,
                            onExtendMinutes = viewModel::extendSleepTimer,
                            onSetEndOfTrack = {
                                viewModel.playerController.setSleepTimerEndOfTrack()
                                viewModel.showMessage("Playback will pause at end of current song")
                            },
                            onCancel = {
                                viewModel.playerController.cancelSleepTimer()
                                viewModel.showMessage("Sleep timer cancelled")
                            }
                        )
                    }

                    composable(TrubbleRoutes.QUEUE) {
                        QueueScreen(
                            playerState = playerState,
                            autoplayEnabled = uiState.preferences.autoplayEnabled,
                            onBack = { navController.popBackStack() },
                            onToggleAutoplay = viewModel::setAutoplay,
                            onStopAutoplay = viewModel::stopAutoplay,
                            onSkipToIndex = viewModel.playerController::skipToQueueIndex,
                            onMoveItem = viewModel.playerController::moveQueueItem,
                            onRemoveItem = viewModel.playerController::removeFromQueue
                        )
                    }

                    composable(TrubbleRoutes.EQUALIZER) {
                        EqualizerScreen(
                            preferences = uiState.preferences,
                            onBack = { navController.popBackStack() },
                            onToggleEqEnabled = viewModel::setEqEnabled,
                            onSelectPreset = viewModel::setEqualizerPreset,
                            onSetBandLevel = viewModel::setCustomEqBand,
                            onToggleSlowedReverb = viewModel::setSlowedReverb,
                            onSetBassBoost = viewModel::setBassBoost,
                            onSetVirtualizer = viewModel::setVirtualizer,
                            onSetSpeed = viewModel::setPlaybackSpeed,
                            onSetPitch = viewModel::setPlaybackPitch,
                            onResetSpeedAndPitch = viewModel::resetSpeedAndPitch
                        )
                    }

                    composable(TrubbleRoutes.LIKED_SONGS) {
                        LikedSongsScreen(
                            uiState = uiState,
                            playerState = playerState,
                            onBack = { navController.popBackStack() },
                            onPlayTrack = { tr, q, label -> viewModel.playTrack(tr, q, playingFrom = label) },
                            onPlayAll = { list, shuf -> viewModel.playQueue(list, 0, shuf, playingFrom = "Liked Songs") },
                            onTrackOptions = { optionsTrack = it }
                        )
                    }

                    composable(TrubbleRoutes.LISTENING_HISTORY) {
                        ListeningHistoryScreen(
                            uiState = uiState,
                            playerState = playerState,
                            onBack = { navController.popBackStack() },
                            onClearHistory = viewModel::clearHistory,
                            onPlayTrack = { tr, q, label -> viewModel.playTrack(tr, q, playingFrom = label) },
                            onTrackOptions = { optionsTrack = it }
                        )
                    }

                    composable(TrubbleRoutes.LISTENING_STATS) {
                        ListeningStatsScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onPlayTrack = { tr, q, label -> viewModel.playTrack(tr, q, playingFrom = label) }
                        )
                    }

                    composable(TrubbleRoutes.SETTINGS) {
                        SettingsScreen(
                            uiState = uiState,
                            playerState = playerState,
                            deviceSyncInfo = deviceSyncInfo,
                            showBackButton = true,
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navigateToTab(TrubbleRoutes.HOME)
                                }
                            },
                            onSetAudioQuality = viewModel::setAudioQuality,
                            onToggleAutoplay = viewModel::setAutoplay,
                            onSetAutoplayVariety = viewModel::setAutoplayVariety,
                            onSetCrossfade = viewModel::setCrossfade,
                            onToggleGapless = viewModel::setGaplessPlayback,
                            onToggleAutomix = viewModel::setAutomixEnabled,
                            onToggleAudioNormalization = { enabled -> viewModel.setAudioNormalization(enabled) },
                            onSelectNormalizationLevel = { level -> viewModel.setAudioNormalization(true, level) },
                            onToggleMonoAudio = viewModel::setMonoAudioEnabled,
                            onSetBassBoost = viewModel::setBassBoost,
                            onSetVirtualizer = viewModel::setVirtualizer,
                            onSetPlaybackSpeed = viewModel::setPlaybackSpeed,
                            onToggleSlowedReverb = viewModel::setSlowedReverb,
                            onSetSleepTimerMinutes = viewModel::setSleepTimerMinutes,
                            onSetSleepTimerEndOfTrack = viewModel::setSleepTimerEndOfTrack,
                            onCancelSleepTimer = viewModel::cancelSleepTimer,
                            onSetWifiQuality = viewModel::setWifiStreamingQuality,
                            onSetCellularQuality = viewModel::setCellularStreamingQuality,
                            onToggleAutoAdjustQuality = viewModel::setAutoAdjustQuality,
                            onToggleDataSaver = viewModel::setDataSaverEnabled,
                            onSetLiquidGlassIntensity = viewModel::setLiquidGlassIntensity,
                            onSetAccentColorPreset = viewModel::setAccentColorPreset,
                            onSetBackgroundThemeMode = viewModel::setBackgroundThemeMode,
                            onSetNowPlayingArtworkStyle = viewModel::setNowPlayingArtworkStyle,
                            onToggleDynamicAmbientGlow = viewModel::setDynamicAmbientGlow,
                            onToggleSharp4kCoverMode = viewModel::setSharp4kCoverMode,
                            onSetListDensity = viewModel::setListDensity,
                            onSetButtonShape = viewModel::setButtonShape,
                            onToggleAllowExplicit = viewModel::setAllowExplicitContent,
                            onToggleShowLocalAudio = viewModel::setShowLocalAudioFiles,
                            onRescanLocalAudio = { viewModel.scanLocalPhoneAudio(showToast = true) },
                            onClearCache = viewModel::clearAppCache,
                            onTogglePrivateSession = viewModel::setPrivateSession,
                            onClearSearchHistory = viewModel::clearSearchHistory,
                            onClearListeningHistory = viewModel::clearHistory,
                            onToggleAutoLyrics = viewModel::setAutoFetchLyrics,
                            onToggleMusicReminders = viewModel::setMusicRemindersEnabled,
                            onSendTestReminder = viewModel::sendTestReminderNotification,
                            onMarkNotificationPermissionAsked = viewModel::markNotificationPermissionAsked,
                            onOpenEqualizer = { navController.navigate(TrubbleRoutes.EQUALIZER) },
                            onOpenOfflineDownloads = { navController.navigate(TrubbleRoutes.OFFLINE) },
                            onOpenLocalMusic = { navController.navigate(TrubbleRoutes.LOCAL) },
                            onOpenStats = { navController.navigate(TrubbleRoutes.LISTENING_STATS) },
                            onClearAllDownloads = viewModel::clearAllDownloads,
                            onExportBackupJson = viewModel::exportLibraryJson,
                            onImportBackupJson = viewModel::importLibraryJson,
                            onToggleAlsoSaveToMusicFolder = viewModel::setAlsoSaveToMusicFolder,
                            ytMusicStatus = viewModel.ytMusicStatus.collectAsStateWithLifecycle().value,
                            onShowMessage = viewModel::showMessage
                        )
                    }

                    composable(
                        route = TrubbleRoutes.SECTION_SEE_ALL,
                        arguments = listOf(navArgument("sectionKey") { type = NavType.StringType })
                    ) { entry ->
                        val sectionKey = entry.arguments?.getString("sectionKey").orEmpty()
                        val overrideTracks = when (sectionKey) {
                            "trending", "trending_now" -> viewModel.chartsFullTracks.collectAsStateWithLifecycle().value
                            "new_releases" -> viewModel.newReleasesFullTracks.collectAsStateWithLifecycle().value
                            "daily_mixes" -> viewModel.dailyMixesTracks.collectAsStateWithLifecycle().value
                            else -> emptyList()
                        }
                        SectionSeeAllScreen(
                            sectionKey = sectionKey,
                            uiState = uiState,
                            playerState = playerState,
                            overrideTracks = overrideTracks,
                            onBack = { navController.popBackStack() },
                            onPlayTrack = { tr, q, label -> viewModel.playTrack(tr, q, playingFrom = label) },
                            onPlayAll = { list, shuf, label -> viewModel.playQueue(list, 0, shuf, playingFrom = label) },
                            onTrackOptions = { optionsTrack = it }
                        )
                    }

                    composable(
                        route = TrubbleRoutes.MOOD_PLAYLISTS,
                        arguments = listOf(navArgument("moodName") { type = NavType.StringType })
                    ) { entry ->
                        val name = entry.arguments?.getString("moodName").orEmpty()
                        val mood = enumValues<MoodCategory>().firstOrNull { it.name.equals(name, true) } ?: MoodCategory.CHILL
                        MoodPlaylistsScreen(
                            mood = mood,
                            uiState = uiState,
                            playerState = playerState,
                            onBack = { navController.popBackStack() },
                            onPlayTrack = { tr, q, label -> viewModel.playTrack(tr, q, playingFrom = label) },
                            onTrackOptions = { optionsTrack = it }
                        )
                    }

                    composable(
                        route = TrubbleRoutes.ALBUM_DETAIL,
                        arguments = listOf(navArgument("albumId") { type = NavType.StringType })
                    ) { entry ->
                        val albumId = entry.arguments?.getString("albumId").orEmpty()
                        AlbumDetailScreen(
                            albumId = albumId,
                            uiState = uiState,
                            playerState = playerState,
                            onBack = { navController.popBackStack() },
                            onToggleSaveAlbum = viewModel::toggleSaveAlbum,
                            onPlayTrack = { tr, q, label -> viewModel.playTrack(tr, q, playingFrom = label) },
                            onPlayAll = { list, shuf, label -> viewModel.playQueue(list, 0, shuf, playingFrom = label) },
                            onDownloadAll = { list, label -> viewModel.downloadAllTracks(list, label) },
                            onTrackOptions = { optionsTrack = it }
                        )
                    }

                    composable(
                        route = TrubbleRoutes.ARTIST_DETAIL,
                        arguments = listOf(navArgument("artistId") { type = NavType.StringType })
                    ) { entry ->
                        val artistId = entry.arguments?.getString("artistId").orEmpty()
                        ArtistDetailScreen(
                            artistId = artistId,
                            uiState = uiState,
                            playerState = playerState,
                            onBack = { navController.popBackStack() },
                            onToggleFollow = viewModel::toggleFollowArtist,
                            onLoadArtistTracks = viewModel::loadArtistTopTracks,
                            onPlayTrack = { tr, q, label -> viewModel.playTrack(tr, q, playingFrom = label) },
                            onPlayAll = { list, shuf, label -> viewModel.playQueue(list, 0, shuf, playingFrom = label) },
                            onTrackOptions = { optionsTrack = it }
                        )
                    }

                    composable(
                        route = TrubbleRoutes.PLAYLIST_DETAIL,
                        arguments = listOf(navArgument("playlistId") { type = NavType.StringType })
                    ) { entry ->
                        val playlistId = entry.arguments?.getString("playlistId").orEmpty()
                        PlaylistDetailScreen(
                            playlistId = playlistId,
                            uiState = uiState,
                            playerState = playerState,
                            onBack = { navController.popBackStack() },
                            onEditPlaylist = { navController.navigate(TrubbleRoutes.editPlaylist(it)) },
                            onDeletePlaylist = viewModel::deletePlaylist,
                            onRemoveTrack = viewModel::removeTrackFromPlaylist,
                            onReorderTrack = viewModel::reorderPlaylistTrack,
                            onPlayTrack = { tr, q, label -> viewModel.playTrack(tr, q, playingFrom = label) },
                            onPlayAll = { list, shuf, label -> viewModel.playQueue(list, 0, shuf, playingFrom = label) },
                            onDownloadAll = { list, label -> viewModel.downloadAllTracks(list, label) },
                            onTrackOptions = { optionsTrack = it }
                        )
                    }

                    composable(TrubbleRoutes.CREATE_PLAYLIST) {
                        CreateEditPlaylistScreen(
                            existingPlaylistId = null,
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onSave = { title, desc, isPub -> viewModel.createPlaylist(title, desc, isPub, null) }
                        )
                    }

                    composable(
                        route = TrubbleRoutes.EDIT_PLAYLIST,
                        arguments = listOf(navArgument("playlistId") { type = NavType.StringType })
                    ) { entry ->
                        val pid = entry.arguments?.getString("playlistId").orEmpty()
                        CreateEditPlaylistScreen(
                            existingPlaylistId = pid,
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onSave = { title, desc, isPub -> viewModel.updatePlaylist(pid, title, desc, isPub, null) }
                        )
                    }
                }

                // Offline / Poor Connection Retry Banner (keeps Downloads & Local Music accessible)
                androidx.compose.animation.AnimatedVisibility(
                    visible = !uiState.isOnline,
                    enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(220)),
                    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(180)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .trubbleTopSafePadding(extraTop = 10.dp)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = PureWhiteSurface,
                        border = BorderStroke(1.dp, CloudBlueBorder),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("offline_connectivity_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WifiOff,
                                contentDescription = "Offline",
                                tint = CloudBlueDeep,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "You're offline · Downloads & Local Music still work",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = SlateInk,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = viewModel::retryConnectivity,
                                shape = CircleShape,
                                color = CloudBlueTint,
                                border = BorderStroke(1.dp, CloudBlueBorder),
                                modifier = Modifier.testTag("offline_retry_button")
                            ) {
                                Text(
                                    text = "Retry",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CloudBlueDeep,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom Overlay: Floating Pure White Mini-Player + 5-Tab Cloud White Bottom Navigation Bar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    AnimatedVisibility(
                        visible = showMiniPlayer,
                        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(220)),
                        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(180))
                    ) {
                        val currentTrack = playerState.currentTrack
                        if (currentTrack != null) {
                            TrubbleMiniPlayer(
                                playerState = playerState,
                                positionMsFlow = viewModel.playbackPositionMs,
                                isLiked = currentTrack.id in uiState.likedTrackIds,
                                onOpenPlayer = { navController.navigate(TrubbleRoutes.PLAYER) },
                                onPlayPause = viewModel.playerController::togglePlayPause,
                                onNext = viewModel.playerController::nextTrack,
                                onPrevious = viewModel.playerController::previousTrack,
                                onToggleLike = { viewModel.toggleLikeTrack(currentTrack.id) },
                                modifier = Modifier.then(
                                    if (!showBottomNav || isWideScreen) Modifier.navigationBarsPadding() else Modifier
                                )
                            )
                        }
                    }

                    if (!isWideScreen && showBottomNav) {
                        TrubbleCloudBottomBar(
                            currentRoute = currentRoute,
                            onSelectTab = ::navigateToTab
                        )
                    }
                }

                // Clean Pure White Toast Snackbar
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            bottom = when {
                                showMiniPlayer && showBottomNav && !isWideScreen -> 154.dp
                                showBottomNav && !isWideScreen -> 88.dp
                                showMiniPlayer -> 92.dp
                                else -> 24.dp
                            },
                            start = 16.dp,
                            end = 16.dp
                        )
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = CharcoalSlate,
                        contentColor = PureSnow,
                        actionColor = VividViolet,
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }
        }
    } // end BoxWithConstraints
    } // end CompositionLocalProvider
    } // end TrubbleTheme

    // Shared Track Options Bottom Sheet
    optionsTrack?.let { tr ->
        TrackOptionsSheet(
            track = tr,
            isLiked = tr.id in uiState.likedTrackIds,
            downloadStatus = uiState.downloads[tr.id]?.status ?: DownloadStatus.NOT_DOWNLOADED,
            onDismiss = { optionsTrack = null },
            onToggleLike = { viewModel.toggleLikeTrack(tr.id) },
            onPlayNext = {
                viewModel.playerController.playNext(tr)
                viewModel.showMessage("Playing \"${tr.title}\" next")
            },
            onAddToQueue = {
                viewModel.playerController.addToQueue(tr)
                viewModel.showMessage("Added to queue")
            },
            onStartRadio = { viewModel.startRadioFromTrack(tr) },
            onAddToPlaylist = { addToPlaylistTrack = tr },
            onDownloadOrRemove = {
                if (uiState.downloads[tr.id]?.status == DownloadStatus.COMPLETED) {
                    viewModel.removeDownload(tr.id)
                } else {
                    viewModel.startDownload(tr)
                }
            },
            onGoToArtist = { navController.navigate(TrubbleRoutes.artistDetail(tr.artistId)) },
            onGoToAlbum = { navController.navigate(TrubbleRoutes.albumDetail(tr.albumId)) },
            onShare = { shareSheetTrack = tr },
            onReport = { reportTrack = tr },
            onOpenEqualizer = { navController.navigate(TrubbleRoutes.EQUALIZER) },
            onOpenSleepTimer = { showSleepTimerSheet = true },
            onOpenSpeedFx = { navController.navigate(TrubbleRoutes.EQUALIZER) },
            crossfadeSeconds = uiState.preferences.crossfadeSeconds,
            onChangeCrossfade = viewModel::setCrossfade
        )
    }

    if (showSleepTimerSheet) {
        SleepTimerBottomSheet(
            playerState = playerState,
            onDismiss = { showSleepTimerSheet = false },
            onSetMinutes = { mins ->
                viewModel.playerController.setSleepTimerMinutes(mins)
                viewModel.showMessage("Sleep timer set for ${mins}m with 10s fade-out")
            },
            onSetCustomDurationMs = viewModel::setSleepTimerDurationMs,
            onExtendMinutes = viewModel::extendSleepTimer,
            onSetEndOfTrack = {
                viewModel.playerController.setSleepTimerEndOfTrack()
                viewModel.showMessage("Playback will pause at end of current song")
            },
            onCancel = {
                viewModel.playerController.cancelSleepTimer()
                viewModel.showMessage("Sleep timer cancelled")
            }
        )
    }

    shareSheetTrack?.let { tr ->
        ShareTrackBottomSheet(
            track = tr,
            onDismiss = { shareSheetTrack = null },
            onShowMessage = viewModel::showMessage
        )
    }

    addToPlaylistTrack?.let { tr ->
        AddToPlaylistDialog(
            track = tr,
            userPlaylists = uiState.userPlaylists,
            onDismiss = { addToPlaylistTrack = null },
            onSelectPlaylist = { pid -> viewModel.addTrackToPlaylist(pid, tr.id) },
            onCreateNewPlaylist = { navController.navigate(TrubbleRoutes.CREATE_PLAYLIST) }
        )
    }

    reportTrack?.let { tr ->
        ReportIssueDialog(
            contentTitle = tr.title,
            onDismiss = { reportTrack = null },
            onSubmit = { reason -> viewModel.submitModerationReport(tr.id, tr.title, reason) }
        )
    }
}

/**
 * 4-Tab Floating Liquid Glass Bottom Navigation Bar with smooth GPU sliding Vibrant Orange indicator.
 */
@Composable
private fun TrubbleCloudBottomBar(
    currentRoute: String?,
    onSelectTab: (String) -> Unit
) {
    val selectedIndex = TrubbleMainTabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(28.dp),
            darkGlassColor = Color(0xDC121216),
            tintColor = Color(0x2218181B),
            frostOverlayColor = Color(0x18FFFFFF),
            accentGlow = true,
            shadowElevation = 18.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                val tabWidth = maxWidth / TrubbleMainTabs.size.coerceAtLeast(1)
                val pillWidth = 48.dp
                val pillOffset by animateDpAsState(
                    targetValue = tabWidth * selectedIndex + (tabWidth - pillWidth) / 2f,
                    animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow),
                    label = "nav_pill_offset"
                )

                // Smooth GPU sliding Vibrant Orange glass pill behind active tab icon
                Box(
                    modifier = Modifier
                        .offset(x = pillOffset, y = 2.dp)
                        .width(pillWidth)
                        .height(30.dp)
                        .clip(CircleShape)
                        .background(ElectricIndigo.copy(alpha = 0.24f))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrubbleMainTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        val tint by animateColorAsState(
                            targetValue = if (selected) VividViolet else CoolZinc,
                            animationSpec = tween(180),
                            label = "nav_tab_tint"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.12f else 1.0f,
                            animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                            label = "nav_icon_scale"
                        )
                        val interactionSource = remember { MutableInteractionSource() }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = { onSelectTab(tab.route) }
                                )
                                .padding(vertical = 4.dp)
                                .testTag(tab.testTag),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier
                                    .size(23.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = tint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
