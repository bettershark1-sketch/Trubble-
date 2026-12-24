package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LocalAudioScanner
import com.example.data.model.DownloadStatus
import com.example.data.model.MoodCategory
import com.example.data.model.PlayerUiState
import com.example.data.model.PlaylistRecord
import com.example.data.model.Track
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.ShimmerTrackRow
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.TrackListItem
import com.example.ui.components.TrubbleArtwork
import com.example.ui.components.formatBytes
import com.example.ui.components.tactilePressScale
import com.example.ui.components.trubbleTopSafePadding
import com.example.ui.theme.CharcoalSlate
import com.example.ui.theme.CoolZinc
import com.example.ui.theme.EditorialError
import com.example.ui.theme.EditorialSuccess
import com.example.ui.theme.EditorialSuccessTint
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.IndigoBorder
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoGlowTint
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.PureSnow
import com.example.ui.theme.SoftGraphite
import com.example.ui.theme.VividViolet
import com.example.ui.theme.ZincMuted
import com.example.viewmodel.TrubbleUiState

private enum class LibraryFilterTab(val label: String) {
    PLAYLISTS("Playlists"),
    ARTISTS("Artists"),
    ALBUMS("Albums"),
    LOCAL_AUDIO("Local Audio"),
    SONGS("Songs")
}

@Composable
fun LibraryScreen(
    uiState: TrubbleUiState,
    playerState: PlayerUiState,
    isScanningLocalAudio: Boolean = false,
    onScanLocalAudio: () -> Unit = {},
    onOpenSearch: () -> Unit,
    onOpenLikedSongs: () -> Unit,
    onOpenOfflineDownloads: () -> Unit,
    onOpenLocalMusic: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCreatePlaylist: () -> Unit,
    onImportPlaylistText: (String, String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit = {},
    onOpenArtist: (String) -> Unit = {},
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onTrackOptions: (Track) -> Unit
) {
    val context = LocalContext.current
    var activeTab by rememberSaveable { mutableStateOf(LibraryFilterTab.PLAYLISTS) }
    var showImportDialog by remember { mutableStateOf(false) }
    var hasAudioPermission by remember { mutableStateOf(LocalAudioScanner.hasAudioPermission(context)) }
    var localSearchQuery by rememberSaveable { mutableStateOf("") }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted || LocalAudioScanner.hasAudioPermission(context)
        if (hasAudioPermission) {
            onScanLocalAudio()
        }
    }

    LaunchedEffect(activeTab, hasAudioPermission) {
        if (activeTab == LibraryFilterTab.LOCAL_AUDIO && hasAudioPermission && uiState.localTracks.isEmpty() && !isScanningLocalAudio) {
            onScanLocalAudio()
        }
    }

    val downloadedCount = uiState.downloads.values.count { it.status == DownloadStatus.COMPLETED }
    val allTracks = remember(uiState.tracks, uiState.localTracks) {
        (uiState.tracks + uiState.localTracks).distinctBy { it.id }
    }
    val trackMap = remember(allTracks) { allTracks.associateBy { it.id } }
    val likedTracks = remember(allTracks, uiState.likedTrackIds) {
        allTracks.filter { it.id in uiState.likedTrackIds }
    }
    val combinedPlaylists = remember(uiState.userPlaylists, uiState.editorialPlaylists) {
        uiState.userPlaylists + uiState.editorialPlaylists
    }
    val libraryAlbums = remember(uiState.albums, uiState.savedAlbumIds) {
        val saved = uiState.albums.filter { it.id in uiState.savedAlbumIds }
        if (saved.isNotEmpty()) saved else uiState.albums.take(15)
    }
    val libraryArtists = remember(uiState.artists, uiState.followedArtistIds) {
        val followed = uiState.artists.filter { it.id in uiState.followedArtistIds }
        if (followed.isNotEmpty()) followed else uiState.artists.take(15)
    }
    val librarySongs = remember(likedTracks, uiState.recentlyPlayed, uiState.localTracks) {
        (likedTracks + uiState.localTracks + uiState.recentlyPlayed).distinctBy { it.id }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("library_screen"),
        contentPadding = PaddingValues(bottom = 180.dp)
    ) {
        // 1. Header ("Your Library" + Search & Create icons)
        item(key = "lib_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .trubbleTopSafePadding(extraTop = 14.dp)
                    .padding(start = 20.dp, end = 16.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Your Library",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp
                    ),
                    color = PureSnow,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onOpenSearch,
                        shape = CircleShape,
                        color = CharcoalSlate,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .size(42.dp)
                            .tactilePressScale(0.92f)
                            .testTag("library_search_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Search, "Search", tint = PureSnow, modifier = Modifier.size(20.dp))
                        }
                    }
                    Surface(
                        onClick = onOpenCreatePlaylist,
                        shape = CircleShape,
                        color = IndigoGlowTint,
                        border = BorderStroke(1.dp, IndigoBorder),
                        modifier = Modifier
                            .size(42.dp)
                            .tactilePressScale(0.92f)
                            .testTag("library_create_playlist_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, "New Playlist", tint = VividViolet, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }

        // 2. Segmented Filter Pills (Playlists | Albums | Artists | Songs)
        item(key = "lib_filter_pills") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                items(LibraryFilterTab.entries, key = { it.name }) { tab ->
                    val selected = tab == activeTab
                    val bg by animateColorAsState(
                        targetValue = if (selected) ElectricIndigo else SoftGraphite,
                        animationSpec = tween(180),
                        label = "lib_tab_bg"
                    )
                    Surface(
                        onClick = { activeTab = tab },
                        shape = CircleShape,
                        color = bg,
                        border = BorderStroke(1.dp, if (selected) VividViolet else ObsidianBorder),
                        modifier = Modifier
                            .height(38.dp)
                            .tactilePressScale(0.95f)
                            .testTag("library_tab_${tab.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) PureSnow else CoolZinc
                            )
                        }
                    }
                }
            }
        }

        when (activeTab) {
            LibraryFilterTab.PLAYLISTS -> {
                // 3. Prominent Electric Indigo Gradient "Liked Songs" Hero Card
                item(key = "lib_liked_hero") {
                    Surface(
                        onClick = onOpenLikedSongs,
                        shape = RoundedCornerShape(22.dp),
                        color = ElectricIndigo,
                        border = BorderStroke(1.dp, VividViolet.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .tactilePressScale(0.98f)
                            .testTag("library_liked_songs_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF3F3F46),
                                            Color(0xFF27272A),
                                            Color(0xFF141418)
                                        )
                                    )
                                )
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PureSnow.copy(alpha = 0.18f),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = "Liked Songs",
                                        tint = PureSnow,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Liked Songs",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = PureSnow
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${uiState.likedTrackIds.size} songs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureSnow.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                onClick = {
                                    if (likedTracks.isNotEmpty()) {
                                        onPlayTrack(likedTracks.first(), likedTracks, "Liked Songs")
                                    } else {
                                        onOpenLikedSongs()
                                    }
                                },
                                shape = CircleShape,
                                color = PureSnow,
                                modifier = Modifier
                                    .size(42.dp)
                                    .tactilePressScale(0.90f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Play Liked Songs",
                                        tint = IndigoDeep,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Compact Quick-Access Row: Offline Downloads & Local Music
                item(key = "lib_quick_access") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LibraryCompactTile(
                            title = "Downloads",
                            subtitle = "$downloadedCount saved",
                            icon = Icons.Rounded.DownloadDone,
                            iconTint = EditorialSuccess,
                            badgeBg = EditorialSuccessTint,
                            onClick = onOpenOfflineDownloads,
                            modifier = Modifier.weight(1f),
                            testTag = "library_offline_card"
                        )
                        LibraryCompactTile(
                            title = "Local Files",
                            subtitle = "${uiState.localTracks.size} tracks",
                            icon = Icons.Outlined.Folder,
                            iconTint = VividViolet,
                            badgeBg = IndigoGlowTint,
                            onClick = onOpenLocalMusic,
                            modifier = Modifier.weight(1f),
                            testTag = "library_local_card"
                        )
                    }
                }

                // 5. Playlists Header + Import / New actions
                item(key = "lib_playlists_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Playlists",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = PureSnow
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { showImportDialog = true }) {
                                Text("Import", color = VividViolet)
                            }
                            TextButton(onClick = onOpenCreatePlaylist) {
                                Text("+ New", color = VividViolet, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (combinedPlaylists.isEmpty()) {
                    item(key = "lib_playlists_empty") {
                        Surface(
                            onClick = onOpenCreatePlaylist,
                            shape = RoundedCornerShape(18.dp),
                            color = CharcoalSlate,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = IndigoGlowTint,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, tint = VividViolet, modifier = Modifier.size(24.dp))
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Create your first playlist", style = MaterialTheme.typography.titleMedium, color = PureSnow)
                                    Text("Organize your favorite songs into custom mixes", style = MaterialTheme.typography.bodySmall, color = CoolZinc)
                                }
                                Icon(Icons.Rounded.ChevronRight, null, tint = ZincMuted)
                            }
                        }
                    }
                } else {
                    items(combinedPlaylists, key = { "lib_pl_${it.id}" }) { playlist ->
                        val previewArtUrl = playlist.artworkUri
                            ?: playlist.trackIds.firstNotNullOfOrNull { trackMap[it]?.artworkUrl }
                        LibraryPlaylistRow(
                            playlist = playlist,
                            previewArtUrl = previewArtUrl,
                            onClick = { onOpenPlaylist(playlist.id) }
                        )
                    }
                }

                // 6. Recently Played Shortcut
                if (uiState.recentlyPlayed.isNotEmpty()) {
                    item(key = "lib_recent_header") {
                        Spacer(Modifier.height(18.dp))
                        EditorialSectionHeader(
                            title = "Recently Played",
                            actionLabel = "See all",
                            onActionClick = onOpenHistory
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    items(uiState.recentlyPlayed.take(5), key = { "lib_recent_${it.id}" }) { track ->
                        TrackListItem(
                            track = track,
                            isPlayingThis = playerState.currentTrack?.id == track.id,
                            isCurrentlyPlaying = playerState.isPlaying,
                            isLiked = track.id in uiState.likedTrackIds,
                            downloadStatus = uiState.downloads[track.id]?.status ?: DownloadStatus.NOT_DOWNLOADED,
                            onClick = { onPlayTrack(track, uiState.recentlyPlayed, "Recently Played") },
                            onMoreClick = { onTrackOptions(track) }
                        )
                    }
                }
            }

            LibraryFilterTab.LOCAL_AUDIO -> {
                if (!hasAudioPermission && uiState.localTracks.isEmpty()) {
                    item(key = "lib_local_permission") {
                        LocalAudioPermissionCard(
                            onGrantPermission = {
                                audioPermissionLauncher.launch(LocalAudioScanner.requiredAudioPermission())
                            },
                            onOpenAppSettings = {
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            onOpenFullScreen = onOpenLocalMusic
                        )
                    }
                } else {
                    item(key = "lib_local_controls") {
                        val filteredLocal = remember(uiState.localTracks, localSearchQuery) {
                            if (localSearchQuery.isBlank()) uiState.localTracks
                            else uiState.localTracks.filter {
                                it.title.contains(localSearchQuery, ignoreCase = true) ||
                                    it.artistName.contains(localSearchQuery, ignoreCase = true) ||
                                    it.albumTitle.contains(localSearchQuery, ignoreCase = true)
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = localSearchQuery,
                                onValueChange = { localSearchQuery = it },
                                placeholder = { Text("Search phone audio files...", color = ZincMuted) },
                                leadingIcon = { Icon(Icons.Outlined.Search, null, tint = VividViolet, modifier = Modifier.size(20.dp)) },
                                trailingIcon = {
                                    if (localSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { localSearchQuery = "" }) {
                                            Icon(Icons.Rounded.Close, "Clear", tint = CoolZinc, modifier = Modifier.size(18.dp))
                                        }
                                    } else {
                                        IconButton(onClick = onScanLocalAudio) {
                                            Icon(Icons.Rounded.Refresh, "Rescan Phone Audio", tint = VividViolet, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricIndigo,
                                    unfocusedBorderColor = ObsidianBorder,
                                    focusedContainerColor = CharcoalSlate,
                                    unfocusedContainerColor = CharcoalSlate,
                                    focusedTextColor = PureSnow,
                                    unfocusedTextColor = PureSnow
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (filteredLocal.isNotEmpty()) {
                                            onPlayTrack(filteredLocal.first(), filteredLocal, "Local Audio")
                                        }
                                    },
                                    enabled = filteredLocal.isNotEmpty(),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = OnAccentDark),
                                    modifier = Modifier.weight(1f).height(44.dp).tactilePressScale(0.95f)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Play All", fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (filteredLocal.isNotEmpty()) {
                                            onPlayTrack(filteredLocal.random(), filteredLocal.shuffled(), "Local Audio")
                                        }
                                    },
                                    enabled = filteredLocal.isNotEmpty(),
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, IndigoBorder),
                                    modifier = Modifier.weight(1f).height(44.dp).tactilePressScale(0.95f)
                                ) {
                                    Icon(Icons.Rounded.Shuffle, null, tint = VividViolet, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Shuffle", color = VividViolet, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    if (isScanningLocalAudio && uiState.localTracks.isEmpty()) {
                        items(5) { ShimmerTrackRow() }
                    } else {
                        val filteredLocal = if (localSearchQuery.isBlank()) uiState.localTracks
                        else uiState.localTracks.filter {
                            it.title.contains(localSearchQuery, ignoreCase = true) ||
                                it.artistName.contains(localSearchQuery, ignoreCase = true) ||
                                it.albumTitle.contains(localSearchQuery, ignoreCase = true)
                        }
                        if (filteredLocal.isEmpty()) {
                            item(key = "lib_local_empty") {
                                EditorialEmptyState(
                                    icon = Icons.Rounded.AudioFile,
                                    title = if (localSearchQuery.isNotBlank()) "No matching local files" else "No phone audio found",
                                    subtitle = if (localSearchQuery.isNotBlank()) "Try a different song or artist name."
                                    else "Tap Rescan or open Local Audio to import audio files manually.",
                                    actionLabel = if (localSearchQuery.isNotBlank()) "Clear Search" else "Open Local Audio",
                                    onAction = {
                                        if (localSearchQuery.isNotBlank()) localSearchQuery = ""
                                        else onOpenLocalMusic()
                                    }
                                )
                            }
                        } else {
                            itemsIndexed(filteredLocal, key = { _, t -> "lib_local_${t.id}" }) { idx, track ->
                                StaggeredEntrance(index = idx) {
                                    TrackListItem(
                                        track = track,
                                        isPlayingThis = playerState.currentTrack?.id == track.id,
                                        isCurrentlyPlaying = playerState.isPlaying,
                                        isLiked = track.id in uiState.likedTrackIds,
                                        onClick = { onPlayTrack(track, filteredLocal, "Local Audio") },
                                        onMoreClick = { onTrackOptions(track) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LibraryFilterTab.ALBUMS -> {
                if (libraryAlbums.isEmpty()) {
                    item(key = "lib_albums_empty") {
                        EditorialEmptyState(
                            icon = Icons.Rounded.Album,
                            title = "No albums yet",
                            subtitle = "Save albums from Explore or Search to see them here."
                        )
                    }
                } else {
                    items(libraryAlbums, key = { "lib_alb_${it.id}" }) { album ->
                        Surface(
                            onClick = { onOpenAlbum(album.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = CharcoalSlate,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                                .tactilePressScale(0.98f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TrubbleArtwork(
                                    artworkRes = album.artworkRes,
                                    artworkUrl = album.artworkUrl,
                                    contentDescription = album.title,
                                    modifier = Modifier.size(54.dp),
                                    cornerRadius = 12.dp
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(album.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureSnow, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(2.dp))
                                    Text(album.artistName, style = MaterialTheme.typography.bodySmall, color = CoolZinc, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.Rounded.ChevronRight, null, tint = ZincMuted)
                            }
                        }
                    }
                }
            }

            LibraryFilterTab.ARTISTS -> {
                if (libraryArtists.isEmpty()) {
                    item(key = "lib_artists_empty") {
                        EditorialEmptyState(
                            icon = Icons.Rounded.Person,
                            title = "No artists yet",
                            subtitle = "Follow artists to quickly jump back into their music."
                        )
                    }
                } else {
                    items(libraryArtists, key = { "lib_art_${it.id}" }) { artist ->
                        Surface(
                            onClick = { onOpenArtist(artist.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = CharcoalSlate,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                                .tactilePressScale(0.98f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TrubbleArtwork(
                                    artworkRes = artist.portraitRes,
                                    artworkUrl = artist.portraitUrl,
                                    contentDescription = artist.name,
                                    modifier = Modifier.size(52.dp),
                                    cornerRadius = 26.dp,
                                    fallbackIcon = Icons.Rounded.Person
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(artist.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureSnow, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(2.dp))
                                    Text("${artist.primaryGenre} · ${artist.region}", style = MaterialTheme.typography.bodySmall, color = CoolZinc, maxLines = 1)
                                }
                                Icon(Icons.Rounded.ChevronRight, null, tint = ZincMuted)
                            }
                        }
                    }
                }
            }

            LibraryFilterTab.SONGS -> {
                if (librarySongs.isEmpty()) {
                    item(key = "lib_songs_empty") {
                        EditorialEmptyState(
                            icon = Icons.Rounded.MusicNote,
                            title = "No saved songs yet",
                            subtitle = "Like songs, import local audio, or listen to tracks to build your collection."
                        )
                    }
                } else {
                    items(librarySongs, key = { "lib_song_${it.id}" }) { track ->
                        TrackListItem(
                            track = track,
                            isPlayingThis = playerState.currentTrack?.id == track.id,
                            isCurrentlyPlaying = playerState.isPlaying,
                            isLiked = track.id in uiState.likedTrackIds,
                            downloadStatus = uiState.downloads[track.id]?.status ?: DownloadStatus.NOT_DOWNLOADED,
                            onClick = { onPlayTrack(track, librarySongs, "Your Songs") },
                            onMoreClick = { onTrackOptions(track) }
                        )
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        var title by remember { mutableStateOf("") }
        var rawText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = CharcoalSlate,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Import Playlist", style = MaterialTheme.typography.headlineSmall, color = PureSnow) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter song or artist names one per line. Trubble matches every track via YouTube Music.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolZinc
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Playlist Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricIndigo,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedTextColor = PureSnow,
                            unfocusedTextColor = PureSnow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = { rawText = it },
                        label = { Text("Songs (one per line)") },
                        placeholder = { Text("Track name or artist...", color = ZincMuted) },
                        minLines = 4,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricIndigo,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedTextColor = PureSnow,
                            unfocusedTextColor = PureSnow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportPlaylistText(title, rawText)
                        showImportDialog = false
                    },
                    enabled = rawText.isNotBlank() && !uiState.isImportingSmartPlaylist,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = OnAccentDark)
                ) {
                    if (uiState.isImportingSmartPlaylist) {
                        CircularProgressIndicator(color = OnAccentDark, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Text("Import")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancel", color = CoolZinc)
                }
            }
        )
    }
}

@Composable
private fun LibraryPlaylistRow(
    playlist: PlaylistRecord,
    previewArtUrl: String?,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = CharcoalSlate,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .tactilePressScale(0.98f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrubbleArtwork(
                artworkRes = playlist.artworkRes,
                artworkUrl = previewArtUrl,
                contentDescription = playlist.title,
                modifier = Modifier.size(54.dp),
                cornerRadius = 12.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = PureSnow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${playlist.trackIds.size} songs",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolZinc,
                    maxLines = 1
                )
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = ZincMuted, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun LibraryCompactTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color = VividViolet,
    badgeBg: Color = IndigoGlowTint,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = CharcoalSlate,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = modifier
            .tactilePressScale(0.97f)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = badgeBg,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureSnow, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CoolZinc, maxLines = 1)
            }
        }
    }
}

@Composable
private fun LocalAudioPermissionCard(
    onGrantPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenFullScreen: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = CharcoalSlate,
        border = BorderStroke(1.dp, IndigoBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("local_audio_permission_card")
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = IndigoGlowTint,
                modifier = Modifier.size(62.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = "Phone Audio",
                        tint = VividViolet,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Text(
                text = "Scan Local Phone Audio",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = PureSnow,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Allow audio permission so Trubble can automatically find and play MP3, M4A, WAV, FLAC, AAC & OGG files stored on your phone.",
                style = MaterialTheme.typography.bodySmall,
                color = CoolZinc,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onGrantPermission,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = OnAccentDark),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .tactilePressScale(0.95f)
                    .testTag("grant_audio_permission_button")
            ) {
                Text("Allow Audio Access", fontWeight = FontWeight.Bold)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onOpenAppSettings) {
                    Text("App Settings", color = CoolZinc)
                }
                if (onOpenFullScreen != null) {
                    TextButton(onClick = onOpenFullScreen) {
                        Text("Import Manually", color = VividViolet, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun LocalTracksScreen(
    uiState: TrubbleUiState,
    playerState: PlayerUiState,
    isScanningLocalAudio: Boolean = false,
    onScanLocalAudio: () -> Unit = {},
    showBackButton: Boolean = true,
    onBack: () -> Unit = {},
    onImportUris: (List<Uri>) -> Unit,
    onRemoveLocalTrack: (String) -> Unit,
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onTrackOptions: (Track) -> Unit
) {
    val context = LocalContext.current
    var hasAudioPermission by remember { mutableStateOf(LocalAudioScanner.hasAudioPermission(context)) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted || LocalAudioScanner.hasAudioPermission(context)
        if (hasAudioPermission) {
            onScanLocalAudio()
        }
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) onImportUris(uris)
    }

    LaunchedEffect(hasAudioPermission) {
        if (hasAudioPermission && uiState.localTracks.isEmpty() && !isScanningLocalAudio) {
            onScanLocalAudio()
        }
    }

    val filteredTracks = remember(uiState.localTracks, searchQuery) {
        if (searchQuery.isBlank()) uiState.localTracks
        else uiState.localTracks.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.artistName.contains(searchQuery, ignoreCase = true) ||
                it.albumTitle.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .navigationBarsPadding()
            .testTag("local_tracks_screen"),
        contentPadding = PaddingValues(bottom = 140.dp)
    ) {
        item(key = "local_header") {
            if (showBackButton) {
                EditorialTopBar(
                    title = "Local Audio",
                    subtitle = "${uiState.localTracks.size} phone audio files",
                    onBack = onBack,
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (hasAudioPermission) {
                                Surface(
                                    onClick = onScanLocalAudio,
                                    shape = CircleShape,
                                    color = CharcoalSlate,
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    modifier = Modifier
                                        .size(38.dp)
                                        .tactilePressScale(0.92f)
                                        .testTag("rescan_local_audio_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Refresh, "Rescan", tint = VividViolet, modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                            Button(
                                onClick = { audioPicker.launch(arrayOf("audio/*")) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = OnAccentDark),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("add_local_files_button")
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .trubbleTopSafePadding(extraTop = 16.dp)
                        .padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Local Audio",
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = PureSnow
                        )
                        Text(
                            text = "${uiState.localTracks.size} phone audio files",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolZinc
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (hasAudioPermission) {
                            Surface(
                                onClick = onScanLocalAudio,
                                shape = CircleShape,
                                color = CharcoalSlate,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.size(42.dp).tactilePressScale(0.92f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Refresh, "Rescan", tint = VividViolet, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                        Button(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = OnAccentDark),
                            modifier = Modifier.testTag("add_local_files_button")
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Files", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (!hasAudioPermission) {
            item(key = "local_perm_banner") {
                LocalAudioPermissionCard(
                    onGrantPermission = {
                        audioPermissionLauncher.launch(LocalAudioScanner.requiredAudioPermission())
                    },
                    onOpenAppSettings = {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )
            }
        }

        if (isScanningLocalAudio && uiState.localTracks.isEmpty()) {
            items(6) { ShimmerTrackRow() }
        } else if (uiState.localTracks.isEmpty()) {
            item(key = "local_empty") {
                EditorialEmptyState(
                    icon = Icons.Rounded.AudioFile,
                    title = "No local audio files yet",
                    subtitle = if (hasAudioPermission) {
                        "No MP3, M4A, WAV, FLAC, AAC, or OGG files (15s+) were found automatically. You can rescan or add files manually."
                    } else {
                        "Grant audio access above to scan automatically, or add audio files manually."
                    },
                    actionLabel = if (hasAudioPermission) "Rescan Device" else "Add Audio Files",
                    onAction = {
                        if (hasAudioPermission) onScanLocalAudio()
                        else audioPicker.launch(arrayOf("audio/*"))
                    }
                )
            }
        } else {
            item(key = "local_search_and_play") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search local songs, artists, albums...", color = ZincMuted) },
                        leadingIcon = { Icon(Icons.Outlined.Search, null, tint = VividViolet, modifier = Modifier.size(20.dp)) },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, "Clear", tint = CoolZinc, modifier = Modifier.size(18.dp))
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricIndigo,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedContainerColor = CharcoalSlate,
                            unfocusedContainerColor = CharcoalSlate,
                            focusedTextColor = PureSnow,
                            unfocusedTextColor = PureSnow
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("local_audio_search_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (filteredTracks.isNotEmpty()) {
                                    onPlayTrack(filteredTracks.first(), filteredTracks, "Local Audio")
                                }
                            },
                            enabled = filteredTracks.isNotEmpty(),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = OnAccentDark),
                            modifier = Modifier.weight(1f).height(46.dp).tactilePressScale(0.95f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play All", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = {
                                if (filteredTracks.isNotEmpty()) {
                                    onPlayTrack(filteredTracks.random(), filteredTracks.shuffled(), "Local Audio")
                                }
                            },
                            enabled = filteredTracks.isNotEmpty(),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, IndigoBorder),
                            modifier = Modifier.weight(1f).height(46.dp).tactilePressScale(0.95f)
                        ) {
                            Icon(Icons.Rounded.Shuffle, null, tint = VividViolet, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle", color = VividViolet, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (filteredTracks.isEmpty()) {
                item(key = "local_search_empty") {
                    EditorialEmptyState(
                        icon = Icons.Outlined.Search,
                        title = "No matching audio files",
                        subtitle = "Try searching with a different song title or artist name.",
                        actionLabel = "Clear Search",
                        onAction = { searchQuery = "" }
                    )
                }
            } else {
                itemsIndexed(filteredTracks, key = { _, t -> t.id }) { idx, track ->
                    StaggeredEntrance(index = idx) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                TrackListItem(
                                    track = track,
                                    isPlayingThis = playerState.currentTrack?.id == track.id,
                                    isCurrentlyPlaying = playerState.isPlaying,
                                    isLiked = track.id in uiState.likedTrackIds,
                                    onClick = { onPlayTrack(track, filteredTracks, "Local Audio") },
                                    onMoreClick = { onTrackOptions(track) }
                                )
                            }
                            if (!track.id.startsWith("local_ms_")) {
                                IconButton(
                                    onClick = { onRemoveLocalTrack(track.id) },
                                    modifier = Modifier.padding(end = 8.dp)
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, "Remove", tint = ZincMuted, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OfflineTabScreen(
    uiState: TrubbleUiState,
    playerState: PlayerUiState,
    showBackButton: Boolean = true,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onStartDownload: (Track) -> Unit,
    onCancelDownload: (String) -> Unit = {},
    onRetryDownload: (Track) -> Unit = {},
    onRemoveDownload: (String) -> Unit,
    onClearAllDownloads: () -> Unit,
    onTrackOptions: (Track) -> Unit
) {
    val allById = remember(uiState.tracks, uiState.localTracks) {
        (uiState.tracks + uiState.localTracks).associateBy { it.id }
    }
    fun resolveTrackFromRecord(rec: com.example.data.model.DownloadRecord): Track? {
        allById[rec.trackId]?.let { return it }
        if (rec.title.isBlank()) return null
        return Track(
            id = rec.trackId,
            providerTrackId = rec.videoId.ifBlank { rec.trackId.removePrefix("ytm_").removePrefix("yt_") },
            providerId = "ytmusic",
            title = rec.title,
            artistId = "",
            artistName = rec.artistName.ifBlank { "Unknown Artist" },
            albumId = "",
            albumTitle = rec.albumTitle,
            genre = "Offline",
            language = "",
            mood = com.example.data.model.MoodCategory.CHILL,
            durationMs = rec.durationMs,
            releaseDate = "",
            bpm = 0,
            artworkUrl = rec.artworkUrl
        )
    }
    val completedTracks = remember(uiState.downloads, allById) {
        uiState.downloads.values
            .filter {
                it.status == DownloadStatus.COMPLETED &&
                    it.localPath.isNotBlank() &&
                    java.io.File(it.localPath).exists()
            }
            .sortedByDescending { it.dateAdded }
            .mapNotNull { resolveTrackFromRecord(it) }
    }
    val activeDownloads = remember(uiState.downloads, allById) {
        uiState.downloads.values
            .filter { it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED }
            .sortedBy { if (it.status == DownloadStatus.DOWNLOADING) 0 else 1 }
            .mapNotNull { rec -> resolveTrackFromRecord(rec)?.let { it to rec } }
    }
    val failedDownloads = remember(uiState.downloads, allById) {
        uiState.downloads.values
            .filter { it.status == DownloadStatus.FAILED || it.status == DownloadStatus.PAUSED }
            .sortedByDescending { it.updatedAt }
            .mapNotNull { rec -> resolveTrackFromRecord(rec)?.let { it to rec } }
    }
    val suggested = remember(uiState.homeFeed.trendingNow, uiState.homeFeed.newReleases, uiState.downloads) {
        (uiState.homeFeed.trendingNow + uiState.homeFeed.newReleases)
            .distinctBy { it.id }
            .filter { uiState.downloads[it.id]?.status != DownloadStatus.COMPLETED }
            .take(6)
    }

    val storageLimitBytes = 500L * 1024L * 1024L
    val storageFraction = (uiState.downloadBytesUsed.toFloat() / storageLimitBytes.toFloat()).coerceIn(
        if (completedTracks.isNotEmpty()) 0.04f else 0f,
        1f
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .navigationBarsPadding()
            .testTag("offline_screen"),
        contentPadding = PaddingValues(bottom = 140.dp)
    ) {
        item(key = "offline_topbar") {
            if (showBackButton) {
                EditorialTopBar(
                    title = "Downloads",
                    subtitle = "${completedTracks.size} saved song${if (completedTracks.size == 1) "" else "s"}",
                    onBack = onBack
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .trubbleTopSafePadding(extraTop = 16.dp)
                        .padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Downloads",
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = PureSnow
                        )
                        Text(
                            text = "${completedTracks.size} saved song${if (completedTracks.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolZinc
                        )
                    }
                    if (completedTracks.isNotEmpty()) {
                        Surface(
                            onClick = onClearAllDownloads,
                            shape = CircleShape,
                            color = CharcoalSlate,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier.tactilePressScale(0.95f)
                        ) {
                            Text(
                                text = "Clear All",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = EditorialError,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        if (completedTracks.isNotEmpty()) {
            item(key = "offline_play_shuffle_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onPlayTrack(completedTracks.first(), completedTracks, "Downloads") },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = OnAccentDark),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .tactilePressScale(0.96f)
                            .testTag("downloads_play_all")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Play All", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = { onPlayTrack(completedTracks.random(), completedTracks.shuffled(), "Downloads") },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, IndigoBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .tactilePressScale(0.96f)
                            .testTag("downloads_shuffle")
                    ) {
                        Icon(Icons.Rounded.Shuffle, null, tint = VividViolet, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Shuffle", color = VividViolet, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item(key = "offline_storage_card") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CharcoalSlate,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = IndigoGlowTint,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.DownloadDone, null, tint = VividViolet, modifier = Modifier.size(22.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Offline Storage", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureSnow)
                            Text(
                                text = "${completedTracks.size} songs · ${formatBytes(uiState.downloadBytesUsed)} used",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolZinc
                            )
                        }
                        if (completedTracks.isNotEmpty() && showBackButton) {
                            TextButton(onClick = onClearAllDownloads) {
                                Text("Clear All", color = EditorialError, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { storageFraction },
                        color = ElectricIndigo,
                        trackColor = SoftGraphite,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }

        if (activeDownloads.isNotEmpty()) {
            item(key = "active_dl_header") {
                EditorialSectionHeader(title = "Downloading & Queued", modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
            }
            items(activeDownloads, key = { "dl_act_${it.first.id}" }) { (track, rec) ->
                val isQueued = rec.status == DownloadStatus.QUEUED
                val pct = (rec.progress * 100f).toInt().coerceIn(0, 100)
                val speedText = if (!isQueued && rec.speedBytesPerSec > 0L) {
                    val mbps = rec.speedBytesPerSec / (1024.0 * 1024.0)
                    if (mbps >= 0.1) String.format(java.util.Locale.US, "%.1f MB/s", mbps)
                    else String.format(java.util.Locale.US, "%d KB/s", rec.speedBytesPerSec / 1024L)
                } else ""
                val bytesLabel = when {
                    isQueued -> "Queued"
                    rec.totalBytes > 0L -> "${formatBytes(rec.bytesSize)} / ${formatBytes(rec.totalBytes)}" +
                        if (speedText.isNotBlank()) " · $speedText" else ""
                    else -> "Resolving stream..."
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CharcoalSlate,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.titleSmall, color = PureSnow, maxLines = 1)
                                Text(bytesLabel, style = MaterialTheme.typography.bodySmall, color = CoolZinc, maxLines = 1)
                            }
                            Text(
                                text = if (isQueued) "Queued" else "$pct%",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isQueued) CoolZinc else VividViolet
                            )
                            IconButton(
                                onClick = { onCancelDownload(track.id) },
                                modifier = Modifier.testTag("download_cancel_${track.id}")
                            ) {
                                Icon(Icons.Rounded.Close, "Cancel download", tint = CoolZinc, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { if (isQueued) 0f else rec.progress.coerceIn(0f, 1f) },
                            color = ElectricIndigo,
                            trackColor = SoftGraphite,
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                        )
                    }
                }
            }
        }

        if (failedDownloads.isNotEmpty()) {
            item(key = "failed_dl_header") {
                EditorialSectionHeader(title = "Needs Attention", modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
            }
            items(failedDownloads, key = { "dl_fail_${it.first.id}" }) { (track, rec) ->
                val isPaused = rec.status == DownloadStatus.PAUSED
                val msg = if (isPaused) {
                    rec.errorMessage?.takeIf { it.isNotBlank() } ?: "Paused · Tap Retry to resume"
                } else {
                    "Failed: ${rec.errorMessage?.takeIf { it.isNotBlank() } ?: "Unknown error"}"
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CharcoalSlate,
                    border = BorderStroke(1.dp, if (isPaused) ObsidianBorder else EditorialError.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.titleSmall, color = PureSnow, maxLines = 1)
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isPaused) CoolZinc else EditorialError,
                                maxLines = 2
                            )
                        }
                        TextButton(
                            onClick = { onRetryDownload(track) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("download_retry_${track.id}")
                        ) {
                            Text("Retry", color = VividViolet, fontWeight = FontWeight.Bold)
                        }
                        IconButton(
                            onClick = { onRemoveDownload(track.id) },
                            modifier = Modifier.testTag("download_dismiss_${track.id}")
                        ) {
                            Icon(Icons.Rounded.Close, "Remove failed download", tint = ZincMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        if (completedTracks.isEmpty()) {
            item(key = "offline_empty") {
                DownloadsEmptyState()
            }
        } else {
            item(key = "saved_songs_header") {
                EditorialSectionHeader(title = "Saved Songs", modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
            }
            itemsIndexed(completedTracks, key = { _, t -> "dl_done_${t.id}" }) { idx, track ->
                StaggeredEntrance(index = idx) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.weight(1f)) {
                            TrackListItem(
                                track = track,
                                isPlayingThis = playerState.currentTrack?.id == track.id,
                                isCurrentlyPlaying = playerState.isPlaying,
                                isLiked = track.id in uiState.likedTrackIds,
                                downloadStatus = DownloadStatus.COMPLETED,
                                onClick = { onPlayTrack(track, completedTracks, "Downloads") },
                                onMoreClick = { onTrackOptions(track) }
                            )
                        }
                        IconButton(onClick = { onRemoveDownload(track.id) }, modifier = Modifier.padding(end = 8.dp)) {
                            Icon(Icons.Rounded.Close, "Remove download", tint = ZincMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        if (suggested.isNotEmpty()) {
            item(key = "dl_suggest_header") {
                EditorialSectionHeader(title = "Suggested to Save", modifier = Modifier.padding(top = 18.dp, bottom = 6.dp))
            }
            itemsIndexed(suggested, key = { _, t -> "dl_sug_${t.id}" }) { idx, track ->
                StaggeredEntrance(index = idx) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CharcoalSlate,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .tactilePressScale(0.98f)
                            .clickable { onPlayTrack(track, suggested, "Suggested Downloads") }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrubbleArtwork(
                                artworkRes = track.artworkRes,
                                artworkUrl = track.artworkUrl,
                                contentDescription = track.title,
                                modifier = Modifier.size(46.dp),
                                cornerRadius = 11.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.titleSmall, color = PureSnow, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.artistName, style = MaterialTheme.typography.bodySmall, color = CoolZinc, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Surface(
                                onClick = { onStartDownload(track) },
                                shape = CircleShape,
                                color = IndigoGlowTint,
                                modifier = Modifier.size(38.dp).tactilePressScale(0.90f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Download, "Download", tint = VividViolet, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadsEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = IndigoGlowTint,
            border = BorderStroke(1.dp, IndigoBorder),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = null,
                    tint = VividViolet,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Your offline library is empty",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = PureSnow
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Tap the download icon on any song to listen anytime without internet.",
            style = MaterialTheme.typography.bodyMedium,
            color = CoolZinc,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun LikedSongsScreen(
    uiState: TrubbleUiState,
    playerState: PlayerUiState,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onPlayAll: (List<Track>, Boolean) -> Unit,
    onTrackOptions: (Track) -> Unit
) {
    val likedTracks = remember(uiState.tracks, uiState.localTracks, uiState.likedTrackIds) {
        (uiState.tracks + uiState.localTracks).filter { it.id in uiState.likedTrackIds }.distinctBy { it.id }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .navigationBarsPadding()
            .testTag("liked_songs_screen"),
        contentPadding = PaddingValues(bottom = 140.dp)
    ) {
        item(key = "liked_top") {
            EditorialTopBar(
                title = "Liked Songs",
                subtitle = "${likedTracks.size} favorite songs",
                onBack = onBack
            )
        }
        if (likedTracks.isEmpty()) {
            item(key = "liked_empty") {
                EditorialEmptyState(
                    icon = Icons.Rounded.Favorite,
                    title = "No liked songs yet",
                    subtitle = "Tap the heart icon on any song to save it to your collection."
                )
            }
        } else {
            item(key = "liked_actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onPlayAll(likedTracks, false) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = OnAccentDark),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Play All", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = { onPlayAll(likedTracks, true) },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, IndigoBorder),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Shuffle, null, tint = VividViolet, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Shuffle", color = VividViolet, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            items(likedTracks, key = { it.id }) { track ->
                TrackListItem(
                    track = track,
                    isPlayingThis = playerState.currentTrack?.id == track.id,
                    isCurrentlyPlaying = playerState.isPlaying,
                    isLiked = true,
                    downloadStatus = uiState.downloads[track.id]?.status ?: DownloadStatus.NOT_DOWNLOADED,
                    onClick = { onPlayTrack(track, likedTracks, "Liked Songs") },
                    onMoreClick = { onTrackOptions(track) }
                )
            }
        }
    }
}

@Composable
fun ListeningHistoryScreen(
    uiState: TrubbleUiState,
    playerState: PlayerUiState,
    onBack: () -> Unit,
    onClearHistory: () -> Unit,
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onTrackOptions: (Track) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .navigationBarsPadding()
            .testTag("history_screen"),
        contentPadding = PaddingValues(bottom = 140.dp)
    ) {
        item(key = "hist_top") {
            EditorialTopBar(
                title = "Listening History",
                subtitle = "${uiState.recentlyPlayed.size} recently played",
                onBack = onBack,
                trailing = {
                    if (uiState.recentlyPlayed.isNotEmpty()) {
                        TextButton(onClick = onClearHistory) {
                            Text("Clear", color = EditorialError)
                        }
                    }
                }
            )
        }
        if (uiState.recentlyPlayed.isEmpty()) {
            item(key = "hist_empty") {
                EditorialEmptyState(
                    icon = Icons.Outlined.History,
                    title = "No listening history yet",
                    subtitle = "Songs you play will appear here automatically."
                )
            }
        } else {
            items(uiState.recentlyPlayed, key = { "hist_${it.id}" }) { track ->
                TrackListItem(
                    track = track,
                    isPlayingThis = playerState.currentTrack?.id == track.id,
                    isCurrentlyPlaying = playerState.isPlaying,
                    isLiked = track.id in uiState.likedTrackIds,
                    downloadStatus = uiState.downloads[track.id]?.status ?: DownloadStatus.NOT_DOWNLOADED,
                    onClick = { onPlayTrack(track, uiState.recentlyPlayed, "Listening History") },
                    onMoreClick = { onTrackOptions(track) }
                )
            }
        }
    }
}

@Composable
fun MoodPlaylistsScreen(
    mood: MoodCategory,
    uiState: TrubbleUiState,
    playerState: PlayerUiState,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onTrackOptions: (Track) -> Unit
) {
    val moodTracks = remember(uiState.tracks, mood) {
        val exact = uiState.tracks.filter { it.mood == mood }
        exact.ifEmpty { uiState.tracks.take(15) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 140.dp)
    ) {
        item(key = "mood_top") {
            EditorialTopBar(title = mood.displayName, subtitle = mood.subtitle, onBack = onBack)
        }
        items(moodTracks, key = { it.id }) { track ->
            TrackListItem(
                track = track,
                isPlayingThis = playerState.currentTrack?.id == track.id,
                isCurrentlyPlaying = playerState.isPlaying,
                isLiked = track.id in uiState.likedTrackIds,
                downloadStatus = uiState.downloads[track.id]?.status ?: DownloadStatus.NOT_DOWNLOADED,
                onClick = { onPlayTrack(track, moodTracks, mood.displayName) },
                onMoreClick = { onTrackOptions(track) }
            )
        }
    }
}
