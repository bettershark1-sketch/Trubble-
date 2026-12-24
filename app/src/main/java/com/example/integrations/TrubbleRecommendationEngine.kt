package com.example.integrations

import com.example.data.local.ListeningHistoryEntity
import com.example.data.model.ListeningStats
import com.example.data.model.MoodCategory
import com.example.data.model.Track
import kotlin.math.abs

object TrubbleRecommendationEngine {

    fun buildMadeForYou(
        catalogue: List<Track>,
        likedIds: Set<String>,
        followedArtistIds: Set<String>,
        favoriteGenres: List<String>,
        history: List<ListeningHistoryEntity>
    ): List<Track> {
        if (catalogue.isEmpty()) return emptyList()
        val playCounts = history.groupingBy { it.trackId }.eachCount()
        val favGenreSet = favoriteGenres.map { it.lowercase() }.toSet()

        return catalogue.sortedByDescending { track ->
            var score = 0
            if (track.id in likedIds) score += 35
            if (track.artistId in followedArtistIds) score += 25
            if (track.genre.lowercase() in favGenreSet) score += 20
            score += (playCounts[track.id] ?: 0) * 6
            if (track.isNewRelease) score += 8
            score
        }
    }

    fun buildMoodPlaylist(catalogue: List<Track>, mood: MoodCategory): List<Track> {
        val exact = catalogue.filter { it.mood == mood }
        val others = catalogue.filter { it.mood != mood }
        return if (exact.size >= 3) exact else (exact + others.take(3 - exact.size)).distinctBy { it.id }
    }

    fun buildSmartQueueSuggestions(
        catalogue: List<Track>,
        currentQueue: List<Track>,
        likedIds: Set<String>
    ): List<Track> {
        val queuedIds = currentQueue.map { it.id }.toSet()
        val anchor = currentQueue.lastOrNull()
        return catalogue
            .filter { it.id !in queuedIds }
            .sortedByDescending { candidate ->
                var score = 0
                if (anchor != null) {
                    if (candidate.genre.equals(anchor.genre, ignoreCase = true)) score += 24
                    if (candidate.mood == anchor.mood) score += 18
                    if (abs(candidate.bpm - anchor.bpm) <= 18) score += 12
                }
                if (candidate.id in likedIds) score += 10
                score
            }
            .take(5)
    }

    fun computeStats(
        catalogue: List<Track>,
        history: List<ListeningHistoryEntity>,
        likedCount: Int,
        playlistCount: Int,
        offlineCount: Int
    ): ListeningStats {
        val trackMap = catalogue.associateBy { it.id }
        val countsByTrack = history.groupingBy { it.trackId }.eachCount()
        val topTracks = countsByTrack.entries
            .sortedByDescending { it.value }
            .mapNotNull { (id, count) -> trackMap[id]?.let { it to count } }
            .take(5)

        val genreCounts = history.mapNotNull { trackMap[it.trackId]?.genre }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }

        val topArtist = history.mapNotNull { trackMap[it.trackId]?.artistName }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key ?: "—"

        val totalMs = history.sumOf { it.durationListenedMs }
        val totalMinutes = ((totalMs / 60_000L).toInt()).coerceAtLeast(if (history.isNotEmpty()) 1 else 0)

        return ListeningStats(
            totalPlays = history.size,
            totalMinutes = totalMinutes,
            topGenre = genreCounts.firstOrNull()?.first ?: "—",
            topArtistName = topArtist,
            topTracks = topTracks,
            genreBreakdown = genreCounts,
            likedCount = likedCount,
            playlistCount = playlistCount,
            offlineCount = offlineCount
        )
    }
}
