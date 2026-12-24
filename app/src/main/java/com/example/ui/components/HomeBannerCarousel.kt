package com.example.ui.components

import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue

enum class HomeBannerAction {
    TRENDING,
    MADE_FOR_YOU,
    NEW_RELEASES
}

data class HomeBanner(
    @DrawableRes val drawableRes: Int,
    val title: String,
    val subtitle: String,
    val action: HomeBannerAction
)

val TRUBBLE_HOME_BANNERS: List<HomeBanner> = listOf(
    HomeBanner(
        drawableRes = R.drawable.trubble_banner_1_trending,
        title = "Trending Now",
        subtitle = "Top charts in your region",
        action = HomeBannerAction.TRENDING
    ),
    HomeBanner(
        drawableRes = R.drawable.trubble_banner_2_made_for_you,
        title = "Made for You",
        subtitle = "Daily mixes from your taste",
        action = HomeBannerAction.MADE_FOR_YOU
    ),
    HomeBanner(
        drawableRes = R.drawable.trubble_banner_3_new_releases,
        title = "New Releases",
        subtitle = "Fresh albums & singles",
        action = HomeBannerAction.NEW_RELEASES
    )
)

private val BannerActiveIndicatorGreen = Color(0xFF34D399)
private val BannerInactiveIndicatorColor = Color(0x59FFFFFF)

@Composable
fun HomeBannerCarousel(
    banners: List<HomeBanner> = TRUBBLE_HOME_BANNERS,
    onBannerClick: (HomeBanner) -> Unit,
    modifier: Modifier = Modifier
) {
    if (banners.isEmpty()) return

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    var isScreenResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isScreenResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isScreenResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { banners.size })

    // Auto-scroll every 4 seconds; pauses when touched/dragged, screen paused, or reduced motion enabled
    LaunchedEffect(pagerState.isScrollInProgress, isScreenResumed, reducedMotion, banners.size) {
        if (reducedMotion || !isScreenResumed || pagerState.isScrollInProgress || banners.size <= 1) {
            return@LaunchedEffect
        }
        while (true) {
            delay(4_000L)
            if (!pagerState.isScrollInProgress && isScreenResumed) {
                val next = (pagerState.currentPage + 1) % banners.size
                pagerState.animateScrollToPage(
                    page = next,
                    animationSpec = tween(durationMillis = 520)
                )
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_banner_carousel"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val banner = banners[page]
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
            val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1f)

            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val pressScale by animateFloatAsState(
                targetValue = if (isPressed && !reducedMotion) 0.97f else 1f,
                animationSpec = tween(durationMillis = 120),
                label = "banner_press_scale"
            )
            val cardScale = if (reducedMotion) 1f else lerp(1f, 0.94f, absOffset)
            val cardAlpha = if (reducedMotion) 1f else lerp(1f, 0.78f, absOffset)
            val parallaxTx = if (reducedMotion) 0f else pageOffset * 28f

            val request = remember(context, banner.drawableRes) {
                ImageRequest.Builder(context)
                    .data(banner.drawableRes)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.DISABLED)
                    .crossfade(!reducedMotion)
                    .build()
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f)
                    .graphicsLayer {
                        scaleX = cardScale * pressScale
                        scaleY = cardScale * pressScale
                        alpha = cardAlpha
                    }
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onBannerClick(banner) }
                    )
                    .testTag("home_banner_${banner.action.name.lowercase()}")
            ) {
                SubcomposeAsyncImage(
                    model = request,
                    contentDescription = "${banner.title} — ${banner.subtitle}",
                    contentScale = ContentScale.Crop,
                    loading = {
                        BannerShimmerBox(reducedMotion = reducedMotion)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = parallaxTx
                            scaleX = if (reducedMotion) 1f else 1.04f
                            scaleY = if (reducedMotion) 1f else 1.04f
                        }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.testTag("home_banner_indicators")
        ) {
            banners.indices.forEach { index ->
                val isSelected = pagerState.currentPage == index
                val dotWidth by animateDpAsState(
                    targetValue = if (isSelected) 22.dp else 7.dp,
                    animationSpec = tween(durationMillis = if (reducedMotion) 0 else 260),
                    label = "banner_dot_width"
                )
                val dotColor by animateColorAsState(
                    targetValue = if (isSelected) BannerActiveIndicatorGreen else BannerInactiveIndicatorColor,
                    animationSpec = tween(durationMillis = if (reducedMotion) 0 else 260),
                    label = "banner_dot_color"
                )
                Box(
                    modifier = Modifier
                        .height(7.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}

@Composable
private fun BannerShimmerBox(reducedMotion: Boolean) {
    val base = Color(0xFF141418)
    val highlight = Color(0xFF23232B)
    if (reducedMotion) {
        Box(modifier = Modifier.fillMaxSize().background(base))
        return
    }
    val transition = rememberInfiniteTransition(label = "banner_shimmer")
    val shift by transition.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "banner_shimmer_shift"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(shift, 0f),
                    end = Offset(shift + 380f, 180f)
                )
            )
    )
}
