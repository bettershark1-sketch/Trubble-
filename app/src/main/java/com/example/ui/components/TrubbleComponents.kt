package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient as AndroidLinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.os.Environment
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil.imageLoader
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import android.graphics.BitmapFactory
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.R
import com.example.data.model.AlbumRecord
import com.example.data.model.ArtistProfile
import com.example.data.model.DownloadStatus
import com.example.data.model.PlayerUiState
import com.example.data.model.PlaylistRecord
import com.example.data.model.Track
import com.example.ui.theme.CloudBlue
import com.example.ui.theme.CloudBlueBorder
import com.example.ui.theme.CloudBlueBright
import com.example.ui.theme.CloudBlueDeep
import com.example.ui.theme.CloudBlueSoftWash
import com.example.ui.theme.CloudBlueTint
import com.example.ui.theme.CloudGlassSheetBg
import com.example.ui.theme.CloudHairline
import com.example.ui.theme.CloudShadowInk
import com.example.ui.theme.CloudSurfaceCool
import com.example.ui.theme.CloudSurfaceSoft
import com.example.ui.theme.CloudWhiteBg
import com.example.ui.theme.EditorialSuccess
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.HeartCoral
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoGlowTint
import com.example.ui.theme.LocalTrubbleAppearance
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.PureSnow
import com.example.ui.theme.SoftGraphite
import com.example.ui.theme.VividViolet
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SlateCharcoal
import com.example.ui.theme.SlateCoolGrey
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Flutter-like tactile spring scale press modifier.
 */
fun Modifier.tactilePressScale(
    pressedScale: Float = 0.94f,
    interactionSource: MutableInteractionSource? = null
): Modifier = composed {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "tactile_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Safe top-area padding combining Android status bar + display cutout (notch/punch-hole)
 * insets so top headers, icons, and banners never touch or overlap system status icons.
 */
fun Modifier.trubbleTopSafePadding(extraTop: Dp = 14.dp): Modifier = composed {
    this
        .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
        .padding(top = extraTop)
}

/**
 * Staggered Flutter-style fade-in + subtle upward slide entrance for sections and cards.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index.coerceIn(0, 8) * 45L))
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(320, easing = FastOutSlowInEasing)) +
            slideInVertically(
                initialOffsetY = { it / 10 },
                animationSpec = tween(360, easing = FastOutSlowInEasing)
            )
    ) {
        content()
    }
}

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) "%.2f GB".format(mb / 1024.0) else "%.1f MB".format(mb)
}

fun shareTrackIntent(context: Context, track: Track) {
    val text = "Listening to \"${track.title}\" by ${track.artistName} on Trubble."
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, track.title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share Song"))
}

/**
 * Custom Trubble circular purple-to-indigo "T" logo mark on Obsidian Black.
 */
@Composable
fun TrubbleLogoMark(
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = ObsidianBg,
        border = BorderStroke(1.2.dp, ElectricIndigo.copy(alpha = 0.55f)),
        shadowElevation = 8.dp
    ) {
        Image(
            painter = painterResource(R.drawable.trubble_icon_1024),
            contentDescription = "Trubble logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * GPU-lightweight Dynamic Cover-Art Color Blur Backdrop for Now Playing.
 *
 * - Loads a downscaled 128x128 software bitmap via Coil (`.allowHardware(false)`) so `Palette`
 *   never crashes on Android 8+ hardware bitmaps and stays ultra-fast on 2GB–3GB RAM devices.
 * - Extracts `dominantSwatch`, `vibrantSwatch`, and `darkMutedSwatch`, safely clamping luminance
 *   so Pure Snow white text always stays 100% readable.
 * - Smoothly transitions colors via `animateColorAsState(tween(550))` into a multi-layered radial
 *   + vertical ambient glow over Obsidian Black (`#09090B`) — zero expensive real-time blur shaders.
 */
@Composable
fun DynamicAlbumArtBackdrop(
    artworkUrl: String?,
    artworkRes: Int?,
    isPlaying: Boolean = true,
    accentPrimary: Color = ElectricIndigo,
    accentBright: Color = VividViolet,
    accentSoftWash: Color = IndigoGlowTint,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var targetPrimary by remember { mutableStateOf(accentPrimary) }
    var targetVibrant by remember { mutableStateOf(accentBright) }
    var targetDeep by remember { mutableStateOf(accentSoftWash) }

    LaunchedEffect(artworkUrl, artworkRes) {
        val dataSource: Any? = artworkUrl?.takeIf { it.isNotBlank() } ?: artworkRes
        if (dataSource == null) {
            targetPrimary = accentPrimary
            targetVibrant = accentBright
            targetDeep = accentSoftWash
            return@LaunchedEffect
        }

        val extracted = withContext(Dispatchers.Default) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(dataSource)
                    .size(128, 128)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(request)
                val drawable = (result as? SuccessResult)?.drawable
                val bitmap = (drawable as? BitmapDrawable)?.bitmap
                if (bitmap != null && !bitmap.isRecycled) {
                    val palette = Palette.from(bitmap)
                        .maximumColorCount(12)
                        .generate()

                    val domRgb = palette.dominantSwatch?.rgb
                    val vibRgb = palette.vibrantSwatch?.rgb ?: palette.lightVibrantSwatch?.rgb ?: domRgb
                    val darkRgb = palette.darkMutedSwatch?.rgb ?: palette.darkVibrantSwatch?.rgb ?: domRgb

                    val primaryColor = domRgb?.let { clampForObsidianBackdrop(it, maxLightness = 0.36f, minSaturation = 0.28f) }
                        ?: accentPrimary
                    val vibrantColor = vibRgb?.let { clampForObsidianBackdrop(it, maxLightness = 0.44f, minSaturation = 0.35f) }
                        ?: accentBright
                    val deepColor = darkRgb?.let { clampForObsidianBackdrop(it, maxLightness = 0.16f, minSaturation = 0.22f) }
                        ?: accentSoftWash
                    Triple(primaryColor, vibrantColor, deepColor)
                } else {
                    null
                }
            }.getOrNull()
        }

        if (extracted != null) {
            targetPrimary = extracted.first
            targetVibrant = extracted.second
            targetDeep = extracted.third
        } else {
            targetPrimary = accentPrimary
            targetVibrant = accentBright
            targetDeep = accentSoftWash
        }
    }

    val animatedPrimary by animateColorAsState(
        targetValue = targetPrimary,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "backdrop_primary"
    )
    val animatedVibrant by animateColorAsState(
        targetValue = targetVibrant,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "backdrop_vibrant"
    )
    val animatedDeep by animateColorAsState(
        targetValue = targetDeep,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "backdrop_deep"
    )
    val intensity by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.72f,
        animationSpec = tween(durationMillis = 450),
        label = "backdrop_intensity"
    )

    Box(modifier = modifier.background(ObsidianBg)) {
        // Layer 1: Smooth vertical base wash melting seamlessly into Obsidian Black at bottom
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to animatedPrimary.copy(alpha = 0.62f * intensity),
                            0.36f to animatedDeep.copy(alpha = 0.78f * intensity),
                            0.72f to ObsidianBg.copy(alpha = 0.96f),
                            1.0f to ObsidianBg
                        )
                    )
                )
        )
        // Layer 2: Soft ambient upper-center blurred radial bloom behind cover art (GPU-lightweight)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to animatedVibrant.copy(alpha = 0.36f * intensity),
                            0.48f to animatedPrimary.copy(alpha = 0.18f * intensity),
                            1.0f to Color.Transparent
                        ),
                        center = Offset(x = 540f, y = 420f),
                        radius = 960f
                    )
                )
        )
        // Layer 3: Subtle protective obsidian readability vignette over controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black.copy(alpha = 0.16f),
                            0.55f to Color.Black.copy(alpha = 0.28f),
                            0.85f to ObsidianBg.copy(alpha = 0.92f),
                            1.0f to ObsidianBg
                        )
                    )
                )
        )
    }
}

private fun clampForObsidianBackdrop(rgb: Int, maxLightness: Float, minSaturation: Float): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(rgb, hsl)
    hsl[1] = hsl[1].coerceIn(minSaturation, 0.78f)
    hsl[2] = hsl[2].coerceIn(0.10f, maxLightness)
    return Color(ColorUtils.HSLToColor(hsl))
}

/**
 * Tactile spring Heart-Burst button (pure GPU scale + expanding ring flash, zero lag).
 */
@Composable
fun AnimatedHeartButton(
    isLiked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    testTag: String? = null
) {
    val burstScale = remember { Animatable(1f) }
    val ringScale = remember { Animatable(0.6f) }
    val ringAlpha = remember { Animatable(0f) }

    LaunchedEffect(isLiked) {
        if (isLiked) {
            burstScale.snapTo(0.8f)
            ringScale.snapTo(0.65f)
            ringAlpha.snapTo(0.75f)
            launch {
                burstScale.animateTo(
                    targetValue = 1.28f,
                    animationSpec = tween(130, easing = FastOutSlowInEasing)
                )
                burstScale.animateTo(
                    targetValue = 1.0f,
                    animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium)
                )
            }
            launch {
                ringScale.animateTo(1.75f, tween(320, easing = FastOutSlowInEasing))
            }
            launch {
                ringAlpha.animateTo(0f, tween(320, easing = FastOutSlowInEasing))
            }
        } else {
            burstScale.animateTo(1f, tween(140))
            ringAlpha.snapTo(0f)
        }
    }

    val heartTint by animateColorAsState(
        targetValue = if (isLiked) VividViolet else SlateCoolGrey,
        animationSpec = tween(160),
        label = "heart_tint"
    )

    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (ringAlpha.value > 0.01f) {
                Box(
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer {
                            scaleX = ringScale.value
                            scaleY = ringScale.value
                            alpha = ringAlpha.value
                        }
                        .border(2.dp, VividViolet, CircleShape)
                )
            }
            Icon(
                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (isLiked) "Unlike" else "Like",
                tint = heartTint,
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        scaleX = burstScale.value
                        scaleY = burstScale.value
                    }
            )
        }
    }
}

@Composable
fun ShimmerTrackRow(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "shimmer")
    val alpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(820, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "shimmer_alpha"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(CloudSurfaceCool.copy(alpha = alpha))
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(CloudSurfaceCool.copy(alpha = alpha))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.38f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(CloudSurfaceSoft.copy(alpha = alpha))
            )
        }
    }
}

/**
 * Flutter Material 3 Cloud Blue custom seek bar with smooth drag & tap-to-seek.
 */
@Composable
fun SleekBlueSeekBar(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    accentPrimary: Color = CloudBlue,
    accentBright: Color = CloudBlueBright,
    accentDeep: Color = CloudBlueDeep,
    modifier: Modifier = Modifier
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(value) }
    val displayValue = if (dragging) dragFraction else value.coerceIn(0f, 1f)
    val thumbRadiusDp by animateFloatAsState(
        targetValue = if (dragging) 9.5f else 6.5f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "seek_thumb"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange(frac)
                    onValueChangeFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        dragFraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onValueChange(dragFraction)
                    },
                    onDragEnd = {
                        dragging = false
                        onValueChangeFinished()
                    },
                    onDragCancel = {
                        dragging = false
                        onValueChangeFinished()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onValueChange(dragFraction)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(24.dp)) {
            val cy = size.height / 2f
            val trackH = 5.dp.toPx()
            val fillW = size.width * displayValue

            // Cool grey inactive track
            drawRoundRect(
                color = CloudSurfaceCool,
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size(size.width, trackH),
                cornerRadius = CornerRadius(trackH, trackH)
            )
            // Soft active glow synced to album palette
            if (fillW > 2f) {
                drawRoundRect(
                    color = accentPrimary.copy(alpha = 0.22f),
                    topLeft = Offset(0f, cy - trackH * 1.15f),
                    size = Size(fillW, trackH * 2.3f),
                    cornerRadius = CornerRadius(trackH * 2, trackH * 2)
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(accentBright, accentPrimary, accentDeep)),
                    topLeft = Offset(0f, cy - trackH / 2f),
                    size = Size(fillW, trackH),
                    cornerRadius = CornerRadius(trackH, trackH)
                )
            }
            // Crisp ringed Pure White thumb dot
            val thumbR = thumbRadiusDp.dp.toPx()
            val cx = fillW.coerceIn(thumbR, (size.width - thumbR).coerceAtLeast(thumbR))
            drawCircle(
                color = accentPrimary.copy(alpha = 0.24f),
                radius = thumbR * 1.65f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = accentPrimary,
                radius = thumbR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = PureSnow,
                radius = thumbR * 0.58f,
                center = Offset(cx, cy)
            )
        }
    }
}

private val GOOGLE_THUMB_WH_REGEX = Regex("""=w\d+-h\d+[^&\s]*""")
private val GOOGLE_THUMB_SIZE_REGEX = Regex("""=s\d+[^&\s]*""")

/**
 * Upgrades cover art URLs to maximum crisp HD/4K resolution when supported by CDN sizing parameters.
 */
fun upgradeArtworkUrlToHd(rawUrl: String?): String? {
    val trimmed = rawUrl?.trim()?.replace("http://", "https://").orEmpty()
    if (trimmed.isBlank()) return null
    val lower = trimmed.lowercase()
    return when {
        lower.contains("googleusercontent.com") || lower.contains("ggpht.com") -> {
            when {
                GOOGLE_THUMB_WH_REGEX.containsMatchIn(trimmed) ->
                    GOOGLE_THUMB_WH_REGEX.replace(trimmed, "=w1000-h1000-l90-rj")
                GOOGLE_THUMB_SIZE_REGEX.containsMatchIn(trimmed) ->
                    GOOGLE_THUMB_SIZE_REGEX.replace(trimmed, "=s1000-rj")
                else -> trimmed
            }
        }
        else -> trimmed
    }
}

fun fallbackArtworkUrlFor(currentUrl: String?): String? = null

@Composable
fun TrubbleArtwork(
    artworkRes: Int?,
    artworkUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    fallbackIcon: ImageVector = Icons.Rounded.MusicNote
) {
    val context = LocalContext.current
    val appearance = LocalTrubbleAppearance.current
    val shape = RoundedCornerShape(cornerRadius)
    val initialHdUrl = remember(artworkUrl, appearance.sharp4kCoverMode) {
        if (appearance.sharp4kCoverMode) upgradeArtworkUrlToHd(artworkUrl) else artworkUrl
    }
    var activeUrl by remember(initialHdUrl) { mutableStateOf(initialHdUrl) }

    Box(
        modifier = modifier
            .clip(shape)
            .background(CloudSurfaceSoft),
        contentAlignment = Alignment.Center
    ) {
        when {
            !activeUrl.isNullOrBlank() -> {
                val request = remember(activeUrl) {
                    ImageRequest.Builder(context)
                        .data(activeUrl)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .crossfade(180)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    onError = {
                        val nextFallback = fallbackArtworkUrlFor(activeUrl)
                        if (nextFallback != null && nextFallback != activeUrl) {
                            activeUrl = nextFallback
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            artworkRes != null -> {
                Image(
                    painter = painterResource(artworkRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = contentDescription,
                    tint = CloudBlue,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
fun AnimatedEqualizerBars(
    isPlaying: Boolean,
    color: Color = ElectricIndigo,
    modifier: Modifier = Modifier
) {
    if (!isPlaying) {
        Row(
            modifier = modifier.height(16.dp),
            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            listOf(0.32f, 0.58f, 0.34f).forEach { frac ->
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .graphicsLayer {
                            scaleY = frac
                            transformOrigin = TransformOrigin(0.5f, 1f)
                        }
                        .clip(RoundedCornerShape(2.dp))
                        .background(color.copy(alpha = 0.7f))
                )
            }
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "eq_bars")
    val b1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(360, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bar1"
    )
    val b2 by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(tween(440, easing = LinearEasing), RepeatMode.Reverse),
        label = "bar2"
    )
    val b3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(tween(310, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bar3"
    )
    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(b1, b2, b3).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(16.dp)
                    .graphicsLayer {
                        scaleY = frac
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

/**
 * Isolated Memoized Audio Seekbar & Timer Composable.
 * Collects [positionMsFlow] inside its own scope so 300ms playback ticks NEVER recompose
 * the full Now Playing screen, cover art, buttons, or song lists.
 */
@Composable
fun IsolatedPlaybackSeekbar(
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    compactLabels: Boolean = false,
    modifier: Modifier = Modifier
) {
    val livePosMs by positionMsFlow.collectAsStateWithLifecycle()
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val liveFraction = (livePosMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val shownFraction = if (isScrubbing) scrubFraction else liveFraction
    val shownPosMs = if (isScrubbing) (scrubFraction * safeDuration).toLong() else livePosMs

    Column(modifier = modifier.fillMaxWidth()) {
        SleekBlueSeekBar(
            value = shownFraction,
            onValueChange = { frac ->
                isScrubbing = true
                scrubFraction = frac
            },
            onValueChangeFinished = {
                onSeek((scrubFraction * safeDuration).toLong())
                isScrubbing = false
            }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDuration(shownPosMs),
                style = if (compactLabels) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                color = SlateCoolGrey
            )
            Text(
                text = if (durationMs > 0L) formatDuration(safeDuration) else "--:--",
                style = if (compactLabels) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                color = SlateCoolGrey
            )
        }
    }
}

@Composable
fun EditorialTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CloudWhiteBg)
            .trubbleTopSafePadding(extraTop = 10.dp)
            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = PureWhiteSurface,
                border = BorderStroke(1.dp, CloudHairline),
                shadowElevation = 2.dp,
                modifier = Modifier.size(42.dp).testTag("back_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = SlateInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = SlateInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateCoolGrey,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun EditorialSectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = SlateInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = CloudBlueDeep
                )
            }
        }
    }
}

/**
 * Sleek borderless flat song row directly on Obsidian Black (`#09090B`):
 * - 54dp square artwork with 8dp rounded corners
 * - Line 1: Crisp Pure White (`#F8FAFC`, 16sp SemiBold) title (Vibrant Orange `#F97316` when active)
 * - Line 2: 13dp Heart icon (`#F97316` when liked, `#94A3B8` otherwise) + 5dp gap + `"Artist • M:SS"`
 * - Right: Clean 3-dot `MoreVert` icon (`#94A3B8`)
 */
@Composable
fun TrackListItem(
    track: Track,
    isPlayingThis: Boolean,
    isCurrentlyPlaying: Boolean,
    isLiked: Boolean,
    downloadStatus: DownloadStatus = DownloadStatus.NOT_DOWNLOADED,
    indexNumber: Int? = null,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val appearance = LocalTrubbleAppearance.current
    val subtitleColor = Color(0xFF94A3B8)
    val durationLabel = if (track.durationMs > 0L) formatDuration(track.durationMs) else ""
    val artistAndDuration = if (durationLabel.isNotBlank()) {
        "${track.artistName} • $durationLabel"
    } else {
        track.artistName
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = appearance.rowMinHeight)
            .tactilePressScale(0.985f, interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(
                start = 16.dp,
                end = 6.dp,
                top = appearance.rowVerticalPadding,
                bottom = appearance.rowVerticalPadding
            )
            .testTag("track_row_${track.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (indexNumber != null) {
            Text(
                text = indexNumber.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = if (isPlayingThis) ElectricIndigo else subtitleColor,
                modifier = Modifier.width(24.dp)
            )
        }
        Box(modifier = Modifier.size(54.dp)) {
            TrubbleArtwork(
                artworkRes = track.artworkRes,
                artworkUrl = track.artworkUrl,
                contentDescription = track.title,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 8.dp
            )
            if (isPlayingThis) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x9909090B)),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedEqualizerBars(isPlaying = isCurrentlyPlaying, color = ElectricIndigo)
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 20.sp
                ),
                color = if (isPlayingThis) ElectricIndigo else Color(0xFFF8FAFC),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isLiked) "Liked" else null,
                    tint = if (isLiked) ElectricIndigo else subtitleColor,
                    modifier = Modifier.size(13.dp)
                )
                if (downloadStatus == DownloadStatus.COMPLETED) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Downloaded",
                        tint = EditorialSuccess,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = artistAndDuration,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(
            onClick = onMoreClick,
            modifier = Modifier
                .size(48.dp)
                .testTag("track_more_${track.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "More options",
                tint = subtitleColor,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
fun AlbumEditorialCard(
    album: AlbumRecord,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .width(156.dp)
            .tactilePressScale(0.96f)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = CloudShadowInk.copy(alpha = 0.06f),
                spotColor = CloudShadowInk.copy(alpha = 0.08f)
            )
            .testTag("album_card_${album.id}"),
        shape = RoundedCornerShape(20.dp),
        color = PureWhiteSurface,
        border = BorderStroke(1.dp, CloudHairline)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            TrubbleArtwork(
                artworkRes = album.artworkRes,
                artworkUrl = album.artworkUrl,
                contentDescription = album.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                cornerRadius = 14.dp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = album.title,
                style = MaterialTheme.typography.titleSmall,
                color = SlateInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = album.artistName,
                style = MaterialTheme.typography.bodySmall,
                color = SlateCoolGrey,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ArtistEditorialCard(
    artist: ArtistProfile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(114.dp)
            .tactilePressScale(0.95f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag("artist_card_${artist.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = CloudShadowInk.copy(alpha = 0.08f),
                    spotColor = CloudShadowInk.copy(alpha = 0.12f)
                )
                .clip(CircleShape)
                .background(PureWhiteSurface)
                .border(2.dp, PureWhiteSurface, CircleShape)
        ) {
            TrubbleArtwork(
                artworkRes = artist.portraitRes,
                artworkUrl = artist.portraitUrl,
                contentDescription = artist.name,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 48.dp,
                fallbackIcon = Icons.Rounded.Person
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = artist.name,
            style = MaterialTheme.typography.titleSmall,
            color = SlateInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = artist.primaryGenre,
            style = MaterialTheme.typography.bodySmall,
            color = SlateCoolGrey,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PlaylistEditorialCard(
    playlist: PlaylistRecord,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .width(164.dp)
            .tactilePressScale(0.96f)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = CloudShadowInk.copy(alpha = 0.06f),
                spotColor = CloudShadowInk.copy(alpha = 0.08f)
            )
            .testTag("playlist_card_${playlist.id}"),
        shape = RoundedCornerShape(20.dp),
        color = PureWhiteSurface,
        border = BorderStroke(1.dp, CloudHairline)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            TrubbleArtwork(
                artworkRes = playlist.artworkRes,
                artworkUrl = playlist.artworkUri,
                contentDescription = playlist.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                cornerRadius = 14.dp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = playlist.title,
                style = MaterialTheme.typography.titleSmall,
                color = SlateInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${playlist.trackIds.size} songs",
                style = MaterialTheme.typography.bodySmall,
                color = SlateCoolGrey,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Floating Pure White Flutter-style Mini-Player pill above Bottom Nav.
 * Features soft shadow, hairline border, marquee title, artist only, Play/Pause, animated Heart,
 * swipe left/right to skip, and ultra-thin Cloud Blue bottom progress bar.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrubbleMiniPlayer(
    playerState: PlayerUiState,
    positionMsFlow: StateFlow<Long>,
    isLiked: Boolean,
    onOpenPlayer: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleLike: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playerState.currentTrack ?: return
    var swipeDelta by remember { mutableFloatStateOf(0f) }

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .pointerInput(track.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (swipeDelta < -60f) onNext()
                        else if (swipeDelta > 60f) onPrevious()
                        swipeDelta = 0f
                    },
                    onHorizontalDrag = { _, dragAmount -> swipeDelta += dragAmount }
                )
            }
            .testTag("mini_player"),
        shape = RoundedCornerShape(24.dp),
        darkGlassColor = Color(0xD4141418),
        accentGlow = playerState.isPlaying,
        shadowElevation = 18.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenPlayer)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrubbleArtwork(
                    artworkRes = track.artworkRes,
                    artworkUrl = track.artworkUrl,
                    contentDescription = track.title,
                    modifier = Modifier.size(44.dp),
                    cornerRadius = 12.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = PureSnow,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee()
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = track.artistName,
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateCoolGrey,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                AnimatedHeartButton(
                    isLiked = isLiked,
                    onClick = onToggleLike,
                    iconSize = 20.dp,
                    modifier = Modifier.size(44.dp),
                    testTag = "mini_player_like"
                )
                Spacer(Modifier.width(2.dp))
                Surface(
                    onClick = onPlayPause,
                    shape = CircleShape,
                    color = ElectricIndigo,
                    modifier = Modifier
                        .size(42.dp)
                        .tactilePressScale(0.92f)
                        .testTag("mini_player_play_pause")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                            tint = Color(0xFF09090B),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            IsolatedMiniProgressBar(
                positionMsFlow = positionMsFlow,
                durationMs = playerState.durationMs
            )
        }
    }
}

@Composable
private fun IsolatedMiniProgressBar(
    positionMsFlow: StateFlow<Long>,
    durationMs: Long
) {
    val posMs by positionMsFlow.collectAsStateWithLifecycle()
    val progress = if (durationMs > 0L) (posMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .background(CloudSurfaceSoft)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress)
                .height(2.5.dp)
                .background(Brush.horizontalGradient(listOf(CloudBlueBright, CloudBlue)))
        )
    }
}

@Composable
fun EditorialEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    diagnosticDetail: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 44.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = CloudBlueTint,
            modifier = Modifier.size(68.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = CloudBlueDeep,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = SlateInk
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = SlateCoolGrey,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (!diagnosticDetail.isNullOrBlank() && diagnosticDetail != subtitle) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CloudSurfaceSoft,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Text(
                    text = diagnosticDetail,
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateCoolGrey,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            val appearance = LocalTrubbleAppearance.current
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onAction,
                shape = appearance.primaryButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricIndigo,
                    contentColor = OnAccentDark
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Text(actionLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsSheet(
    track: Track,
    isLiked: Boolean,
    downloadStatus: DownloadStatus,
    onDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onStartRadio: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDownloadOrRemove: () -> Unit,
    onGoToArtist: () -> Unit,
    onGoToAlbum: () -> Unit,
    onShare: () -> Unit,
    onReport: () -> Unit,
    onOpenEqualizer: (() -> Unit)? = null,
    onOpenSleepTimer: (() -> Unit)? = null,
    onOpenSpeedFx: (() -> Unit)? = null,
    crossfadeSeconds: Int? = null,
    onChangeCrossfade: ((Int) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xEC141418),
        contentColor = PureSnow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.25f),
                                ElectricIndigo.copy(alpha = 0.70f),
                                Color.White.copy(alpha = 0.25f)
                            )
                        )
                    )
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 26.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrubbleArtwork(
                    artworkRes = track.artworkRes,
                    artworkUrl = track.artworkUrl,
                    contentDescription = track.title,
                    modifier = Modifier.size(54.dp),
                    cornerRadius = 12.dp
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = SlateInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artistName,
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateCoolGrey,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(color = CloudHairline, modifier = Modifier.padding(vertical = 4.dp))

            SheetOptionRow(
                icon = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                iconTint = if (isLiked) ElectricIndigo else VividViolet,
                label = if (isLiked) "Remove from Liked Songs" else "Add to Liked Songs",
                onClick = { onToggleLike(); onDismiss() }
            )
            SheetOptionRow(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                label = "Add to Playlist",
                onClick = { onDismiss(); onAddToPlaylist() }
            )
            SheetOptionRow(
                icon = Icons.Rounded.Radio,
                label = "Go to Song Radio",
                onClick = { onStartRadio(); onDismiss() }
            )
            SheetOptionRow(
                icon = Icons.Rounded.PlayArrow,
                label = "Play Next",
                onClick = { onPlayNext(); onDismiss() }
            )
            SheetOptionRow(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                label = "Add to Queue",
                onClick = { onAddToQueue(); onDismiss() }
            )
            if (onOpenSpeedFx != null) {
                SheetOptionRow(
                    icon = Icons.Rounded.Speed,
                    label = "Speed & 1-Tap Slowed+Reverb",
                    onClick = { onDismiss(); onOpenSpeedFx() }
                )
            }
            if (onOpenSleepTimer != null) {
                SheetOptionRow(
                    icon = Icons.Rounded.Timer,
                    label = "Sleep Timer (10s Fade-out)",
                    onClick = { onDismiss(); onOpenSleepTimer() }
                )
            }
            if (onOpenEqualizer != null) {
                SheetOptionRow(
                    icon = Icons.Rounded.GraphicEq,
                    label = "Equalizer & Bass Boost",
                    onClick = { onDismiss(); onOpenEqualizer() }
                )
            }
            if (crossfadeSeconds != null && onChangeCrossfade != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Crossfade",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = SlateInk
                        )
                        Text(
                            text = if (crossfadeSeconds == 0) "Off" else "${crossfadeSeconds}s",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = VividViolet
                        )
                    }
                    Slider(
                        value = crossfadeSeconds.toFloat(),
                        onValueChange = { onChangeCrossfade(it.toInt().coerceIn(0, 12)) },
                        valueRange = 0f..12f,
                        steps = 11,
                        colors = SliderDefaults.colors(
                            thumbColor = PureSnow,
                            activeTrackColor = ElectricIndigo,
                            inactiveTrackColor = SoftGraphite
                        )
                    )
                }
            }
            SheetOptionRow(
                icon = if (downloadStatus == DownloadStatus.COMPLETED) Icons.Rounded.CheckCircle else Icons.Outlined.Download,
                iconTint = if (downloadStatus == DownloadStatus.COMPLETED) EditorialSuccess else CloudBlueDeep,
                label = if (downloadStatus == DownloadStatus.COMPLETED) "Remove Offline Download" else "Save Offline",
                onClick = { onDownloadOrRemove(); onDismiss() }
            )
            SheetOptionRow(
                icon = Icons.Rounded.Person,
                label = "Go to Artist",
                onClick = { onDismiss(); onGoToArtist() }
            )
            SheetOptionRow(
                icon = Icons.Rounded.Album,
                label = "Go to Album",
                onClick = { onDismiss(); onGoToAlbum() }
            )
            SheetOptionRow(
                icon = Icons.Rounded.Share,
                label = "Share Aesthetic Song Card",
                onClick = { onDismiss(); onShare() }
            )
            SheetOptionRow(
                icon = Icons.Outlined.Flag,
                iconTint = SlateCoolGrey,
                label = "Report Issue",
                onClick = { onDismiss(); onReport() }
            )
        }
    }
}

@Composable
private fun SheetOptionRow(
    icon: ImageVector,
    label: String,
    iconTint: Color = CloudBlueDeep,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CloudBlueTint.copy(alpha = 0.65f),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = SlateInk
        )
    }
}

@Composable
fun AddToPlaylistDialog(
    track: Track,
    userPlaylists: List<PlaylistRecord>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onCreateNewPlaylist: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhiteSurface,
        titleContentColor = SlateInk,
        textContentColor = SlateCharcoal,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Add to Playlist",
                style = MaterialTheme.typography.headlineSmall,
                color = SlateInk
            )
        },
        text = {
            Column {
                Text(
                    text = "${track.title} · ${track.artistName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateCoolGrey,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(14.dp))
                if (userPlaylists.isEmpty()) {
                    Text(
                        text = "You haven't created any playlists yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateCoolGrey
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(userPlaylists, key = { it.id }) { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSelectPlaylist(pl.id)
                                        onDismiss()
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CloudBlueTint,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = CloudBlueDeep,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.title, style = MaterialTheme.typography.titleSmall, color = SlateInk)
                                    Text("${pl.trackIds.size} songs", style = MaterialTheme.typography.bodySmall, color = SlateCoolGrey)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onDismiss(); onCreateNewPlaylist() },
                shape = LocalTrubbleAppearance.current.primaryButtonShape,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = OnAccentDark)
            ) {
                Text("New Playlist")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = SlateCoolGrey)
            }
        }
    )
}

@Composable
fun ReportIssueDialog(
    contentTitle: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhiteSurface,
        titleContentColor = SlateInk,
        textContentColor = SlateCharcoal,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Report Issue", style = MaterialTheme.typography.headlineSmall, color = SlateInk) },
        text = {
            Column {
                Text(
                    text = "Let us know what's wrong with \"$contentTitle\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateCoolGrey
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    placeholder = { Text("Describe the playback or metadata issue", color = SlateMuted) },
                    singleLine = false,
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CloudBlue,
                        unfocusedBorderColor = CloudSurfaceCool,
                        focusedTextColor = SlateInk,
                        unfocusedTextColor = SlateInk,
                        cursorColor = CloudBlue
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (reason.isNotBlank()) {
                        onSubmit(reason.trim())
                        onDismiss()
                    }
                },
                shape = LocalTrubbleAppearance.current.primaryButtonShape,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = OnAccentDark)
            ) {
                Text("Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SlateCoolGrey)
            }
        }
    )
}

/**
 * 100% Cloud White / Sky Blue / Soft Pastel Lyrics Share Card PNG Exporter (zero dark/purple).
 */
enum class LyricsCardTheme(
    val label: String,
    val startColorInt: Int,
    val endColorInt: Int,
    val cardBgInt: Int,
    val accentInt: Int,
    val previewStart: Color,
    val previewEnd: Color
) {
    CLOUD_WHITE(
        label = "Cloud White",
        startColorInt = 0xFFF8FAFC.toInt(),
        endColorInt = 0xFFE0F2FE.toInt(),
        cardBgInt = 0xFFFFFFFF.toInt(),
        accentInt = 0xFF0284C7.toInt(),
        previewStart = Color(0xFFF8FAFC),
        previewEnd = Color(0xFFE0F2FE)
    ),
    SKY_BREEZE(
        label = "Sky Breeze",
        startColorInt = 0xFFE0F2FE.toInt(),
        endColorInt = 0xFFBAE6FD.toInt(),
        cardBgInt = 0xFFFFFFFF.toInt(),
        accentInt = 0xFF0EA5E9.toInt(),
        previewStart = Color(0xFFE0F2FE),
        previewEnd = Color(0xFFBAE6FD)
    ),
    SOFT_MINT(
        label = "Soft Mint",
        startColorInt = 0xFFECFDF5.toInt(),
        endColorInt = 0xFFCCFBF1.toInt(),
        cardBgInt = 0xFFFFFFFF.toInt(),
        accentInt = 0xFF0D9488.toInt(),
        previewStart = Color(0xFFECFDF5),
        previewEnd = Color(0xFFCCFBF1)
    ),
    WARM_CREAM(
        label = "Warm Cream",
        startColorInt = 0xFFFFFBEB.toInt(),
        endColorInt = 0xFFFEF3C7.toInt(),
        cardBgInt = 0xFFFFFFFF.toInt(),
        accentInt = 0xFF0284C7.toInt(),
        previewStart = Color(0xFFFFFBEB),
        previewEnd = Color(0xFFFEF3C7)
    )
}

object LyricsShareCardExporter {
    suspend fun exportAndShare(
        context: Context,
        track: Track,
        selectedLines: List<String>,
        theme: LyricsCardTheme,
        saveToPicturesOnly: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val width = 1080
            val height = 1350
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = AndroidCanvas(bitmap)

            // Pastel gradient canvas backdrop
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = AndroidLinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    theme.startColorInt, theme.endColorInt, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            // Floating Pure White inner card
            val cardRect = RectF(64f, 72f, width - 64f, height - 72f)
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.cardBgInt
                setShadowLayer(34f, 0f, 16f, 0x1A0F172A)
            }
            canvas.drawRoundRect(cardRect, 54f, 54f, cardPaint)

            // Load artwork bitmap via shared singleton Coil ImageLoader (prevents memory leaks)
            val artBitmap: Bitmap? = track.artworkUrl?.let { url ->
                runCatching {
                    val req = ImageRequest.Builder(context)
                        .data(url)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .allowHardware(false)
                        .build()
                    val res = context.imageLoader.execute(req)
                    if (res is SuccessResult) (res.drawable as? BitmapDrawable)?.bitmap else null
                }.getOrNull()
            }

            // Header: Rounded Artwork + Song Title & Artist
            val artRect = RectF(126f, 134f, 276f, 284f)
            if (artBitmap != null) {
                val save = canvas.save()
                val clipPath = android.graphics.Path().apply {
                    addRoundRect(artRect, 32f, 32f, android.graphics.Path.Direction.CW)
                }
                canvas.clipPath(clipPath)
                canvas.drawBitmap(artBitmap, null, artRect, Paint(Paint.ANTI_ALIAS_FLAG))
                canvas.restoreToCount(save)
            } else {
                val phPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE0F2FE.toInt() }
                canvas.drawRoundRect(artRect, 32f, 32f, phPaint)
            }

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF0F172A.toInt()
                textSize = 44f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF64748B.toInt()
                textSize = 34f
            }
            canvas.drawText(track.title.take(28), 308f, 198f, titlePaint)
            canvas.drawText(track.artistName.take(32), 308f, 250f, artistPaint)

            // Subtle divider line
            val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFF1F5F9.toInt()
                strokeWidth = 3f
            }
            canvas.drawLine(126f, 332f, width - 126f, 332f, divPaint)

            // Large clean lyrics text
            val quoteText = selectedLines.joinToString("\n\n")
            val lyricPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF0F172A.toInt()
                textSize = if (quoteText.length > 130) 48f else 58f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val textWidth = width - 252
            val staticLayout = StaticLayout.Builder
                .obtain(quoteText, 0, quoteText.length, lyricPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(14f, 1.15f)
                .build()
            canvas.save()
            canvas.translate(126f, 404f)
            staticLayout.draw(canvas)
            canvas.restore()

            // Footer branding
            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.accentInt
                textSize = 34f
                letterSpacing = 0.16f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("TRUBBLE", 126f, height - 134f, brandPaint)

            val fileName = "trubble_lyrics_${System.currentTimeMillis()}.png"
            val outFile = if (saveToPicturesOnly) {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.cacheDir
                File(dir, fileName)
            } else {
                File(context.cacheDir, fileName)
            }
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            bitmap.recycle()

            if (!saveToPicturesOnly) {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Lyrics Card").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            }
            true
        }.getOrDefault(false)
    }
}

/**
 * High-resolution 1080x1920 Aesthetic Track Story Card PNG Exporter for WhatsApp Status / Instagram Stories.
 * Uses API-24-safe downscale + box-blur over album artwork so every Android device produces a lush,
 * frosted Cloud White / pastel aesthetic card with zero RenderEffect crashes.
 */
object TrackShareCardExporter {

    private fun boxBlurBitmap(source: Bitmap, radius: Int): Bitmap {
        val smallW = 54
        val smallH = 96
        val scaled = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        val pixels = IntArray(smallW * smallH)
        scaled.getPixels(pixels, 0, smallW, 0, 0, smallW, smallH)
        val temp = IntArray(smallW * smallH)
        val r = radius.coerceIn(1, 8)
        repeat(2) {
            // Horizontal pass
            for (y in 0 until smallH) {
                for (x in 0 until smallW) {
                    var sr = 0; var sg = 0; var sb = 0; var count = 0
                    for (dx in -r..r) {
                        val nx = (x + dx).coerceIn(0, smallW - 1)
                        val c = pixels[y * smallW + nx]
                        sr += (c shr 16) and 0xFF
                        sg += (c shr 8) and 0xFF
                        sb += c and 0xFF
                        count++
                    }
                    temp[y * smallW + x] = (0xFF shl 24) or ((sr / count) shl 16) or ((sg / count) shl 8) or (sb / count)
                }
            }
            // Vertical pass
            for (x in 0 until smallW) {
                for (y in 0 until smallH) {
                    var sr = 0; var sg = 0; var sb = 0; var count = 0
                    for (dy in -r..r) {
                        val ny = (y + dy).coerceIn(0, smallH - 1)
                        val c = temp[ny * smallW + x]
                        sr += (c shr 16) and 0xFF
                        sg += (c shr 8) and 0xFF
                        sb += c and 0xFF
                        count++
                    }
                    pixels[y * smallW + x] = (0xFF shl 24) or ((sr / count) shl 16) or ((sg / count) shl 8) or (sb / count)
                }
            }
        }
        val blurred = Bitmap.createBitmap(smallW, smallH, Bitmap.Config.ARGB_8888)
        blurred.setPixels(pixels, 0, smallW, 0, 0, smallW, smallH)
        if (scaled != source) scaled.recycle()
        return blurred
    }

    suspend fun exportAndShare(
        context: Context,
        track: Track,
        saveToPicturesOnly: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val width = 1080
            val height = 1920
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = AndroidCanvas(bitmap)

            // 1. Load album art bitmap (Coil network/disk cache or local drawable)
            val artBitmap: Bitmap? = track.artworkUrl?.takeIf { it.isNotBlank() }?.let { url ->
                runCatching {
                    val req = ImageRequest.Builder(context)
                        .data(url)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .allowHardware(false)
                        .build()
                    val res = context.imageLoader.execute(req)
                    if (res is SuccessResult) (res.drawable as? BitmapDrawable)?.bitmap else null
                }.getOrNull()
            } ?: track.artworkRes?.let { resId ->
                runCatching { BitmapFactory.decodeResource(context.resources, resId) }.getOrNull()
            }

            // 2. Draw soft blurred album artwork backdrop OR Cloud Blue pastel gradient
            if (artBitmap != null) {
                val blurred = boxBlurBitmap(artBitmap, radius = 4)
                val dest = RectF(0f, 0f, width.toFloat(), height.toFloat())
                canvas.drawBitmap(blurred, null, dest, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                blurred.recycle()

                // Soft luminous Cloud White / Sky veil so foreground card pops cleanly
                val veilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = AndroidLinearGradient(
                        0f, 0f, 0f, height.toFloat(),
                        intArrayOf(0xB8F8FAFC.toInt(), 0xCCF8FAFC.toInt(), 0xE6E0F2FE.toInt()),
                        floatArrayOf(0f, 0.55f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), veilPaint)
            } else {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = AndroidLinearGradient(
                        0f, 0f, width.toFloat(), height.toFloat(),
                        0xFFF8FAFC.toInt(), 0xFFBAE6FD.toInt(),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
            }

            // 3. Elevated Pure White Story Card container
            val cardLeft = 108f
            val cardTop = 310f
            val cardRight = width - 108f
            val cardBottom = 1545f
            val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xF7FFFFFF.toInt()
                setShadowLayer(52f, 0f, 24f, 0x240F172A)
            }
            canvas.drawRoundRect(cardRect, 64f, 64f, cardPaint)

            // Subtle card border stroke
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFE2E8F0.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawRoundRect(cardRect, 64f, 64f, borderPaint)

            // 4. Crisp Rounded Square Album Artwork inside card
            val artSize = 716f
            val artLeft = (width - artSize) / 2f
            val artTop = cardTop + 74f
            val artRect = RectF(artLeft, artTop, artLeft + artSize, artTop + artSize)

            // Soft shadow behind artwork
            val artShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFE0F2FE.toInt()
                setShadowLayer(42f, 0f, 20f, 0x330284C7)
            }
            canvas.drawRoundRect(artRect, 48f, 48f, artShadowPaint)

            if (artBitmap != null) {
                val save = canvas.save()
                val clipPath = android.graphics.Path().apply {
                    addRoundRect(artRect, 48f, 48f, android.graphics.Path.Direction.CW)
                }
                canvas.clipPath(clipPath)
                canvas.drawBitmap(artBitmap, null, artRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                canvas.restoreToCount(save)
            }

            // 5. Song Title & Artist Name (multi-line safe via StaticLayout)
            val textWidth = (artSize).toInt()
            val titleText = track.title.ifBlank { "Untitled Track" }
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF0F172A.toInt()
                textSize = if (titleText.length > 26) 52f else 60f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val titleLayout = StaticLayout.Builder
                .obtain(titleText, 0, titleText.length, titlePaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(2)
                .build()
            val titleY = artRect.bottom + 66f
            canvas.save()
            canvas.translate(artLeft, titleY)
            titleLayout.draw(canvas)
            canvas.restore()

            val artistText = track.artistName.ifBlank { "Trubble Artist" }
            val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF475569.toInt()
                textSize = 40f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val artistLayout = StaticLayout.Builder
                .obtain(artistText, 0, artistText.length, artistPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(1)
                .build()
            val artistY = titleY + titleLayout.height + 20f
            canvas.save()
            canvas.translate(artLeft, artistY)
            artistLayout.draw(canvas)
            canvas.restore()

            // 6. Decorative Cloud Blue Progress Bar Accent inside card
            val barY = cardBottom - 118f
            val barLeft = artLeft + 32f
            val barRight = artLeft + artSize - 32f
            val barTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE2E8F0.toInt() }
            canvas.drawRoundRect(RectF(barLeft, barY, barRight, barY + 12f), 6f, 6f, barTrackPaint)
            val barFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = AndroidLinearGradient(barLeft, barY, barRight, barY, 0xFF38BDF8.toInt(), 0xFF0284C7.toInt(), Shader.TileMode.CLAMP)
            }
            val barProgressX = barLeft + (barRight - barLeft) * 0.42f
            canvas.drawRoundRect(RectF(barLeft, barY, barProgressX, barY + 12f), 6f, 6f, barFillPaint)
            canvas.drawCircle(barProgressX, barY + 6f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0284C7.toInt() })
            canvas.drawCircle(barProgressX, barY + 6f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })

            // 7. Bottom Pill Badge: "Playing on Trubble"
            val pillW = 470f
            val pillH = 84f
            val pillLeft = (width - pillW) / 2f
            val pillTop = cardBottom + 92f
            val pillRect = RectF(pillLeft, pillTop, pillLeft + pillW, pillTop + pillH)
            canvas.drawRoundRect(
                pillRect,
                42f,
                42f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFFFFFF.toInt()
                    setShadowLayer(22f, 0f, 8f, 0x1F0284C7)
                }
            )
            canvas.drawRoundRect(
                pillRect,
                42f,
                42f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFBAE6FD.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                }
            )
            val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF0284C7.toInt()
                textSize = 34f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.04f
            }
            canvas.drawText("Playing on Trubble", width / 2f, pillTop + 54f, badgeTextPaint)

            // 8. Write PNG & launch share sheet or save
            val fileName = "trubble_story_${System.currentTimeMillis()}.png"
            val outFile = if (saveToPicturesOnly) {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.cacheDir
                File(dir, fileName)
            } else {
                File(context.cacheDir, fileName)
            }
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            bitmap.recycle()

            if (!saveToPicturesOnly) {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, "Listening to \"${track.title}\" by ${track.artistName} on Trubble")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Track Story Card").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            }
            true
        }.getOrDefault(false)
    }
}

/**
 * Polished Cloud White Bottom Sheet for sharing a song as a 1080x1920 Aesthetic Track Card
 * (Instagram Stories / WhatsApp Status) or as plain text/link.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareTrackBottomSheet(
    track: Track,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isExporting by remember { mutableStateOf(false) }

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
                .padding(horizontal = 22.dp)
                .padding(bottom = 30.dp)
                .testTag("share_track_sheet"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Share Song",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = SlateInk,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Share a story-ready aesthetic card or song link.",
                style = MaterialTheme.typography.bodySmall,
                color = SlateCoolGrey,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))

            // Live Mini Aesthetic Story Card Preview
            Box(
                modifier = Modifier
                    .width(210.dp)
                    .height(290.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = CloudBlue.copy(alpha = 0.22f),
                        spotColor = CloudBlueDeep.copy(alpha = 0.25f)
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(CloudBlueSoftWash, CloudBlueTint)))
                    .border(1.dp, CloudBlueBorder, RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                // Lightweight gradient backdrop (zero GPU blur)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ElectricIndigo.copy(alpha = 0.25f),
                                    IndigoGlowTint.copy(alpha = 0.45f),
                                    ObsidianBg.copy(alpha = 0.85f)
                                )
                            )
                        )
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = PureWhiteSurface.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, CloudHairline),
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            TrubbleArtwork(
                                artworkRes = track.artworkRes,
                                artworkUrl = track.artworkUrl,
                                contentDescription = track.title,
                                modifier = Modifier
                                    .size(134.dp)
                                    .shadow(8.dp, RoundedCornerShape(14.dp)),
                                cornerRadius = 14.dp
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = SlateInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artistName,
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateCoolGrey,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = CircleShape,
                        color = PureWhiteSurface,
                        border = BorderStroke(1.dp, CloudBlueBorder)
                    ) {
                        Text(
                            text = "Playing on Trubble",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CloudBlueDeep,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Primary CTA: Share 1080x1920 Aesthetic Track Card
            Button(
                onClick = {
                    if (isExporting) return@Button
                    isExporting = true
                    scope.launch {
                        val ok = TrackShareCardExporter.exportAndShare(context, track, saveToPicturesOnly = false)
                        isExporting = false
                        if (!ok) onShowMessage("Could not generate track card")
                        onDismiss()
                    }
                },
                shape = LocalTrubbleAppearance.current.primaryButtonShape,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = OnAccentDark),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("share_aesthetic_card_button")
            ) {
                if (isExporting) {
                    CircularProgressIndicator(color = OnAccentDark, strokeWidth = 2.4.dp, modifier = Modifier.size(20.dp))
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share Aesthetic Story Card", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (isExporting) return@OutlinedButton
                        isExporting = true
                        scope.launch {
                            val ok = TrackShareCardExporter.exportAndShare(context, track, saveToPicturesOnly = true)
                            isExporting = false
                            onShowMessage(if (ok) "Story card saved to Pictures" else "Could not save card")
                            onDismiss()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CloudBlueBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_aesthetic_card_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = CloudBlueDeep, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save PNG", color = CloudBlueDeep, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        shareTrackIntent(context, track)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CloudHairline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_text_link_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = SlateInk, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share Text", color = SlateInk, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

