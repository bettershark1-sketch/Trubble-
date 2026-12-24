package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val ownerName: String,
    val isPublic: Boolean,
    val artworkUri: String?,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "playlist_tracks", primaryKeys = ["playlistId", "trackId"])
data class PlaylistTrackEntity(
    val playlistId: String,
    val trackId: String,
    val position: Int,
    val addedAt: Long
)

@Entity(tableName = "liked_tracks")
data class LikedTrackEntity(
    @PrimaryKey val trackId: String,
    val likedAt: Long
)

@Entity(tableName = "followed_artists")
data class FollowedArtistEntity(
    @PrimaryKey val artistId: String,
    val followedAt: Long
)

@Entity(tableName = "saved_albums")
data class SavedAlbumEntity(
    @PrimaryKey val albumId: String,
    val savedAt: Long
)

@Entity(tableName = "listening_history")
data class ListeningHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: String,
    val playedAt: Long,
    val durationListenedMs: Long
)

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val videoTrackId: String,
    val watchedAt: Long
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val trackId: String,
    val localPath: String,
    val status: String,
    val progress: Float,
    val bytesSize: Long,
    val updatedAt: Long,
    val videoId: String = "",
    val title: String = "",
    val artistName: String = "",
    val albumTitle: String = "",
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val ext: String = "m4a",
    val mimeType: String = "",
    val totalBytes: Long = 0L,
    val errorMessage: String? = null,
    val speedBytesPerSec: Long = 0L,
    val dateAdded: Long = 0L
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val categoryName: String,
    val isRead: Boolean,
    val deepLinkType: String?,
    val deepLinkId: String?,
    val createdAt: Long
)

@Entity(tableName = "custom_tracks")
data class CustomTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artistName: String,
    val albumTitle: String,
    val genre: String,
    val language: String,
    val moodName: String,
    val durationMs: Long,
    val releaseDate: String,
    val bpm: Int,
    val artworkUri: String?,
    val streamUrl: String?,
    val rawAudioKey: String?,
    val rightsStatus: String,
    val isPublished: Boolean
)

@Entity(tableName = "artist_submissions")
data class ArtistSubmissionEntity(
    @PrimaryKey val id: String,
    val artistName: String,
    val trackTitle: String,
    val albumTitle: String,
    val genre: String,
    val moodName: String,
    val audioUri: String,
    val artworkUri: String?,
    val ownershipConfirmed: Boolean,
    val status: String,
    val submittedAt: Long
)

@Entity(tableName = "moderation_reports")
data class ModerationReportEntity(
    @PrimaryKey val id: String,
    val contentId: String,
    val contentTitle: String,
    val reason: String,
    val status: String,
    val createdAt: Long
)

@Entity(tableName = "sync_logs")
data class SyncLogEntity(
    @PrimaryKey val id: String,
    val providerName: String,
    val status: String,
    val message: String,
    val syncedCount: Int,
    val timestamp: Long
)

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val uid: String,
    val displayName: String,
    val username: String = "guest",
    val email: String,
    val photoUri: String?,
    val accountMode: String,
    val favoriteGenresCsv: String,
    val createdAt: Long
)
