package com.example.data.provider.ytmusic

import androidx.compose.runtime.Immutable
import com.example.R
import com.example.data.model.AlbumRecord
import com.example.data.model.ArtistProfile
import com.example.data.model.MoodCategory
import com.example.data.model.StreamingRightsStatus
import com.example.data.model.Track
import java.util.Locale

@Immutable
data class MusicTrack(
    val videoId: String,
    val title: String,
    val artist: String,
    val artistBrowseId: String? = null,
    val album: String? = null,
    val albumBrowseId: String? = null,
    val artworkUrl: String? = null,
    val durationSec: Int = 0,
    val localUri: String? = null,
    val folderName: String? = null,
    val setVideoId: String? = null,
    val isExplicit: Boolean = false,
    val isPodcast: Boolean = false,
    val inDownloads: Boolean = false,
) {
    val isLocal: Boolean get() = !localUri.isNullOrBlank() || videoId.startsWith("local:")

    val highResArtwork: String?
        get() = upscaleArtwork(artworkUrl, 544)

    val durationLabel: String
        get() = formatDurationSec(durationSec)
}

enum class MusicEntityKind { ALBUM, ARTIST, PLAYLIST, PODCAST, MOOD }

@Immutable
data class MusicEntity(
    val kind: MusicEntityKind,
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val artworkUrl: String? = null,
    val playlistId: String? = null,
    val params: String? = null,
    val accentArgb: Long? = null,
) {
    val highResArtwork: String? get() = upscaleArtwork(artworkUrl, 544)
}

@Immutable
data class MusicMoodChip(
    val title: String,
    val params: String,
    val selected: Boolean = false,
)

@Immutable
data class MusicShelf(
    val title: String,
    val subtitle: String? = null,
    val tracks: List<MusicTrack> = emptyList(),
    val entities: List<MusicEntity> = emptyList(),
    val moreBrowseId: String? = null,
    val moreParams: String? = null,
) {
    val isEmpty: Boolean get() = tracks.isEmpty() && entities.isEmpty()
}

@Immutable
data class MusicHomeFeed(
    val chips: List<MusicMoodChip> = emptyList(),
    val shelves: List<MusicShelf> = emptyList(),
    val continuation: String? = null,
)

@Immutable
data class MusicPlaylist(
    val id: String,
    val title: String,
    val description: String = "",
    val author: String? = null,
    val artworkUrl: String? = null,
    val tracks: List<MusicTrack> = emptyList(),
    val remotePlaylistId: String? = null,
    val source: String = "local",
    val pinned: Boolean = false,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
) {
    val coverUrl: String?
        get() = upscaleArtwork(
            artworkUrl ?: tracks.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl,
            544
        )

    val totalDurationSec: Int
        get() = tracks.sumOf { it.durationSec.coerceAtLeast(0) }
}

@Immutable
data class MusicAlbumPage(
    val browseId: String,
    val playlistId: String? = null,
    val title: String,
    val artist: String,
    val artistBrowseId: String? = null,
    val year: String? = null,
    val subtitle: String? = null,
    val description: String? = null,
    val artworkUrl: String? = null,
    val tracks: List<MusicTrack> = emptyList(),
    val related: List<MusicEntity> = emptyList(),
)

@Immutable
data class MusicArtistPage(
    val browseId: String,
    val name: String,
    val subscribers: String? = null,
    val description: String? = null,
    val artworkUrl: String? = null,
    val shufflePlaylistId: String? = null,
    val radioPlaylistId: String? = null,
    val topSongs: List<MusicTrack> = emptyList(),
    val albums: List<MusicEntity> = emptyList(),
    val singles: List<MusicEntity> = emptyList(),
    val playlists: List<MusicEntity> = emptyList(),
    val relatedArtists: List<MusicEntity> = emptyList(),
)

@Immutable
data class MusicSearchResults(
    val query: String,
    val songs: List<MusicTrack> = emptyList(),
    val videos: List<MusicTrack> = emptyList(),
    val albums: List<MusicEntity> = emptyList(),
    val artists: List<MusicEntity> = emptyList(),
    val playlists: List<MusicEntity> = emptyList(),
    val podcasts: List<MusicTrack> = emptyList(),
)

data class ResolvedAudioStream(
    val videoId: String,
    val url: String,
    val mimeType: String?,
    val codec: String?,
    val itag: Int?,
    val bitrateBps: Int,
    val sampleRateHz: Int?,
    val durationMs: Long?,
    val contentLength: Long?,
    val clientName: String,
    val userAgent: String,
    val requestHeaders: Map<String, String> = emptyMap(),
    val expiresAtMs: Long = System.currentTimeMillis() + 30 * 60_000L,
    val isHls: Boolean = false,
) {
    fun isFresh(nowMs: Long = System.currentTimeMillis()): Boolean =
        nowMs + 300_000L < expiresAtMs

    val qualityBadge: String
        get() {
            val kbps = (bitrateBps / 1000).coerceAtLeast(0)
            val c = when {
                codec?.contains("opus", ignoreCase = true) == true -> "OPUS"
                codec?.contains("mp4a", ignoreCase = true) == true -> "AAC"
                codec?.contains("flac", ignoreCase = true) == true -> "FLAC"
                isHls -> "HLS"
                else -> mimeType?.substringAfter('/')?.uppercase(Locale.US)?.take(6) ?: "STREAM"
            }
            if (isHls) return "HLS · Adaptive"
            if (mimeType?.startsWith("video/") == true) return "Mixed stream"
            return buildString {
                append(c)
                if (kbps > 0) append(" · $kbps kbps")
                sampleRateHz?.takeIf { it > 0 }?.let { append(" · ${it / 1000f} kHz") }
            }
        }
}

@Immutable
data class YtMusicSession(
    val cookies: String = "",
    val authUser: String = "0",
    val accountName: String = "",
    val channelHandle: String = "",
    val avatarUrl: String = "",
    val dataSyncId: String = "",
    val connectedAtMs: Long = 0L,
) {
    val isConnected: Boolean
        get() = cookies.contains("SAPISID=") || cookies.contains("__Secure-3PAPISID=")
}

/**
 * Ascending quality comparator for MAX audio selection:
 * prefers audio-only over muxed/HLS, higher effective bitrate (with Opus codec bonus),
 * and higher sample rate.
 */
internal val maxAudioOrder: Comparator<ResolvedAudioStream> = compareBy<ResolvedAudioStream>(
    { !it.isHls },
    { it.mimeType?.startsWith("audio/", ignoreCase = true) == true },
    {
        val opusBonus = if (it.codec?.contains("opus", ignoreCase = true) == true ||
            it.mimeType?.contains("webm", ignoreCase = true) == true
        ) 20_000 else 0
        it.bitrateBps + opusBonus
    },
    { it.sampleRateHz ?: 0 },
)

private val GOOGLE_THUMB_SIZE_RE = Regex("=w\\d+-h\\d+[^&?]*")
private val GOOGLE_SQUARE_SIZE_RE = Regex("=s\\d+[^&?]*")
private val WHITESPACE_RE = Regex("\\s+")
private val PARENS_TAG_RE = Regex(
    "\\((?:official|lyrics?|audio|video|visualizer|hd|hq|4k|remaster[^)]*)\\)",
    RegexOption.IGNORE_CASE
)
private val BRACKETS_TAG_RE = Regex(
    "\\[(?:official|lyrics?|audio|video|visualizer|hd|hq|4k|remaster[^\\]]*)\\]",
    RegexOption.IGNORE_CASE
)

fun upscaleArtwork(url: String?, sizePx: Int = 544): String? {
    val raw = url?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val https = when {
        raw.startsWith("//") -> "https:$raw"
        raw.startsWith("http://") -> "https://" + raw.removePrefix("http://")
        else -> raw
    }
    if (https.contains("googleusercontent.com") || https.contains("ggpht.com")) {
        if (GOOGLE_THUMB_SIZE_RE.containsMatchIn(https)) {
            return GOOGLE_THUMB_SIZE_RE.replace(https, "=w$sizePx-h$sizePx-l90-rj")
        }
        if (GOOGLE_SQUARE_SIZE_RE.containsMatchIn(https)) {
            return GOOGLE_SQUARE_SIZE_RE.replace(https, "=s$sizePx")
        }
    }
    if (https.contains("i.ytimg.com/vi/")) {
        return https
            .replace("/default.jpg", "/hqdefault.jpg")
            .replace("/mqdefault.jpg", "/hqdefault.jpg")
    }
    return https
}

fun formatDurationSec(totalSec: Int): String {
    if (totalSec <= 0) return ""
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%d:%02d", m, s)
}

private val STRICT_DURATION_RE = Regex("^\\d{1,2}(:\\d{2}){1,2}$")
private val EMBEDDED_DURATION_RE = Regex("\\b(\\d{1,2}(?::\\d{2}){1,2})\\b")

fun parseDurationText(raw: String?): Int {
    val clean = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return 0
    val token = when {
        STRICT_DURATION_RE.matches(clean) -> clean
        clean.contains(':') -> EMBEDDED_DURATION_RE.find(clean)?.groupValues?.getOrNull(1) ?: clean
        else -> null
    }
    if (token != null && token.contains(':')) {
        val parts = token.split(':').mapNotNull { it.trim().toIntOrNull() }
        if (parts.size == 2) return parts[0] * 60 + parts[1]
        if (parts.size == 3) return parts[0] * 3600 + parts[1] * 60 + parts[2]
    }
    var sec = 0
    Regex("(\\d+)\\s*hr", RegexOption.IGNORE_CASE).find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { sec += it * 3600 }
    Regex("(\\d+)\\s*min", RegexOption.IGNORE_CASE).find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { sec += it * 60 }
    Regex("(\\d+)\\s*sec", RegexOption.IGNORE_CASE).find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { sec += it }
    return sec
}

fun cleanTrackTitleForMatch(title: String): String =
    title
        .replace(PARENS_TAG_RE, " ")
        .replace(BRACKETS_TAG_RE, " ")
        .replace(WHITESPACE_RE, " ")
        .trim()

fun List<MusicTrack>.dedupeTracks(): List<MusicTrack> {
    if (size < 2) return this
    val seenIds = HashSet<String>(size)
    val out = ArrayList<MusicTrack>(size)
    for (t in this) {
        if (t.videoId.isNotBlank() && seenIds.add(t.videoId)) out.add(t)
    }
    return out
}

// ------------------------------------------------------------------ Trubble Model Mappers

fun MusicTrack.toTrubbleTrack(
    fallbackGenre: String? = null,
    isNewRelease: Boolean = false,
    isTrending: Boolean = false,
    chartRank: Int? = null,
): Track {
    val cleanGenre = fallbackGenre?.takeIf { it.isNotBlank() }
        ?: if (isPodcast) "Podcast" else "Music"
    val safeArtistId = artistBrowseId?.takeIf { it.isNotBlank() }
        ?.let { "ytm_art_$it" }
        ?: "ytm_art_${artist.lowercase(Locale.US).hashCode().toUInt()}"
    val safeAlbumId = albumBrowseId?.takeIf { it.isNotBlank() }
        ?.let { "ytm_alb_$it" }
        ?: "ytm_alb_${(album ?: title).lowercase(Locale.US).hashCode().toUInt()}"

    return Track(
        id = "ytm_$videoId",
        providerTrackId = videoId,
        providerId = "ytmusic",
        title = title,
        artistId = safeArtistId,
        artistName = artist.ifBlank { "YouTube Music" },
        albumId = safeAlbumId,
        albumTitle = album?.takeIf { it.isNotBlank() } ?: title,
        genre = cleanGenre,
        language = "English",
        mood = inferYtMood(cleanGenre, title),
        durationMs = durationSec.coerceAtLeast(0) * 1000L,
        releaseDate = "2026",
        bpm = 120,
        artworkRes = R.drawable.img_trubble_editorial_vinyl,
        artworkUrl = highResArtwork,
        streamUrl = null, // Resolved on demand via InnerTubeClient.resolveStream(videoId)
        isLocalFile = isLocal,
        qualityBadge = "HQ",
        isExplicit = isExplicit,
        rightsStatus = StreamingRightsStatus.LICENSED_PROVIDER,
        isNewRelease = isNewRelease,
        isTrending = isTrending,
        chartRank = chartRank,
    )
}

fun MusicEntity.toTrubbleArtist(): ArtistProfile = ArtistProfile(
    id = "ytm_art_$id",
    name = title,
    primaryGenre = "YouTube Music",
    region = "Global",
    biography = subtitle?.takeIf { it.isNotBlank() } ?: "$title · YouTube Music",
    portraitRes = R.drawable.img_trubble_artist_portrait,
    portraitUrl = highResArtwork,
    isVerifiedIndependent = true,
)

fun MusicEntity.toTrubbleAlbum(): AlbumRecord {
    val parts = subtitle?.split("•", "·")?.map { it.trim() }.orEmpty()
    val artistName = parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: "Various Artists"
    val year = parts.firstOrNull { it.matches(Regex("\\b(19|20)\\d{2}\\b")) } ?: "2026"
    return AlbumRecord(
        id = "ytm_alb_$id",
        title = title,
        artistId = "ytm_art_${artistName.lowercase(Locale.US).hashCode().toUInt()}",
        artistName = artistName,
        releaseDate = year,
        genre = if (subtitle?.startsWith("Single", ignoreCase = true) == true) "Single" else "Album",
        isSingle = subtitle?.startsWith("Single", ignoreCase = true) == true,
        artworkRes = R.drawable.img_trubble_ambient_architecture,
        artworkUrl = highResArtwork,
    )
}

private fun inferYtMood(genre: String, title: String): MoodCategory {
    val text = "$genre $title".lowercase(Locale.US)
    return when {
        text.contains("lo-fi") || text.contains("lofi") || text.contains("study") || text.contains("ambient") -> MoodCategory.FOCUS
        text.contains("chill") || text.contains("acoustic") || text.contains("unplugged") -> MoodCategory.CHILL
        text.contains("workout") || text.contains("gym") || text.contains("hip-hop") || text.contains("rap") -> MoodCategory.WORKOUT
        text.contains("electronic") || text.contains("edm") || text.contains("house") || text.contains("party") -> MoodCategory.PARTY
        text.contains("r&b") || text.contains("soul") || text.contains("love") || text.contains("romance") -> MoodCategory.ROMANTIC
        text.contains("sad") -> MoodCategory.SAD
        text.contains("sleep") -> MoodCategory.SLEEP
        else -> MoodCategory.HAPPY
    }
}
