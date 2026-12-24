package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.example.data.model.AccentColorPreset
import com.example.data.model.BackgroundThemeMode

/**
 * Snapshot-backed dynamic color state for Trubble's Appearance customization engine.
 * Defaults to **Obsidian Black (#09090B) + Sleek Titanium Silver Grey (#D4D4D8)** and
 * live-updates every screen instantly when the user picks a different Accent Preset or
 * Background Theme Mode in Settings -> Appearance.
 */
object TrubbleDynamicColors {
    var bg by mutableStateOf(Color(BackgroundThemeMode.OBSIDIAN_DARK.bgHex))
    var surface by mutableStateOf(Color(BackgroundThemeMode.OBSIDIAN_DARK.surfaceHex))
    var elevated by mutableStateOf(Color(BackgroundThemeMode.OBSIDIAN_DARK.elevatedHex))
    var border by mutableStateOf(Color(BackgroundThemeMode.OBSIDIAN_DARK.borderHex))
    var divider by mutableStateOf(Color(BackgroundThemeMode.OBSIDIAN_DARK.dividerHex))

    var accentPrimary by mutableStateOf(Color(AccentColorPreset.TITANIUM_GREY.primaryHex))
    var accentHighlight by mutableStateOf(Color(AccentColorPreset.TITANIUM_GREY.highlightHex))
    var accentDeep by mutableStateOf(Color(AccentColorPreset.TITANIUM_GREY.deepHex))
    var accentGlowTint by mutableStateOf(Color(AccentColorPreset.TITANIUM_GREY.glowTintHex))
    var accentSoftWash by mutableStateOf(Color(AccentColorPreset.TITANIUM_GREY.softWashHex))
    var accentBorder by mutableStateOf(Color(AccentColorPreset.TITANIUM_GREY.borderHex))

    fun apply(accent: AccentColorPreset, background: BackgroundThemeMode) {
        bg = Color(background.bgHex)
        surface = Color(background.surfaceHex)
        elevated = Color(background.elevatedHex)
        border = Color(background.borderHex)
        divider = Color(background.dividerHex)

        accentPrimary = Color(accent.primaryHex)
        accentHighlight = Color(accent.highlightHex)
        accentDeep = Color(accent.deepHex)
        accentGlowTint = Color(accent.glowTintHex)
        accentSoftWash = Color(accent.softWashHex)
        accentBorder = Color(accent.borderHex)
    }
}

// Static Titanium Reference Constants
val TitaniumSilver = Color(0xFFD4D4D8)          // Default Primary Accent: Cool Silver Grey
val MetallicHighlight = Color(0xFFE4E4E7)       // Subtle Metallic Highlight
val SteelGrey = Color(0xFF71717A)               // Steel Grey secondary metallic
val CharcoalSurfaceTint = Color(0xFF27272A)     // Charcoal Slate surface/pill tint
val OnAccentDark = Color(0xFF09090B)            // Crisp dark icon/text contrast on filled buttons

// Dynamic Canvas & Surface Tokens (Live-synced to Settings -> Appearance)
val ObsidianBg: Color get() = TrubbleDynamicColors.bg
val CharcoalSlate: Color get() = TrubbleDynamicColors.surface
val SoftGraphite: Color get() = TrubbleDynamicColors.elevated
val ObsidianBorder: Color get() = TrubbleDynamicColors.border
val ObsidianDivider: Color get() = TrubbleDynamicColors.divider
val ObsidianNavBarBg: Color get() = TrubbleDynamicColors.surface.copy(alpha = 0.96f)
val ObsidianGlassSheetBg: Color get() = TrubbleDynamicColors.surface

// Dynamic Primary & Metallic Accent Tokens (Defaults to Sleek Titanium / Silver Grey)
val VibrantOrange: Color get() = TrubbleDynamicColors.accentPrimary
val WarmAmber: Color get() = TrubbleDynamicColors.accentHighlight
val BurntOrangeDeep: Color get() = TrubbleDynamicColors.accentDeep
val DeepEmber: Color get() = TrubbleDynamicColors.accentGlowTint
val OrangeGlowTint: Color get() = TrubbleDynamicColors.accentGlowTint
val OrangeSoftWash: Color get() = TrubbleDynamicColors.accentSoftWash
val OrangeBorder: Color get() = TrubbleDynamicColors.accentBorder

// Crisp High-Contrast Typography Colors
val PureSnow = Color(0xFFF8FAFC)                // Crisp White headings, titles, primary foreground
val CoolZinc = Color(0xFF94A3B8)                // Muted Slate subtitles, artist names, inactive nav icons
val ZincMuted = Color(0xFF71717A)               // Steel Grey hints, subtle captions, disabled states
val ZincLight = Color(0xFFE4E4E7)               // Metallic Silver secondary body text

// Semantic Compatibility Aliases (keeps every screen unified on live Titanium / Appearance palette)
val ElectricIndigo: Color get() = TrubbleDynamicColors.accentPrimary
val VividViolet: Color get() = TrubbleDynamicColors.accentHighlight
val IndigoDeep: Color get() = TrubbleDynamicColors.accentDeep
val IndigoGlowTint: Color get() = TrubbleDynamicColors.accentGlowTint
val IndigoSoftWash: Color get() = TrubbleDynamicColors.accentSoftWash
val IndigoBorder: Color get() = TrubbleDynamicColors.accentBorder

val CloudWhiteBg: Color get() = TrubbleDynamicColors.bg
val PureWhiteSurface: Color get() = TrubbleDynamicColors.surface
val CloudSurfaceSoft: Color get() = TrubbleDynamicColors.elevated
val CloudSurfaceCool: Color get() = TrubbleDynamicColors.border
val CloudHairline: Color get() = TrubbleDynamicColors.divider
val CloudNavBarBg: Color get() = ObsidianNavBarBg
val CloudGlassSheetBg: Color get() = ObsidianGlassSheetBg
val CloudShadowInk = Color(0xFF000000)

val CloudBlue: Color get() = TrubbleDynamicColors.accentPrimary
val CloudBlueDeep: Color get() = TrubbleDynamicColors.accentHighlight
val CloudBlueBright: Color get() = TrubbleDynamicColors.accentHighlight
val CloudBlueTint: Color get() = TrubbleDynamicColors.accentGlowTint
val CloudBlueSoftWash: Color get() = TrubbleDynamicColors.accentSoftWash
val CloudBlueBorder: Color get() = TrubbleDynamicColors.accentBorder

val SlateInk = PureSnow
val SlateCharcoal = ZincLight
val SlateCoolGrey = CoolZinc
val SlateMuted = ZincMuted

// Semantic Status Accents
val HeartCoral = Color(0xFFF43F5E)              // Destructive / alert accent
val HeartCoralTint = Color(0xFF33151E)          // Dark coral badge fill
val EditorialSuccess = Color(0xFF10B981)        // Emerald download/saved indicator
val EditorialSuccessTint = Color(0xFF0D2E25)
val EditorialWarning = Color(0xFFF59E0B)        // Warm amber accents
val EditorialWarningTint = Color(0xFF2E220D)
val EditorialError = Color(0xFFEF4444)
val EditorialErrorTint = Color(0xFF311417)
val SoftCyanAccent = Color(0xFF38BDF8)
val SoftTealTint = Color(0xFF112936)
