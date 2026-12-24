package com.example.data.local

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.MoodCategory
import com.example.data.model.StreamingRightsStatus
import com.example.data.model.Track
import com.example.util.AppLogger
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Automatic On-Device Audio Scanner backed by Android MediaStore.
 * Scans .mp3, .m4a, .wav, .flac, .aac, and .ogg audio files on Dispatchers.IO,
 * filtering out short system sounds (< 15 seconds) and extracting embedded album art URIs.
 */
object LocalAudioScanner {

    private const val TAG = "LocalAudioScanner"
    private const val MIN_DURATION_MS = 15_000L

    private val supportedExtensions = setOf("mp3", "m4a", "wav", "flac", "aac", "ogg")
    private val albumArtBaseUri: Uri = Uri.parse("content://media/external/audio/albumart")

    fun requiredAudioPermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    fun hasAudioPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            requiredAudioPermission()
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun scanDeviceAudio(context: Context): List<Track> = withContext(Dispatchers.IO) {
        if (!hasAudioPermission(context)) {
            return@withContext emptyList()
        }

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DATE_ADDED
        )

        val selection = "${MediaStore.Audio.Media.DURATION} >= ? AND (${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.MIME_TYPE} LIKE 'audio/%')"
        val selectionArgs = arrayOf(MIN_DURATION_MS.toString())
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        val scanned = mutableListOf<Track>()
        val seenIds = HashSet<String>()

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                val displayNameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val durationMs = if (durationCol >= 0) cursor.getLong(durationCol) else 0L
                    if (durationMs < MIN_DURATION_MS) continue

                    val displayName = if (displayNameCol >= 0) cursor.getString(displayNameCol).orEmpty() else ""
                    val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty().lowercase(Locale.US) else ""
                    val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)

                    val formatSupported = ext in supportedExtensions ||
                        mimeType.contains("mpeg") ||
                        mimeType.contains("mp4") ||
                        mimeType.contains("m4a") ||
                        mimeType.contains("wav") ||
                        mimeType.contains("flac") ||
                        mimeType.contains("aac") ||
                        mimeType.contains("ogg") ||
                        mimeType.startsWith("audio/")

                    if (!formatSupported) continue

                    val rawTitle = if (titleCol >= 0) cursor.getString(titleCol).orEmpty().trim() else ""
                    val title = rawTitle.takeIf { it.isNotBlank() && !it.equals("<unknown>", true) }
                        ?: displayName.substringBeforeLast('.').ifBlank { "Audio Track" }

                    val rawArtist = if (artistCol >= 0) cursor.getString(artistCol).orEmpty().trim() else ""
                    val artist = rawArtist.takeIf { it.isNotBlank() && !it.equals("<unknown>", true) }
                        ?: "Local Artist"

                    val rawAlbum = if (albumCol >= 0) cursor.getString(albumCol).orEmpty().trim() else ""
                    val album = rawAlbum.takeIf { it.isNotBlank() && !it.equals("<unknown>", true) }
                        ?: "Device Audio"

                    val albumId = if (albumIdCol >= 0) cursor.getLong(albumIdCol) else -1L
                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaId)
                    val artworkUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(albumArtBaseUri, albumId).toString()
                    } else {
                        null
                    }

                    val trackId = "local_ms_$mediaId"
                    if (!seenIds.add(trackId)) continue

                    scanned.add(
                        Track(
                            id = trackId,
                            providerTrackId = trackId,
                            providerId = "device_local",
                            title = title,
                            artistId = "art_local_${artist.lowercase(Locale.US).hashCode()}",
                            artistName = artist,
                            albumId = "alb_local_${albumId.takeIf { it > 0L } ?: album.hashCode()}",
                            albumTitle = album,
                            genre = ext.uppercase(Locale.US).ifBlank { "Local" },
                            language = "Local",
                            mood = MoodCategory.CHILL,
                            durationMs = durationMs,
                            releaseDate = "Device",
                            bpm = 110,
                            artworkRes = R.drawable.img_trubble_editorial_vinyl,
                            artworkUrl = artworkUri,
                            streamUrl = contentUri.toString(),
                            isLocalFile = true,
                            qualityBadge = ext.uppercase(Locale.US).ifBlank { "LOCAL" },
                            isExplicit = false,
                            isAvailable = true,
                            description = "Local phone audio · $album",
                            rightsStatus = StreamingRightsStatus.APPROVED_INDEPENDENT
                        )
                    )
                }
            }
        }.onFailure { err ->
            AppLogger.w(TAG, "MediaStore audio scan error: ${err.message}")
        }

        scanned
    }
}
