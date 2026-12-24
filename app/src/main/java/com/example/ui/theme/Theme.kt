package com.example.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AccentColorPreset
import com.example.data.model.BackgroundThemeMode
import com.example.data.model.ButtonShapeMode
import com.example.data.model.ListDensityMode
import com.example.data.model.NowPlayingArtworkStyle
import com.example.data.model.UserPreferences

@Immutable
data class TrubbleAppearanceConfig(
    val accentPreset: AccentColorPreset = AccentColorPreset.TITANIUM_GREY,
    val backgroundMode: BackgroundThemeMode = BackgroundThemeMode.OBSIDIAN_DARK,
    val liquidGlassIntensity: Float = 0.66f,
    val artworkStyle: NowPlayingArtworkStyle = NowPlayingArtworkStyle.FULL_BLEED,
    val dynamicAmbientGlow: Boolean = true,
    val sharp4kCoverMode: Boolean = true,
    val listDensity: ListDensityMode = ListDensityMode.COMFORTABLE,
    val buttonShape: ButtonShapeMode = ButtonShapeMode.PILL
) {
    val primaryButtonShape: Shape
        get() = if (buttonShape == ButtonShapeMode.PILL) CircleShape else RoundedCornerShape(buttonShape.cornerDp.dp)

    val chipShape: Shape
        get() = if (buttonShape == ButtonShapeMode.PILL) CircleShape else RoundedCornerShape(10.dp)

    val rowMinHeight: Dp
        get() = listDensity.rowMinHeightDp.dp

    val rowVerticalPadding: Dp
        get() = listDensity.verticalPadDp.dp
}

val LocalTrubbleAppearance = compositionLocalOf { TrubbleAppearanceConfig() }

val TrubbleShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun TrubbleTheme(
    preferences: UserPreferences = UserPreferences(),
    content: @Composable () -> Unit
) {
    TrubbleDynamicColors.apply(
        accent = preferences.accentColorPreset,
        background = preferences.backgroundThemeMode
    )

    val appearance = TrubbleAppearanceConfig(
        accentPreset = preferences.accentColorPreset,
        backgroundMode = preferences.backgroundThemeMode,
        liquidGlassIntensity = preferences.liquidGlassIntensity,
        artworkStyle = preferences.nowPlayingArtworkStyle,
        dynamicAmbientGlow = preferences.dynamicAmbientGlow,
        sharp4kCoverMode = preferences.sharp4kCoverMode,
        listDensity = preferences.listDensity,
        buttonShape = preferences.buttonShape
    )

    val scheme = darkColorScheme(
        primary = Color(preferences.accentColorPreset.primaryHex),
        onPrimary = OnAccentDark,
        primaryContainer = Color(preferences.accentColorPreset.glowTintHex),
        onPrimaryContainer = Color(preferences.accentColorPreset.highlightHex),
        secondary = Color(preferences.accentColorPreset.highlightHex),
        onSecondary = OnAccentDark,
        secondaryContainer = Color(preferences.accentColorPreset.softWashHex),
        onSecondaryContainer = PureSnow,
        tertiary = SteelGrey,
        onTertiary = PureSnow,
        tertiaryContainer = Color(preferences.backgroundThemeMode.elevatedHex),
        onTertiaryContainer = PureSnow,
        background = Color(preferences.backgroundThemeMode.bgHex),
        onBackground = PureSnow,
        surface = Color(preferences.backgroundThemeMode.surfaceHex),
        onSurface = PureSnow,
        surfaceVariant = Color(preferences.backgroundThemeMode.elevatedHex),
        onSurfaceVariant = CoolZinc,
        outline = Color(preferences.backgroundThemeMode.borderHex),
        outlineVariant = Color(preferences.backgroundThemeMode.dividerHex),
        error = EditorialError,
        onError = PureSnow
    )

    val shapes = if (preferences.buttonShape == ButtonShapeMode.PILL) {
        TrubbleShapes
    } else {
        Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(14.dp),
            large = RoundedCornerShape(18.dp),
            extraLarge = RoundedCornerShape(22.dp)
        )
    }

    CompositionLocalProvider(LocalTrubbleAppearance provides appearance) {
        MaterialTheme(
            colorScheme = scheme,
            typography = TrubbleTypography,
            shapes = shapes,
            content = content
        )
    }
}
