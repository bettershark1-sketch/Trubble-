package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.DownloadStatus
import com.example.data.model.PlayerUiState
import com.example.data.model.Track
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.TrackListItem
import com.example.ui.components.TrubbleArtwork
import com.example.ui.theme.CloudBlue
import com.example.ui.theme.CloudBlueBorder
import com.example.ui.theme.CloudBlueDeep
import com.example.ui.theme.CloudBlueTint
import com.example.ui.theme.CloudHairline
import com.example.ui.theme.CloudShadowInk
import com.example.ui.theme.CloudSurfaceCool
import com.example.ui.theme.CloudWhiteBg
import com.example.ui.theme.EditorialError
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.PureSnow
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SlateCoolGrey
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted
import com.example.viewmodel.TrubbleUiState

@Composable
fun AlbumDetailScreen(
    albumId: String,
    uiState: TrubbleUiState,
    playerState: PlayerUiState,
    onBack: () -> Unit,
    onToggleSaveAlbum: (String) -> Unit,
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onPlayAll: (List<Track>, Boolean, String) -> Unit,
    onDownloadAll: (List<Track>, String) -> Unit = { _, _ -> },
    onTrackOptions: (Track) -> Unit
) {
    val album = uiState.albums.firstOrNull { it.id == albumId }
    val tracks = remember(uiState.tracks, albumId, album) {
        val exact = uiState.tracks.filter { it.albumId == albumId }
        if (exact.isNotEmpty()) exact
        else if (album != null) uiState.tracks.filter { it.artistName.equals(album.artistName, true) }
        else emptyList()
    }
    val isSaved = albumId in uiState.savedAlbumIds

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CloudWhiteBg)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 140.dp)
    ) {
        item(key = "alb_top") {
            EditorialTopBar(title = "Album", onBack = onBack)
        }
        if (album == null) {
            item(key = "alb_missing") {
                EditorialEmptyState(Icons.Rounded.Album, "Album unavailable", "Return to Discover to browse more albums.")
            }
        } else {
            item(key = "alb_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(204.dp)
                            .shadow(
                                elevation = 18.dp,
                                shape = RoundedCornerShape(26.dp),
                                ambientColor = CloudShadowInk.copy(alpha = 0.10f),
                                spotColor = CloudBlue.copy(alpha = 0.16f)
                            )
                    ) {
                        TrubbleArtwork(
                            artworkRes = album.artworkRes,
                            artworkUrl = album.artworkUrl,
                            contentDescription = album.title,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 26.dp
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = album.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = SlateInk,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${album.artistName} · ${album.releaseDate}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateCoolGrey
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { if (tracks.isNotEmpty()) onPlayAll(tracks, false, album.title) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = CloudBlue, contentColor = OnAccentDark),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { onToggleSaveAlbum(album.id) },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CloudBlueBorder),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            if (isSaved) {
                                Icon(Icons.Rounded.Check, null, tint = CloudBlueDeep, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(if (isSaved) "Saved" else "Save", color = CloudBlueDeep, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (tracks.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onDownloadAll(tracks, album.title) },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CloudBlueBorder),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("album_download_all_btn")
                        ) {
                            Icon(Icons.Outlined.Download, null, tint = CloudBlueDeep, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download All (${tracks.size})", color = CloudBlueDeep, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            itemsIndexed(tracks, key = { _, t -> "alb_tr_${t.id}" }) { idx, track ->
                TrackListItem(
                    track = track,
                    isPlayingThis = playerState.currentTrack?.id == track.id,
                    isCurrentlyPlaying = playerState.isPlaying,
                    isLiked = track.id in uiState.likedTrackIds,
                    downloadStatus = uiState.downloads[track.id]?.status ?: DownloadStatus.NOT_DOWNLOADED,
                    indexNumber = idx + 1,
                    onClick = { onPlayTrack(track, tracks, album.title) },
                    onMoreClick = { onTrackOptions(track) }
                )
            }
        }
    }
}

@Composable
fun ArtistDetailScreen(
    artistId: String,
    uiState: TrubbleUiState,
    playerState: PlayerUiState,
    onBack: () -> Unit,
    onToggleFollow: (String) -> Unit,
    onLoadArtistTracks: (String) -> Unit = {},
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onPlayAll: (List<Track>, Boolean, String) -> Unit,
    onTrackOptions: (Track) -> Unit
) {
    androidx.compose.runtime.LaunchedEffect(artistId) {
        onLoadArtistTracks(artistId)
    }
    val artist = uiState.artists.firstOrNull { it.id == artistId }
    val tracks = remember(uiState.tracks, artistId, artist) {
        val byId = uiState.tracks.filter { it.artistId == artistId }
        val byName = if (artist != null) {
            uiState.tracks.filter { it.artistName.contains(artist.name, ignoreCase = true) }
        } else emptyList()
        (byId + byName).distinctBy { it.id }
    }
    val isFollowing = artistId in uiState.followedArtistIds

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CloudWhiteBg)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 140.dp)
    ) {
        item(key = "art_top") {
            EditorialTopBar(title = "Artist", onBack = onBack)
        }
        if (artist == null) {
            item(key = "art_missing") {
                EditorialEmptyState(Icons.Rounded.Person, "Artist unavailable", "Search for this artist to view their songs.")
            }
        } else {
            item(key = "art_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .shadow(16.dp, CircleShape, ambientColor = CloudShadowInk.copy(alpha = 0.10f))
                    ) {
                        TrubbleArtwork(
                            artworkRes = artist.portraitRes,
                            artworkUrl = artist.portraitUrl,
                            contentDescription = artist.name,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 82.dp,
                            fallbackIcon = Icons.Rounded.Person
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(artist.name, style = MaterialTheme.typography.headlineMedium, color = SlateInk, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(4.dp))
                    Text("${artist.primaryGenre} · ${artist.region}", style = MaterialTheme.typography.bodyMedium, color = SlateCoolGrey)
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { if (tracks.isNotEmpty()) onPlayAll(tracks, false, artist.name) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = CloudBlue, contentColor = OnAccentDark),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { onToggleFollow(artist.id) },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CloudBlueBorder),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Text(if (isFollowing) "Following" else "Follow", color = CloudBlueDeep, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            itemsIndexed(tracks, key = { _, t -> "art_tr_${t.id}" }) { idx, track ->
                TrackListItem(
                    track = track,
                    isPlayingThis = playerState.currentTrack?.id == track.id,
                    isCurrentlyPlaying = playerState.isPlaying,
                    isLiked = track.id in uiState.likedTrackIds,
                    downloadStatus = uiState.downloads[track.id]?.status ?: DownloadStatus.NOT_DOWNLOADED,
                    indexNumber = idx + 1,
                    onClick = { onPlayTrack(track, tracks, artist.name) },
                    onMoreClick = { onTrackOptions(track) }
                )
            }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    uiState: TrubbleUiState,
    playerState: PlayerUiState,
    onBack: () -> Unit,
    onEditPlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRemoveTrack: (String, String) -> Unit,
    onReorderTrack: (String, Int, Int) -> Unit,
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onPlayAll: (List<Track>, Boolean, String) -> Unit,
    onDownloadAll: (List<Track>, String) -> Unit = { _, _ -> },
    onTrackOptions: (Track) -> Unit
) {
    val playlist = (uiState.userPlaylists + uiState.editorialPlaylists).firstOrNull { it.id == playlistId }
    val trackMap = remember(uiState.tracks, uiState.localTracks) {
        (uiState.tracks + uiState.localTracks).associateBy { it.id }
    }
    val tracks = remember(playlist, trackMap) {
        playlist?.trackIds?.mapNotNull { trackMap[it] }.orEmpty()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CloudWhiteBg)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 140.dp)
    ) {
        item(key = "pl_top") {
            EditorialTopBar(
                title = "Playlist",
                onBack = onBack,
                trailing = {
                    if (playlist != null && !playlist.isEditorial) {
                        Row {
                            IconButton(onClick = { onEditPlaylist(playlist.id) }) {
                                Icon(Icons.Outlined.Edit, "Edit", tint = SlateInk)
                            }
                            IconButton(onClick = { onDeletePlaylist(playlist.id); onBack() }) {
                                Icon(Icons.Outlined.DeleteOutline, "Delete", tint = EditorialError)
                            }
                        }
                    }
                }
            )
        }
        if (playlist == null) {
            item(key = "pl_missing") {
                EditorialEmptyState(Icons.Rounded.MusicNote, "Playlist not found", "This playlist may have been removed.")
            }
        } else {
            item(key = "pl_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(196.dp)
                            .shadow(16.dp, RoundedCornerShape(26.dp), ambientColor = CloudShadowInk.copy(alpha = 0.10f))
                    ) {
                        TrubbleArtwork(
                            artworkRes = playlist.artworkRes,
                            artworkUrl = playlist.artworkUri ?: tracks.firstOrNull()?.artworkUrl,
                            contentDescription = playlist.title,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 26.dp
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(playlist.title, style = MaterialTheme.typography.headlineMedium, color = SlateInk, textAlign = TextAlign.Center)
                    if (playlist.description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(playlist.description, style = MaterialTheme.typography.bodyMedium, color = SlateCoolGrey, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { if (tracks.isNotEmpty()) onPlayAll(tracks, false, playlist.title) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = CloudBlue, contentColor = OnAccentDark),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { if (tracks.isNotEmpty()) onPlayAll(tracks, true, playlist.title) },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CloudBlueBorder),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Icon(Icons.Rounded.Shuffle, null, tint = CloudBlueDeep, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle", color = CloudBlueDeep, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (tracks.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onDownloadAll(tracks, playlist.title) },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CloudBlueBorder),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("playlist_download_all_btn")
                        ) {
                            Icon(Icons.Outlined.Download, null, tint = CloudBlueDeep, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download All (${tracks.size})", color = CloudBlueDeep, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            if (tracks.isEmpty()) {
                item(key = "pl_empty_songs") {
                    EditorialEmptyState(Icons.Rounded.MusicNote, "No songs yet", "Use the 3-dot menu on any song to add it here.")
                }
            } else {
                itemsIndexed(tracks, key = { idx, t -> "pl_${idx}_${t.id}" }) { idx, track ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.weight(1f)) {
                            TrackListItem(
                                track = track,
                                isPlayingThis = playerState.currentTrack?.id == track.id,
                                isCurrentlyPlaying = playerState.isPlaying,
                                isLiked = track.id in uiState.likedTrackIds,
                                downloadStatus = uiState.downloads[track.id]?.status ?: DownloadStatus.NOT_DOWNLOADED,
                                indexNumber = idx + 1,
                                onClick = { onPlayTrack(track, tracks, playlist.title) },
                                onMoreClick = { onTrackOptions(track) }
                            )
                        }
                        if (!playlist.isEditorial) {
                            if (idx > 0) {
                                IconButton(onClick = { onReorderTrack(playlist.id, idx, idx - 1) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.ArrowUpward, "Move up", tint = SlateMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (idx < tracks.lastIndex) {
                                IconButton(onClick = { onReorderTrack(playlist.id, idx, idx + 1) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.ArrowDownward, "Move down", tint = SlateMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                            IconButton(onClick = { onRemoveTrack(playlist.id, track.id) }, modifier = Modifier.padding(end = 4.dp).size(32.dp)) {
                                Icon(Icons.Rounded.Close, "Remove", tint = SlateMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateEditPlaylistScreen(
    existingPlaylistId: String?,
    uiState: TrubbleUiState,
    onBack: () -> Unit,
    onSave: (String, String, Boolean) -> Unit
) {
    val existing = existingPlaylistId?.let { id -> uiState.userPlaylists.firstOrNull { it.id == id } }
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var isPublic by remember(existing) { mutableStateOf(existing?.isPublic ?: true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CloudWhiteBg)
            .navigationBarsPadding()
            .testTag("create_edit_playlist_screen")
    ) {
        EditorialTopBar(
            title = if (existing == null) "New Playlist" else "Edit Playlist",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhiteSurface,
                border = BorderStroke(1.dp, CloudHairline),
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Playlist Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CloudBlue,
                            unfocusedBorderColor = CloudSurfaceCool,
                            focusedTextColor = SlateInk,
                            unfocusedTextColor = SlateInk
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("playlist_title_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description (optional)") },
                        minLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CloudBlue,
                            unfocusedBorderColor = CloudSurfaceCool,
                            focusedTextColor = SlateInk,
                            unfocusedTextColor = SlateInk
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Shareable Playlist", style = MaterialTheme.typography.titleSmall, color = SlateInk)
                            Text("Include in exports and recommendations", style = MaterialTheme.typography.bodySmall, color = SlateCoolGrey)
                        }
                        Switch(
                            checked = isPublic,
                            onCheckedChange = { isPublic = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureSnow,
                                checkedTrackColor = CloudBlue,
                                uncheckedThumbColor = PureSnow,
                                uncheckedTrackColor = CloudSurfaceCool
                            )
                        )
                    }
                }
            }

            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(title.trim(), description.trim(), isPublic)
                        onBack()
                    }
                },
                enabled = title.isNotBlank(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = CloudBlue, contentColor = OnAccentDark),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_playlist_button")
            ) {
                Text(if (existing == null) "Create Playlist" else "Save Changes", fontWeight = FontWeight.Bold)
            }
        }
    }
}
