package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AlbumRecord
import com.example.data.model.ArtistProfile
import com.example.data.model.PlayerUiState
import com.example.data.model.PlaylistRecord
import com.example.data.model.Track
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.LiquidGlassCircleButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ShimmerTrackRow
import com.example.ui.components.TrackListItem
import com.example.ui.components.TrubbleArtwork
import com.example.ui.components.tactilePressScale
import com.example.ui.components.trubbleTopSafePadding
import com.example.ui.theme.CharcoalSlate
import com.example.ui.theme.CoolZinc
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.IndigoBorder
import com.example.ui.theme.IndigoGlowTint
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.PureSnow
import com.example.ui.theme.SoftGraphite
import com.example.ui.theme.VividViolet
import com.example.viewmodel.SearchUiState
import com.example.viewmodel.TrubbleUiState

private data class MusicBrowseCategory(
    val title: String,
    val query: String,
    val startColor: Color,
    val endColor: Color,
    val artworkRes: Int
)

private val musicBrowseCategories = listOf(
    MusicBrowseCategory(
        title = "Electronic",
        query = "Electronic",
        startColor = Color(0xFF3F3F46),
        endColor = Color(0xFF18181B),
        artworkRes = R.drawable.img_trubble_editorial_vinyl
    ),
    MusicBrowseCategory(
        title = "Hip-Hop/Rap",
        query = "Hip-Hop",
        startColor = Color(0xFF52525B),
        endColor = Color(0xFF18181B),
        artworkRes = R.drawable.img_trubble_artist_producer
    ),
    MusicBrowseCategory(
        title = "Pop",
        query = "Pop",
        startColor = Color(0xFF334155),
        endColor = Color(0xFF0F172A),
        artworkRes = R.drawable.img_trubble_ambient_architecture
    ),
    MusicBrowseCategory(
        title = "Lo-Fi",
        query = "Lo-Fi",
        startColor = Color(0xFF27272A),
        endColor = Color(0xFF09090B),
        artworkRes = R.drawable.img_trubble_studio_acoustic
    ),
    MusicBrowseCategory(
        title = "R&B/Soul",
        query = "R&B Soul",
        startColor = Color(0xFF475569),
        endColor = Color(0xFF18181B),
        artworkRes = R.drawable.img_trubble_artist_producer
    ),
    MusicBrowseCategory(
        title = "House",
        query = "House",
        startColor = Color(0xFF374151),
        endColor = Color(0xFF111827),
        artworkRes = R.drawable.img_trubble_studio_acoustic
    ),
    MusicBrowseCategory(
        title = "Indie",
        query = "Indie",
        startColor = Color(0xFF3F3F46),
        endColor = Color(0xFF09090B),
        artworkRes = R.drawable.img_trubble_artist_portrait
    ),
    MusicBrowseCategory(
        title = "Ambient",
        query = "Ambient",
        startColor = Color(0xFF1E293B),
        endColor = Color(0xFF09090B),
        artworkRes = R.drawable.img_trubble_editorial_vinyl
    )
)

/**
 * YouTube Music InnerTube Search Screen in Obsidian Black & Sleek Titanium Grey:
 * - Sticky Liquid Glass search bar (`350ms` debounce in ViewModel)
 * - Empty state: "Browse All" 2-column dark gradient genre & mood cards with tilted corner cover art
 * - Typing state: Filter pills (All, Songs, Artists, Albums, Playlists), clean flat "Top result" & "Songs" rows
 */
@Composable
fun SearchScreen(
    query: String,
    searchState: SearchUiState,
    uiState: TrubbleUiState,
    playerState: PlayerUiState,
    onQueryChange: (String) -> Unit,
    onCommitQuery: (String) -> Unit,
    onRetrySearch: () -> Unit,
    onLoadMoreResults: () -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onTrackOptions: (Track) -> Unit,
    onVoiceUnavailable: () -> Unit,
    onOpenEqualizer: () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current
    var selectedFilter by rememberSaveable { mutableStateOf("All") }
    val filterPills = remember { listOf("All", "Songs", "Artists", "Albums", "Playlists") }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                onQueryChange(spoken)
                onCommitQuery(spoken)
            }
        }
    }

    val trimmedQuery = query.trim()

    // Matching playlists (local user + editorial) for the "Playlists" filter
    val matchingPlaylists = remember(trimmedQuery, uiState.userPlaylists, uiState.editorialPlaylists) {
        if (trimmedQuery.length < 2) emptyList()
        else (uiState.userPlaylists + uiState.editorialPlaylists).filter { pl ->
            pl.title.contains(trimmedQuery, ignoreCase = true) ||
                pl.description.contains(trimmedQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .trubbleTopSafePadding(extraTop = 10.dp)
            .testTag("search_screen")
    ) {
        // Sticky Header + Rounded Search Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianBg)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Search",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp
                    ),
                    color = PureSnow
                )
                LiquidGlassCircleButton(
                    icon = Icons.Rounded.GraphicEq,
                    contentDescription = "Sound Equalizer",
                    onClick = onOpenEqualizer,
                    size = 42.dp,
                    iconSize = 20.dp,
                    iconTint = VividViolet,
                    testTag = "search_eq_button"
                )
            }

            // Liquid Glass Sticky Pill Search Input
            LiquidGlassSurface(
                shape = RoundedCornerShape(18.dp),
                darkGlassColor = Color(0xCC141418),
                accentGlow = query.isNotEmpty(),
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = "What do you want to listen to?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoolZinc,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = PureSnow
                        )
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        onQueryChange("")
                                        selectedFilter = "All"
                                    },
                                    modifier = Modifier.testTag("search_clear_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        tint = CoolZinc
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(
                                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                            )
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a song or artist")
                                        }
                                        runCatching { voiceLauncher.launch(intent) }
                                            .onFailure { onVoiceUnavailable() }
                                    },
                                    modifier = Modifier.testTag("search_voice_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Voice search",
                                        tint = VividViolet
                                    )
                                }
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            focusManager.clearFocus()
                            if (trimmedQuery.isNotBlank()) onCommitQuery(trimmedQuery)
                        }
                    ),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = PureSnow,
                        unfocusedTextColor = PureSnow,
                        cursorColor = ElectricIndigo
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input_field")
                )
            }

            // Filter Pills when typing
            if (trimmedQuery.length >= 2) {
                LazyRow(
                    contentPadding = PaddingValues(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filterPills, key = { it }) { pill ->
                        val active = pill == selectedFilter
                        Surface(
                            onClick = { selectedFilter = pill },
                            shape = CircleShape,
                            color = if (active) ElectricIndigo else SoftGraphite,
                            border = BorderStroke(
                                1.dp,
                                if (active) VividViolet.copy(alpha = 0.65f) else ObsidianBorder
                            ),
                            modifier = Modifier
                                .height(34.dp)
                                .tactilePressScale(0.94f)
                                .testTag("search_filter_${pill.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 15.dp)
                            ) {
                                Text(
                                    text = pill,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) OnAccentDark else PureSnow.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(10.dp))
            }
        }

        // Scrollable Body
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 176.dp)
        ) {
            if (trimmedQuery.length < 2) {
                // Recent Searches Chips (if any)
                if (uiState.searchHistory.isNotEmpty()) {
                    item(key = "recent_searches") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Recent searches",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = PureSnow
                            )
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = VividViolet,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onClearHistory)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(uiState.searchHistory.take(8), key = { it }) { item ->
                                Surface(
                                    onClick = {
                                        onQueryChange(item)
                                        onCommitQuery(item)
                                    },
                                    shape = CircleShape,
                                    color = CharcoalSlate,
                                    border = BorderStroke(1.dp, ObsidianBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = null,
                                            tint = CoolZinc,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = item,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = PureSnow
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove $item",
                                            tint = CoolZinc,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { onRemoveHistory(item) }
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }

                // "Browse All" 2-Column Grid with Tilted Corner Cover Art
                item(key = "browse_all_title") {
                    Text(
                        text = "Browse All",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = PureSnow,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }

                val categoryRows = musicBrowseCategories.chunked(2)
                items(categoryRows.size, key = { "browse_row_$it" }) { rowIdx ->
                    val pair = categoryRows[rowIdx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { cat ->
                            MusicBrowseCategoryCard(
                                category = cat,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onQueryChange(cat.title)
                                    onCommitQuery(cat.query)
                                }
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                // Active Search Results
                if (searchState.isSearching && searchState.songs.isEmpty()) {
                    item(key = "search_shimmer") {
                        Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                            repeat(7) { ShimmerTrackRow() }
                        }
                    }
                } else if (searchState.songs.isEmpty() && searchState.artists.isEmpty() && searchState.albums.isEmpty()) {
                    item(key = "search_empty") {
                        EditorialEmptyState(
                            icon = Icons.Rounded.Search,
                            title = "No results found",
                            subtitle = searchState.errorMessage ?: "Try searching for another song, artist, or mood.",
                            actionLabel = "Retry Search",
                            onAction = onRetrySearch
                        )
                    }
                } else {
                    // Clean "Top result" Flat Row (on All tab)
                    val topTrack = searchState.songs.firstOrNull()
                    if (selectedFilter == "All" && topTrack != null) {
                        item(key = "top_result_section") {
                            Text(
                                text = "Top result",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp
                                ),
                                color = PureSnow,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp)
                            )
                            TrackListItem(
                                track = topTrack,
                                isPlayingThis = playerState.currentTrack?.id == topTrack.id,
                                isCurrentlyPlaying = playerState.isPlaying,
                                isLiked = uiState.likedTrackIds.contains(topTrack.id),
                                onClick = {
                                    onCommitQuery(trimmedQuery)
                                    onPlayTrack(topTrack, listOf(topTrack), "Search · $trimmedQuery")
                                },
                                onMoreClick = { onTrackOptions(topTrack) },
                                modifier = Modifier.testTag("search_top_result")
                            )
                            Spacer(Modifier.height(14.dp))
                        }
                    }

                    // Songs Section
                    if (selectedFilter == "All" || selectedFilter == "Songs") {
                        val songsToShow = if (selectedFilter == "All") {
                            searchState.songs.drop(1)
                        } else {
                            searchState.songs
                        }
                        if (songsToShow.isNotEmpty()) {
                            item(key = "songs_header") {
                                Text(
                                    text = "Songs",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.3).sp
                                    ),
                                    color = PureSnow,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 6.dp)
                                )
                            }
                            items(songsToShow, key = { "sr_song_${it.id}" }) { track ->
                                TrackListItem(
                                    track = track,
                                    isPlayingThis = playerState.currentTrack?.id == track.id,
                                    isCurrentlyPlaying = playerState.isPlaying,
                                    isLiked = uiState.likedTrackIds.contains(track.id),
                                    onClick = {
                                        onCommitQuery(trimmedQuery)
                                        onPlayTrack(track, listOf(track), "Search · $trimmedQuery")
                                    },
                                    onMoreClick = { onTrackOptions(track) }
                                )
                            }
                        }
                    }

                    // Artists Section
                    if ((selectedFilter == "All" || selectedFilter == "Artists") && searchState.artists.isNotEmpty()) {
                        item(key = "artists_header") {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Artists",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = PureSnow,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                        items(searchState.artists.take(if (selectedFilter == "All") 4 else 15), key = { "sr_art_${it.id}" }) { artist ->
                            ArtistSearchRow(
                                artist = artist,
                                onClick = { onOpenArtist(artist.id) }
                            )
                        }
                    }

                    // Albums Section
                    if ((selectedFilter == "All" || selectedFilter == "Albums") && searchState.albums.isNotEmpty()) {
                        item(key = "albums_header") {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Albums",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = PureSnow,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                        items(searchState.albums.take(if (selectedFilter == "All") 4 else 15), key = { "sr_alb_${it.id}" }) { album ->
                            AlbumSearchRow(
                                album = album,
                                onClick = { onOpenAlbum(album.id) }
                            )
                        }
                    }

                    // Playlists Section
                    if ((selectedFilter == "All" || selectedFilter == "Playlists") && matchingPlaylists.isNotEmpty()) {
                        item(key = "playlists_header") {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Playlists",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = PureSnow,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                        items(matchingPlaylists, key = { "sr_pl_${it.id}" }) { pl ->
                            PlaylistSearchRow(
                                playlist = pl,
                                onClick = { onOpenPlaylist(pl.id) }
                            )
                        }
                    } else if (selectedFilter == "Playlists" && matchingPlaylists.isEmpty()) {
                        item(key = "playlists_empty") {
                            EditorialEmptyState(
                                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                title = "No matching playlists",
                                subtitle = "Switch to Songs or Artists to stream \"$trimmedQuery\" right away."
                            )
                        }
                    }

                    // Pagination Load More
                    if (searchState.hasMore && (selectedFilter == "All" || selectedFilter == "Songs")) {
                        item(key = "search_load_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (searchState.isLoadingMore) {
                                    CircularProgressIndicator(
                                        color = ElectricIndigo,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(28.dp)
                                    )
                                } else {
                                    Button(
                                        onClick = onLoadMoreResults,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SoftGraphite,
                                            contentColor = PureSnow
                                        ),
                                        border = BorderStroke(1.dp, IndigoBorder)
                                    ) {
                                        Text("Load more songs", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * "Browse All" Dark Gradient Category Card with Tilted (22°) Corner Cover Art.
 */
@Composable
private fun MusicBrowseCategoryCard(
    category: MusicBrowseCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, IndigoBorder.copy(alpha = 0.55f)),
        modifier = modifier
            .height(98.dp)
            .tactilePressScale(0.96f)
            .testTag("browse_cat_${category.title.lowercase()}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(category.startColor, category.endColor)))
        ) {
            Text(
                text = category.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp
                ),
                color = PureSnow,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 13.dp, top = 12.dp, end = 64.dp)
            )

            // Tilted corner artwork clipped inside card bounds
            Surface(
                shape = RoundedCornerShape(8.dp),
                shadowElevation = 8.dp,
                color = CharcoalSlate,
                modifier = Modifier
                    .size(66.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 12.dp, y = 8.dp)
                    .rotate(22f)
            ) {
                TrubbleArtwork(
                    artworkRes = category.artworkRes,
                    artworkUrl = null,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 8.dp
                )
            }
        }
    }
}

@Composable
private fun ArtistSearchRow(
    artist: ArtistProfile,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TrubbleArtwork(
            artworkRes = artist.portraitRes,
            artworkUrl = artist.portraitUrl,
            contentDescription = artist.name,
            modifier = Modifier.size(52.dp),
            cornerRadius = 26.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = artist.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = PureSnow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Artist · ${artist.primaryGenre}",
                style = MaterialTheme.typography.bodySmall,
                color = CoolZinc,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AlbumSearchRow(
    album: AlbumRecord,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TrubbleArtwork(
            artworkRes = album.artworkRes,
            artworkUrl = album.artworkUrl,
            contentDescription = album.title,
            modifier = Modifier.size(52.dp),
            cornerRadius = 8.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = album.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = PureSnow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Album · ${album.artistName}",
                style = MaterialTheme.typography.bodySmall,
                color = CoolZinc,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.Album,
            contentDescription = null,
            tint = CoolZinc,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun PlaylistSearchRow(
    playlist: PlaylistRecord,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = IndigoGlowTint,
            border = BorderStroke(1.dp, IndigoBorder),
            modifier = Modifier.size(52.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = null,
                    tint = VividViolet,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = PureSnow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Playlist · ${playlist.trackIds.size} songs",
                style = MaterialTheme.typography.bodySmall,
                color = CoolZinc,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
