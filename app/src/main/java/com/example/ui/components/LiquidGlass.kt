package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CharcoalSlate
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.LocalTrubbleAppearance
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.PureSnow
import com.example.ui.theme.VividViolet

/**
 * Global Liquid Glass intensity controlled from Settings -> Appearance (`0.0f` Off/Solid .. `1.0f` Ultra Frost).
 */
val LocalLiquidGlassIntensity = compositionLocalOf { 0.66f }

/**
 * Applies hardware-accelerated [RenderEffect.createBlurEffect] on Android 12+ (API 31+),
 * falling back gracefully on older Android versions without crashing or hurting framerate.
 */
fun Modifier.liquidBlurBackdrop(radiusDp: Dp): Modifier = composed {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radiusDp > 0.dp) {
        val radiusPx = with(LocalDensity.current) { radiusDp.toPx() }.coerceAtLeast(1f)
        this.graphicsLayer {
            renderEffect = RenderEffect.createBlurEffect(
                radiusPx,
                radiusPx,
                Shader.TileMode.CLAMP
            ).asComposeRenderEffect()
        }
    } else {
        this
    }
}

/**
 * Reusable Apple-inspired Liquid Glass container for Trubble by NotLuvvix.
 *
 * Adapts dynamically to Settings -> Appearance:
 * - `0.0f` (Off / Solid): Crisp opaque Charcoal Slate surface with clean metallic border
 * - `0.33f` (Subtle) -> `0.66f` (Balanced) -> `1.0f` (Ultra Frost): Translucent frosted glass
 *   with hardware-accelerated `RenderEffect.createBlurEffect` backdrop bloom & specular Titanium border
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    blurRadius: Dp = 18.dp,
    darkGlassColor: Color = Color(0xBA141418),
    tintColor: Color = Color(0x2218181B),
    frostOverlayColor: Color = Color(0x18FFFFFF),
    accentGlow: Boolean = false,
    borderWidth: Dp = 1.dp,
    shadowElevation: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val intensity = LocalLiquidGlassIntensity.current.coerceIn(0.0f, 1.0f)
    val isSolidMode = intensity <= 0.04f
    val effectiveBlur = if (isSolidMode) 0.dp else (blurRadius.value * intensity).dp

    val effectiveBaseColor = if (isSolidMode) {
        if (darkGlassColor.alpha >= 0.98f) darkGlassColor else CharcoalSlate
    } else {
        val blendedAlpha = (darkGlassColor.alpha + (1f - intensity) * 0.18f).coerceIn(0.45f, 1f)
        darkGlassColor.copy(alpha = blendedAlpha)
    }

    val specularBorder = if (isSolidMode) {
        Brush.linearGradient(
            colors = if (accentGlow) {
                listOf(ElectricIndigo.copy(alpha = 0.55f), VividViolet.copy(alpha = 0.35f))
            } else {
                listOf(ObsidianBorder, ObsidianBorder)
            }
        )
    } else {
        Brush.linearGradient(
            colors = if (accentGlow) {
                listOf(
                    Color.White.copy(alpha = 0.36f * intensity),
                    ElectricIndigo.copy(alpha = 0.52f * intensity),
                    VividViolet.copy(alpha = 0.38f * intensity)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.28f * intensity),
                    Color.White.copy(alpha = 0.08f * intensity),
                    ElectricIndigo.copy(alpha = 0.26f * intensity)
                )
            }
        )
    }

    val sheenGradient = Brush.verticalGradient(
        colors = listOf(
            frostOverlayColor.copy(alpha = (frostOverlayColor.alpha * (0.55f + 0.65f * intensity)).coerceIn(0.03f, 0.28f)),
            tintColor,
            if (accentGlow) ElectricIndigo.copy(alpha = 0.14f * intensity) else Color(0x1609090B)
        )
    )

    val interactionSource = remember { MutableInteractionSource() }
    val clickMod = if (onClick != null) {
        Modifier
            .tactilePressScale(0.96f, interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = ElectricIndigo.copy(alpha = 0.35f)),
                role = Role.Button,
                onClick = onClick
            )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = if (accentGlow) ElectricIndigo.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.55f),
                spotColor = if (accentGlow) ElectricIndigo.copy(alpha = 0.36f) else Color.Black.copy(alpha = 0.65f)
            )
            .clip(shape)
            .background(effectiveBaseColor)
            .border(width = borderWidth, brush = specularBorder, shape = shape)
            .then(clickMod)
    ) {
        if (!isSolidMode) {
            // Blurred internal specular frost layer (keeps foreground text & icons 100% razor-sharp)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .liquidBlurBackdrop(effectiveBlur)
                    .background(sheenGradient)
            )
        }
        content()
    }
}

/**
 * Circular Liquid Glass icon button meeting 48dp accessibility touch-target guidelines.
 */
@Composable
fun LiquidGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
    iconTint: Color = PureSnow,
    accentGlow: Boolean = false,
    darkGlassColor: Color = Color(0x88141418),
    testTag: String? = null
) {
    LiquidGlassSurface(
        onClick = onClick,
        shape = CircleShape,
        darkGlassColor = darkGlassColor,
        accentGlow = accentGlow,
        shadowElevation = if (accentGlow) 14.dp else 8.dp,
        modifier = modifier
            .size(size)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            modifier = Modifier.matchParentSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Liquid Glass filter chip honoring ButtonShapeMode (`Pill` vs `Rounded`) and active accent tint
 * with crisp dark `#09090B` contrast text when selected.
 */
@Composable
fun LiquidGlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val appearance = LocalTrubbleAppearance.current
    LiquidGlassSurface(
        onClick = onClick,
        shape = appearance.chipShape,
        darkGlassColor = if (selected) ElectricIndigo else Color(0x9918181D),
        tintColor = if (selected) ElectricIndigo.copy(alpha = 0.45f) else Color(0x2218181B),
        frostOverlayColor = if (selected) Color(0x30FFFFFF) else Color(0x18FFFFFF),
        accentGlow = selected,
        shadowElevation = if (selected) 10.dp else 4.dp,
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) OnAccentDark else PureSnow.copy(alpha = 0.90f),
                maxLines = 1
            )
        }
    }
}
