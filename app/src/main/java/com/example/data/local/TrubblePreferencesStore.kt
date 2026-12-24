package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AccentColorPreset
import com.example.data.model.AudioQualityTier
import com.example.data.model.AutoplayVariety
import com.example.data.model.BackgroundThemeMode
import com.example.data.model.ButtonShapeMode
import com.example.data.model.EqualizerPreset
import com.example.data.model.ListDensityMode
import com.example.data.model.NowPlayingArtworkStyle
import com.example.data.model.UserPreferences
import com.example.data.model.VideoQualityTier
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.CookieManager
import java.io.File
import java.security.KeyStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.trubblePrefsDataStore by preferencesDataStore(name = "trubble_prefs_v3")

class TrubblePreferencesStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DARK_IMMERSIVE_PLAYER = booleanPreferencesKey("dark_immersive_player")
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val DEFAULT_SOURCE = stringPreferencesKey("default_source")
        val AUTO_FETCH_LYRICS = booleanPreferencesKey("auto_fetch_lyrics")
        val AUTO_SLIDE_CHARTS = booleanPreferencesKey("auto_slide_charts")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val CUSTOM_EQ_BANDS = stringPreferencesKey("custom_eq_bands")
        val SLOWED_REVERB = booleanPreferencesKey("slowed_reverb")
        val REVERB_MIX = floatPreferencesKey("reverb_mix")
        val BASS_BOOST = floatPreferencesKey("bass_boost")
        val VIRTUALIZER = floatPreferencesKey("virtualizer_level")
        val PLAYBACK_PITCH = floatPreferencesKey("playback_pitch")
        val CROSSFADE_SEC = intPreferencesKey("crossfade_sec")
        val GAPLESS = booleanPreferencesKey("gapless")
        val AUTOPLAY = booleanPreferencesKey("autoplay")
        val AUTOPLAY_VARIETY = stringPreferencesKey("autoplay_variety")
        val ALLOW_EXPLICIT = booleanPreferencesKey("allow_explicit")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val LANGUAGE = stringPreferencesKey("language")
        val NOTIFY_NEW_RELEASES = booleanPreferencesKey("notify_new_releases")
        val NOTIFY_ARTISTS = booleanPreferencesKey("notify_artists")
        val NOTIFY_PLAYLISTS = booleanPreferencesKey("notify_playlists")
        val MUSIC_REMINDERS_ENABLED = booleanPreferencesKey("music_reminders_enabled")
        val NOTIFICATION_PERMISSION_ASKED = booleanPreferencesKey("notification_permission_asked")
        val PRIVATE_SESSION = booleanPreferencesKey("private_session")
        val PERSONALIZED_ADS = booleanPreferencesKey("personalized_ads")
        val DOWNLOAD_WIFI_ONLY = booleanPreferencesKey("download_wifi_only")
        val AUTOMIX_ENABLED = booleanPreferencesKey("automix_enabled")
        val AUDIO_NORMALIZATION = booleanPreferencesKey("audio_normalization")
        val NORMALIZATION_LEVEL = stringPreferencesKey("normalization_level")
        val MONO_AUDIO = booleanPreferencesKey("mono_audio")
        val WIFI_STREAMING_QUALITY = stringPreferencesKey("wifi_streaming_quality")
        val CELLULAR_STREAMING_QUALITY = stringPreferencesKey("cellular_streaming_quality")
        val AUTO_ADJUST_QUALITY = booleanPreferencesKey("auto_adjust_quality")
        val DATA_SAVER = booleanPreferencesKey("data_saver")
        val SHOW_LOCAL_AUDIO = booleanPreferencesKey("show_local_audio")
        val DOWNLOAD_COPY_TO_MUSIC = booleanPreferencesKey("download_copy_to_music")
        val LEGACY_CLEANUP_V1_DONE = booleanPreferencesKey("legacy_cleanup_v1_done")
        val LIQUID_GLASS_INTENSITY = floatPreferencesKey("liquid_glass_intensity")
        val ACCENT_COLOR_PRESET = stringPreferencesKey("accent_color_preset")
        val BACKGROUND_THEME_MODE = stringPreferencesKey("background_theme_mode")
        val NOW_PLAYING_ARTWORK_STYLE = stringPreferencesKey("now_playing_artwork_style")
        val DYNAMIC_AMBIENT_GLOW = booleanPreferencesKey("dynamic_ambient_glow")
        val SHARP_4K_COVER_MODE = booleanPreferencesKey("sharp_4k_cover_mode")
        val LIST_DENSITY = stringPreferencesKey("list_density")
        val BUTTON_SHAPE = stringPreferencesKey("button_shape")
    }

    val preferencesFlow: Flow<UserPreferences> = context.trubblePrefsDataStore.data.map { p ->
        val quality = enumValues<AudioQualityTier>().firstOrNull { it.name == p[Keys.AUDIO_QUALITY] }
            ?: AudioQualityTier.HIGH
        val videoQuality = enumValues<VideoQualityTier>().firstOrNull { it.name == p[Keys.VIDEO_QUALITY] }
            ?: VideoQualityTier.AUTO
        val rawPreset = p[Keys.EQ_PRESET]
        val eqPreset = when (rawPreset) {
            "VOCAL" -> EqualizerPreset.VOCAL_BOOST
            "ELECTRONIC" -> EqualizerPreset.ELECTRONIC_EDM
            "NIGHT_MODE" -> EqualizerPreset.LATE_NIGHT
            else -> enumValues<EqualizerPreset>().firstOrNull { it.name == rawPreset } ?: EqualizerPreset.FLAT
        }
        val parsedBands = p[Keys.CUSTOM_EQ_BANDS]
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull()?.coerceIn(-12, 12) }
        val customBands = when {
            parsedBands != null && parsedBands.size == 5 -> parsedBands
            parsedBands != null && parsedBands.size == 10 -> listOf(
                (parsedBands[0] + parsedBands[1]) / 2,
                (parsedBands[2] + parsedBands[3]) / 2,
                (parsedBands[4] + parsedBands[5]) / 2,
                (parsedBands[6] + parsedBands[7]) / 2,
                (parsedBands[8] + parsedBands[9]) / 2
            )
            else -> List(5) { 0 }
        }

        UserPreferences(
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: true,
            darkImmersivePlayer = p[Keys.DARK_IMMERSIVE_PLAYER] ?: true,
            audioQuality = quality,
            videoQuality = videoQuality,
            defaultSource = p[Keys.DEFAULT_SOURCE] ?: "AUDIO",
            autoFetchLyrics = p[Keys.AUTO_FETCH_LYRICS] ?: true,
            autoSlideCharts = p[Keys.AUTO_SLIDE_CHARTS] ?: true,
            eqEnabled = p[Keys.EQ_ENABLED] ?: true,
            equalizerPreset = eqPreset,
            customEqBands = customBands,
            slowedReverbEnabled = p[Keys.SLOWED_REVERB] ?: false,
            reverbMix = p[Keys.REVERB_MIX] ?: 0.35f,
            bassBoostLevel = p[Keys.BASS_BOOST] ?: 0.25f,
            virtualizerLevel = p[Keys.VIRTUALIZER] ?: 0.0f,
            playbackPitch = p[Keys.PLAYBACK_PITCH] ?: 1.0f,
            crossfadeSeconds = p[Keys.CROSSFADE_SEC] ?: 2,
            gaplessPlayback = p[Keys.GAPLESS] ?: true,
            autoplayEnabled = p[Keys.AUTOPLAY] ?: true,
            autoplayVariety = enumValues<AutoplayVariety>().firstOrNull { it.name == p[Keys.AUTOPLAY_VARIETY] }
                ?: AutoplayVariety.BALANCED,
            allowExplicitContent = p[Keys.ALLOW_EXPLICIT] ?: true,
            playbackSpeed = p[Keys.PLAYBACK_SPEED] ?: 1.0f,
            language = p[Keys.LANGUAGE] ?: "English",
            notifyNewReleases = p[Keys.NOTIFY_NEW_RELEASES] ?: true,
            notifyArtists = p[Keys.NOTIFY_ARTISTS] ?: true,
            notifyPlaylists = p[Keys.NOTIFY_PLAYLISTS] ?: true,
            musicRemindersEnabled = p[Keys.MUSIC_REMINDERS_ENABLED] ?: true,
            notificationPermissionAsked = p[Keys.NOTIFICATION_PERMISSION_ASKED] ?: false,
            privateSession = p[Keys.PRIVATE_SESSION] ?: false,
            personalizedAdsConsent = p[Keys.PERSONALIZED_ADS] ?: false,
            downloadWifiOnly = p[Keys.DOWNLOAD_WIFI_ONLY] ?: true,
            automixEnabled = p[Keys.AUTOMIX_ENABLED] ?: true,
            audioNormalizationEnabled = p[Keys.AUDIO_NORMALIZATION] ?: true,
            normalizationLevel = p[Keys.NORMALIZATION_LEVEL] ?: "Normal",
            monoAudioEnabled = p[Keys.MONO_AUDIO] ?: false,
            wifiStreamingQuality = p[Keys.WIFI_STREAMING_QUALITY] ?: "Very High",
            cellularStreamingQuality = p[Keys.CELLULAR_STREAMING_QUALITY] ?: "Automatic",
            autoAdjustQuality = p[Keys.AUTO_ADJUST_QUALITY] ?: true,
            dataSaverEnabled = p[Keys.DATA_SAVER] ?: false,
            showLocalAudioFiles = p[Keys.SHOW_LOCAL_AUDIO] ?: true,
            alsoSaveToMusicFolder = p[Keys.DOWNLOAD_COPY_TO_MUSIC] ?: false,
            liquidGlassIntensity = (p[Keys.LIQUID_GLASS_INTENSITY] ?: 0.66f).coerceIn(0.0f, 1.0f),
            accentColorPreset = enumValues<AccentColorPreset>().firstOrNull { it.name == p[Keys.ACCENT_COLOR_PRESET] }
                ?: AccentColorPreset.TITANIUM_GREY,
            backgroundThemeMode = enumValues<BackgroundThemeMode>().firstOrNull { it.name == p[Keys.BACKGROUND_THEME_MODE] }
                ?: BackgroundThemeMode.OBSIDIAN_DARK,
            nowPlayingArtworkStyle = enumValues<NowPlayingArtworkStyle>().firstOrNull { it.name == p[Keys.NOW_PLAYING_ARTWORK_STYLE] }
                ?: NowPlayingArtworkStyle.FULL_BLEED,
            dynamicAmbientGlow = p[Keys.DYNAMIC_AMBIENT_GLOW] ?: true,
            sharp4kCoverMode = p[Keys.SHARP_4K_COVER_MODE] ?: true,
            listDensity = enumValues<ListDensityMode>().firstOrNull { it.name == p[Keys.LIST_DENSITY] }
                ?: ListDensityMode.COMFORTABLE,
            buttonShape = enumValues<ButtonShapeMode>().firstOrNull { it.name == p[Keys.BUTTON_SHAPE] }
                ?: ButtonShapeMode.PILL
        )
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = done }
    }

    suspend fun setAudioQuality(tier: AudioQualityTier) {
        context.trubblePrefsDataStore.edit { it[Keys.AUDIO_QUALITY] = tier.name }
    }

    suspend fun setVideoQuality(tier: VideoQualityTier) {
        context.trubblePrefsDataStore.edit { it[Keys.VIDEO_QUALITY] = tier.name }
    }

    suspend fun setDefaultSource(source: String) {
        context.trubblePrefsDataStore.edit { it[Keys.DEFAULT_SOURCE] = source }
    }

    suspend fun setAutoFetchLyrics(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.AUTO_FETCH_LYRICS] = enabled }
    }

    suspend fun setEqEnabled(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.EQ_ENABLED] = enabled }
    }

    suspend fun setEqualizer(preset: EqualizerPreset, customBands: List<Int>? = null) {
        context.trubblePrefsDataStore.edit {
            it[Keys.EQ_PRESET] = preset.name
            if (customBands != null && customBands.size == 5) {
                it[Keys.CUSTOM_EQ_BANDS] = customBands.map { v -> v.coerceIn(-12, 12) }.joinToString(",")
            }
        }
    }

    suspend fun setAudioFx(
        slowedReverb: Boolean? = null,
        reverbMix: Float? = null,
        bassBoost: Float? = null,
        virtualizer: Float? = null,
        speed: Float? = null,
        pitch: Float? = null
    ) {
        context.trubblePrefsDataStore.edit {
            if (slowedReverb != null) it[Keys.SLOWED_REVERB] = slowedReverb
            if (reverbMix != null) it[Keys.REVERB_MIX] = reverbMix.coerceIn(0f, 1f)
            if (bassBoost != null) it[Keys.BASS_BOOST] = bassBoost.coerceIn(0f, 1f)
            if (virtualizer != null) it[Keys.VIRTUALIZER] = virtualizer.coerceIn(0f, 1f)
            if (speed != null) it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f)
            if (pitch != null) it[Keys.PLAYBACK_PITCH] = pitch.coerceIn(0.75f, 1.25f)
        }
    }

    suspend fun setCrossfade(seconds: Int) {
        context.trubblePrefsDataStore.edit { it[Keys.CROSSFADE_SEC] = seconds.coerceIn(0, 12) }
    }

    suspend fun setGapless(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.GAPLESS] = enabled }
    }

    suspend fun setAutoplay(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.AUTOPLAY] = enabled }
    }

    suspend fun setAutoplayVariety(variety: AutoplayVariety) {
        context.trubblePrefsDataStore.edit { it[Keys.AUTOPLAY_VARIETY] = variety.name }
    }

    suspend fun setAllowExplicit(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.ALLOW_EXPLICIT] = enabled }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.trubblePrefsDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setPlaybackPitch(pitch: Float) {
        context.trubblePrefsDataStore.edit { it[Keys.PLAYBACK_PITCH] = pitch.coerceIn(0.75f, 1.25f) }
    }

    suspend fun setLanguage(language: String) {
        context.trubblePrefsDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun updateNotifications(newReleases: Boolean?, artists: Boolean?, playlists: Boolean?) {
        context.trubblePrefsDataStore.edit {
            if (newReleases != null) it[Keys.NOTIFY_NEW_RELEASES] = newReleases
            if (artists != null) it[Keys.NOTIFY_ARTISTS] = artists
            if (playlists != null) it[Keys.NOTIFY_PLAYLISTS] = playlists
        }
    }

    suspend fun setMusicRemindersEnabled(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.MUSIC_REMINDERS_ENABLED] = enabled }
    }

    suspend fun markNotificationPermissionAsked() {
        context.trubblePrefsDataStore.edit { it[Keys.NOTIFICATION_PERMISSION_ASKED] = true }
    }

    suspend fun updatePrivacy(privateSession: Boolean?, personalizedAds: Boolean?, wifiOnly: Boolean?) {
        context.trubblePrefsDataStore.edit {
            if (privateSession != null) it[Keys.PRIVATE_SESSION] = privateSession
            if (personalizedAds != null) it[Keys.PERSONALIZED_ADS] = personalizedAds
            if (wifiOnly != null) it[Keys.DOWNLOAD_WIFI_ONLY] = wifiOnly
        }
    }

    suspend fun setAutomixEnabled(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.AUTOMIX_ENABLED] = enabled }
    }

    suspend fun setAudioNormalization(enabled: Boolean, level: String? = null) {
        context.trubblePrefsDataStore.edit {
            it[Keys.AUDIO_NORMALIZATION] = enabled
            if (level != null) it[Keys.NORMALIZATION_LEVEL] = level
        }
    }

    suspend fun setMonoAudioEnabled(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.MONO_AUDIO] = enabled }
    }

    suspend fun setWifiStreamingQuality(quality: String) {
        context.trubblePrefsDataStore.edit { it[Keys.WIFI_STREAMING_QUALITY] = quality }
    }

    suspend fun setCellularStreamingQuality(quality: String) {
        context.trubblePrefsDataStore.edit { it[Keys.CELLULAR_STREAMING_QUALITY] = quality }
    }

    suspend fun setAutoAdjustQuality(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.AUTO_ADJUST_QUALITY] = enabled }
    }

    suspend fun setDataSaverEnabled(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.DATA_SAVER] = enabled }
    }

    suspend fun setShowLocalAudioFiles(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.SHOW_LOCAL_AUDIO] = enabled }
    }

    suspend fun setAlsoSaveToMusicFolder(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.DOWNLOAD_COPY_TO_MUSIC] = enabled }
    }

    /**
     * One-time startup migration wiping any previously stored Discord tokens, settings,
     * AndroidKeyStore alias, SharedPreferences entries, and WebView cookies.
     */
    suspend fun runOneTimeLegacyCleanup() {
        var alreadyDone = false
        context.trubblePrefsDataStore.edit { prefs ->
            alreadyDone = prefs[Keys.LEGACY_CLEANUP_V1_DONE] == true
            if (!alreadyDone) {
                listOf(
                    booleanPreferencesKey("discord_rpc_enabled"),
                    stringPreferencesKey("discord_token"),
                    stringPreferencesKey("discord_username"),
                    stringPreferencesKey("discord_application_id"),
                    stringPreferencesKey("discord_cover_mode")
                ).forEach { prefs.remove(it) }
                prefs[Keys.LEGACY_CLEANUP_V1_DONE] = true
            }
        }
        if (alreadyDone) return

        // Wipe matching keys from any SharedPreferences / EncryptedSharedPreferences XML files
        runCatching {
            val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
            if (prefsDir.exists() && prefsDir.isDirectory) {
                prefsDir.listFiles { f -> f.isFile && f.name.endsWith(".xml") }?.forEach { file ->
                    val name = file.name.removeSuffix(".xml")
                    val sp = context.getSharedPreferences(name, Context.MODE_PRIVATE)
                    val matchingKeys = sp.all.keys.filter { it.contains("discord", ignoreCase = true) }
                    if (matchingKeys.isNotEmpty()) {
                        val editor = sp.edit()
                        matchingKeys.forEach { editor.remove(it) }
                        editor.apply()
                    }
                    if (name.contains("discord", ignoreCase = true)) {
                        sp.edit().clear().apply()
                        file.delete()
                    }
                }
            }
        }.onFailure { err ->
            Log.w("TrubbleCleanup", "SharedPreferences cleanup warning: ${err.message}")
        }

        // Remove legacy AndroidKeyStore key alias if present
        runCatching {
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            val alias = "trubble_discord_session_aes_key"
            if (ks.containsAlias(alias)) {
                ks.deleteEntry(alias)
            }
        }.onFailure { err ->
            Log.w("TrubbleCleanup", "KeyStore cleanup warning: ${err.message}")
        }

        // Clear any discord.com cookies from WebView CookieManager on the main thread
        Handler(Looper.getMainLooper()).post {
            runCatching {
                val cm = CookieManager.getInstance()
                val origins = listOf(
                    "https://discord.com",
                    "https://www.discord.com",
                    "https://canary.discord.com",
                    "https://ptb.discord.com"
                )
                origins.forEach { origin ->
                    val cookieStr = cm.getCookie(origin)
                    if (!cookieStr.isNullOrBlank()) {
                        cookieStr.split(";").forEach { pair ->
                            val key = pair.substringBefore("=").trim()
                            if (key.isNotEmpty()) {
                                cm.setCookie(origin, "$key=; Max-Age=0; Path=/; Domain=.discord.com")
                                cm.setCookie(origin, "$key=; Max-Age=0; Path=/")
                            }
                        }
                    }
                }
                cm.flush()
            }.onFailure { err ->
                Log.w("TrubbleCleanup", "CookieManager cleanup warning: ${err.message}")
            }
        }
    }

    suspend fun setLiquidGlassIntensity(intensity: Float) {
        context.trubblePrefsDataStore.edit {
            it[Keys.LIQUID_GLASS_INTENSITY] = intensity.coerceIn(0.0f, 1.0f)
        }
    }

    suspend fun setAccentColorPreset(preset: AccentColorPreset) {
        context.trubblePrefsDataStore.edit { it[Keys.ACCENT_COLOR_PRESET] = preset.name }
    }

    suspend fun setBackgroundThemeMode(mode: BackgroundThemeMode) {
        context.trubblePrefsDataStore.edit { it[Keys.BACKGROUND_THEME_MODE] = mode.name }
    }

    suspend fun setNowPlayingArtworkStyle(style: NowPlayingArtworkStyle) {
        context.trubblePrefsDataStore.edit { it[Keys.NOW_PLAYING_ARTWORK_STYLE] = style.name }
    }

    suspend fun setDynamicAmbientGlow(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.DYNAMIC_AMBIENT_GLOW] = enabled }
    }

    suspend fun setSharp4kCoverMode(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.SHARP_4K_COVER_MODE] = enabled }
    }

    suspend fun setListDensity(density: ListDensityMode) {
        context.trubblePrefsDataStore.edit { it[Keys.LIST_DENSITY] = density.name }
    }

    suspend fun setButtonShape(shape: ButtonShapeMode) {
        context.trubblePrefsDataStore.edit { it[Keys.BUTTON_SHAPE] = shape.name }
    }

    suspend fun resetAll() {
        context.trubblePrefsDataStore.edit { it.clear() }
    }
}
