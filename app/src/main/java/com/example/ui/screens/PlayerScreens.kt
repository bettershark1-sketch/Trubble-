package com.example.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.model.DownloadStatus
import com.example.data.model.EqualizerPreset
import com.example.data.model.NowPlayingArtworkStyle
import com.example.data.model.PlayerUiState
import com.example.data.model.RepeatMode
import com.example.data.model.Track
import com.example.data.model.UserPreferences
import com.example.ui.components.AnimatedEqualizerBars
import com.example.ui.components.AnimatedHeartButton
import com.example.ui.components.DynamicAlbumArtBackdrop
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.IsolatedPlaybackSeekbar
import com.example.ui.components.LiquidGlassCircleButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LyricsCardTheme
import com.example.ui.components.LyricsShareCardExporter
import com.example.ui.components.SleekBlueSeekBar
import com.example.ui.components.TrubbleArtwork
import com.example.ui.components.YtStreamDebugDialog
import com.example.ui.components.fallbackArtworkUrlFor
import com.example.ui.components.formatDuration
import com.example.ui.components.tactilePressScale
import com.example.ui.components.trubbleTopSafePadding
import com.example.ui.components.upgradeArtworkUrlToHd
import com.example.ui.theme.CharcoalSlate
import com.example.ui.theme.CloudBlue
import com.example.ui.theme.CloudBlueBorder
import com.example.ui.theme.CloudBlueBright
import com.example.ui.theme.CloudBlueDeep
import com.example.ui.theme.CloudBlueSoftWash
import com.example.ui.theme.CloudBlueTint
import com.example.ui.theme.CloudGlassSheetBg
import com.example.ui.theme.CloudHairline
import com.example.ui.theme.CloudSurfaceCool
import com.example.ui.theme.CloudWhiteBg
import com.example.ui.theme.CoolZinc
import com.example.ui.theme.EditorialError
import com.example.ui.theme.EditorialErrorTint
import com.example.ui.theme.EditorialSuccess
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.IndigoBorder
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoGlowTint
import com.example.ui.theme.IndigoSoftWash
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianDivider
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.PureSnow
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SlateCoolGrey
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftGraphite
import com.example.ui.theme.VividViolet
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FullPlayerScreen(
    playerState: PlayerUiState,
    positionMsFlow: StateFlow<Long>,
    preferences: UserPreferences,
    isLiked: Boolean,
    downloadStatus: DownloadStatus,
    onBack: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onDownloadOrRemove: () -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onSetPlaybackPitch: (Float) -> Unit,
    onResetSpeedAndPitch: () -> Unit,
    onToggleSlowedReverb: (Boolean) -> Unit,
    onToggleAutoplay: (Boolean) -> Unit,
    onStopAutoplay: () -> Unit = {},
    onSkipToQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onShareTrack: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    onRetryPlayback: () -> Unit,
    onOpenOptions: (Track) -> Unit
) {
    val track = playerState.currentTrack
    if (track == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
        ) {
            EditorialTopBar(title = "Now Playing", onBack = onBack)
            EditorialEmptyState(
                icon = Icons.Rounded.GraphicEq,
                title = "Nothing playing yet",
                subtitle = "Pick any song from Home or Explore to start listening.",
                actionLabel = "Go Back",
                onAction = onBack
            )
        }
        return
    }

    val context = LocalContext.current
    var isDisliked by remember(track.id) { mutableStateOf(false) }

    var swipeDelta by remember { mutableFloatStateOf(0f) }
    var dismissDragY by remember { mutableFloatStateOf(0f) }
    var showHeartBurst by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showAudioOutputSheet by remember { mutableStateOf(false) }

    // Hardware AudioManager Volume Sync
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val maxVolume = remember(audioManager) {
        (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
    }
    var volumeFraction by remember(audioManager) {
        val current = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxVolume / 2)
        mutableFloatStateOf((current.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f))
    }

    DisposableEffect(context, audioManager, maxVolume) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val cur = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: return
                volumeFraction = (cur.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f)
            }
        }
        val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(receiver, filter)
            }
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(650L)
            showHeartBurst = false
        }
    }

    // Subtle slow breathing motion on full-bleed background artwork
    val motionTransition = rememberInfiniteTransition(label = "full_bleed_motion")
    val slowArtScale by motionTransition.animateFloat(
        initialValue = 1.04f,
        targetValue = 1.13f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = FastOutSlowInEasing),
            repeatMode = AnimRepeatMode.Reverse
        ),
        label = "bg_art_scale"
    )
    val vinylRotation by motionTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = AnimRepeatMode.Restart
        ),
        label = "vinyl_disc_rotation"
    )
    val effectiveBgScale = if (playerState.isPlaying) slowArtScale else 1.03f
    val animatedDismissY by animateFloatAsState(
        targetValue = dismissDragY.coerceIn(0f, 420f),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
        label = "player_dismiss_y"
    )
    val dismissScale = (1f - (animatedDismissY / 1600f)).coerceIn(0.92f, 1f)
    val artworkStyle = preferences.nowPlayingArtworkStyle
    val initialHdArtUrl = remember(track.artworkUrl, preferences.sharp4kCoverMode) {
        if (preferences.sharp4kCoverMode) upgradeArtworkUrlToHd(track.artworkUrl) else track.artworkUrl
    }
    var activeBgArtUrl by remember(initialHdArtUrl) { mutableStateOf(initialHdArtUrl) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .graphicsLayer {
                translationY = animatedDismissY
                scaleX = dismissScale
                scaleY = dismissScale
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dismissDragY > 170f) onBack()
                        dismissDragY = 0f
                    },
                    onDragCancel = { dismissDragY = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0f || dismissDragY > 0f) {
                            dismissDragY = (dismissDragY + dragAmount).coerceAtLeast(0f)
                        }
                    }
                )
            }
            .testTag("full_player_screen")
    ) {
        // 1. BACKGROUND CANVAS (Full-Bleed 4K Artwork OR Dynamic Ambient Glow Canvas)
        Box(modifier = Modifier.fillMaxSize()) {
            if (preferences.dynamicAmbientGlow) {
                DynamicAlbumArtBackdrop(
                    artworkUrl = activeBgArtUrl,
                    artworkRes = track.artworkRes,
                    isPlaying = playerState.isPlaying,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (artworkStyle == NowPlayingArtworkStyle.FULL_BLEED) {
                when {
                    !activeBgArtUrl.isNullOrBlank() -> {
                        val bgRequest = remember(activeBgArtUrl, preferences.sharp4kCoverMode) {
                            ImageRequest.Builder(context)
                                .data(activeBgArtUrl)
                                .apply {
                                    if (preferences.sharp4kCoverMode) {
                                        size(coil.size.Size.ORIGINAL)
                                    }
                                }
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .crossfade(280)
                                .build()
                        }
                        AsyncImage(
                            model = bgRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            onError = {
                                val fallback = fallbackArtworkUrlFor(activeBgArtUrl)
                                if (fallback != null && fallback != activeBgArtUrl) {
                                    activeBgArtUrl = fallback
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = effectiveBgScale
                                    scaleY = effectiveBgScale
                                }
                        )
                    }
                    track.artworkRes != null -> {
                        Image(
                            painter = painterResource(track.artworkRes),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = effectiveBgScale
                                    scaleY = effectiveBgScale
                                }
                        )
                    }
                }
            }

            // Clean dark bottom gradient scrim so controls stay razor-sharp in all 3 artwork styles
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to Color(0x4509090B),
                                0.14f to Color.Transparent,
                                0.48f to Color.Transparent,
                                0.68f to Color(0x9909090B),
                                0.86f to Color(0xE609090B),
                                1.00f to Color(0xF509090B)
                            )
                        )
                    )
            )
        }

        // 2. FOREGROUND LIQUID GLASS LAYOUT
        Column(
            modifier = Modifier
                .fillMaxSize()
                .trubbleTopSafePadding(extraTop = 10.dp)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimal Clean Top Bar: Collapse Button + Equalizer Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LiquidGlassCircleButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Collapse Player",
                    onClick = onBack,
                    size = 44.dp,
                    iconSize = 24.dp,
                    darkGlassColor = Color(0x7A141418),
                    testTag = "player_collapse_button"
                )

                LiquidGlassCircleButton(
                    icon = Icons.Rounded.GraphicEq,
                    contentDescription = "Equalizer",
                    onClick = onOpenEqualizer,
                    size = 44.dp,
                    iconSize = 20.dp,
                    iconTint = if (preferences.eqEnabled) ElectricIndigo else PureSnow,
                    darkGlassColor = Color(0x7A141418),
                    testTag = "player_eq_button"
                )
            }

            // Middle Artwork Stage (Full-Bleed open stage, Floating Rounded Card, or Vinyl Disc)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(track.id) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (swipeDelta < -85f) onNext()
                                else if (swipeDelta > 85f) onPrevious()
                                swipeDelta = 0f
                            },
                            onDragCancel = { swipeDelta = 0f },
                            onHorizontalDrag = { _, dragAmount -> swipeDelta += dragAmount }
                        )
                    }
                    .pointerInput(track.id, isLiked) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (!isLiked) onToggleLike()
                                showHeartBurst = true
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                when (artworkStyle) {
                    NowPlayingArtworkStyle.FULL_BLEED -> {
                        // Edge-to-edge full-bleed stage stays completely unobstructed
                    }
                    NowPlayingArtworkStyle.ROUNDED_CARD -> {
                        val cardScale by animateFloatAsState(
                            targetValue = if (playerState.isPlaying) 1.0f else 0.94f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
                            label = "floating_card_scale"
                        )
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(26.dp),
                            darkGlassColor = Color(0x5518181B),
                            accentGlow = preferences.dynamicAmbientGlow,
                            shadowElevation = 24.dp,
                            modifier = Modifier
                                .size(292.dp)
                                .graphicsLayer {
                                    scaleX = cardScale
                                    scaleY = cardScale
                                }
                                .testTag("player_artwork_rounded_card")
                        ) {
                            TrubbleArtwork(
                                artworkRes = track.artworkRes,
                                artworkUrl = activeBgArtUrl,
                                contentDescription = track.title,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp),
                                cornerRadius = 21.dp
                            )
                        }
                    }
                    NowPlayingArtworkStyle.VINYL_DISC -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(282.dp)
                                .graphicsLayer {
                                    rotationZ = if (playerState.isPlaying) vinylRotation else 0f
                                }
                                .testTag("player_artwork_vinyl_disc")
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val radius = size.minDimension / 2f
                                val center = Offset(size.width / 2f, size.height / 2f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0xFF1F1F24), Color(0xFF0A0A0D), Color(0xFF1A1A20)),
                                        center = center,
                                        radius = radius
                                    ),
                                    radius = radius,
                                    center = center
                                )
                                // Subtle studio vinyl record grooves
                                listOf(0.95f, 0.87f, 0.79f, 0.71f, 0.63f).forEach { frac ->
                                    drawCircle(
                                        color = Color(0x28E4E4E7),
                                        radius = radius * frac,
                                        center = center,
                                        style = Stroke(width = 1.2f)
                                    )
                                }
                                // Sleek Titanium metallic outer rim
                                drawCircle(
                                    color = Color(0x70D4D4D8),
                                    radius = radius - 2f,
                                    center = center,
                                    style = Stroke(width = 2.6f)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = CharcoalSlate,
                                border = BorderStroke(2.dp, ElectricIndigo.copy(alpha = 0.55f)),
                                modifier = Modifier.size(148.dp)
                            ) {
                                TrubbleArtwork(
                                    artworkRes = track.artworkRes,
                                    artworkUrl = activeBgArtUrl,
                                    contentDescription = track.title,
                                    modifier = Modifier.fillMaxSize(),
                                    cornerRadius = 74.dp
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = ObsidianBg,
                                border = BorderStroke(1.5.dp, ElectricIndigo.copy(alpha = 0.75f)),
                                modifier = Modifier.size(22.dp)
                            ) {}
                        }
                    }
                }

                // Double-tap Heart Burst overlay
                this@Column.AnimatedVisibility(
                    visible = showHeartBurst,
                    enter = scaleIn(
                        initialScale = 0.45f,
                        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(tween(120)),
                    exit = scaleOut(targetScale = 1.25f, animationSpec = tween(220)) + fadeOut(tween(220))
                ) {
                    LiquidGlassSurface(
                        shape = CircleShape,
                        darkGlassColor = Color(0x99141418),
                        accentGlow = true,
                        modifier = Modifier.size(92.dp)
                    ) {
                        Box(modifier = Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = "Liked",
                                tint = ElectricIndigo,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                }
            }

            // Optional clean glass retry card ONLY if playback failed
            if (!playerState.playbackError.isNullOrBlank()) {
                var showErrorDetails by remember(playerState.playbackErrorDetail) { mutableStateOf(false) }
                var showYtDebugDialog by remember { mutableStateOf(false) }
                val isYtTrack = track.providerId == "ytmusic"
                LiquidGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    darkGlassColor = Color(0xCC241114),
                    accentGlow = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = isYtTrack || !playerState.playbackErrorDetail.isNullOrBlank()) {
                                    if (isYtTrack) showYtDebugDialog = true else showErrorDetails = !showErrorDetails
                                }
                        ) {
                            Text(
                                text = playerState.playbackError,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = PureSnow
                            )
                            if (!playerState.playbackErrorDetail.isNullOrBlank()) {
                                Text(
                                    text = if (isYtTrack) {
                                        "Tap to view full client log · ${playerState.playbackErrorDetail.take(40)}"
                                    } else if (showErrorDetails) {
                                        "Code: ${playerState.playbackErrorDetail}"
                                    } else {
                                        "Details · ${playerState.playbackErrorDetail.take(32)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoolZinc,
                                    maxLines = if (showErrorDetails) 3 else 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else if (isYtTrack) {
                                Text(
                                    text = "Tap to view full client debug log",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoolZinc
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            onClick = onRetryPlayback,
                            shape = CircleShape,
                            color = ElectricIndigo,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("player_retry_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Retry",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color(0xFF09090B)
                                )
                            }
                        }
                    }
                }
                if (showYtDebugDialog) {
                    YtStreamDebugDialog(onDismiss = { showYtDebugDialog = false })
                }
            }

            // 3. TRACK HEADER (Left) + 3 CIRCULAR LIQUID GLASS ACTION BUTTONS (More ⋮, Dislike, Like ♥)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp
                        ),
                        color = PureSnow,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee()
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = track.artistName,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = PureSnow.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { onOpenArtist(track.artistId) }
                    )
                }
                Spacer(Modifier.width(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassCircleButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "More Options",
                        onClick = { onOpenOptions(track) },
                        size = 42.dp,
                        iconSize = 20.dp,
                        darkGlassColor = Color(0x7A18181D),
                        testTag = "player_options_button"
                    )
                    LiquidGlassCircleButton(
                        icon = if (isDisliked) Icons.Rounded.ThumbDown else Icons.Outlined.ThumbDown,
                        contentDescription = "Dislike Track",
                        onClick = {
                            isDisliked = !isDisliked
                            if (isDisliked) onNext()
                        },
                        size = 42.dp,
                        iconSize = 19.dp,
                        iconTint = if (isDisliked) EditorialError else PureSnow.copy(alpha = 0.88f),
                        darkGlassColor = Color(0x7A18181D),
                        testTag = "player_dislike_button"
                    )
                    LiquidGlassCircleButton(
                        icon = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        onClick = onToggleLike,
                        size = 42.dp,
                        iconSize = 20.dp,
                        iconTint = if (isLiked) ElectricIndigo else PureSnow,
                        accentGlow = isLiked,
                        darkGlassColor = if (isLiked) ElectricIndigo.copy(alpha = 0.25f) else Color(0x7A18181D),
                        testTag = "player_like_button"
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // 4. LIQUID GLASS SEEK BAR WITH VIBRANT ORANGE FILL & TIMESTAMPS (0:16 / 3:23)
            IsolatedLiquidGlassSeekbar(
                positionMsFlow = positionMsFlow,
                durationMs = playerState.durationMs,
                onSeek = onSeek
            )

            Spacer(Modifier.height(12.dp))

            // 5. BOLD TRANSPORT CONTROLS (Shuffle, Rewind, Play/Pause, Fast-Forward, Repeat)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier.size(48.dp).tactilePressScale(0.92f).testTag("player_shuffle_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playerState.shuffleEnabled) ElectricIndigo else PureSnow.copy(alpha = 0.65f),
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier.size(56.dp).tactilePressScale(0.90f).testTag("player_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastRewind,
                        contentDescription = "Rewind or Previous Track",
                        tint = PureSnow,
                        modifier = Modifier.size(38.dp)
                    )
                }

                LiquidGlassSurface(
                    onClick = onPlayPause,
                    shape = CircleShape,
                    darkGlassColor = ElectricIndigo,
                    tintColor = ElectricIndigo.copy(alpha = 0.55f),
                    frostOverlayColor = Color(0x38FFFFFF),
                    accentGlow = true,
                    shadowElevation = 20.dp,
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("player_play_pause_button")
                ) {
                    Box(
                        modifier = Modifier.matchParentSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (playerState.isBuffering && playerState.playbackError == null) {
                            CircularProgressIndicator(
                                color = Color(0xFF09090B),
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            AnimatedContent(
                                targetState = playerState.isPlaying,
                                transitionSpec = {
                                    (scaleIn(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)) + fadeIn(tween(140)))
                                        .togetherWith(scaleOut(tween(110)) + fadeOut(tween(110)))
                                },
                                label = "play_pause_morph"
                            ) { playing ->
                                Icon(
                                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playing) "Pause" else "Play",
                                    tint = Color(0xFF09090B),
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier.size(56.dp).tactilePressScale(0.90f).testTag("player_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastForward,
                        contentDescription = "Fast-Forward or Next Track",
                        tint = PureSnow,
                        modifier = Modifier.size(38.dp)
                    )
                }

                IconButton(
                    onClick = onCycleRepeat,
                    modifier = Modifier.size(48.dp).tactilePressScale(0.92f).testTag("player_repeat_button")
                ) {
                    val repeatIcon = if (playerState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
                    Icon(
                        imageVector = repeatIcon,
                        contentDescription = "Repeat",
                        tint = if (playerState.repeatMode != RepeatMode.OFF) ElectricIndigo else PureSnow.copy(alpha = 0.65f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // 6. HARDWARE VOLUME SLIDER WITH LOW/HIGH SPEAKER ICONS
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
                    contentDescription = "Lower Volume",
                    tint = PureSnow.copy(alpha = 0.70f),
                    modifier = Modifier.size(20.dp)
                )
                Slider(
                    value = volumeFraction,
                    onValueChange = { newFrac ->
                        val clamped = newFrac.coerceIn(0f, 1f)
                        volumeFraction = clamped
                        val targetVol = kotlin.math.round(clamped * maxVolume).toInt().coerceIn(0, maxVolume)
                        runCatching {
                            audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                        }
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = PureSnow,
                        activeTrackColor = ElectricIndigo,
                        inactiveTrackColor = Color(0x38FFFFFF)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                        .testTag("player_volume_slider")
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Higher Volume",
                    tint = PureSnow.copy(alpha = 0.70f),
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            // 7. BOTTOM LIQUID GLASS ACTION DOCK:
            //    Left Queue | Center Split Pill (Audio Output / Cast | Sleep Timer) | Right Synced Lyrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LiquidGlassCircleButton(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = "Up Next Queue",
                    onClick = { showQueueSheet = true },
                    size = 48.dp,
                    iconSize = 22.dp,
                    darkGlassColor = Color(0x88141418),
                    testTag = "player_queue_button"
                )

                val sleepActive = playerState.sleepTimerRemainingMs > 0L || playerState.sleepTimerEndOfTrack
                LiquidGlassSurface(
                    shape = CircleShape,
                    darkGlassColor = Color(0x88141418),
                    accentGlow = sleepActive,
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("player_center_glass_dock")
                ) {
                    Row(
                        modifier = Modifier.fillMaxHeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .clickable { showAudioOutputSheet = true }
                                .padding(horizontal = 16.dp)
                                .testTag("player_audio_output_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cast,
                                contentDescription = "Audio Output and Cast",
                                tint = PureSnow,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "Output",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = PureSnow
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(22.dp)
                                .background(Color.White.copy(alpha = 0.16f))
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .clickable(onClick = onOpenSleepTimer)
                                .padding(horizontal = 16.dp)
                                .testTag("player_sleep_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Bedtime,
                                contentDescription = "Sleep Timer",
                                tint = if (sleepActive) ElectricIndigo else PureSnow,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = when {
                                    playerState.sleepTimerEndOfTrack -> "End"
                                    playerState.sleepTimerRemainingMs > 0L -> formatSleepBadge(playerState.sleepTimerRemainingMs)
                                    else -> "Sleep"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (sleepActive) ElectricIndigo else PureSnow
                            )
                        }
                    }
                }

                LiquidGlassCircleButton(
                    icon = Icons.Outlined.Lyrics,
                    contentDescription = "Synced Lyrics",
                    onClick = onOpenLyrics,
                    size = 48.dp,
                    iconSize = 22.dp,
                    iconTint = if (playerState.lyricsIsSynced) ElectricIndigo else PureSnow,
                    accentGlow = playerState.lyricsIsSynced,
                    darkGlassColor = Color(0x88141418),
                    testTag = "player_lyrics_button"
                )
            }
        }
    }

    if (showAudioOutputSheet) {
        val outputSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val outputDevices = remember(audioManager) {
            runCatching {
                audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.filter { dev ->
                    dev.type in setOf(
                        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
                        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                        AudioDeviceInfo.TYPE_BLE_HEADSET,
                        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                        AudioDeviceInfo.TYPE_WIRED_HEADSET,
                        AudioDeviceInfo.TYPE_USB_HEADSET
                    )
                }.orEmpty().distinctBy { it.type to it.productName.toString() }
            }.getOrDefault(emptyList())
        }
        ModalBottomSheet(
            onDismissRequest = { showAudioOutputSheet = false },
            sheetState = outputSheetState,
            containerColor = Color(0xEC141418),
            contentColor = PureSnow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Audio Output & Devices",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = PureSnow
                )
                Text(
                    text = "Active hardware routes detected on your device",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolZinc
                )
                if (outputDevices.isEmpty()) {
                    LiquidGlassSurface(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Speaker, null, tint = ElectricIndigo)
                            Text("Phone Speaker", style = MaterialTheme.typography.titleSmall, color = PureSnow)
                        }
                    }
                } else {
                    outputDevices.forEach { dev ->
                        val (icon, label) = when (dev.type) {
                            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET ->
                                Icons.Rounded.BluetoothAudio to (dev.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio")
                            AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_USB_HEADSET ->
                                Icons.Rounded.Headphones to (dev.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Wired Headphones")
                            else -> Icons.Rounded.Speaker to "Phone Speaker"
                        }
                        LiquidGlassSurface(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(icon, null, tint = ElectricIndigo, modifier = Modifier.size(22.dp))
                                Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = PureSnow)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = {
                            showAudioOutputSheet = false
                            runCatching {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    context.startActivity(Intent(Settings.Panel.ACTION_VOLUME))
                                } else {
                                    context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS))
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = ElectricIndigo,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "System Output Panel",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFF09090B)
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            showAudioOutputSheet = false
                            onOpenEqualizer()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = SoftGraphite,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                            Text("Equalizer", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = PureSnow)
                        }
                    }
                }
            }
        }
    }

    // Enhanced Playback Speed, Pitch & 1-Tap Slowed + Reverb Pure White Modal Sheet
    if (showSpeedSheet) {
        val speedSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSpeedSheet = false },
            sheetState = speedSheetState,
            containerColor = CloudGlassSheetBg,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 32.dp)
                    .testTag("speed_pitch_sheet")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Speed, Pitch & Vibes",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = SlateInk
                        )
                        Text(
                            text = "Fine-tune tempo, pitch, or 1-tap Slowed + Reverb.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateCoolGrey
                        )
                    }
                    Surface(
                        onClick = { onResetSpeedAndPitch() },
                        shape = CircleShape,
                        color = CloudBlueTint,
                        border = BorderStroke(1.dp, CloudBlueBorder),
                        modifier = Modifier.testTag("reset_speed_pitch_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.RestartAlt, null, tint = CloudBlueDeep, modifier = Modifier.size(16.dp))
                            Text("Reset", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = CloudBlueDeep)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // 1-Tap Slowed + Reverb Card (0.85x speed + 0.88x pitch + Android PresetReverb)
                Surface(
                    onClick = { onToggleSlowedReverb(!playerState.slowedReverbEnabled) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (playerState.slowedReverbEnabled) CloudBlueTint else PureWhiteSurface,
                    border = BorderStroke(1.5.dp, if (playerState.slowedReverbEnabled) CloudBlue else CloudHairline),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("slowed_reverb_toggle_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (playerState.slowedReverbEnabled) CloudBlue else CloudBlueSoftWash,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (playerState.slowedReverbEnabled) PureSnow else CloudBlueDeep,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Slowed + Reverb",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (playerState.slowedReverbEnabled) CloudBlueDeep else SlateInk
                                )
                                Text(
                                    text = "0.85x tempo · 0.88x warm pitch · Hall reverb",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateCoolGrey
                                )
                            }
                        }
                        Switch(
                            checked = playerState.slowedReverbEnabled,
                            onCheckedChange = onToggleSlowedReverb,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureSnow,
                                checkedTrackColor = CloudBlue,
                                uncheckedThumbColor = PureSnow,
                                uncheckedTrackColor = CloudSurfaceCool
                            )
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Speed Slider (0.5x - 2.0x)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PureWhiteSurface,
                    border = BorderStroke(1.dp, CloudHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Playback Speed", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SlateInk)
                                Text("${"%.2f".format(playerState.playbackSpeed)}x", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = CloudBlueDeep)
                            }
                            Slider(
                                value = playerState.playbackSpeed.coerceIn(0.5f, 2.0f),
                                onValueChange = { newSpeed ->
                                    if (playerState.slowedReverbEnabled) onToggleSlowedReverb(false)
                                    onSetPlaybackSpeed((kotlin.math.round(newSpeed * 20f) / 20f).coerceIn(0.5f, 2.0f))
                                },
                                valueRange = 0.5f..2.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = CloudBlue,
                                    activeTrackColor = CloudBlue,
                                    inactiveTrackColor = CloudSurfaceCool
                                )
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val quickSpeeds = listOf(0.75f, 0.85f, 1.0f, 1.25f, 1.5f, 2.0f)
                                items(quickSpeeds) { sp ->
                                    val selected = kotlin.math.abs(playerState.playbackSpeed - sp) < 0.03f && !playerState.slowedReverbEnabled
                                    Surface(
                                        onClick = {
                                            if (playerState.slowedReverbEnabled) onToggleSlowedReverb(false)
                                            onSetPlaybackSpeed(sp)
                                        },
                                        shape = CircleShape,
                                        color = if (selected) CloudBlueTint else CloudWhiteBg,
                                        border = BorderStroke(1.dp, if (selected) CloudBlueBorder else CloudSurfaceCool)
                                    ) {
                                        Text(
                                            text = "${"%.2f".format(sp).trimEnd('0').trimEnd('.')}x",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                            color = if (selected) CloudBlueDeep else SlateCoolGrey,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = CloudHairline)

                        // Pitch Slider (0.75x - 1.25x)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Pitch Shift", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SlateInk)
                                Text("${"%.2f".format(playerState.playbackPitch)}x", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = CloudBlueDeep)
                            }
                            Slider(
                                value = playerState.playbackPitch.coerceIn(0.75f, 1.25f),
                                onValueChange = { newPitch ->
                                    onSetPlaybackPitch((kotlin.math.round(newPitch * 20f) / 20f).coerceIn(0.75f, 1.25f))
                                },
                                valueRange = 0.75f..1.25f,
                                colors = SliderDefaults.colors(
                                    thumbColor = CloudBlue,
                                    activeTrackColor = CloudBlue,
                                    inactiveTrackColor = CloudSurfaceCool
                                )
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                OutlinedButton(
                    onClick = {
                        showSpeedSheet = false
                        onOpenEqualizer()
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CloudBlueBorder),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = CloudBlueDeep, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open 16-Mode Equalizer & Bass Boost", color = CloudBlueDeep, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // Swipe-Up Pure White Queue Modal Sheet
    if (showQueueSheet) {
        val queueSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            sheetState = queueSheetState,
            containerColor = CloudGlassSheetBg,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .padding(bottom = 24.dp)
            ) {
                val userQueueEntries = playerState.queue.mapIndexed { i, t -> i to t }
                    .filter { (i, t) -> i <= playerState.currentIndex || t.id !in playerState.autoplayTrackIds }
                val autoplayEntries = playerState.queue.mapIndexed { i, t -> i to t }
                    .filter { (i, t) -> i > playerState.currentIndex && t.id in playerState.autoplayTrackIds }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Up Next", style = MaterialTheme.typography.headlineSmall, color = SlateInk)
                        Text(
                            "${playerState.queue.size} songs · ${autoplayEntries.size} autoplay",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateCoolGrey
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Autoplay", style = MaterialTheme.typography.labelLarge, color = SlateCoolGrey)
                        Switch(
                            checked = preferences.autoplayEnabled,
                            onCheckedChange = onToggleAutoplay,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureSnow,
                                checkedTrackColor = CloudBlue,
                                uncheckedThumbColor = PureSnow,
                                uncheckedTrackColor = CloudSurfaceCool
                            )
                        )
                    }
                }
                HorizontalDivider(color = CloudHairline)
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(userQueueEntries, key = { _, pair -> "u_${pair.first}_${pair.second.id}" }) { _, pair ->
                        val idx = pair.first
                        val item = pair.second
                        val isCurrent = idx == playerState.currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isCurrent) CloudBlueSoftWash else Color.Transparent)
                                .clickable { onSkipToQueueIndex(idx) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(44.dp)) {
                                TrubbleArtwork(
                                    artworkRes = item.artworkRes,
                                    artworkUrl = item.artworkUrl,
                                    contentDescription = item.title,
                                    modifier = Modifier.fillMaxSize(),
                                    cornerRadius = 10.dp
                                )
                                if (isCurrent) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(PureWhiteSurface.copy(alpha = 0.80f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AnimatedEqualizerBars(isPlaying = playerState.isPlaying, color = CloudBlue)
                                    }
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCurrent) CloudBlueDeep else SlateInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artistName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateCoolGrey,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (idx > 0) {
                                IconButton(onClick = { onMoveQueueItem(idx, idx - 1) }) {
                                    Icon(Icons.Rounded.ArrowUpward, "Move up", tint = SlateCoolGrey, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (idx < playerState.queue.lastIndex) {
                                IconButton(onClick = { onMoveQueueItem(idx, idx + 1) }) {
                                    Icon(Icons.Rounded.ArrowDownward, "Move down", tint = SlateCoolGrey, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (!isCurrent && playerState.queue.size > 1) {
                                IconButton(onClick = { onRemoveQueueItem(idx) }) {
                                    Icon(Icons.Rounded.Close, "Remove", tint = SlateMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    if (autoplayEntries.isNotEmpty() || playerState.isAutoplayLoading) {
                        item(key = "sheet_autoplay_header") {
                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = CloudHairline)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Autoplay · ${preferences.autoplayVariety.label}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = CloudBlueDeep
                                    )
                                    Text(
                                        text = if (playerState.isAutoplayLoading) "Finding varied radio tracks..." else "Radio mix queued after your songs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateCoolGrey
                                    )
                                }
                                if (autoplayEntries.isNotEmpty()) {
                                    Surface(
                                        onClick = onStopAutoplay,
                                        shape = CircleShape,
                                        color = CloudBlueTint,
                                        border = BorderStroke(1.dp, CloudBlueBorder),
                                        modifier = Modifier.testTag("queue_sheet_stop_autoplay_button")
                                    ) {
                                        Text(
                                            text = "Stop autoplay",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = CloudBlueDeep,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    itemsIndexed(autoplayEntries, key = { _, pair -> "a_${pair.first}_${pair.second.id}" }) { _, pair ->
                        val idx = pair.first
                        val item = pair.second
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSkipToQueueIndex(idx) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrubbleArtwork(
                                artworkRes = item.artworkRes,
                                artworkUrl = item.artworkUrl,
                                contentDescription = item.title,
                                modifier = Modifier.size(44.dp),
                                cornerRadius = 10.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SlateInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artistName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateCoolGrey,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (idx > 0) {
                                IconButton(onClick = { onMoveQueueItem(idx, idx - 1) }) {
                                    Icon(Icons.Rounded.ArrowUpward, "Move up", tint = SlateCoolGrey, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (idx < playerState.queue.lastIndex) {
                                IconButton(onClick = { onMoveQueueItem(idx, idx + 1) }) {
                                    Icon(Icons.Rounded.ArrowDownward, "Move down", tint = SlateCoolGrey, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = { onRemoveQueueItem(idx) }) {
                                Icon(Icons.Rounded.Close, "Remove", tint = SlateMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IsolatedLiquidGlassSeekbar(
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val livePosMs by positionMsFlow.collectAsStateWithLifecycle()
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val liveFraction = (livePosMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val shownFraction = if (isScrubbing) scrubFraction else liveFraction
    val shownPosMs = if (isScrubbing) (scrubFraction * safeDuration).toLong() else livePosMs

    val trackHeightDp by animateFloatAsState(
        targetValue = if (isScrubbing) 8.5f else 5.5f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "glass_seek_h"
    )
    val thumbRadiusDp by animateFloatAsState(
        targetValue = if (isScrubbing) 9.dp.value else 6.dp.value,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "glass_seek_thumb"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .pointerInput(safeDuration) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onSeek((frac * safeDuration).toLong())
                    }
                }
                .pointerInput(safeDuration) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isScrubbing = true
                            scrubFraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            onSeek((scrubFraction * safeDuration).toLong())
                            isScrubbing = false
                        },
                        onDragCancel = { isScrubbing = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            scrubFraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        }
                    )
                }
                .testTag("player_liquid_seekbar"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(24.dp)) {
                val cy = size.height / 2f
                val trackH = trackHeightDp.dp.toPx()
                val fillW = size.width * shownFraction

                // Translucent frosted glass track
                drawRoundRect(
                    color = Color(0x38FFFFFF),
                    topLeft = Offset(0f, cy - trackH / 2f),
                    size = Size(size.width, trackH),
                    cornerRadius = CornerRadius(trackH, trackH)
                )
                // Vibrant Orange glowing progress fill
                if (fillW > 2f) {
                    drawRoundRect(
                        color = ElectricIndigo.copy(alpha = 0.28f),
                        topLeft = Offset(0f, cy - trackH * 1.15f),
                        size = Size(fillW, trackH * 2.3f),
                        cornerRadius = CornerRadius(trackH * 2f, trackH * 2f)
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(VividViolet, ElectricIndigo)),
                        topLeft = Offset(0f, cy - trackH / 2f),
                        size = Size(fillW, trackH),
                        cornerRadius = CornerRadius(trackH, trackH)
                    )
                }
                val thumbR = thumbRadiusDp.dp.toPx()
                val cx = fillW.coerceIn(thumbR, (size.width - thumbR).coerceAtLeast(thumbR))
                drawCircle(
                    color = ElectricIndigo.copy(alpha = 0.34f),
                    radius = thumbR * 1.55f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = PureSnow,
                    radius = thumbR,
                    center = Offset(cx, cy)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDuration(shownPosMs),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = PureSnow.copy(alpha = 0.72f)
            )
            Text(
                text = if (durationMs > 0L) formatDuration(safeDuration) else "--:--",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = PureSnow.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun PlayerUtilityChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bg by animateColorAsState(if (active) CloudBlueTint else Color.Transparent, tween(180), label = "util_bg")
    val tint by animateColorAsState(if (active) CloudBlueDeep else SlateCoolGrey, tween(180), label = "util_tint")
    Column(
        modifier = Modifier
            .tactilePressScale(0.93f)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = tint,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsScreen(
    playerState: PlayerUiState,
    positionMsFlow: StateFlow<Long>,
    onBack: () -> Unit,
    onSeek: (Long) -> Unit,
    onRefreshLyrics: () -> Unit,
    onShowMessage: (String) -> Unit,
    onPlayPause: () -> Unit = {},
    onNext: () -> Unit = {},
    onPrevious: () -> Unit = {},
    onToggleShuffle: () -> Unit = {},
    onCycleRepeat: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val track = playerState.currentTrack
    val lyrics = track?.lyrics.orEmpty()
    val isSyncedLyrics = remember(lyrics, playerState.lyricsIsSynced) {
        lyrics.isNotEmpty() && (playerState.lyricsIsSynced || lyrics.any { it.timestampMs >= 0L })
    }

    var showShareSheet by remember { mutableStateOf(false) }
    var selectedTheme by remember { mutableStateOf(LyricsCardTheme.CLOUD_WHITE) }
    val selectedLineIndices = remember(track?.id) { mutableStateListOf<Int>() }
    var latestActiveIndex by remember(track?.id) { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("lyrics_screen")
    ) {
        // Dim static Obsidian-to-Indigo vertical veil (zero GPU blur)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ElectricIndigo.copy(alpha = 0.26f),
                            IndigoGlowTint.copy(alpha = 0.42f),
                            ObsidianBg.copy(alpha = 0.96f),
                            ObsidianBg
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            // Compact Top Header matching image_8.png (mini artwork, title/artist, refresh, collapse)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .trubbleTopSafePadding(extraTop = 12.dp)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (track != null) {
                    TrubbleArtwork(
                        artworkRes = track.artworkRes,
                        artworkUrl = track.artworkUrl,
                        contentDescription = track.title,
                        modifier = Modifier.size(46.dp),
                        cornerRadius = 11.dp
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track?.title ?: "Lyrics",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = PureSnow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!track?.artistName.isNullOrBlank()) {
                        Text(
                            text = track.artistName,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolZinc,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onRefreshLyrics,
                    modifier = Modifier.size(40.dp).testTag("lyrics_refresh_button")
                ) {
                    Icon(Icons.Rounded.Refresh, "Refresh Lyrics", tint = CoolZinc, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(40.dp).testTag("lyrics_back_button")
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Collapse Lyrics", tint = PureSnow, modifier = Modifier.size(28.dp))
                }
            }

            when {
                playerState.isLoadingLyrics && lyrics.isEmpty() -> {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                color = ElectricIndigo,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Finding lyrics...",
                                style = MaterialTheme.typography.titleMedium,
                                color = CoolZinc
                            )
                        }
                    }
                }
                lyrics.isEmpty() -> {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        EditorialEmptyState(
                            icon = Icons.Outlined.Lyrics,
                            title = "Lyrics not available for this track",
                            subtitle = playerState.lyricsError ?: "We couldn't find lyrics right now. Tap Retry to search again.",
                            actionLabel = "Retry",
                            onAction = onRefreshLyrics
                        )
                    }
                }
                else -> {
                    IsolatedSyncedLyricsList(
                        lyrics = lyrics,
                        isSyncedLyrics = isSyncedLyrics,
                        positionMsFlow = positionMsFlow,
                        onActiveIndexChange = { latestActiveIndex = it },
                        onSeek = onSeek,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Bottom Timeline Scrubber + Playback Controls Bar matching image_8.png
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianBg.copy(alpha = 0.85f))
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                IsolatedPlaybackSeekbar(
                    positionMsFlow = positionMsFlow,
                    durationMs = playerState.durationMs,
                    onSeek = onSeek,
                    compactLabels = true
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onToggleShuffle, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playerState.shuffleEnabled) VividViolet else CoolZinc,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, "Previous", tint = PureSnow, modifier = Modifier.size(32.dp))
                    }
                    Surface(
                        onClick = onPlayPause,
                        shape = CircleShape,
                        color = ElectricIndigo,
                        modifier = Modifier.size(58.dp).tactilePressScale(0.92f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.linearGradient(listOf(VividViolet, ElectricIndigo, IndigoDeep)))
                        ) {
                            Icon(
                                imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                tint = PureSnow,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.SkipNext, "Next", tint = PureSnow, modifier = Modifier.size(32.dp))
                    }
                    IconButton(
                        onClick = {
                            if (lyrics.isNotEmpty()) {
                                if (selectedLineIndices.isEmpty()) {
                                    val start = latestActiveIndex.coerceAtLeast(0)
                                    val end = (start + 2).coerceAtMost(lyrics.lastIndex)
                                    for (i in start..end) selectedLineIndices.add(i)
                                }
                                showShareSheet = true
                            }
                        },
                        enabled = lyrics.isNotEmpty(),
                        modifier = Modifier.size(44.dp).testTag("share_lyrics_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share Lyrics Card",
                            tint = if (lyrics.isNotEmpty()) VividViolet else CoolZinc.copy(alpha = 0.4f),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }

    if (showShareSheet && track != null && lyrics.isNotEmpty()) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showShareSheet = false },
            sheetState = sheetState,
            containerColor = CloudGlassSheetBg,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            val chosenLines = selectedLineIndices.sorted().mapNotNull { lyrics.getOrNull(it)?.text }
                .ifEmpty { listOf(lyrics.first().text) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text("Create Lyrics Card", style = MaterialTheme.typography.headlineSmall, color = SlateInk)
                Text("Select up to 4 lines and pick a pastel theme.", style = MaterialTheme.typography.bodySmall, color = SlateCoolGrey)
                Spacer(Modifier.height(14.dp))

                // Live Card Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(selectedTheme.previewStart, selectedTheme.previewEnd)))
                        .padding(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = PureWhiteSurface,
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TrubbleArtwork(
                                    artworkRes = track.artworkRes,
                                    artworkUrl = track.artworkUrl,
                                    contentDescription = track.title,
                                    modifier = Modifier.size(44.dp),
                                    cornerRadius = 11.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(track.title, style = MaterialTheme.typography.titleSmall, color = SlateInk, maxLines = 1)
                                    Text(track.artistName, style = MaterialTheme.typography.bodySmall, color = SlateCoolGrey, maxLines = 1)
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            chosenLines.forEach { text ->
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SlateInk,
                                    modifier = Modifier.padding(vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "TRUBBLE",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.6.sp
                                ),
                                color = CloudBlueDeep
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Theme Swatches
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LyricsCardTheme.entries) { theme ->
                        val active = theme == selectedTheme
                        Surface(
                            onClick = { selectedTheme = theme },
                            shape = CircleShape,
                            color = if (active) CloudBlueTint else PureWhiteSurface,
                            border = BorderStroke(1.5.dp, if (active) CloudBlue else CloudSurfaceCool)
                        ) {
                            Text(
                                text = theme.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) CloudBlueDeep else SlateInk,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Select Lines (${selectedLineIndices.size}/4)", style = MaterialTheme.typography.labelLarge, color = SlateCoolGrey)
                Spacer(Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 170.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    lyrics.take(30).forEachIndexed { idx, line ->
                        val picked = idx in selectedLineIndices
                        Surface(
                            onClick = {
                                if (picked) selectedLineIndices.remove(idx)
                                else if (selectedLineIndices.size < 4) selectedLineIndices.add(idx)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (picked) CloudBlueSoftWash else PureWhiteSurface,
                            border = BorderStroke(1.dp, if (picked) CloudBlueBorder else CloudHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = line.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (picked) CloudBlueDeep else SlateInk,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val ok = LyricsShareCardExporter.exportAndShare(context, track, chosenLines, selectedTheme, saveToPicturesOnly = true)
                                onShowMessage(if (ok) "Lyrics card saved to Pictures" else "Could not save image")
                                showShareSheet = false
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CloudBlueBorder),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Save PNG", color = CloudBlueDeep, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                val ok = LyricsShareCardExporter.exportAndShare(context, track, chosenLines, selectedTheme, saveToPicturesOnly = false)
                                if (!ok) onShowMessage("Could not share card")
                                showShareSheet = false
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CloudBlue, contentColor = OnAccentDark),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Share Card", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun IsolatedSyncedLyricsList(
    lyrics: List<com.example.data.model.LyricLine>,
    isSyncedLyrics: Boolean,
    positionMsFlow: StateFlow<Long>,
    onActiveIndexChange: (Int) -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val activeIndex = remember(lyrics, positionMs, isSyncedLyrics) {
        if (!isSyncedLyrics || lyrics.isEmpty()) -1
        else lyrics.indexOfLast { it.timestampMs in 0L..(positionMs + 280L) }.coerceAtLeast(0)
    }

    LaunchedEffect(activeIndex, isSyncedLyrics) {
        if (isSyncedLyrics && activeIndex >= 0 && lyrics.isNotEmpty()) {
            onActiveIndexChange(activeIndex)
            listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(if (isSyncedLyrics) 18.dp else 12.dp),
        modifier = modifier
    ) {
        itemsIndexed(lyrics) { idx, line ->
            val isActive = isSyncedLyrics && idx == activeIndex
            val lineColor by animateColorAsState(
                targetValue = when {
                    isActive -> PureSnow
                    !isSyncedLyrics -> PureSnow.copy(alpha = 0.88f)
                    else -> CoolZinc.copy(alpha = 0.52f)
                },
                animationSpec = tween(200),
                label = "lyric_color"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isActive) ElectricIndigo.copy(alpha = 0.22f) else Color.Transparent)
                    .then(
                        if (isSyncedLyrics && line.timestampMs >= 0L) {
                            Modifier.clickable { onSeek(line.timestampMs) }
                        } else Modifier
                    )
                    .padding(horizontal = 14.dp, vertical = if (isSyncedLyrics) 10.dp else 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = line.text,
                    textAlign = TextAlign.Center,
                    style = when {
                        isActive -> MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 23.sp,
                            lineHeight = 31.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        !isSyncedLyrics -> MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 30.sp
                        )
                        else -> MaterialTheme.typography.titleLarge.copy(
                            fontSize = 19.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    color = lineColor
                )
            }
        }
    }
}

fun formatSleepCountdown(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0L) "%d:%02d:%02d".format(hrs, mins, secs) else "%02d:%02d".format(mins, secs)
}

fun formatSleepBadge(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return if (totalSec >= 3600L) {
        "${totalSec / 3600L}h${(totalSec % 3600L) / 60L}m"
    } else {
        "%d:%02d".format(totalSec / 60L, totalSec % 60L)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerBottomSheet(
    playerState: PlayerUiState,
    onDismiss: () -> Unit,
    onSetMinutes: (Int) -> Unit,
    onSetCustomDurationMs: (Long) -> Unit,
    onExtendMinutes: (Int) -> Unit,
    onSetEndOfTrack: () -> Unit,
    onCancel: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CloudGlassSheetBg,
        contentColor = SlateInk,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp)
                .testTag("sleep_timer_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Sleep Timer",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = SlateInk
                    )
                    Text(
                        text = "Includes a 10-second gentle volume fade-out",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateCoolGrey
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = CloudBlueTint,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Bedtime, null, tint = CloudBlueDeep, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            SleepTimerContent(
                playerState = playerState,
                onSetMinutes = { mins -> onSetMinutes(mins); onDismiss() },
                onSetCustomDurationMs = { ms -> onSetCustomDurationMs(ms); onDismiss() },
                onExtendMinutes = onExtendMinutes,
                onSetEndOfTrack = { onSetEndOfTrack(); onDismiss() },
                onCancel = onCancel
            )
        }
    }
}

@Composable
fun SleepTimerScreen(
    playerState: PlayerUiState,
    onBack: () -> Unit,
    onSetMinutes: (Int) -> Unit,
    onSetCustomDurationMs: (Long) -> Unit,
    onExtendMinutes: (Int) -> Unit,
    onSetEndOfTrack: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CloudWhiteBg)
            .navigationBarsPadding()
            .testTag("sleep_timer_screen")
    ) {
        EditorialTopBar(
            title = "Sleep Timer",
            subtitle = "Gently fades out audio over 10 seconds before pausing",
            onBack = onBack
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            SleepTimerContent(
                playerState = playerState,
                onSetMinutes = { mins -> onSetMinutes(mins); onBack() },
                onSetCustomDurationMs = { ms -> onSetCustomDurationMs(ms); onBack() },
                onExtendMinutes = onExtendMinutes,
                onSetEndOfTrack = { onSetEndOfTrack(); onBack() },
                onCancel = onCancel
            )
        }
    }
}

@Composable
private fun SleepTimerContent(
    playerState: PlayerUiState,
    onSetMinutes: (Int) -> Unit,
    onSetCustomDurationMs: (Long) -> Unit,
    onExtendMinutes: (Int) -> Unit,
    onSetEndOfTrack: () -> Unit,
    onCancel: () -> Unit
) {
    val quickPresets = listOf(5, 10, 15, 30, 45, 60)
    var customHours by remember { mutableIntStateOf(0) }
    var customMinutes by remember { mutableIntStateOf(20) }
    val isActive = playerState.sleepTimerRemainingMs > 0L || playerState.sleepTimerEndOfTrack

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Active Timer Hero Countdown Card
        if (isActive) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CloudBlueTint,
                border = BorderStroke(1.5.dp, CloudBlueBorder),
                modifier = Modifier.fillMaxWidth().testTag("sleep_timer_active_card")
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "TIMER ACTIVE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp
                                ),
                                color = CloudBlueDeep
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (playerState.sleepTimerEndOfTrack) "End of current song"
                                else formatSleepCountdown(playerState.sleepTimerRemainingMs),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = SlateInk
                            )
                            Text(
                                text = "10-second smooth volume fade-out enabled",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateCoolGrey
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onExtendMinutes(5) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CloudBlue, contentColor = OnAccentDark),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("sleep_extend_5m_button")
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("+5 min", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onCancel,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CloudBlueBorder),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = PureWhiteSurface),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("sleep_cancel_button")
                        ) {
                            Text("Cancel Timer", color = CloudBlueDeep, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Quick Presets 3x2 Grid
        Text(
            text = "Quick Presets",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = SlateCoolGrey
        )
        quickPresets.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { minutes ->
                    Surface(
                        onClick = { onSetMinutes(minutes) },
                        shape = RoundedCornerShape(18.dp),
                        color = PureWhiteSurface,
                        border = BorderStroke(1.dp, CloudHairline),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .tactilePressScale(0.95f)
                            .testTag("sleep_preset_${minutes}m")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${minutes}m",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = CloudBlueDeep
                            )
                            Text(
                                text = "minutes",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateCoolGrey
                            )
                        }
                    }
                }
            }
        }

        // End of Current Song Card
        Surface(
            onClick = onSetEndOfTrack,
            shape = RoundedCornerShape(18.dp),
            color = if (playerState.sleepTimerEndOfTrack) CloudBlueSoftWash else PureWhiteSurface,
            border = BorderStroke(1.dp, if (playerState.sleepTimerEndOfTrack) CloudBlueBorder else CloudHairline),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .tactilePressScale(0.98f)
                .testTag("sleep_end_of_song_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CloudBlueTint,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = CloudBlueDeep, modifier = Modifier.size(20.dp))
                        }
                    }
                    Column {
                        Text("End of Current Song", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = SlateInk)
                        Text("Stops automatically once this track finishes", style = MaterialTheme.typography.bodySmall, color = SlateCoolGrey)
                    }
                }
                if (playerState.sleepTimerEndOfTrack) {
                    Icon(Icons.Rounded.Check, null, tint = CloudBlueDeep, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Custom Time Picker (Hours & Minutes)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureWhiteSurface,
            border = BorderStroke(1.dp, CloudHairline),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Custom Duration",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = SlateInk
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SleepTimeStepper(
                        label = "Hours",
                        value = customHours,
                        onDecrement = { customHours = (customHours - 1).coerceAtLeast(0) },
                        onIncrement = { customHours = (customHours + 1).coerceAtMost(5) },
                        modifier = Modifier.weight(1f)
                    )
                    SleepTimeStepper(
                        label = "Minutes",
                        value = customMinutes,
                        onDecrement = { customMinutes = (customMinutes - 5).coerceAtLeast(if (customHours == 0) 1 else 0) },
                        onIncrement = { customMinutes = (customMinutes + 5).coerceAtMost(55) },
                        modifier = Modifier.weight(1f)
                    )
                }
                val totalCustomMs = ((customHours * 60L) + customMinutes.toLong()).coerceAtLeast(1L) * 60_000L
                val customSummary = buildString {
                    if (customHours > 0) append("${customHours}h ")
                    if (customMinutes > 0 || customHours == 0) append("${customMinutes}m")
                }.trim()
                Button(
                    onClick = { onSetCustomDurationMs(totalCustomMs) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CloudBlue, contentColor = OnAccentDark),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sleep_start_custom_button")
                ) {
                    Text("Start Custom Timer ($customSummary)", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SleepTimeStepper(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CloudWhiteBg,
        border = BorderStroke(1.dp, CloudHairline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SlateCoolGrey)
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    onClick = onDecrement,
                    shape = CircleShape,
                    color = PureWhiteSurface,
                    border = BorderStroke(1.dp, CloudSurfaceCool),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Remove, "Decrease $label", tint = SlateInk, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = "%02d".format(value),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = SlateInk
                )
                Surface(
                    onClick = onIncrement,
                    shape = CircleShape,
                    color = CloudBlueTint,
                    border = BorderStroke(1.dp, CloudBlueBorder),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, "Increase $label", tint = CloudBlueDeep, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun QueueScreen(
    playerState: PlayerUiState,
    autoplayEnabled: Boolean,
    onBack: () -> Unit,
    onToggleAutoplay: (Boolean) -> Unit,
    onStopAutoplay: () -> Unit = {},
    onSkipToIndex: (Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit
) {
    val userQueueEntries = playerState.queue.mapIndexed { i, t -> i to t }
        .filter { (i, t) -> i <= playerState.currentIndex || t.id !in playerState.autoplayTrackIds }
    val autoplayEntries = playerState.queue.mapIndexed { i, t -> i to t }
        .filter { (i, t) -> i > playerState.currentIndex && t.id in playerState.autoplayTrackIds }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CloudWhiteBg)
            .navigationBarsPadding()
            .testTag("queue_screen")
    ) {
        EditorialTopBar(
            title = "Up Next",
            subtitle = "${playerState.queue.size} songs · ${autoplayEntries.size} autoplay",
            onBack = onBack
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PureWhiteSurface,
            border = BorderStroke(1.dp, CloudHairline),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Autoplay Radio", style = MaterialTheme.typography.titleSmall, color = SlateInk)
                    Text("Keep varied music playing after your queue", style = MaterialTheme.typography.bodySmall, color = SlateCoolGrey)
                }
                Switch(
                    checked = autoplayEnabled,
                    onCheckedChange = onToggleAutoplay,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = PureSnow,
                        checkedTrackColor = CloudBlue,
                        uncheckedThumbColor = PureSnow,
                        uncheckedTrackColor = CloudSurfaceCool
                    )
                )
            }
        }

        if (playerState.queue.isEmpty()) {
            EditorialEmptyState(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                title = "Your queue is empty",
                subtitle = "Play any song to start building your Up Next queue."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(userQueueEntries, key = { _, pair -> "qu_${pair.first}_${pair.second.id}" }) { _, pair ->
                    val idx = pair.first
                    val item = pair.second
                    val isCurrent = idx == playerState.currentIndex
                    Surface(
                        onClick = { onSkipToIndex(idx) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isCurrent) CloudBlueSoftWash else PureWhiteSurface,
                        border = BorderStroke(1.dp, if (isCurrent) CloudBlueBorder else CloudHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrubbleArtwork(
                                artworkRes = item.artworkRes,
                                artworkUrl = item.artworkUrl,
                                contentDescription = item.title,
                                modifier = Modifier.size(46.dp),
                                cornerRadius = 11.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCurrent) CloudBlueDeep else SlateInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artistName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateCoolGrey,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (idx > 0) {
                                IconButton(onClick = { onMoveItem(idx, idx - 1) }) {
                                    Icon(Icons.Rounded.ArrowUpward, "Move up", tint = SlateCoolGrey, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (idx < playerState.queue.lastIndex) {
                                IconButton(onClick = { onMoveItem(idx, idx + 1) }) {
                                    Icon(Icons.Rounded.ArrowDownward, "Move down", tint = SlateCoolGrey, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (!isCurrent && playerState.queue.size > 1) {
                                IconButton(onClick = { onRemoveItem(idx) }) {
                                    Icon(Icons.Rounded.Close, "Remove", tint = SlateMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                if (autoplayEntries.isNotEmpty() || playerState.isAutoplayLoading) {
                    item(key = "queue_autoplay_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Autoplay",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CloudBlueDeep
                                )
                                Text(
                                    text = if (playerState.isAutoplayLoading) "Fetching radio recommendations..." else "Stays after your queued songs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateCoolGrey
                                )
                            }
                            if (autoplayEntries.isNotEmpty()) {
                                Surface(
                                    onClick = onStopAutoplay,
                                    shape = CircleShape,
                                    color = CloudBlueTint,
                                    border = BorderStroke(1.dp, CloudBlueBorder),
                                    modifier = Modifier.testTag("queue_stop_autoplay_button")
                                ) {
                                    Text(
                                        text = "Stop autoplay",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = CloudBlueDeep,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                itemsIndexed(autoplayEntries, key = { _, pair -> "qa_${pair.first}_${pair.second.id}" }) { _, pair ->
                    val idx = pair.first
                    val item = pair.second
                    Surface(
                        onClick = { onSkipToIndex(idx) },
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhiteSurface,
                        border = BorderStroke(1.dp, CloudBlueBorder.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrubbleArtwork(
                                artworkRes = item.artworkRes,
                                artworkUrl = item.artworkUrl,
                                contentDescription = item.title,
                                modifier = Modifier.size(46.dp),
                                cornerRadius = 11.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SlateInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artistName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateCoolGrey,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (idx > 0) {
                                IconButton(onClick = { onMoveItem(idx, idx - 1) }) {
                                    Icon(Icons.Rounded.ArrowUpward, "Move up", tint = SlateCoolGrey, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (idx < playerState.queue.lastIndex) {
                                IconButton(onClick = { onMoveItem(idx, idx + 1) }) {
                                    Icon(Icons.Rounded.ArrowDownward, "Move down", tint = SlateCoolGrey, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = { onRemoveItem(idx) }) {
                                Icon(Icons.Rounded.Close, "Remove", tint = SlateMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EqualizerScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onToggleEqEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset, List<Int>?) -> Unit,
    onSetBandLevel: (Int, Int) -> Unit,
    onToggleSlowedReverb: (Boolean) -> Unit,
    onSetBassBoost: (Float) -> Unit,
    onSetVirtualizer: (Float) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetPitch: (Float) -> Unit,
    onResetSpeedAndPitch: () -> Unit
) {
    val bandLabels = remember { listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz") }
    val activeBands = remember(preferences.equalizerPreset, preferences.customEqBands) {
        val raw = if (preferences.equalizerPreset == EqualizerPreset.CUSTOM) {
            preferences.customEqBands
        } else {
            preferences.equalizerPreset.bandLevels
        }
        if (raw.size == 5) raw else List(5) { idx -> raw.getOrElse(idx) { 0 } }
    }
    val eqOn = preferences.eqEnabled

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CloudWhiteBg)
            .navigationBarsPadding()
            .testTag("equalizer_screen")
    ) {
        EditorialTopBar(
            title = "Sound & Equalizer",
            subtitle = "Pro 5-band Android AudioFX & 16 studio presets",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Master Studio Equalizer Toggle & Live Frequency Curve
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = PureWhiteSurface,
                border = BorderStroke(1.dp, if (eqOn) CloudBlueBorder else CloudHairline),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (eqOn) preferences.equalizerPreset.label else "Equalizer Bypassed",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = SlateInk
                            )
                            Text(
                                text = if (eqOn) preferences.equalizerPreset.subtitle else "Turn on to shape frequencies in real time",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateCoolGrey
                            )
                        }
                        Switch(
                            checked = eqOn,
                            onCheckedChange = onToggleEqEnabled,
                            modifier = Modifier.testTag("eq_master_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureSnow,
                                checkedTrackColor = CloudBlue,
                                uncheckedThumbColor = PureSnow,
                                uncheckedTrackColor = CloudSurfaceCool
                            )
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Live 5-Band Curve Canvas
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                            .alpha(if (eqOn) 1f else 0.35f)
                    ) {
                        val count = activeBands.size.coerceAtLeast(2)
                        val padX = 18.dp.toPx()
                        val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                        val stepX = usableW / (count - 1).coerceAtLeast(1)
                        val midY = size.height / 2f

                        // Subtle grid lines (+6dB, 0dB, -6dB)
                        drawLine(CloudSurfaceCool, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 2f)
                        drawLine(CloudHairline, Offset(0f, size.height * 0.25f), Offset(size.width, size.height * 0.25f), strokeWidth = 1f)
                        drawLine(CloudHairline, Offset(0f, size.height * 0.75f), Offset(size.width, size.height * 0.75f), strokeWidth = 1f)

                        val pts = activeBands.mapIndexed { i, db ->
                            val x = padX + i * stepX
                            val norm = (db.coerceIn(-12, 12) / 12f)
                            val y = midY - norm * (size.height * 0.40f)
                            Offset(x, y)
                        }
                        val path = Path().apply {
                            pts.forEachIndexed { i, pt ->
                                if (i == 0) moveTo(pt.x, pt.y) else {
                                    val prev = pts[i - 1]
                                    val midX = (prev.x + pt.x) / 2f
                                    cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                                }
                            }
                        }
                        drawPath(
                            path = path,
                            brush = Brush.horizontalGradient(listOf(CloudBlueBright, CloudBlue, CloudBlueDeep)),
                            style = Stroke(width = 6f, cap = StrokeCap.Round)
                        )
                        pts.forEach { pt ->
                            drawCircle(color = CloudBlueTint, radius = 12f, center = pt)
                            drawCircle(color = CloudBlueDeep, radius = 6f, center = pt)
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        bandLabels.forEachIndexed { idx, freq ->
                            val db = activeBands.getOrElse(idx) { 0 }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (db > 0) "+${db}dB" else "${db}dB",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (eqOn) CloudBlueDeep else SlateMuted
                                )
                                Text(freq, style = MaterialTheme.typography.labelSmall, color = SlateCoolGrey)
                            }
                        }
                    }
                }
            }

            // 2. Manual 5-Band Sliders (Automatically switches to Custom on drag)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhiteSurface,
                border = BorderStroke(1.dp, CloudHairline),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth().alpha(if (eqOn) 1f else 0.55f)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "5-Band Fine Tuning",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = SlateInk
                        )
                        Text(
                            text = "-12 dB to +12 dB",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateCoolGrey
                        )
                    }
                    bandLabels.forEachIndexed { idx, freq ->
                        val bandDb = activeBands.getOrElse(idx) { 0 }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = freq,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = SlateInk,
                                modifier = Modifier.width(52.dp)
                            )
                            Slider(
                                value = bandDb.toFloat(),
                                onValueChange = { value ->
                                    if (!eqOn) onToggleEqEnabled(true)
                                    onSetBandLevel(idx, kotlin.math.round(value).toInt())
                                },
                                valueRange = -12f..12f,
                                steps = 23,
                                modifier = Modifier.weight(1f).testTag("eq_band_slider_$idx"),
                                colors = SliderDefaults.colors(
                                    thumbColor = CloudBlue,
                                    activeTrackColor = CloudBlue,
                                    inactiveTrackColor = CloudSurfaceCool
                                )
                            )
                            Text(
                                text = if (bandDb > 0) "+$bandDb" else "$bandDb",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = CloudBlueDeep,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(34.dp)
                            )
                        }
                    }
                }
            }

            // 3. Bass Boost & 3D Virtualizer Hardware AudioFX Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhiteSurface,
                border = BorderStroke(1.dp, CloudHairline),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Hardware Audio Enhancement",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SlateInk
                    )
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Bass Boost", style = MaterialTheme.typography.titleSmall, color = SlateInk)
                            Text("${(preferences.bassBoostLevel * 100).toInt()}%", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = CloudBlueDeep)
                        }
                        Slider(
                            value = preferences.bassBoostLevel,
                            onValueChange = onSetBassBoost,
                            modifier = Modifier.testTag("eq_bass_boost_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = CloudBlue,
                                activeTrackColor = CloudBlue,
                                inactiveTrackColor = CloudSurfaceCool
                            )
                        )
                    }
                    HorizontalDivider(color = CloudHairline)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Virtualizer / 3D Surround", style = MaterialTheme.typography.titleSmall, color = SlateInk)
                            Text("${(preferences.virtualizerLevel * 100).toInt()}%", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = CloudBlueDeep)
                        }
                        Slider(
                            value = preferences.virtualizerLevel,
                            onValueChange = onSetVirtualizer,
                            modifier = Modifier.testTag("eq_virtualizer_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = CloudBlue,
                                activeTrackColor = CloudBlue,
                                inactiveTrackColor = CloudSurfaceCool
                            )
                        )
                    }
                }
            }

            // 4. All 16 Ready-to-Use Studio Presets + Custom (2-Column Grid)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "16 Studio Presets",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = SlateInk
                )
                EqualizerPreset.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { preset ->
                            val selected = preset == preferences.equalizerPreset && eqOn
                            Surface(
                                onClick = {
                                    if (!eqOn) onToggleEqEnabled(true)
                                    onSelectPreset(preset, null)
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) CloudBlueTint else PureWhiteSurface,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) CloudBlue else CloudHairline
                                ),
                                shadowElevation = if (selected) 3.dp else 1.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .tactilePressScale(0.96f)
                                    .testTag("eq_preset_${preset.name.lowercase()}")
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                            ),
                                            color = if (selected) CloudBlueDeep else SlateInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, null, tint = CloudBlueDeep, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateCoolGrey,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // 5. Creative Audio FX (Slowed + Reverb, Spatial 8D, Speed & Pitch)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhiteSurface,
                border = BorderStroke(1.dp, CloudHairline),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Slowed + Reverb", style = MaterialTheme.typography.titleMedium, color = SlateInk)
                            Text("0.85x tempo · 0.88x pitch · Hall reverb", style = MaterialTheme.typography.bodySmall, color = SlateCoolGrey)
                        }
                        Switch(
                            checked = preferences.slowedReverbEnabled,
                            onCheckedChange = onToggleSlowedReverb,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureSnow,
                                checkedTrackColor = CloudBlue,
                                uncheckedThumbColor = PureSnow,
                                uncheckedTrackColor = CloudSurfaceCool
                            )
                        )
                    }
                    HorizontalDivider(color = CloudHairline)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Playback Speed", style = MaterialTheme.typography.titleSmall, color = SlateInk)
                            Text("${"%.2f".format(preferences.playbackSpeed)}x", style = MaterialTheme.typography.labelLarge, color = CloudBlueDeep)
                        }
                        Slider(
                            value = preferences.playbackSpeed.coerceIn(0.5f, 2.0f),
                            onValueChange = { onSetSpeed((kotlin.math.round(it * 20f) / 20f).coerceIn(0.5f, 2.0f)) },
                            valueRange = 0.5f..2.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = CloudBlue,
                                activeTrackColor = CloudBlue,
                                inactiveTrackColor = CloudSurfaceCool
                            )
                        )
                    }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Playback Pitch", style = MaterialTheme.typography.titleSmall, color = SlateInk)
                            Text("${"%.2f".format(preferences.playbackPitch)}x", style = MaterialTheme.typography.labelLarge, color = CloudBlueDeep)
                        }
                        Slider(
                            value = preferences.playbackPitch.coerceIn(0.75f, 1.25f),
                            onValueChange = { onSetPitch((kotlin.math.round(it * 20f) / 20f).coerceIn(0.75f, 1.25f)) },
                            valueRange = 0.75f..1.25f,
                            colors = SliderDefaults.colors(
                                thumbColor = CloudBlue,
                                activeTrackColor = CloudBlue,
                                inactiveTrackColor = CloudSurfaceCool
                            )
                        )
                    }
                    OutlinedButton(
                        onClick = onResetSpeedAndPitch,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CloudBlueBorder),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, null, tint = CloudBlueDeep, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset Speed & Pitch to 1.0x", color = CloudBlueDeep, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
