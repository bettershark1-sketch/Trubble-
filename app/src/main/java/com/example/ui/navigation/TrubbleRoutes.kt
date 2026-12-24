package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

object TrubbleRoutes {
    // 4 Clean Bottom Tabs: Home, Search, Library, Settings
    const val HOME = "home"
    const val SEARCH = "search"
    const val LIBRARY = "library"
    const val SETTINGS = "settings"

    // Quick-access Library sub-destinations
    const val LOCAL = "local"
    const val OFFLINE = "offline"

    // Discovery & Search Sub-screens
    const val SECTION_SEE_ALL = "section/{sectionKey}"
    const val MOOD_PLAYLISTS = "mood_playlists/{moodName}"

    // Audio-Only Player, Lyrics, Equalizer, Sleep Timer & Queue
    const val PLAYER = "player"
    const val QUEUE = "queue"
    const val LYRICS = "lyrics"
    const val EQUALIZER = "equalizer"
    const val SLEEP_TIMER = "sleep_timer"

    // Detail & Playlist Flows
    const val ALBUM_DETAIL = "album/{albumId}"
    const val ARTIST_DETAIL = "artist/{artistId}"
    const val PLAYLIST_DETAIL = "playlist/{playlistId}"
    const val CREATE_PLAYLIST = "create_playlist"
    const val EDIT_PLAYLIST = "edit_playlist/{playlistId}"
    const val LIKED_SONGS = "liked_songs"
    const val LISTENING_HISTORY = "listening_history"
    const val LISTENING_STATS = "listening_stats"

    fun sectionSeeAll(sectionKey: String) = "section/$sectionKey"
    fun albumDetail(albumId: String) = "album/$albumId"
    fun artistDetail(artistId: String) = "artist/$artistId"
    fun playlistDetail(playlistId: String) = "playlist/$playlistId"
    fun editPlaylist(playlistId: String) = "edit_playlist/$playlistId"
    fun moodPlaylists(moodName: String) = "mood_playlists/$moodName"
}

data class TrubbleNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

val TrubbleMainTabs = listOf(
    TrubbleNavTab(
        route = TrubbleRoutes.HOME,
        label = "Home",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    TrubbleNavTab(
        route = TrubbleRoutes.SEARCH,
        label = "Search",
        selectedIcon = Icons.Rounded.Search,
        unselectedIcon = Icons.Outlined.Search,
        testTag = "nav_search"
    ),
    TrubbleNavTab(
        route = TrubbleRoutes.LIBRARY,
        label = "Library",
        selectedIcon = Icons.Rounded.LibraryMusic,
        unselectedIcon = Icons.Outlined.LibraryMusic,
        testTag = "nav_library"
    ),
    TrubbleNavTab(
        route = TrubbleRoutes.SETTINGS,
        label = "Settings",
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)
