package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.local.LocalAudioScanner
import com.example.data.model.AudioQualityTier
import com.example.data.model.AccentColorPreset
import com.example.data.model.BackgroundThemeMode
import com.example.data.model.ButtonShapeMode
import com.example.data.model.ListDensityMode
import com.example.data.model.NowPlayingArtworkStyle
import com.example.data.model.PlayerUiState
import com.example.data.model.Track
import com.example.integrations.DeviceSyncInfo
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassCircleButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.TrubbleArtwork
import com.example.ui.components.formatBytes
import com.example.ui.components.trubbleTopSafePadding
import com.example.ui.theme.CharcoalSlate
import com.example.ui.theme.CoolZinc
import com.example.ui.theme.EditorialSuccess
import com.example.ui.theme.EditorialSuccessTint
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoGlowTint
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianDivider
import com.example.ui.theme.PureSnow
import com.example.ui.theme.VividViolet
import com.example.viewmodel.TrubbleUiState
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ListeningStatsScreen(
    uiState: TrubbleUiState,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>, String) -> Unit
) {
    val stats = uiState.stats
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .navigationBarsPadding()
            .testTag("stats_screen"),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item(key = "stats_top") {
            EditorialTopBar(
                title = "Listening Stats",
                subtitle = "Your personal music overview",
                onBack = onBack
            )
        }

        item(key = "stats_hero") {
            Surface(
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, VividViolet.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(CharcoalSlate, IndigoGlowTint, ObsidianBg)))
                        .padding(22.dp)
                ) {
                    Text(
                        text = "TOTAL LISTENING TIME",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp),
                        color = PureSnow.copy(alpha = 0.85f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${stats.totalMinutes} mins",
                        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = PureSnow
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HeroMetricItem("Songs Played", stats.totalPlays.toString())
                        HeroMetricItem("Top Genre", stats.topGenre)
                        HeroMetricItem("Liked", stats.likedCount.toString())
                    }
                }
            }
        }

        item(key = "stats_metrics") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatObsidianTile(
                    icon = Icons.Rounded.LocalFireDepartment,
                    label = "Streak",
                    value = "${stats.streakDays} day${if (stats.streakDays > 1) "s" else ""}",
                    modifier = Modifier.weight(1f)
                )
                StatObsidianTile(
                    icon = Icons.Rounded.Schedule,
                    label = "Peak Time",
                    value = stats.mostActiveTimeOfDay,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (stats.topTracks.isNotEmpty()) {
            item(key = "top_tracks_header") {
                EditorialSectionHeader(title = "Top Songs", modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
            }
            itemsIndexed(stats.topTracks, key = { _, pair -> "stat_tr_${pair.first.id}" }) { idx, (track, count) ->
                Surface(
                    onClick = { onPlayTrack(track, stats.topTracks.map { it.first }, "Top Songs") },
                    shape = RoundedCornerShape(18.dp),
                    color = CharcoalSlate,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${idx + 1}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = VividViolet,
                            modifier = Modifier.width(30.dp)
                        )
                        TrubbleArtwork(
                            artworkRes = track.artworkRes,
                            artworkUrl = track.artworkUrl,
                            contentDescription = track.title,
                            modifier = Modifier.size(44.dp),
                            cornerRadius = 10.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.titleSmall, color = PureSnow, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.artistName, style = MaterialTheme.typography.bodySmall, color = CoolZinc, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Surface(shape = CircleShape, color = IndigoGlowTint) {
                            Text(
                                text = "$count plays",
                                style = MaterialTheme.typography.labelMedium,
                                color = VividViolet,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        if (stats.topArtists.isNotEmpty()) {
            item(key = "top_artists_header") {
                EditorialSectionHeader(title = "Top Artists", modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
            }
            itemsIndexed(stats.topArtists, key = { _, pair -> "stat_art_${pair.first}" }) { idx, (artistName, count) ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CharcoalSlate,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${idx + 1}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = VividViolet,
                            modifier = Modifier.width(32.dp)
                        )
                        Text(
                            text = artistName,
                            style = MaterialTheme.typography.titleSmall,
                            color = PureSnow,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$count plays",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolZinc
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricItem(label: String, value: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = PureSnow
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = PureSnow.copy(alpha = 0.82f)
        )
    }
}

@Composable
private fun StatObsidianTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CharcoalSlate,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = IndigoGlowTint,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = VividViolet, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelMedium, color = CoolZinc)
                Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureSnow)
            }
        }
    }
}

private enum class SettingsCategory(val label: String) {
    ALL("All"),
    AUDIO_DSP("Audio & DSP"),
    SYNC_SOCIAL("Sync & Social"),
    PERSONALIZATION("Personalization"),
    LIBRARY_DATA("Library & Data"),
    SYSTEM("System")
}

private data class GroupedSettingRowModel(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val keywords: List<String>,
    val iconTint: Color = VividViolet,
    val badgeBg: Color = IndigoGlowTint,
    val onClick: () -> Unit
)

@Composable
fun SettingsScreen(
    uiState: TrubbleUiState,
    playerState: PlayerUiState = PlayerUiState(),
    deviceSyncInfo: DeviceSyncInfo? = null,
    showBackButton: Boolean = true,
    onBack: () -> Unit,
    onSetAudioQuality: (AudioQualityTier) -> Unit,
    onToggleAutoplay: (Boolean) -> Unit,
    onSetAutoplayVariety: (com.example.data.model.AutoplayVariety) -> Unit = {},
    onSetCrossfade: (Int) -> Unit,
    onToggleGapless: (Boolean) -> Unit,
    onToggleAutomix: (Boolean) -> Unit = {},
    onToggleAudioNormalization: (Boolean) -> Unit = {},
    onSelectNormalizationLevel: (String) -> Unit = {},
    onToggleMonoAudio: (Boolean) -> Unit = {},
    onSetBassBoost: (Float) -> Unit = {},
    onSetVirtualizer: (Float) -> Unit = {},
    onSetPlaybackSpeed: (Float) -> Unit = {},
    onToggleSlowedReverb: (Boolean) -> Unit = {},
    onSetSleepTimerMinutes: (Int) -> Unit = {},
    onSetSleepTimerEndOfTrack: () -> Unit = {},
    onCancelSleepTimer: () -> Unit = {},
    onSetWifiQuality: (String) -> Unit = {},
    onSetCellularQuality: (String) -> Unit = {},
    onToggleAutoAdjustQuality: (Boolean) -> Unit = {},
    onToggleDataSaver: (Boolean) -> Unit = {},
    onSetLiquidGlassIntensity: (Float) -> Unit = {},
    onSetAccentColorPreset: (AccentColorPreset) -> Unit = {},
    onSetBackgroundThemeMode: (BackgroundThemeMode) -> Unit = {},
    onSetNowPlayingArtworkStyle: (NowPlayingArtworkStyle) -> Unit = {},
    onToggleDynamicAmbientGlow: (Boolean) -> Unit = {},
    onToggleSharp4kCoverMode: (Boolean) -> Unit = {},
    onSetListDensity: (ListDensityMode) -> Unit = {},
    onSetButtonShape: (ButtonShapeMode) -> Unit = {},
    onToggleAllowExplicit: (Boolean) -> Unit = {},
    onToggleShowLocalAudio: (Boolean) -> Unit = {},
    onRescanLocalAudio: () -> Unit = {},
    onClearCache: () -> Unit = {},
    onTogglePrivateSession: (Boolean) -> Unit = {},
    onClearSearchHistory: () -> Unit = {},
    onClearListeningHistory: () -> Unit = {},
    onToggleAutoLyrics: (Boolean) -> Unit,
    onToggleMusicReminders: (Boolean) -> Unit,
    onSendTestReminder: () -> Unit = {},
    onMarkNotificationPermissionAsked: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenOfflineDownloads: () -> Unit,
    onOpenLocalMusic: () -> Unit,
    onOpenStats: () -> Unit,
    onClearAllDownloads: () -> Unit,
    onExportBackupJson: () -> String,
    onImportBackupJson: (String) -> Unit,
    onToggleAlsoSaveToMusicFolder: (Boolean) -> Unit = {},
    ytMusicStatus: String = "Active",
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = uiState.preferences
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(SettingsCategory.ALL) }
    var activeSheet by remember { mutableStateOf<SettingsDetailSheet?>(null) }
    var cacheBytes by remember { mutableLongStateOf(0L) }
    var cacheRefreshTick by remember { mutableStateOf(0) }

    LaunchedEffect(cacheRefreshTick, uiState.downloadBytesUsed) {
        cacheBytes = withContext(Dispatchers.IO) {
            calculateDirSize(context.cacheDir) + calculateDirSize(context.externalCacheDir)
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onRescanLocalAudio()
        } else {
            onShowMessage("Allow audio permission to scan local music files")
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onMarkNotificationPermissionAsked()
        if (granted) {
            onToggleMusicReminders(true)
        } else {
            onToggleMusicReminders(false)
            onShowMessage("Enable notifications in Android Settings to receive music reminders")
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onExportBackupJson().toByteArray())
                }
                onShowMessage("Library backup exported")
            }.onFailure { onShowMessage("Could not export backup") }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) onImportBackupJson(text)
            }.onFailure { onShowMessage("Could not read backup file") }
        }
    }

    val eqSubtitle = if (prefs.eqEnabled) {
        "${prefs.equalizerPreset.label} · Bass ${(prefs.bassBoostLevel * 100).toInt()}%"
    } else {
        "Off · 5-Band EQ, Bass Boost & presets"
    }

    val audioPlaybackItems = listOf(
        GroupedSettingRowModel(
            id = "player_audio",
            title = "Player and audio",
            subtitle = "Crossfade ${if (prefs.crossfadeSeconds == 0) "Off" else "${prefs.crossfadeSeconds}s"} · ${prefs.wifiStreamingQuality} Wi-Fi · Sleep timer",
            icon = Icons.Rounded.Headphones,
            keywords = listOf("player", "audio", "crossfade", "gapless", "automix", "quality", "wifi", "cellular", "data saver", "speed", "reverb", "sleep timer"),
            onClick = { activeSheet = SettingsDetailSheet.PLAYER_AUDIO }
        ),
        GroupedSettingRowModel(
            id = "equalizer",
            title = "Equalizer",
            subtitle = eqSubtitle,
            icon = Icons.Outlined.GraphicEq,
            keywords = listOf("equalizer", "eq", "bass", "pop", "rock", "vocal", "sound", "dsp"),
            onClick = onOpenEqualizer
        ),
        GroupedSettingRowModel(
            id = "audio_lab",
            title = "Audio Lab & Signal Path",
            subtitle = "Signal routing, loudness normalization, mono & spatial DSP",
            icon = Icons.Rounded.Science,
            keywords = listOf("audio lab", "signal path", "dsp", "normalization", "mono", "bass boost", "virtualizer", "loudness"),
            onClick = { activeSheet = SettingsDetailSheet.AUDIO_LAB }
        ),
        GroupedSettingRowModel(
            id = "extensions_sources",
            title = "Audio Sources & Providers",
            subtitle = "YouTube Music · $ytMusicStatus",
            icon = Icons.Rounded.Extension,
            iconTint = EditorialSuccess,
            badgeBg = EditorialSuccessTint,
            keywords = listOf("extensions", "audio sources", "providers", "youtube", "ytmusic", "newpipe", "innertube", "streaming", "catalog"),
            onClick = { activeSheet = SettingsDetailSheet.EXTENSIONS_SOURCES }
        )
    )

    val syncSocialItems = listOf(
        GroupedSettingRowModel(
            id = "listen_together",
            title = "Listen Together",
            subtitle = "Share your live track & invite friends to listen",
            icon = Icons.Rounded.Group,
            keywords = listOf("listen together", "share", "friends", "session", "social", "sync"),
            onClick = { activeSheet = SettingsDetailSheet.LISTEN_TOGETHER }
        ),
        GroupedSettingRowModel(
            id = "listening_summary",
            title = "Listening Summary",
            subtitle = "${uiState.stats.totalMinutes} mins listened · ${uiState.stats.totalPlays} plays",
            icon = Icons.Outlined.BarChart,
            keywords = listOf("listening summary", "stats", "minutes", "top songs", "top artists"),
            onClick = onOpenStats
        ),
        GroupedSettingRowModel(
            id = "trubble_wrapped",
            title = "Trubble Wrapped",
            subtitle = "Your 2026 top genre, streak & listening highlights",
            icon = Icons.Rounded.AutoAwesome,
            keywords = listOf("trubble wrapped", "wrapped", "recap", "highlights", "2026", "year"),
            onClick = { activeSheet = SettingsDetailSheet.TRUBBLE_WRAPPED }
        )
    )

    val personalizationItems = listOf(
        GroupedSettingRowModel(
            id = "appearance",
            title = "Appearance",
            subtitle = "${prefs.accentColorPreset.label} · ${prefs.backgroundThemeMode.label} · ${prefs.nowPlayingArtworkStyle.label}",
            icon = Icons.Rounded.Palette,
            keywords = listOf("appearance", "titanium", "accent", "color", "theme", "amoled", "obsidian", "charcoal", "liquid glass", "blur", "vinyl", "artwork", "density", "pill", "rounded", "personalization"),
            onClick = { activeSheet = SettingsDetailSheet.APPEARANCE }
        )
    )

    val libraryDataItems = listOf(
        GroupedSettingRowModel(
            id = "content",
            title = "Content",
            subtitle = "Explicit filter, synced lyrics & local device files",
            icon = Icons.Rounded.LibraryMusic,
            keywords = listOf("content", "explicit", "lyrics", "local files", "scan", "device audio"),
            onClick = { activeSheet = SettingsDetailSheet.CONTENT }
        ),
        GroupedSettingRowModel(
            id = "storage",
            title = "Storage",
            subtitle = "Cache ${formatBytes(cacheBytes)} · Downloads ${formatBytes(uiState.downloadBytesUsed)}",
            icon = Icons.Outlined.Storage,
            keywords = listOf("storage", "cache", "clear cache", "downloads", "offline", "space"),
            onClick = { activeSheet = SettingsDetailSheet.STORAGE }
        ),
        GroupedSettingRowModel(
            id = "backup_restore",
            title = "Backup and restore",
            subtitle = "Export or import playlists, likes & Device Sync ID",
            icon = Icons.Rounded.Backup,
            keywords = listOf("backup", "restore", "export", "import", "json", "sync id"),
            onClick = { activeSheet = SettingsDetailSheet.BACKUP_RESTORE }
        ),
        GroupedSettingRowModel(
            id = "privacy",
            title = "Privacy",
            subtitle = "${if (prefs.privateSession) "Private Session ON" else "Standard session"} · Clear search & play history",
            icon = Icons.Rounded.PrivacyTip,
            keywords = listOf("privacy", "private session", "history", "search history", "clear"),
            onClick = { activeSheet = SettingsDetailSheet.PRIVACY }
        )
    )

    val systemAboutItems = listOf(
        GroupedSettingRowModel(
            id = "system_update",
            title = "System update",
            subtitle = "Trubble v${BuildConfig.VERSION_NAME} · Notifications & releases",
            icon = Icons.Rounded.SystemUpdate,
            keywords = listOf("system update", "update", "version", "notifications", "reminders", "github", "releases"),
            onClick = { activeSheet = SettingsDetailSheet.SYSTEM_UPDATE }
        ),
        GroupedSettingRowModel(
            id = "about",
            title = "About",
            subtitle = "Trubble by NotLuvvix • © 2026 NotLuvvix. All rights reserved.",
            icon = Icons.Outlined.Info,
            keywords = listOf("about", "trubble", "notluvvix", "copyright", "version", "github"),
            onClick = { activeSheet = SettingsDetailSheet.ABOUT }
        )
    )

    val q = searchQuery.trim().lowercase()
    fun filterItems(category: SettingsCategory, items: List<GroupedSettingRowModel>): List<GroupedSettingRowModel> {
        if (selectedCategory != SettingsCategory.ALL && selectedCategory != category) return emptyList()
        if (q.isEmpty()) return items
        return items.filter { item ->
            item.title.lowercase().contains(q) ||
                item.subtitle.lowercase().contains(q) ||
                item.keywords.any { it.contains(q) }
        }
    }

    val visibleAudio = filterItems(SettingsCategory.AUDIO_DSP, audioPlaybackItems)
    val visibleSync = filterItems(SettingsCategory.SYNC_SOCIAL, syncSocialItems)
    val visiblePersonalization = filterItems(SettingsCategory.PERSONALIZATION, personalizationItems)
    val visibleLibrary = filterItems(SettingsCategory.LIBRARY_DATA, libraryDataItems)
    val visibleSystem = filterItems(SettingsCategory.SYSTEM, systemAboutItems)

    val anyVisible = visibleAudio.isNotEmpty() || visibleSync.isNotEmpty() ||
        visiblePersonalization.isNotEmpty() || visibleLibrary.isNotEmpty() || visibleSystem.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("settings_screen")
    ) {
        // Large Settings Header with Back Arrow
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .trubbleTopSafePadding(extraTop = 12.dp)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (showBackButton) {
                LiquidGlassCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    size = 44.dp,
                    iconSize = 21.dp,
                    testTag = "settings_back_button"
                )
            }
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.7).sp
                ),
                color = PureSnow
            )
        }

        // Rounded Pill Liquid Glass Search Bar
        LiquidGlassSurface(
            shape = CircleShape,
            darkGlassColor = Color(0xCC141418),
            accentGlow = searchQuery.isNotEmpty(),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .height(48.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search settings",
                    tint = if (searchQuery.isNotEmpty()) VividViolet else CoolZinc,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search settings",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoolZinc
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = PureSnow),
                        cursorBrush = SolidColor(ElectricIndigo),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = CoolZinc,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Horizontal Category Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsCategory.entries.forEach { category ->
                LiquidGlassChip(
                    label = category.label,
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    testTag = "settings_chip_${category.name.lowercase()}"
                )
            }
        }

        // Grouped Dark Cards List
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (!anyVisible) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SettingsCardDark,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = CoolZinc,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "No settings found for \"$searchQuery\"",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = PureSnow
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Try searching Equalizer, Liquid Glass, Storage, or YouTube Music.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolZinc
                        )
                    }
                }
            }

            if (visibleAudio.isNotEmpty()) {
                SettingsGroupedDarkSection(title = "AUDIO & PLAYBACK", items = visibleAudio)
            }
            if (visibleSync.isNotEmpty()) {
                SettingsGroupedDarkSection(title = "SYNC & SOCIAL", items = visibleSync)
            }
            if (visiblePersonalization.isNotEmpty()) {
                SettingsGroupedDarkSection(title = "PERSONALIZATION", items = visiblePersonalization)
            }
            if (visibleLibrary.isNotEmpty()) {
                SettingsGroupedDarkSection(title = "LIBRARY & DATA", items = visibleLibrary)
            }
            if (visibleSystem.isNotEmpty()) {
                SettingsGroupedDarkSection(title = "SYSTEM & ABOUT", items = visibleSystem)
            }

            Spacer(Modifier.height(170.dp))
        }
    }

    activeSheet?.let { sheet ->
        SettingsDetailSheetHost(
            activeSheet = sheet,
            uiState = uiState,
            playerState = playerState,
            deviceSyncInfo = deviceSyncInfo,
            cacheBytes = cacheBytes,
            onDismiss = { activeSheet = null },
            onToggleAutoplay = onToggleAutoplay,
            onSetAutoplayVariety = onSetAutoplayVariety,
            onSetCrossfade = onSetCrossfade,
            onToggleGapless = onToggleGapless,
            onToggleAutomix = onToggleAutomix,
            onToggleAudioNormalization = onToggleAudioNormalization,
            onSelectNormalizationLevel = onSelectNormalizationLevel,
            onToggleMonoAudio = onToggleMonoAudio,
            onSetBassBoost = onSetBassBoost,
            onSetVirtualizer = onSetVirtualizer,
            onSetPlaybackSpeed = onSetPlaybackSpeed,
            onToggleSlowedReverb = onToggleSlowedReverb,
            onSetSleepTimerMinutes = onSetSleepTimerMinutes,
            onSetSleepTimerEndOfTrack = onSetSleepTimerEndOfTrack,
            onCancelSleepTimer = onCancelSleepTimer,
            onSetWifiQuality = onSetWifiQuality,
            onSetCellularQuality = onSetCellularQuality,
            onToggleAutoAdjustQuality = onToggleAutoAdjustQuality,
            onToggleDataSaver = onToggleDataSaver,
            onSetLiquidGlassIntensity = onSetLiquidGlassIntensity,
            onSetAccentColorPreset = onSetAccentColorPreset,
            onSetBackgroundThemeMode = onSetBackgroundThemeMode,
            onSetNowPlayingArtworkStyle = onSetNowPlayingArtworkStyle,
            onToggleDynamicAmbientGlow = onToggleDynamicAmbientGlow,
            onToggleSharp4kCoverMode = onToggleSharp4kCoverMode,
            onSetListDensity = onSetListDensity,
            onSetButtonShape = onSetButtonShape,
            onToggleAllowExplicit = onToggleAllowExplicit,
            onToggleShowLocalAudio = onToggleShowLocalAudio,
            onRequestAudioScan = {
                if (LocalAudioScanner.hasAudioPermission(context)) {
                    onRescanLocalAudio()
                } else {
                    audioPermissionLauncher.launch(LocalAudioScanner.requiredAudioPermission())
                }
            },
            onOpenLocalMusic = onOpenLocalMusic,
            onClearCache = {
                onClearCache()
                cacheRefreshTick++
            },
            onOpenOfflineDownloads = onOpenOfflineDownloads,
            onClearAllDownloads = {
                onClearAllDownloads()
                cacheRefreshTick++
            },
            onLaunchExportBackup = { exportLauncher.launch("trubble_library_backup.json") },
            onLaunchImportBackup = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
            onTogglePrivateSession = onTogglePrivateSession,
            onClearSearchHistory = onClearSearchHistory,
            onClearListeningHistory = onClearListeningHistory,
            onToggleAutoLyrics = onToggleAutoLyrics,
            onToggleMusicReminders = onToggleMusicReminders,
            onRequestNotificationPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    onToggleMusicReminders(true)
                }
            },
            onSendTestReminder = onSendTestReminder,
            onToggleAlsoSaveToMusicFolder = onToggleAlsoSaveToMusicFolder,
            ytMusicStatus = ytMusicStatus,
            onShowMessage = onShowMessage
        )
    }
}

@Composable
private fun SettingsGroupedDarkSection(
    title: String,
    items: List<GroupedSettingRowModel>
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp
            ),
            color = CoolZinc,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SettingsCardDark,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { index, item ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = ObsidianDivider,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                    SettingsNavRow(
                        icon = item.icon,
                        title = item.title,
                        subtitle = item.subtitle,
                        iconTint = item.iconTint,
                        badgeBg = item.badgeBg,
                        testTag = "settings_row_${item.id}",
                        onClick = item.onClick
                    )
                }
            }
        }
    }
}

private fun calculateDirSize(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    var total = 0L
    dir.walkTopDown().forEach { f ->
        if (f.isFile) total += f.length()
    }
    return total
}
