package com.example.data.model

import androidx.annotation.DrawableRes

enum class MoodCategory(val displayName: String, val subtitle: String) {
    HAPPY("Happy", "Bright rhythms and uplifting pop melodies"),
    SAD("Sad Vibes", "Soulful ballads and reflective late-night songs"),
    CHILL("Lo-Fi & Chill", "Unwind with calm acoustic and lo-fi beats"),
    ROMANTIC("Romantic", "Warm melodies for quiet evenings"),
    FOCUS("Focus", "Minimal instrumental textures for deep concentration"),
    WORKOUT("Workout", "Driven percussive momentum for training"),
    SLEEP("Late Night Drive", "Atmospheric synthwave and smooth nocturnal grooves"),
    PARTY("Party", "High-energy dance and club-ready anthems"),
    RELAX("Relax", "Easy listening grooves to decompress")
}

enum class AudioQualityTier(val label: String, val detail: String, val badge: String) {
    LOW("Low", "Data saver", "Low"),
    STANDARD("Medium", "Balanced", "Medium"),
    HIGH("High", "Best quality", "High")
}

enum class VideoQualityTier(val label: String, val detail: String) {
    AUTO("Auto", "Adapts to your connection"),
    HD("High", "Sharper video playback"),
    DATA_SAVER("Low", "Uses less mobile data")
}

enum class AutoplayVariety(
    val label: String,
    val subtitle: String,
    val similarWeight: Float,
    val artistWeight: Float,
    val discoveryWeight: Float
) {
    SIMILAR("Similar", "Mostly radio matches for the current song", 0.75f, 0.15f, 0.10f),
    BALANCED("Balanced", "60% similar · 20% same artist · 20% discovery", 0.60f, 0.20f, 0.20f),
    DISCOVERY("Discovery", "Wider mix from your taste & regional charts", 0.40f, 0.15f, 0.45f)
}

/**
 * 5-Band Pro Parametric Equalizer (60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz) mapped dynamically onto
 * Android's hardware Equalizer bands, featuring 16 studio-tuned presets + Custom mode.
 */
enum class EqualizerPreset(
    val label: String,
    val subtitle: String,
    val bandLevels: List<Int>
) {
    FLAT("Flat / Normal", "Natural balanced response", listOf(0, 0, 0, 0, 0)),
    BASS_BOOST("Bass Boost", "Warm punchy low-end", listOf(7, 5, 1, 0, 1)),
    EXTREME_BASS("Extreme Bass", "Sub-bass club thump", listOf(11, 8, 2, -1, 1)),
    TREBLE_BOOST("Treble Boost", "Crisp airy sparkle", listOf(-1, 0, 2, 6, 8)),
    VOCAL_BOOST("Vocal Boost", "Clear forward voices", listOf(-2, 1, 5, 4, 0)),
    POP("Pop", "Bright radio polish", listOf(2, 4, 3, 2, 3)),
    ROCK("Rock", "Driving guitars & drums", listOf(5, 2, -1, 3, 5)),
    HIP_HOP("Hip-Hop", "Deep 808s & crisp hi-hats", listOf(7, 5, 0, 2, 4)),
    LOFI_CHILL("Lo-Fi / Chill", "Warm soft mellow tone", listOf(4, 3, 1, -2, -4)),
    ELECTRONIC_EDM("Electronic / EDM", "Festival punch & sheen", listOf(6, 4, 0, 4, 6)),
    ACOUSTIC("Acoustic", "Organic wooden resonance", listOf(3, 2, 2, 3, 2)),
    CLASSICAL("Classical", "Wide dynamic clarity", listOf(2, 1, 0, 3, 4)),
    JAZZ("Jazz", "Smooth brass & upright bass", listOf(3, 2, 3, 2, 3)),
    LATE_NIGHT("Late Night", "Soft gentle dynamics", listOf(2, 1, -1, -2, -4)),
    CAR_AUDIO("Car Audio", "Cuts road noise cleanly", listOf(6, 3, 1, 3, 5)),
    HEADPHONES_STUDIO("Headphones / Studio", "Reference stereo detail", listOf(2, 1, 2, 3, 3)),
    CUSTOM("Custom", "Your personal curve", listOf(0, 0, 0, 0, 0))
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

enum class DownloadStatus(val label: String) {
    NOT_DOWNLOADED("Not downloaded"),
    QUEUED("Queued"),
    DOWNLOADING("Downloading..."),
    PAUSED("Paused"),
    COMPLETED("Downloaded"),
    FAILED("Failed")
}

enum class StreamingRightsStatus(val label: String) {
    AUTHORIZED_DEMO("Local"),
    APPROVED_INDEPENDENT("Device"),
    LICENSED_PROVIDER("Music")
}

enum class SubscriptionVerificationStatus(val label: String) {
    FREE("Standard"),
    PENDING_SERVER_VERIFICATION("Pending"),
    VERIFIED_PLUS("Plus"),
    BILLING_UNAVAILABLE("Unavailable")
}

enum class NotificationCategory(val label: String) {
    RELEASES("Releases"),
    PLAYLISTS("Playlists"),
    RECOMMENDATIONS("For You"),
    ACCOUNT("Account"),
    SUBSCRIPTION("Updates")
}

data class AppNotificationRecord(
    val id: String,
    val title: String,
    val body: String,
    val category: NotificationCategory,
    val isRead: Boolean = false,
    val deepLinkType: String? = null,
    val deepLinkId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class LyricLine(
    val timestampMs: Long,
    val text: String
)

data class HeroChartCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val eyebrow: String,
    val query: String,
    val accentHex: Long,
    val secondaryHex: Long
)

data class Track(
    val id: String,
    val providerTrackId: String,
    val providerId: String,
    val title: String,
    val artistId: String,
    val artistName: String,
    val albumId: String,
    val albumTitle: String,
    val genre: String,
    val language: String,
    val mood: MoodCategory,
    val durationMs: Long,
    val releaseDate: String,
    val bpm: Int,
    @DrawableRes val artworkRes: Int? = null,
    val artworkUrl: String? = null,
    @androidx.annotation.RawRes val rawAudioRes: Int? = null,
    val streamUrl: String? = null,
    val videoUrl: String? = null,
    val isVideoTrack: Boolean = false,
    val isLocalFile: Boolean = false,
    val qualityBadge: String = "",
    val isExplicit: Boolean = false,
    val isAvailable: Boolean = true,
    val description: String = "",
    val rightsStatus: StreamingRightsStatus = StreamingRightsStatus.LICENSED_PROVIDER,
    val isNewRelease: Boolean = false,
    val isTrending: Boolean = false,
    val chartRank: Int? = null,
    val lyrics: List<LyricLine> = emptyList(),
    val lyricsSource: String = ""
)

data class ArtistProfile(
    val id: String,
    val name: String,
    val primaryGenre: String,
    val region: String,
    val biography: String,
    @DrawableRes val portraitRes: Int,
    val portraitUrl: String? = null,
    val isVerifiedIndependent: Boolean = true,
    val relatedArtistIds: List<String> = emptyList()
)

data class AlbumRecord(
    val id: String,
    val title: String,
    val artistId: String,
    val artistName: String,
    val releaseDate: String,
    val genre: String,
    val isSingle: Boolean = false,
    @DrawableRes val artworkRes: Int? = null,
    val artworkUrl: String? = null
)

data class PlaylistRecord(
    val id: String,
    val title: String,
    val description: String,
    val ownerName: String,
    val isPublic: Boolean = true,
    val isEditorial: Boolean = false,
    @DrawableRes val artworkRes: Int? = null,
    val artworkUri: String? = null,
    val trackIds: List<String> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class DownloadRecord(
    val trackId: String,
    val localPath: String,
    val status: DownloadStatus,
    val progress: Float = 0f,
    val bytesSize: Long = 0L,
    val totalBytes: Long = 0L,
    val errorMessage: String? = null,
    val speedBytesPerSec: Long = 0L,
    val videoId: String = "",
    val title: String = "",
    val artistName: String = "",
    val albumTitle: String = "",
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val ext: String = "m4a",
    val mimeType: String = "",
    val dateAdded: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

data class UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val username: String = "",
    val email: String = "",
    val photoUri: String? = null,
    val accountMode: String = "Firebase",
    val favoriteGenres: List<String> = listOf("Bollywood", "Punjabi", "Pop", "Lo-Fi"),
    val createdAt: Long = System.currentTimeMillis()
)

data class UserPreferences(
    val onboardingCompleted: Boolean = true,
    val darkImmersivePlayer: Boolean = true,
    val audioQuality: AudioQualityTier = AudioQualityTier.HIGH,
    val videoQuality: VideoQualityTier = VideoQualityTier.AUTO,
    val defaultSource: String = "AUDIO",
    val autoFetchLyrics: Boolean = true,
    val autoSlideCharts: Boolean = true,
    val eqEnabled: Boolean = true,
    val equalizerPreset: EqualizerPreset = EqualizerPreset.FLAT,
    val customEqBands: List<Int> = List(5) { 0 },
    val slowedReverbEnabled: Boolean = false,
    val reverbMix: Float = 0.35f,
    val bassBoostLevel: Float = 0.25f,
    val virtualizerLevel: Float = 0.0f,
    val playbackPitch: Float = 1.0f,
    val crossfadeSeconds: Int = 2,
    val gaplessPlayback: Boolean = true,
    val autoplayEnabled: Boolean = true,
    val autoplayVariety: AutoplayVariety = AutoplayVariety.BALANCED,
    val allowExplicitContent: Boolean = true,
    val playbackSpeed: Float = 1.0f,
    val language: String = "English",
    val notifyNewReleases: Boolean = true,
    val notifyArtists: Boolean = true,
    val notifyPlaylists: Boolean = true,
    val musicRemindersEnabled: Boolean = true,
    val notificationPermissionAsked: Boolean = false,
    val privateSession: Boolean = false,
    val personalizedAdsConsent: Boolean = false,
    val downloadWifiOnly: Boolean = true,
    val automixEnabled: Boolean = true,
    val audioNormalizationEnabled: Boolean = true,
    val normalizationLevel: String = "Normal",
    val monoAudioEnabled: Boolean = false,
    val wifiStreamingQuality: String = "Very High",
    val cellularStreamingQuality: String = "Automatic",
    val autoAdjustQuality: Boolean = true,
    val dataSaverEnabled: Boolean = false,
    val showLocalAudioFiles: Boolean = true,
    val alsoSaveToMusicFolder: Boolean = false,
    val liquidGlassIntensity: Float = 0.66f,
    val accentColorPreset: AccentColorPreset = AccentColorPreset.TITANIUM_GREY,
    val backgroundThemeMode: BackgroundThemeMode = BackgroundThemeMode.OBSIDIAN_DARK,
    val nowPlayingArtworkStyle: NowPlayingArtworkStyle = NowPlayingArtworkStyle.FULL_BLEED,
    val dynamicAmbientGlow: Boolean = true,
    val sharp4kCoverMode: Boolean = true,
    val listDensity: ListDensityMode = ListDensityMode.COMFORTABLE,
    val buttonShape: ButtonShapeMode = ButtonShapeMode.PILL
)

enum class AccentColorPreset(
    val label: String,
    val primaryHex: Long,
    val highlightHex: Long,
    val deepHex: Long,
    val glowTintHex: Long,
    val softWashHex: Long,
    val borderHex: Long
) {
    TITANIUM_GREY(
        label = "Titanium Grey",
        primaryHex = 0xFFD4D4D8L,
        highlightHex = 0xFFE4E4E7L,
        deepHex = 0xFF71717AL,
        glowTintHex = 0xFF27272AL,
        softWashHex = 0xFF18181BL,
        borderHex = 0xFF52525BL
    ),
    PURE_WHITE(
        label = "Pure White",
        primaryHex = 0xFFFFFFFFL,
        highlightHex = 0xFFF4F4F5L,
        deepHex = 0xFFA1A1AAL,
        glowTintHex = 0xFF27272AL,
        softWashHex = 0xFF18181BL,
        borderHex = 0xFF71717AL
    ),
    ICE_SILVER(
        label = "Ice Silver",
        primaryHex = 0xFFE2E8F0L,
        highlightHex = 0xFFF1F5F9L,
        deepHex = 0xFF94A3B8L,
        glowTintHex = 0xFF1E293BL,
        softWashHex = 0xFF141B26L,
        borderHex = 0xFF475569L
    ),
    GRAPHITE_STEEL(
        label = "Graphite Steel",
        primaryHex = 0xFFA1A1AAL,
        highlightHex = 0xFFD4D4D8L,
        deepHex = 0xFF52525BL,
        glowTintHex = 0xFF27272AL,
        softWashHex = 0xFF18181BL,
        borderHex = 0xFF3F3F46L
    ),
    MIDNIGHT_BLUE(
        label = "Midnight Blue",
        primaryHex = 0xFF60A5FAL,
        highlightHex = 0xFF93C5FDL,
        deepHex = 0xFF3B82F6L,
        glowTintHex = 0xFF172554L,
        softWashHex = 0xFF0F172AL,
        borderHex = 0xFF1D4ED8L
    ),
    EMERALD_MINT(
        label = "Emerald Mint",
        primaryHex = 0xFF34D399L,
        highlightHex = 0xFF6EE7B7L,
        deepHex = 0xFF10B981L,
        glowTintHex = 0xFF064E3BL,
        softWashHex = 0xFF052E24L,
        borderHex = 0xFF059669L
    ),
    SUNSET_AMBER(
        label = "Sunset Amber",
        primaryHex = 0xFFF59E0BL,
        highlightHex = 0xFFFBBF24L,
        deepHex = 0xFFD97706L,
        glowTintHex = 0xFF451A03L,
        softWashHex = 0xFF271305L,
        borderHex = 0xFFB45309L
    )
}

enum class BackgroundThemeMode(
    val label: String,
    val hexTag: String,
    val bgHex: Long,
    val surfaceHex: Long,
    val elevatedHex: Long,
    val borderHex: Long,
    val dividerHex: Long
) {
    AMOLED_BLACK(
        label = "Pure AMOLED Black",
        hexTag = "#000000",
        bgHex = 0xFF000000L,
        surfaceHex = 0xFF0C0C0EL,
        elevatedHex = 0xFF16161AL,
        borderHex = 0xFF222228L,
        dividerHex = 0xFF18181EL
    ),
    OBSIDIAN_DARK(
        label = "Obsidian Dark",
        hexTag = "#09090B",
        bgHex = 0xFF09090BL,
        surfaceHex = 0xFF121216L,
        elevatedHex = 0xFF1C1C22L,
        borderHex = 0xFF27272AL,
        dividerHex = 0xFF1E1E24L
    ),
    CHARCOAL_GREY(
        label = "Charcoal Grey",
        hexTag = "#121215",
        bgHex = 0xFF121215L,
        surfaceHex = 0xFF1C1C21L,
        elevatedHex = 0xFF27272AL,
        borderHex = 0xFF34343BL,
        dividerHex = 0xFF26262DL
    )
}

enum class NowPlayingArtworkStyle(val label: String, val subtitle: String) {
    FULL_BLEED("Full-Bleed Edge-to-Edge", "Sharp full-screen cover art with dark bottom scrim"),
    ROUNDED_CARD("Rounded Floating Card", "Elevated square cover card framed in Liquid Glass"),
    VINYL_DISC("Vinyl Disc Mode", "Spinning studio vinyl record centerpiece")
}

enum class ListDensityMode(val label: String, val rowMinHeightDp: Int, val verticalPadDp: Int) {
    COMPACT("Compact", 56, 3),
    COMFORTABLE("Comfortable", 66, 6)
}

enum class ButtonShapeMode(val label: String, val cornerDp: Int) {
    ROUNDED("Rounded", 12),
    PILL("Pill", 50)
}

data class PlayerUiState(
    val currentTrack: Track? = null,
    val playingFromLabel: String = "Trubble Discover",
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val eqEnabled: Boolean = true,
    val slowedReverbEnabled: Boolean = false,
    val reverbMix: Float = 0.35f,
    val bassBoostLevel: Float = 0.25f,
    val virtualizerLevel: Float = 0.0f,
    val sleepTimerRemainingMs: Long = 0L,
    val sleepTimerEndOfTrack: Boolean = false,
    val isLoadingLyrics: Boolean = false,
    val lyricsIsSynced: Boolean = false,
    val lyricsError: String? = null,
    val isVideoMode: Boolean = false,
    val isLoadingVideo: Boolean = false,
    val activeVideoUrl: String? = null,
    val playbackError: String? = null,
    val playbackErrorDetail: String? = null,
    val autoplayTrackIds: Set<String> = emptySet(),
    val isAutoplayLoading: Boolean = false
)

data class SavedPlaybackState(
    val currentTrack: Track,
    val queue: List<Track>,
    val currentIndex: Int,
    val playingFromLabel: String,
    val positionMs: Long,
    val durationMs: Long,
    val repeatMode: RepeatMode,
    val shuffleEnabled: Boolean,
    val savedAtMs: Long = System.currentTimeMillis()
)

data class PlusPlan(
    val productId: String,
    val title: String,
    val billingPeriodLabel: String,
    val fallbackPriceLabel: String,
    val savingsNote: String? = null,
    val livePlayStorePrice: String? = null,
    val isAvailableInPlayConsole: Boolean = false
)

data class SubscriptionState(
    val isVerifiedPlus: Boolean = false,
    val status: SubscriptionVerificationStatus = SubscriptionVerificationStatus.FREE,
    val activeProductId: String? = null,
    val renewalInfo: String = "Free Forever · Zero Login",
    val isBillingConnected: Boolean = false,
    val statusMessage: String = "Trubble runs completely keyless and login-free.",
    val rewardedAdFreeUntilMs: Long = 0L
) {
    val isAdFreeSession: Boolean
        get() = true
}

data class ListeningStats(
    val totalPlays: Int = 0,
    val totalMinutes: Int = 0,
    val topGenre: String = "—",
    val topArtistName: String = "—",
    val topTracks: List<Pair<Track, Int>> = emptyList(),
    val topArtists: List<Pair<String, Int>> = emptyList(),
    val genreBreakdown: List<Pair<String, Int>> = emptyList(),
    val likedCount: Int = 0,
    val playlistCount: Int = 0,
    val offlineCount: Int = 0,
    val videosWatchedCount: Int = 0,
    val discoveredArtistsCount: Int = 0,
    val streakDays: Int = 1,
    val mostActiveTimeOfDay: String = "Late Night"
)
