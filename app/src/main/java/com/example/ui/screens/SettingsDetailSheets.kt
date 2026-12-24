package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.outlined.CellTower
import androidx.compose.material.icons.outlined.DataSaverOn
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Explicit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.BuildConfig
import com.example.data.local.LocalAudioScanner
import com.example.data.model.AccentColorPreset
import com.example.data.model.BackgroundThemeMode
import com.example.data.model.ButtonShapeMode
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.ui.text.font.FontFamily
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ListDensityMode
import com.example.data.model.NowPlayingArtworkStyle
import com.example.data.model.PlayerUiState
import com.example.integrations.DeviceSyncInfo
import com.example.notifications.TrubbleReminderNotifications
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.TrubbleArtwork
import com.example.ui.components.TrubbleLogoMark
import com.example.ui.components.YtStreamDebugDialog
import com.example.ui.components.formatBytes
import com.example.ui.theme.CharcoalSlate
import com.example.ui.theme.CoolZinc
import com.example.ui.theme.EditorialError
import com.example.ui.theme.EditorialErrorTint
import com.example.ui.theme.EditorialSuccess
import com.example.ui.theme.EditorialSuccessTint
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.IndigoBorder
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoGlowTint
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianDivider
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.PureSnow
import com.example.ui.theme.SoftGraphite
import com.example.ui.theme.VividViolet
import com.example.ui.theme.ZincMuted
import com.example.viewmodel.TrubbleUiState
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class SettingsDetailSheet {
    PLAYER_AUDIO,
    AUDIO_LAB,
    EXTENSIONS_SOURCES,
    LISTEN_TOGETHER,
    TRUBBLE_WRAPPED,
    APPEARANCE,
    CONTENT,
    STORAGE,
    BACKUP_RESTORE,
    PRIVACY,
    SYSTEM_UPDATE,
    ABOUT
}

internal val SettingsCardDark: Color get() = CharcoalSlate
private val SheetGlassDark: Color get() = CharcoalSlate.copy(alpha = 0.96f)
private val STREAMING_QUALITY_OPTIONS = listOf("Automatic", "Low", "Normal", "High", "Very High")
private val NORMALIZATION_LEVEL_OPTIONS = listOf("Quiet", "Normal", "Loud")
private val PLAYBACK_SPEED_OPTIONS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
internal const val TRUBBLE_RELEASES_URL = "https://github.com/deepakmalviya78533-star/Trubble"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsDetailSheetHost(
    activeSheet: SettingsDetailSheet,
    uiState: TrubbleUiState,
    playerState: PlayerUiState,
    deviceSyncInfo: DeviceSyncInfo?,
    cacheBytes: Long,
    onDismiss: () -> Unit,
    onToggleAutoplay: (Boolean) -> Unit,
    onSetAutoplayVariety: (com.example.data.model.AutoplayVariety) -> Unit = {},
    onSetCrossfade: (Int) -> Unit,
    onToggleGapless: (Boolean) -> Unit,
    onToggleAutomix: (Boolean) -> Unit,
    onToggleAudioNormalization: (Boolean) -> Unit,
    onSelectNormalizationLevel: (String) -> Unit,
    onToggleMonoAudio: (Boolean) -> Unit,
    onSetBassBoost: (Float) -> Unit,
    onSetVirtualizer: (Float) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onToggleSlowedReverb: (Boolean) -> Unit,
    onSetSleepTimerMinutes: (Int) -> Unit,
    onSetSleepTimerEndOfTrack: () -> Unit,
    onCancelSleepTimer: () -> Unit,
    onSetWifiQuality: (String) -> Unit,
    onSetCellularQuality: (String) -> Unit,
    onToggleAutoAdjustQuality: (Boolean) -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
    onSetLiquidGlassIntensity: (Float) -> Unit,
    onSetAccentColorPreset: (AccentColorPreset) -> Unit,
    onSetBackgroundThemeMode: (BackgroundThemeMode) -> Unit,
    onSetNowPlayingArtworkStyle: (NowPlayingArtworkStyle) -> Unit,
    onToggleDynamicAmbientGlow: (Boolean) -> Unit,
    onToggleSharp4kCoverMode: (Boolean) -> Unit,
    onSetListDensity: (ListDensityMode) -> Unit,
    onSetButtonShape: (ButtonShapeMode) -> Unit,
    onToggleAllowExplicit: (Boolean) -> Unit,
    onToggleShowLocalAudio: (Boolean) -> Unit,
    onRequestAudioScan: () -> Unit,
    onOpenLocalMusic: () -> Unit,
    onClearCache: () -> Unit,
    onOpenOfflineDownloads: () -> Unit,
    onClearAllDownloads: () -> Unit,
    onLaunchExportBackup: () -> Unit,
    onLaunchImportBackup: () -> Unit,
    onTogglePrivateSession: (Boolean) -> Unit,
    onClearSearchHistory: () -> Unit,
    onClearListeningHistory: () -> Unit,
    onToggleAutoLyrics: (Boolean) -> Unit,
    onToggleMusicReminders: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSendTestReminder: () -> Unit,
    onToggleAlsoSaveToMusicFolder: (Boolean) -> Unit = {},
    ytMusicStatus: String,
    onShowMessage: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val prefs = uiState.preferences

    val sheetTitle = when (activeSheet) {
        SettingsDetailSheet.PLAYER_AUDIO -> "Player and audio"
        SettingsDetailSheet.AUDIO_LAB -> "Audio Lab & Signal Path"
        SettingsDetailSheet.EXTENSIONS_SOURCES -> "Audio Sources & Providers"
        SettingsDetailSheet.LISTEN_TOGETHER -> "Listen Together"
        SettingsDetailSheet.TRUBBLE_WRAPPED -> "Trubble Wrapped"
        SettingsDetailSheet.APPEARANCE -> "Appearance"
        SettingsDetailSheet.CONTENT -> "Content"
        SettingsDetailSheet.STORAGE -> "Storage"
        SettingsDetailSheet.BACKUP_RESTORE -> "Backup and restore"
        SettingsDetailSheet.PRIVACY -> "Privacy"
        SettingsDetailSheet.SYSTEM_UPDATE -> "System update"
        SettingsDetailSheet.ABOUT -> "About Trubble"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetGlassDark,
        contentColor = PureSnow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = sheetTitle,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = PureSnow,
                modifier = Modifier.padding(bottom = 2.dp)
            )

            when (activeSheet) {
                SettingsDetailSheet.PLAYER_AUDIO -> {
                    SettingsSheetCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Crossfade", style = MaterialTheme.typography.titleMedium, color = PureSnow)
                                    Text("Smoothly blend tracks together", style = MaterialTheme.typography.bodySmall, color = CoolZinc)
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (prefs.crossfadeSeconds > 0) IndigoGlowTint else SoftGraphite
                                ) {
                                    Text(
                                        text = if (prefs.crossfadeSeconds == 0) "Off" else "${prefs.crossfadeSeconds}s",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (prefs.crossfadeSeconds > 0) VividViolet else CoolZinc,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Slider(
                                value = prefs.crossfadeSeconds.toFloat(),
                                onValueChange = { onSetCrossfade(it.toInt()) },
                                valueRange = 0f..12f,
                                steps = 11,
                                modifier = Modifier.testTag("settings_crossfade_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = ElectricIndigo,
                                    activeTrackColor = ElectricIndigo,
                                    inactiveTrackColor = ObsidianBorder
                                )
                            )
                        }
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            icon = Icons.Rounded.AllInclusive,
                            title = "Gapless Playback",
                            subtitle = "Remove silence between consecutive songs",
                            checked = prefs.gaplessPlayback,
                            onCheckedChange = onToggleGapless,
                            switchTestTag = "settings_gapless_switch"
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            title = "Automix",
                            subtitle = "Seamless transitions across playlists",
                            checked = prefs.automixEnabled,
                            onCheckedChange = onToggleAutomix,
                            switchTestTag = "settings_automix_switch"
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Tune,
                            title = "Autoplay",
                            subtitle = "Play a varied radio mix after your songs",
                            checked = prefs.autoplayEnabled,
                            onCheckedChange = onToggleAutoplay,
                            switchTestTag = "settings_autoplay_switch"
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column {
                                Text(
                                    text = "Variety",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PureSnow
                                )
                                Text(
                                    text = prefs.autoplayVariety.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolZinc
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                com.example.data.model.AutoplayVariety.entries.forEach { mode ->
                                    SettingsChoiceChip(
                                        label = mode.label,
                                        selected = prefs.autoplayVariety == mode,
                                        onClick = { onSetAutoplayVariety(mode) }
                                    )
                                }
                            }
                        }
                    }

                    SettingsSheetCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SettingsIconBadge(icon = Icons.Outlined.Wifi)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Wi-Fi Streaming Quality", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureSnow)
                                    Text(prefs.wifiStreamingQuality, style = MaterialTheme.typography.bodySmall, color = CoolZinc)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                STREAMING_QUALITY_OPTIONS.forEach { tier ->
                                    SettingsChoiceChip(
                                        label = tier,
                                        selected = prefs.wifiStreamingQuality.equals(tier, ignoreCase = true),
                                        onClick = { onSetWifiQuality(tier) }
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SettingsIconBadge(icon = Icons.Outlined.CellTower)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Cellular Streaming Quality", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureSnow)
                                    Text(prefs.cellularStreamingQuality, style = MaterialTheme.typography.bodySmall, color = CoolZinc)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                STREAMING_QUALITY_OPTIONS.forEach { tier ->
                                    SettingsChoiceChip(
                                        label = tier,
                                        selected = prefs.cellularStreamingQuality.equals(tier, ignoreCase = true),
                                        onClick = { onSetCellularQuality(tier) }
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Tune,
                            title = "Auto-Adjust Quality",
                            subtitle = "Prevent buffering on weak mobile networks",
                            checked = prefs.autoAdjustQuality,
                            onCheckedChange = onToggleAutoAdjustQuality
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            icon = Icons.Outlined.DataSaverOn,
                            title = "Data Saver",
                            subtitle = "Lower bitrate & reduce background fetches on cellular",
                            checked = prefs.dataSaverEnabled,
                            onCheckedChange = onToggleDataSaver
                        )
                    }

                    SettingsSheetCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SettingsIconBadge(icon = Icons.Outlined.Speed)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Playback Speed & Slowed + Reverb", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureSnow)
                                    Text(
                                        text = if (playerState.slowedReverbEnabled) "Slowed + Reverb active (0.85x)" else "Current speed: ${String.format("%.2fx", playerState.playbackSpeed)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoolZinc
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PLAYBACK_SPEED_OPTIONS.forEach { spd ->
                                    val selected = !playerState.slowedReverbEnabled && abs(playerState.playbackSpeed - spd) < 0.03f
                                    SettingsChoiceChip(
                                        label = if (spd == 1.0f) "1.0x" else "${spd}x",
                                        selected = selected,
                                        onClick = { onSetPlaybackSpeed(spd) }
                                    )
                                }
                            }
                            Surface(
                                onClick = { onToggleSlowedReverb(!playerState.slowedReverbEnabled) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (playerState.slowedReverbEnabled) IndigoGlowTint else SoftGraphite,
                                border = BorderStroke(1.dp, if (playerState.slowedReverbEnabled) ElectricIndigo else ObsidianBorder),
                                modifier = Modifier.fillMaxWidth().testTag("settings_slowed_reverb_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.AutoAwesome, null, tint = if (playerState.slowedReverbEnabled) VividViolet else CoolZinc, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text("1-Tap Slowed + Reverb", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = PureSnow)
                                    }
                                    Text(
                                        text = if (playerState.slowedReverbEnabled) "ON" else "OFF",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (playerState.slowedReverbEnabled) VividViolet else CoolZinc
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SettingsIconBadge(icon = Icons.Rounded.Bedtime)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Sleep Timer", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureSnow)
                                    val sleepText = when {
                                        playerState.sleepTimerEndOfTrack -> "End of Track · 10s fade-out"
                                        playerState.sleepTimerRemainingMs > 0L -> "${((playerState.sleepTimerRemainingMs + 59_999L) / 60_000L).coerceAtLeast(1L)}m remaining"
                                        else -> "Off · 10s smooth fade-out"
                                    }
                                    Text(sleepText, style = MaterialTheme.typography.bodySmall, color = CoolZinc)
                                }
                                if (playerState.sleepTimerRemainingMs > 0L || playerState.sleepTimerEndOfTrack) {
                                    Surface(
                                        onClick = onCancelSleepTimer,
                                        shape = RoundedCornerShape(10.dp),
                                        color = EditorialErrorTint
                                    ) {
                                        Text("Off", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = EditorialError, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(5, 15, 30, 60).forEach { mins ->
                                    val approxActive = playerState.sleepTimerRemainingMs in ((mins - 1) * 60_000L + 1)..(mins * 60_000L)
                                    SettingsChoiceChip(label = "${mins}m", selected = approxActive, onClick = { onSetSleepTimerMinutes(mins) })
                                }
                                SettingsChoiceChip(label = "End of Track", selected = playerState.sleepTimerEndOfTrack, onClick = onSetSleepTimerEndOfTrack)
                            }
                        }
                    }
                }

                SettingsDetailSheet.AUDIO_LAB -> {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        darkGlassColor = Color(0xCC18181D),
                        accentGlow = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "ACTIVE SIGNAL PATH",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp),
                                color = VividViolet
                            )
                            Text(
                                text = "YouTube Music InnerTube → Media3 ExoPlayer",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = PureSnow
                            )
                            Text(
                                text = "EQ: ${if (prefs.eqEnabled) prefs.equalizerPreset.label else "Bypass"} · Normalization: ${if (prefs.audioNormalizationEnabled) prefs.normalizationLevel else "Off"} · ${if (prefs.monoAudioEnabled) "Mono" else "Stereo"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoolZinc
                            )
                        }
                    }

                    SettingsSheetCard {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Equalizer,
                            title = "Audio Normalization",
                            subtitle = "Consistent loudness across every track",
                            checked = prefs.audioNormalizationEnabled,
                            onCheckedChange = onToggleAudioNormalization,
                            switchTestTag = "settings_normalization_switch"
                        )
                        if (prefs.audioNormalizationEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NORMALIZATION_LEVEL_OPTIONS.forEach { level ->
                                    SettingsChoiceChip(
                                        label = level,
                                        selected = prefs.normalizationLevel.equals(level, ignoreCase = true),
                                        onClick = { onSelectNormalizationLevel(level) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Hearing,
                            title = "Mono Audio",
                            subtitle = "Combine left and right channels for single-earbud listening",
                            checked = prefs.monoAudioEnabled,
                            onCheckedChange = onToggleMonoAudio,
                            switchTestTag = "settings_mono_switch"
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Bass Boost", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureSnow)
                                Text("${(prefs.bassBoostLevel * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = VividViolet)
                            }
                            Slider(
                                value = prefs.bassBoostLevel,
                                onValueChange = onSetBassBoost,
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = ElectricIndigo,
                                    activeTrackColor = ElectricIndigo,
                                    inactiveTrackColor = ObsidianBorder
                                )
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Spatial Virtualizer", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureSnow)
                                Text("${(prefs.virtualizerLevel * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = VividViolet)
                            }
                            Slider(
                                value = prefs.virtualizerLevel,
                                onValueChange = onSetVirtualizer,
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = ElectricIndigo,
                                    activeTrackColor = ElectricIndigo,
                                    inactiveTrackColor = ObsidianBorder
                                )
                            )
                        }
                    }
                }

                SettingsDetailSheet.EXTENSIONS_SOURCES -> {
                    val ytBadgeIsError = ytMusicStatus.contains("Error", ignoreCase = true) ||
                        ytMusicStatus.contains("Failed", ignoreCase = true) ||
                        ytMusicStatus.contains("Unavailable", ignoreCase = true) ||
                        ytMusicStatus.contains("Blocked", ignoreCase = true)
                    val ytBadgeColor = if (ytBadgeIsError) EditorialError else EditorialSuccess
                    val ytBadgeTint = if (ytBadgeIsError) EditorialErrorTint else EditorialSuccessTint

                    SettingsSheetCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SettingsIconBadge(
                                    icon = Icons.Rounded.PlayArrow,
                                    iconTint = ytBadgeColor,
                                    badgeBg = ytBadgeTint
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "YouTube Music",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = PureSnow
                                    )
                                    Text(
                                        text = "InnerTube + NewPipeExtractor v0.26.5",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoolZinc,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ytBadgeTint,
                                    border = BorderStroke(1.dp, ytBadgeColor.copy(alpha = 0.45f)),
                                    modifier = Modifier.testTag("provider_badge_ytmusic")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(ytBadgeColor)
                                        )
                                        Text(
                                            text = ytMusicStatus,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = ytBadgeColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Powers Trubble's catalog, infinite home feed, search, charts, new releases, radio queues, and full-length audio playback via ANDROID_VR, VISIONOS, ANDROID_TESTSUITE, TVHTML5 & WEB_REMIX racing against NewPipeExtractor with URL caching and auto 403 recovery.",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoolZinc
                            )
                            var showYtDebug by remember { mutableStateOf(false) }
                            Surface(
                                onClick = { showYtDebug = true },
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianBg,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("yt_open_debug_log_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BugReport,
                                        contentDescription = null,
                                        tint = ElectricIndigo,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "View Stream Debug Log",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = PureSnow
                                    )
                                }
                            }
                            if (showYtDebug) {
                                YtStreamDebugDialog(onDismiss = { showYtDebug = false })
                            }
                        }
                    }
                }

                SettingsDetailSheet.LISTEN_TOGETHER -> {
                    val current = playerState.currentTrack
                    val inviteMessage = if (current != null) {
                        "Listen together with me on Trubble: \"${current.title}\" by ${current.artistName} — $TRUBBLE_RELEASES_URL"
                    } else {
                        "Join my listening session on Trubble by NotLuvvix — $TRUBBLE_RELEASES_URL"
                    }
                    SettingsSheetCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (current != null) {
                                    TrubbleArtwork(
                                        artworkRes = current.artworkRes,
                                        artworkUrl = current.artworkUrl,
                                        contentDescription = current.title,
                                        modifier = Modifier.size(52.dp),
                                        cornerRadius = 12.dp
                                    )
                                } else {
                                    SettingsIconBadge(icon = Icons.Rounded.Group)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = current?.title ?: "No song currently playing",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = PureSnow,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = current?.artistName ?: "Start a song to share your live vibe with friends",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoolZinc,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        runCatching {
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, inviteMessage)
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Share Listen Together Invite"))
                                        }.onFailure { onShowMessage("Could not open share sheet") }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = ElectricIndigo,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Rounded.Share, null, tint = Color(0xFF09090B), modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Share Invite", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color(0xFF09090B))
                                    }
                                }
                                Surface(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("Trubble Listen Together", inviteMessage))
                                        onShowMessage("Listening invite copied")
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = SoftGraphite,
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                        Icon(Icons.Rounded.ContentCopy, "Copy invite", tint = PureSnow, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsDetailSheet.TRUBBLE_WRAPPED -> {
                    val stats = uiState.stats
                    val topSong = stats.topTracks.firstOrNull()?.first
                    val topArtist = stats.topArtists.firstOrNull()?.first ?: "Exploring"
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, VividViolet.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.linearGradient(listOf(Color(0xFF3F3F46), Color(0xFF27272A), Color(0xFF141418))))
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "TRUBBLE WRAPPED · 2026",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp),
                                color = PureSnow.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "${stats.totalMinutes} minutes played",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = PureSnow
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                WrappedStatColumn("Songs", stats.totalPlays.toString())
                                WrappedStatColumn("Top Genre", stats.topGenre)
                                WrappedStatColumn("Streak", "${stats.streakDays}d")
                                WrappedStatColumn("Peak", stats.mostActiveTimeOfDay)
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.18f))
                            Text(
                                text = "Top Artist: $topArtist",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = PureSnow
                            )
                            if (topSong != null) {
                                Text(
                                    text = "Most Replayed: ${topSong.title} — ${topSong.artistName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureSnow.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            val summary = "My Trubble Wrapped 2026: ${stats.totalMinutes} mins listened, ${stats.totalPlays} plays, Top Genre: ${stats.topGenre}, Top Artist: $topArtist!"
                            runCatching {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, summary)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Trubble Wrapped"))
                            }.onFailure { onShowMessage("Could not share Wrapped") }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = ElectricIndigo,
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Share, null, tint = Color(0xFF09090B), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Share Trubble Wrapped", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color(0xFF09090B))
                        }
                    }
                }

                SettingsDetailSheet.APPEARANCE -> {
                    val activeAccent = Color(prefs.accentColorPreset.primaryHex)
                    val activeBg = Color(prefs.backgroundThemeMode.bgHex)
                    val previewBtnShape = if (prefs.buttonShape == ButtonShapeMode.PILL) CircleShape else RoundedCornerShape(12.dp)
                    val glassStageLabel = when {
                        prefs.liquidGlassIntensity <= 0.08f -> "Off / Solid"
                        prefs.liquidGlassIntensity < 0.48f -> "Subtle"
                        prefs.liquidGlassIntensity < 0.82f -> "Balanced"
                        else -> "Ultra Frost"
                    }

                    // 0. Live Preview Card
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = activeBg,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("appearance_live_preview")
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (prefs.dynamicAmbientGlow) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    activeAccent.copy(alpha = 0.22f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )
                            }
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "LIVE PREVIEW",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 1.2.sp
                                        ),
                                        color = activeAccent
                                    )
                                    Surface(
                                        shape = previewBtnShape,
                                        color = activeAccent.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = "${prefs.accentColorPreset.label} · $glassStageLabel",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = PureSnow,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                LiquidGlassSurface(
                                    shape = RoundedCornerShape(18.dp),
                                    accentGlow = prefs.dynamicAmbientGlow,
                                    shadowElevation = 8.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                horizontal = 12.dp,
                                                vertical = if (prefs.listDensity == ListDensityMode.COMPACT) 8.dp else 12.dp
                                            ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val artCorner = when (prefs.nowPlayingArtworkStyle) {
                                            NowPlayingArtworkStyle.VINYL_DISC -> 24.dp
                                            NowPlayingArtworkStyle.ROUNDED_CARD -> 12.dp
                                            NowPlayingArtworkStyle.FULL_BLEED -> 6.dp
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(artCorner))
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(activeAccent.copy(alpha = 0.45f), Color(0xFF27272A))
                                                    )
                                                )
                                                .border(
                                                    1.dp,
                                                    activeAccent.copy(alpha = 0.55f),
                                                    RoundedCornerShape(artCorner)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (prefs.nowPlayingArtworkStyle == NowPlayingArtworkStyle.VINYL_DISC) {
                                                    Icons.Rounded.Album
                                                } else {
                                                    Icons.Rounded.MusicNote
                                                },
                                                contentDescription = null,
                                                tint = PureSnow,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = playerState.currentTrack?.title ?: "Softly",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = activeAccent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = playerState.currentTrack?.artistName ?: "Karan Aujla · 2:35",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = CoolZinc,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Surface(
                                            shape = previewBtnShape,
                                            color = activeAccent,
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    tint = OnAccentDark,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 1. Accent Color Presets
                    SettingsSheetCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SettingsIconBadge(icon = Icons.Rounded.Palette)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        "Accent Color Presets",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = PureSnow
                                    )
                                    Text(
                                        "Buttons, sliders, active tabs & highlight glows",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoolZinc
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AccentColorPreset.entries.forEach { preset ->
                                    val selected = prefs.accentColorPreset == preset
                                    val swatchColor = Color(preset.primaryHex)
                                    val defaultTag = if (preset == AccentColorPreset.TITANIUM_GREY) " (Default)" else ""
                                    Surface(
                                        onClick = { onSetAccentColorPreset(preset) },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) IndigoGlowTint else SoftGraphite,
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) swatchColor else ObsidianBorder
                                        ),
                                        modifier = Modifier.testTag("accent_preset_${preset.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(swatchColor)
                                                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = OnAccentDark,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${preset.label}$defaultTag",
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
                    }

                    // 2. Background Theme Mode
                    SettingsSheetCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SettingsIconBadge(icon = Icons.Rounded.Contrast)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        "Background Theme Mode",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = PureSnow
                                    )
                                    Text(
                                        "Choose canvas depth from AMOLED black to charcoal",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoolZinc
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BackgroundThemeMode.entries.forEach { mode ->
                                    val selected = prefs.backgroundThemeMode == mode
                                    Surface(
                                        onClick = { onSetBackgroundThemeMode(mode) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(mode.bgHex),
                                        border = BorderStroke(
                                            width = if (selected) 1.6.dp else 1.dp,
                                            color = if (selected) ElectricIndigo else ObsidianBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("bg_mode_${mode.name.lowercase()}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(mode.bgHex))
                                                    .border(
                                                        1.5.dp,
                                                        if (selected) ElectricIndigo else Color.White.copy(alpha = 0.25f),
                                                        CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = ElectricIndigo,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = mode.label.replace("Pure ", ""),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (selected) PureSnow else CoolZinc,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = mode.hexTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ZincMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Liquid Glass Intensity Slider (Off / Solid -> Subtle -> Balanced -> Ultra Frost)
                    SettingsSheetCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    SettingsIconBadge(icon = Icons.Rounded.AutoAwesome)
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            "Liquid Glass Intensity",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = PureSnow
                                        )
                                        Text(
                                            "Adjust frosted glass translucency & backdrop blur",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CoolZinc
                                        )
                                    }
                                }
                                Surface(shape = RoundedCornerShape(10.dp), color = IndigoGlowTint) {
                                    Text(
                                        text = glassStageLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = VividViolet,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Slider(
                                value = prefs.liquidGlassIntensity,
                                onValueChange = onSetLiquidGlassIntensity,
                                valueRange = 0.0f..1.0f,
                                modifier = Modifier.testTag("settings_glass_intensity_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = ElectricIndigo,
                                    activeTrackColor = ElectricIndigo,
                                    inactiveTrackColor = ObsidianBorder
                                )
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                listOf(
                                    "Off / Solid" to 0.0f,
                                    "Subtle" to 0.33f,
                                    "Balanced" to 0.66f,
                                    "Ultra Frost" to 1.0f
                                ).forEach { (label, snapVal) ->
                                    val isNear = abs(prefs.liquidGlassIntensity - snapVal) < 0.16f
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isNear) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (isNear) ElectricIndigo else ZincMuted,
                                        modifier = Modifier
                                            .clickable { onSetLiquidGlassIntensity(snapVal) }
                                            .padding(vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 4. Now Playing Artwork Style + Dynamic Ambient Glow + Sharp 4K Cover Mode
                    SettingsSheetCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SettingsIconBadge(icon = Icons.Rounded.Album)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        "Now Playing Artwork Style",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = PureSnow
                                    )
                                    Text(
                                        "Customize how album covers render in the player",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoolZinc
                                    )
                                }
                            }
                            NowPlayingArtworkStyle.entries.forEach { style ->
                                val selected = prefs.nowPlayingArtworkStyle == style
                                Surface(
                                    onClick = { onSetNowPlayingArtworkStyle(style) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) IndigoGlowTint else SoftGraphite,
                                    border = BorderStroke(
                                        width = if (selected) 1.4.dp else 1.dp,
                                        color = if (selected) ElectricIndigo else ObsidianBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("artwork_style_${style.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = style.label,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) PureSnow else PureSnow.copy(alpha = 0.85f)
                                            )
                                            Text(
                                                text = style.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = CoolZinc
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = ElectricIndigo,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Dynamic Artwork Ambient Glow",
                            subtitle = "Adaptive cover-extracted ambient glow behind player & cards",
                            checked = prefs.dynamicAmbientGlow,
                            onCheckedChange = onToggleDynamicAmbientGlow,
                            switchTestTag = "settings_ambient_glow_switch"
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            icon = Icons.Rounded.HighQuality,
                            title = "Sharp 4K Cover Mode",
                            subtitle = "Decode full-resolution 640px–1280px master album artwork",
                            checked = prefs.sharp4kCoverMode,
                            onCheckedChange = onToggleSharp4kCoverMode,
                            switchTestTag = "settings_sharp_4k_switch"
                        )
                    }

                    // 5. Corner Radius & UI Density
                    SettingsSheetCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SettingsIconBadge(icon = Icons.Rounded.ViewAgenda)
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            "List Spacing Density",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = PureSnow
                                        )
                                        Text(
                                            "Compact fits more songs · Comfortable gives breathing room",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CoolZinc
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ListDensityMode.entries.forEach { density ->
                                        val selected = prefs.listDensity == density
                                        Surface(
                                            onClick = { onSetListDensity(density) },
                                            shape = previewBtnShape,
                                            color = if (selected) ElectricIndigo else SoftGraphite,
                                            border = BorderStroke(1.dp, if (selected) ElectricIndigo else ObsidianBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("density_${density.name.lowercase()}")
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = density.label,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = if (selected) OnAccentDark else PureSnow
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = ObsidianDivider)

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SettingsIconBadge(icon = Icons.Rounded.RoundedCorner)
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            "Button & Chip Shape",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = PureSnow
                                        )
                                        Text(
                                            "Switch between Rounded corners and full Pill capsules",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CoolZinc
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ButtonShapeMode.entries.forEach { shapeMode ->
                                        val selected = prefs.buttonShape == shapeMode
                                        val chipShape = if (shapeMode == ButtonShapeMode.PILL) CircleShape else RoundedCornerShape(12.dp)
                                        Surface(
                                            onClick = { onSetButtonShape(shapeMode) },
                                            shape = chipShape,
                                            color = if (selected) ElectricIndigo else SoftGraphite,
                                            border = BorderStroke(1.dp, if (selected) ElectricIndigo else ObsidianBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("button_shape_${shapeMode.name.lowercase()}")
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = shapeMode.label,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = if (selected) OnAccentDark else PureSnow
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsDetailSheet.CONTENT -> {
                    SettingsSheetCard {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Explicit,
                            title = "Allow Explicit Content",
                            subtitle = "Play tracks marked with explicit lyrics",
                            checked = prefs.allowExplicitContent,
                            onCheckedChange = onToggleAllowExplicit,
                            switchTestTag = "settings_explicit_switch"
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Lyrics,
                            title = "Auto-Load Synced Lyrics",
                            subtitle = "Automatically fetch synced lyrics while playing",
                            checked = prefs.autoFetchLyrics,
                            onCheckedChange = onToggleAutoLyrics
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Folder,
                            title = "Show Local Audio Files",
                            subtitle = "Include MP3, FLAC, WAV & M4A stored on device",
                            checked = prefs.showLocalAudioFiles,
                            onCheckedChange = onToggleShowLocalAudio
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsNavRow(
                            icon = Icons.Outlined.Refresh,
                            title = "Rescan Device Audio",
                            subtitle = "${uiState.localTracks.size} local tracks detected",
                            onClick = {
                                if (LocalAudioScanner.hasAudioPermission(context)) {
                                    onRequestAudioScan()
                                } else {
                                    onRequestAudioScan()
                                }
                            }
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsNavRow(
                            icon = Icons.Rounded.MusicNote,
                            title = "Open Local Music Library",
                            subtitle = "Browse and import device tracks",
                            onClick = {
                                onDismiss()
                                onOpenLocalMusic()
                            }
                        )
                    }
                }

                SettingsDetailSheet.STORAGE -> {
                    val savedCount = uiState.downloads.values.count { it.status == com.example.data.model.DownloadStatus.COMPLETED }
                    SettingsSheetCard {
                        SettingsNavRow(
                            icon = Icons.Outlined.Storage,
                            title = "Clear Audio & Image Cache",
                            subtitle = "Currently using ${formatBytes(cacheBytes)}",
                            onClick = onClearCache
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsNavRow(
                            icon = Icons.Outlined.Download,
                            title = "Manage Offline Downloads",
                            subtitle = "$savedCount saved song${if (savedCount == 1) "" else "s"} · ${formatBytes(uiState.downloadBytesUsed)}",
                            onClick = {
                                onDismiss()
                                onOpenOfflineDownloads()
                            }
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Folder,
                            title = "Also copy to Music/Trubble folder",
                            subtitle = "Export a public copy via MediaStore (never fails the offline download)",
                            checked = prefs.alsoSaveToMusicFolder,
                            onCheckedChange = onToggleAlsoSaveToMusicFolder,
                            switchTestTag = "settings_download_copy_to_music_switch"
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsNavRow(
                            icon = Icons.Outlined.DeleteOutline,
                            title = "Remove All Offline Downloads",
                            subtitle = "Free up device storage immediately",
                            iconTint = EditorialError,
                            badgeBg = EditorialErrorTint,
                            onClick = onClearAllDownloads
                        )
                    }
                }

                SettingsDetailSheet.BACKUP_RESTORE -> {
                    val fullDeviceId = deviceSyncInfo?.deviceId ?: "Connecting..."
                    SettingsSheetCard {
                        SettingsNavRow(
                            icon = Icons.Outlined.SaveAlt,
                            title = "Export Library Backup",
                            subtitle = "Save liked songs, playlists & preferences to JSON",
                            onClick = onLaunchExportBackup
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsNavRow(
                            icon = Icons.Outlined.Restore,
                            title = "Import Library Backup",
                            subtitle = "Restore your Trubble library from a JSON file",
                            onClick = onLaunchImportBackup
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("Trubble Device Sync ID", fullDeviceId))
                                    onShowMessage("Device Sync ID copied to clipboard")
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("settings_copy_device_id"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsIconBadge(icon = Icons.Rounded.CloudDone, iconTint = EditorialSuccess, badgeBg = EditorialSuccessTint)
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Device Sync ID", style = MaterialTheme.typography.titleMedium, color = PureSnow)
                                Text("$fullDeviceId · Tap to copy", style = MaterialTheme.typography.bodySmall, color = CoolZinc, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Rounded.ContentCopy, "Copy Device Sync ID", tint = VividViolet, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                SettingsDetailSheet.PRIVACY -> {
                    SettingsSheetCard {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.VisibilityOff,
                            title = "Private Session",
                            subtitle = "Temporarily hide listening activity & pause history logging",
                            checked = prefs.privateSession,
                            onCheckedChange = onTogglePrivateSession,
                            switchTestTag = "settings_private_session_switch"
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsNavRow(
                            icon = Icons.Rounded.SearchOff,
                            title = "Clear Search History",
                            subtitle = "Remove ${uiState.searchHistory.size} saved search queries",
                            onClick = {
                                onClearSearchHistory()
                                onShowMessage("Search history cleared")
                            }
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsNavRow(
                            icon = Icons.Rounded.History,
                            title = "Clear Listening History",
                            subtitle = "Remove ${uiState.recentlyPlayed.size} recently played entries",
                            iconTint = EditorialError,
                            badgeBg = EditorialErrorTint,
                            onClick = {
                                onClearListeningHistory()
                                onShowMessage("Listening history cleared")
                            }
                        )
                    }
                }

                SettingsDetailSheet.SYSTEM_UPDATE -> {
                    SettingsSheetCard {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsIconBadge(icon = Icons.Rounded.CheckCircle, iconTint = EditorialSuccess, badgeBg = EditorialSuccessTint)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Trubble v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureSnow)
                                Text("Up to date · Build ${BuildConfig.VERSION_CODE}", style = MaterialTheme.typography.bodySmall, color = CoolZinc)
                            }
                        }
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Notifications,
                            title = "Music Reminders & Updates",
                            subtitle = "Daily trending drops & release alerts",
                            checked = prefs.musicRemindersEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !TrubbleReminderNotifications.hasNotificationPermission(context)
                                ) {
                                    onRequestNotificationPermission()
                                } else {
                                    onToggleMusicReminders(enable)
                                }
                            }
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsNavRow(
                            icon = Icons.Outlined.NotificationsActive,
                            title = "Send Test Notification",
                            subtitle = "Preview a live Trubble notification",
                            onClick = onSendTestReminder
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsNavRow(
                            icon = Icons.AutoMirrored.Outlined.OpenInNew,
                            title = "Check Releases on GitHub",
                            subtitle = "github.com/deepakmalviya78533-star/Trubble",
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(TRUBBLE_RELEASES_URL)))
                                }.onFailure { onShowMessage("Unable to open GitHub link") }
                            }
                        )
                    }
                }

                SettingsDetailSheet.ABOUT -> {
                    val fullDeviceId = deviceSyncInfo?.deviceId ?: "Connecting..."
                    SettingsSheetCard {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrubbleLogoMark(size = 54.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Trubble", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = PureSnow)
                                Text("by NotLuvvix · Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = VividViolet)
                                Spacer(Modifier.height(2.dp))
                                Text("© 2026 NotLuvvix. All rights reserved.", style = MaterialTheme.typography.labelSmall, color = CoolZinc)
                            }
                        }
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("Trubble Device Sync ID", fullDeviceId))
                                    onShowMessage("Device Sync ID copied to clipboard")
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsIconBadge(icon = Icons.Rounded.CloudDone, iconTint = EditorialSuccess, badgeBg = EditorialSuccessTint)
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Device Sync ID", style = MaterialTheme.typography.titleMedium, color = PureSnow)
                                Text("$fullDeviceId · Tap to copy", style = MaterialTheme.typography.bodySmall, color = CoolZinc, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Rounded.ContentCopy, "Copy Device Sync ID", tint = VividViolet, modifier = Modifier.size(18.dp))
                        }
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsNavRow(
                            icon = Icons.AutoMirrored.Outlined.OpenInNew,
                            title = "Official Repository",
                            subtitle = "github.com/deepakmalviya78533-star/Trubble",
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(TRUBBLE_RELEASES_URL)))
                                }.onFailure { onShowMessage("Unable to open GitHub link") }
                            }
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsNavRow(
                            icon = Icons.AutoMirrored.Outlined.OpenInNew,
                            title = "App info & permissions",
                            subtitle = "Manage notifications, storage, and battery in Android Settings",
                            onClick = {
                                runCatching {
                                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    }
                                    context.startActivity(intent)
                                }.onFailure { onShowMessage("Unable to open app settings") }
                            }
                        )
                        HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                        Text(
                            text = "Streams come from third-party sources, use music only with permission.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolZinc,
                            modifier = Modifier.fillMaxWidth().padding(16.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun WrappedStatColumn(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = PureSnow)
        Text(label, style = MaterialTheme.typography.labelSmall, color = PureSnow.copy(alpha = 0.78f))
    }
}

@Composable
internal fun SettingsSheetCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF1A1A20),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
internal fun SettingsChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ElectricIndigo else SoftGraphite,
        border = BorderStroke(1.dp, if (selected) VividViolet else ObsidianBorder),
        modifier = modifier.height(38.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) Color(0xFF09090B) else CoolZinc,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun SettingsIconBadge(
    icon: ImageVector,
    iconTint: Color = VividViolet,
    badgeBg: Color = IndigoGlowTint
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = badgeBg,
        modifier = Modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color = VividViolet,
    badgeBg: Color = IndigoGlowTint,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon = icon, iconTint = iconTint, badgeBg = badgeBg)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = PureSnow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CoolZinc,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = ZincMuted, modifier = Modifier.size(20.dp))
    }
}

@Composable
internal fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon = icon)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = PureSnow)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CoolZinc)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureSnow,
                checkedTrackColor = ElectricIndigo,
                uncheckedThumbColor = PureSnow,
                uncheckedTrackColor = ObsidianBorder
            )
        )
    }
}
