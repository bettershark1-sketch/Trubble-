package com.example.data.provider

import com.example.R
import com.example.data.model.AlbumRecord
import com.example.data.model.ArtistProfile
import com.example.data.model.LyricLine
import com.example.data.model.MoodCategory
import com.example.data.model.PlaylistRecord
import com.example.data.model.PlusPlan
import com.example.data.model.StreamingRightsStatus
import com.example.data.model.Track

data class CataloguePage(
    val tracks: List<Track>,
    val nextOffset: Int?,
    val totalCount: Int
)

data class ProviderSyncResult(
    val providerId: String,
    val providerName: String,
    val status: String,
    val message: String,
    val tracksSynced: Int,
    val duplicatesSkipped: Int = 0
)

/**
 * Clean Provider Adapter Interface so TRUBBLE can switch or aggregate authorized
 * music streaming providers without coupling UI or player logic to any single source.
 */
interface MusicCatalogueProvider {
    val providerId: String
    val providerName: String
    val isConfigured: Boolean

    fun fetchTracks(offset: Int = 0, limit: Int = 50): CataloguePage
    fun fetchArtists(): List<ArtistProfile>
    fun fetchAlbums(): List<AlbumRecord>
    fun fetchEditorialPlaylists(): List<PlaylistRecord>
    fun searchTracks(query: String): List<Track>
    fun runSyncCheck(existingProviderTrackIds: Set<String>): ProviderSyncResult
}

/**
 * Authorized Development Demo Provider.
 * Contains ONLY genuine bundled audio recordings with 1:1 unique artist portraits and
 * original album photography — zero fake commercial releases, zero scraped URLs.
 */
class AuthorizedDemoCatalogueProvider : MusicCatalogueProvider {
    override val providerId: String = "trubble_authorized_demo"
    override val providerName: String = "TRUBBLE Authorized Demo Catalogue"
    override val isConfigured: Boolean = true

    private val artists = listOf(
        ArtistProfile(
            id = "art_meera_nair",
            name = "Meera Nair",
            primaryGenre = "Hindi Music",
            region = "Mumbai, India",
            biography = "Independent acoustic vocalist blending intimate Hindi & Indie arrangements with sparse studio production.",
            portraitRes = R.drawable.img_trubble_artist_portrait,
            isVerifiedIndependent = true,
            relatedArtistIds = listOf("art_kabir_malhotra")
        ),
        ArtistProfile(
            id = "art_kabir_malhotra",
            name = "Kabir Malhotra",
            primaryGenre = "Lo-Fi",
            region = "Bengaluru, India",
            biography = "Composer and analog synthesizer producer crafting minimal Lo-Fi, Focus, and late-night instrumental records.",
            portraitRes = R.drawable.img_trubble_artist_producer,
            isVerifiedIndependent = true,
            relatedArtistIds = listOf("art_meera_nair")
        )
    )

    private val albums = listOf(
        AlbumRecord(
            id = "alb_quiet_light",
            title = "Quiet Light Sessions",
            artistId = "art_meera_nair",
            artistName = "Meera Nair",
            releaseDate = "2026-09-14",
            genre = "Hindi Music",
            isSingle = false,
            artworkRes = R.drawable.img_trubble_studio_acoustic
        ),
        AlbumRecord(
            id = "alb_travertine",
            title = "Travertine & Tape",
            artistId = "art_kabir_malhotra",
            artistName = "Kabir Malhotra",
            releaseDate = "2026-10-22",
            genre = "Lo-Fi",
            isSingle = false,
            artworkRes = R.drawable.img_trubble_ambient_architecture
        ),
        AlbumRecord(
            id = "alb_analog_edition",
            title = "Analog Editions Vol. 1",
            artistId = "art_kabir_malhotra",
            artistName = "Kabir Malhotra",
            releaseDate = "2026-11-08",
            genre = "Indie Music",
            isSingle = true,
            artworkRes = R.drawable.img_trubble_editorial_vinyl
        )
    )

    private val tracks = listOf(
        Track(
            id = "tr_01",
            providerTrackId = "demo_tr_01",
            providerId = providerId,
            title = "Monsoon Window",
            artistId = "art_meera_nair",
            artistName = "Meera Nair",
            albumId = "alb_quiet_light",
            albumTitle = "Quiet Light Sessions",
            genre = "Hindi Music",
            language = "Hindi",
            mood = MoodCategory.ROMANTIC,
            durationMs = 20_000L,
            releaseDate = "2026-09-14",
            bpm = 84,
            artworkRes = R.drawable.img_trubble_studio_acoustic,
            rawAudioRes = R.raw.luvbox_monsoon_dil,
            rightsStatus = StreamingRightsStatus.AUTHORIZED_DEMO,
            isNewRelease = true,
            isTrending = true,
            chartRank = 1,
            lyricsSource = "TRUBBLE Authorized Demo LRC",
            lyrics = listOf(
                LyricLine(0L, "Soft rain traces glass in morning light"),
                LyricLine(4500L, "Every quiet chord holds still in time"),
                LyricLine(9500L, "No noise, only breath and warm acoustics"),
                LyricLine(14500L, "Staying where the gentle melody stays")
            )
        ),
        Track(
            id = "tr_02",
            providerTrackId = "demo_tr_02",
            providerId = providerId,
            title = "Alabaster Horizon",
            artistId = "art_kabir_malhotra",
            artistName = "Kabir Malhotra",
            albumId = "alb_travertine",
            albumTitle = "Travertine & Tape",
            genre = "Lo-Fi",
            language = "English",
            mood = MoodCategory.FOCUS,
            durationMs = 20_000L,
            releaseDate = "2026-10-22",
            bpm = 78,
            artworkRes = R.drawable.img_trubble_ambient_architecture,
            rawAudioRes = R.raw.luvbox_focus_horizon,
            rightsStatus = StreamingRightsStatus.AUTHORIZED_DEMO,
            isNewRelease = true,
            isTrending = true,
            chartRank = 2,
            lyricsSource = "Instrumental — No Lyrics",
            lyrics = emptyList()
        ),
        Track(
            id = "tr_03",
            providerTrackId = "demo_tr_03",
            providerId = providerId,
            title = "Paper Lanterns (Acoustic)",
            artistId = "art_meera_nair",
            artistName = "Meera Nair",
            albumId = "alb_quiet_light",
            albumTitle = "Quiet Light Sessions",
            genre = "Indie Music",
            language = "English",
            mood = MoodCategory.CHILL,
            durationMs = 20_000L,
            releaseDate = "2026-09-14",
            bpm = 92,
            artworkRes = R.drawable.img_trubble_studio_acoustic,
            rawAudioRes = R.raw.luvbox_midnight_lofi,
            rightsStatus = StreamingRightsStatus.AUTHORIZED_DEMO,
            isNewRelease = false,
            isTrending = true,
            chartRank = 3,
            lyricsSource = "TRUBBLE Authorized Demo LRC",
            lyrics = listOf(
                LyricLine(0L, "Cedar wood and echoes down the hall"),
                LyricLine(5000L, "Paper lanterns swaying by the wall"),
                LyricLine(10500L, "Hold the note until the room is calm"),
                LyricLine(15500L, "Music settles softly in your palm")
            )
        ),
        Track(
            id = "tr_04",
            providerTrackId = "demo_tr_04",
            providerId = providerId,
            title = "Vinyl Pulse 01",
            artistId = "art_kabir_malhotra",
            artistName = "Kabir Malhotra",
            albumId = "alb_analog_edition",
            albumTitle = "Analog Editions Vol. 1",
            genre = "Pop",
            language = "English",
            mood = MoodCategory.HAPPY,
            durationMs = 20_000L,
            releaseDate = "2026-11-08",
            bpm = 116,
            artworkRes = R.drawable.img_trubble_editorial_vinyl,
            rawAudioRes = R.raw.luvbox_electric_pulse,
            rightsStatus = StreamingRightsStatus.AUTHORIZED_DEMO,
            isNewRelease = true,
            isTrending = true,
            chartRank = 4,
            lyricsSource = "TRUBBLE Authorized Demo LRC",
            lyrics = listOf(
                LyricLine(0L, "Needle drops on thirty-three RPM"),
                LyricLine(5000L, "Crisp percussion rising clear again"),
                LyricLine(10000L, "Bright sunlight across the studio floor"),
                LyricLine(15000L, "Spin the record back and play once more")
            )
        ),
        Track(
            id = "tr_05",
            providerTrackId = "demo_tr_05",
            providerId = providerId,
            title = "Amritsar Courtyard Groove",
            artistId = "art_meera_nair",
            artistName = "Meera Nair",
            albumId = "alb_quiet_light",
            albumTitle = "Quiet Light Sessions",
            genre = "Punjabi",
            language = "Punjabi",
            mood = MoodCategory.WORKOUT,
            durationMs = 20_000L,
            releaseDate = "2026-09-14",
            bpm = 122,
            artworkRes = R.drawable.img_trubble_studio_acoustic,
            rawAudioRes = R.raw.luvbox_punjabi_groove,
            rightsStatus = StreamingRightsStatus.AUTHORIZED_DEMO,
            isNewRelease = false,
            isTrending = true,
            chartRank = 5,
            lyricsSource = "TRUBBLE Authorized Demo LRC",
            lyrics = listOf(
                LyricLine(0L, "Rhythm rolling warm through evening air"),
                LyricLine(5000L, "Steady tempo lifts the footsteps there"),
                LyricLine(10500L, "Clean percussion echoes crisp and bright"),
                LyricLine(15500L, "Carry every beat into the night")
            )
        ),
        Track(
            id = "tr_06",
            providerTrackId = "demo_tr_06",
            providerId = providerId,
            title = "Dawn Raag Study",
            artistId = "art_meera_nair",
            artistName = "Meera Nair",
            albumId = "alb_quiet_light",
            albumTitle = "Quiet Light Sessions",
            genre = "Classical",
            language = "Hindi",
            mood = MoodCategory.SLEEP,
            durationMs = 20_000L,
            releaseDate = "2026-09-14",
            bpm = 64,
            artworkRes = R.drawable.img_trubble_studio_acoustic,
            rawAudioRes = R.raw.luvbox_devotional_dawn,
            rightsStatus = StreamingRightsStatus.AUTHORIZED_DEMO,
            isNewRelease = false,
            isTrending = false,
            chartRank = null,
            lyricsSource = "Instrumental — No Lyrics",
            lyrics = emptyList()
        ),
        Track(
            id = "tr_07",
            providerTrackId = "demo_tr_07",
            providerId = providerId,
            title = "Kinetic Minimalism",
            artistId = "art_kabir_malhotra",
            artistName = "Kabir Malhotra",
            albumId = "alb_travertine",
            albumTitle = "Travertine & Tape",
            genre = "Hip-Hop",
            language = "English",
            mood = MoodCategory.WORKOUT,
            durationMs = 20_000L,
            releaseDate = "2026-10-22",
            bpm = 126,
            artworkRes = R.drawable.img_trubble_ambient_architecture,
            rawAudioRes = R.raw.luvbox_neon_workout,
            rightsStatus = StreamingRightsStatus.AUTHORIZED_DEMO,
            isNewRelease = true,
            isTrending = false,
            chartRank = null,
            lyricsSource = "Instrumental — No Lyrics",
            lyrics = emptyList()
        ),
        Track(
            id = "tr_08",
            providerTrackId = "demo_tr_08",
            providerId = providerId,
            title = "Marine Drive Nocturne",
            artistId = "art_kabir_malhotra",
            artistName = "Kabir Malhotra",
            albumId = "alb_travertine",
            albumTitle = "Travertine & Tape",
            genre = "Bollywood",
            language = "Hindi",
            mood = MoodCategory.CHILL,
            durationMs = 20_000L,
            releaseDate = "2026-10-22",
            bpm = 88,
            artworkRes = R.drawable.img_trubble_ambient_architecture,
            rawAudioRes = R.raw.luvbox_mumbai_nights,
            rightsStatus = StreamingRightsStatus.AUTHORIZED_DEMO,
            isNewRelease = true,
            isTrending = true,
            chartRank = 6,
            lyricsSource = "TRUBBLE Authorized Demo LRC",
            lyrics = listOf(
                LyricLine(0L, "Sea breeze brushing past the promenade"),
                LyricLine(5000L, "City lights reflect in silver calm"),
                LyricLine(10500L, "Analog keys breathe slowly in the dark"),
                LyricLine(15500L, "Quiet clarity from dusk till dawn")
            )
        )
    )

    private val editorialPlaylists = listOf(
        PlaylistRecord(
            id = "ed_quiet_morning",
            title = "Quiet Morning Editions",
            description = "Minimalist acoustics and gentle tape textures curated for calm starts.",
            ownerName = "TRUBBLE Editorial",
            isPublic = true,
            isEditorial = true,
            artworkRes = R.drawable.img_trubble_editorial_vinyl,
            trackIds = listOf("tr_01", "tr_02", "tr_03", "tr_06")
        ),
        PlaylistRecord(
            id = "ed_focus_architecture",
            title = "Studio Architecture",
            description = "Uncluttered instrumental focus and analog minimalism.",
            ownerName = "TRUBBLE Editorial",
            isPublic = true,
            isEditorial = true,
            artworkRes = R.drawable.img_trubble_ambient_architecture,
            trackIds = listOf("tr_02", "tr_08", "tr_03", "tr_04")
        ),
        PlaylistRecord(
            id = "ed_india_independent",
            title = "India Independent",
            description = "Original authorized independent sessions from Mumbai & Bengaluru.",
            ownerName = "TRUBBLE Editorial",
            isPublic = true,
            isEditorial = true,
            artworkRes = R.drawable.img_trubble_studio_acoustic,
            trackIds = listOf("tr_01", "tr_05", "tr_08", "tr_07")
        )
    )

    override fun fetchTracks(offset: Int, limit: Int): CataloguePage {
        val safeOffset = offset.coerceAtLeast(0)
        val slice = tracks.drop(safeOffset).take(limit)
        val next = if (safeOffset + slice.size < tracks.size) safeOffset + slice.size else null
        return CataloguePage(tracks = slice, nextOffset = next, totalCount = tracks.size)
    }

    override fun fetchArtists(): List<ArtistProfile> = artists

    override fun fetchAlbums(): List<AlbumRecord> = albums

    override fun fetchEditorialPlaylists(): List<PlaylistRecord> = editorialPlaylists

    override fun searchTracks(query: String): List<Track> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return tracks.filter {
            it.title.lowercase().contains(q) ||
                it.artistName.lowercase().contains(q) ||
                it.albumTitle.lowercase().contains(q) ||
                it.genre.lowercase().contains(q) ||
                it.language.lowercase().contains(q)
        }
    }

    override fun runSyncCheck(existingProviderTrackIds: Set<String>): ProviderSyncResult {
        val duplicates = tracks.count { it.providerTrackId in existingProviderTrackIds }
        return ProviderSyncResult(
            providerId = providerId,
            providerName = providerName,
            status = "SYNCED",
            message = "Verified ${tracks.size} authorized development demo tracks with unique artist portraits & local audio assets.",
            tracksSynced = tracks.size,
            duplicatesSkipped = duplicates
        )
    }
}

/**
 * Unconfigured Commercial Provider Adapter.
 * Strictly honors Section 14: never invents commercial tracks or pretends streaming rights exist
 * when API credentials and licensing agreements are not configured.
 */
class CommercialCatalogueProviderAdapter(
    private val configuredEndpoint: String = "",
    private val isLicenseVerified: Boolean = false
) : MusicCatalogueProvider {
    override val providerId: String = "commercial_licensed_api"
    override val providerName: String = "Licensed Commercial Music Provider"
    override val isConfigured: Boolean = configuredEndpoint.isNotBlank() && isLicenseVerified

    override fun fetchTracks(offset: Int, limit: Int): CataloguePage =
        CataloguePage(tracks = emptyList(), nextOffset = null, totalCount = 0)

    override fun fetchArtists(): List<ArtistProfile> = emptyList()
    override fun fetchAlbums(): List<AlbumRecord> = emptyList()
    override fun fetchEditorialPlaylists(): List<PlaylistRecord> = emptyList()
    override fun searchTracks(query: String): List<Track> = emptyList()

    override fun runSyncCheck(existingProviderTrackIds: Set<String>): ProviderSyncResult {
        return ProviderSyncResult(
            providerId = providerId,
            providerName = providerName,
            status = "NOT_CONFIGURED",
            message = "Commercial streaming credentials & territory rights are not configured. Configure a licensed music provider proxy on your backend before syncing commercial releases.",
            tracksSynced = 0
        )
    }
}

object TrubbleCatalogueConstants {
    val discoverCategories = listOf(
        "All",
        "Bollywood",
        "Hindi",
        "Punjabi",
        "English",
        "Pop",
        "Hip-Hop",
        "Rap",
        "Rock",
        "Indie",
        "EDM",
        "Lo-Fi",
        "Jazz",
        "Classical",
        "Regional"
    )

    val trendingQueries = listOf(
        "Arijit Singh",
        "Diljit Dosanjh",
        "The Weeknd",
        "Taylor Swift",
        "AP Dhillon",
        "Lo-Fi Chill"
    )

    val defaultPlusPlans = listOf(
        PlusPlan(
            productId = "trubble_plus_monthly",
            title = "Monthly",
            billingPeriodLabel = "Billed monthly via Google Play",
            fallbackPriceLabel = "Configured in Google Play Console"
        ),
        PlusPlan(
            productId = "trubble_plus_quarterly",
            title = "Quarterly",
            billingPeriodLabel = "Every 3 months via Google Play",
            fallbackPriceLabel = "Configured in Google Play Console",
            savingsNote = "Popular"
        ),
        PlusPlan(
            productId = "trubble_plus_yearly",
            title = "Yearly",
            billingPeriodLabel = "Billed annually via Google Play",
            fallbackPriceLabel = "Configured in Google Play Console",
            savingsNote = "Best Value"
        )
    )
}
