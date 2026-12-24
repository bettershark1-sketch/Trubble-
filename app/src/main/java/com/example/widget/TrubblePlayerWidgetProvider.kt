package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.model.Track
import com.example.data.provider.TrubbleNetwork
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.Request
import java.util.Locale

/**
 * Sleek pill-shaped Android Home Screen Widget for Trubble.
 * Displays rounded album artwork, song title, artist, Vibrant Orange progress bar,
 * elapsed/total timestamps, and Previous / Play-Pause / Next / Audio Output buttons.
 */
class TrubblePlayerWidgetProvider : AppWidgetProvider() {

    enum class WidgetAction {
        PLAY_PAUSE,
        NEXT,
        PREVIOUS
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        renderCurrentSnapshot(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_PLAY_PAUSE -> dispatchPlaybackAction(context, WidgetAction.PLAY_PAUSE)
            ACTION_WIDGET_NEXT -> dispatchPlaybackAction(context, WidgetAction.NEXT)
            ACTION_WIDGET_PREV -> dispatchPlaybackAction(context, WidgetAction.PREVIOUS)
            ACTION_WIDGET_OUTPUT -> openAudioOutputChooser(context)
        }
    }

    private fun dispatchPlaybackAction(context: Context, action: WidgetAction) {
        val handler = onWidgetAction
        if (handler != null) {
            handler.invoke(action)
        } else {
            // App process is cold — launch MainActivity so user immediately lands in Trubble
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            runCatching { context.startActivity(launchIntent) }
        }
    }

    private fun openAudioOutputChooser(context: Context) {
        // Prefer Android's native Volume/Media Output panel, with safe fallback to Bluetooth/Sound settings
        val panelIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_VOLUME).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        } else {
            Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        }
        val opened = runCatching { context.startActivity(panelIntent) }.isSuccess
        if (!opened) {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am?.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
        }
    }

    companion object {
        const val ACTION_WIDGET_PLAY_PAUSE = "com.example.widget.ACTION_PLAY_PAUSE"
        const val ACTION_WIDGET_NEXT = "com.example.widget.ACTION_NEXT"
        const val ACTION_WIDGET_PREV = "com.example.widget.ACTION_PREV"
        const val ACTION_WIDGET_OUTPUT = "com.example.widget.ACTION_OUTPUT"

        @Volatile
        var onWidgetAction: ((WidgetAction) -> Unit)? = null

        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val artClient by lazy { TrubbleNetwork.buildMobileHardenedClient(connectTimeoutSec = 6L, readTimeoutSec = 8L) }

        @Volatile
        private var lastTitle: String = "Trubble"
        @Volatile
        private var lastArtist: String = "Tap to play music"
        @Volatile
        private var lastArtworkUrl: String? = null
        @Volatile
        private var lastIsPlaying: Boolean = false
        @Volatile
        private var lastPositionMs: Long = 0L
        @Volatile
        private var lastDurationMs: Long = 0L

        @Volatile
        private var cachedArtUrl: String? = null
        @Volatile
        private var cachedArtBitmap: Bitmap? = null
        @Volatile
        private var artLoadingUrl: String? = null

        fun updateAllWidgets(
            context: Context,
            track: Track?,
            isPlaying: Boolean,
            positionMs: Long,
            durationMs: Long
        ) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = manager.getAppWidgetIds(ComponentName(appCtx, TrubblePlayerWidgetProvider::class.java))
            if (ids.isEmpty()) return

            lastTitle = track?.title?.takeIf { it.isNotBlank() } ?: "Trubble"
            lastArtist = track?.artistName?.takeIf { it.isNotBlank() } ?: "Tap to play music"
            lastArtworkUrl = track?.artworkUrl?.takeIf { it.startsWith("http", ignoreCase = true) }
            lastIsPlaying = isPlaying
            lastPositionMs = positionMs.coerceAtLeast(0L)
            lastDurationMs = durationMs.coerceAtLeast(track?.durationMs ?: 0L)

            renderCurrentSnapshot(appCtx, manager, ids)

            val artUrl = lastArtworkUrl
            if (artUrl != null && artUrl != cachedArtUrl && artUrl != artLoadingUrl) {
                artLoadingUrl = artUrl
                widgetScope.launch {
                    val bmp = fetchRoundedArtwork(artUrl)
                    if (artLoadingUrl == artUrl) artLoadingUrl = null
                    if (bmp != null) {
                        cachedArtUrl = artUrl
                        cachedArtBitmap = bmp
                        if (lastArtworkUrl == artUrl) {
                            val freshIds = manager.getAppWidgetIds(
                                ComponentName(appCtx, TrubblePlayerWidgetProvider::class.java)
                            )
                            if (freshIds.isNotEmpty()) {
                                renderCurrentSnapshot(appCtx, manager, freshIds)
                            }
                        }
                    }
                }
            }
        }

        private fun renderCurrentSnapshot(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_trubble_player)

            views.setTextViewText(R.id.widget_song_title, lastTitle)
            views.setTextViewText(R.id.widget_artist_name, lastArtist)
            views.setTextViewText(R.id.widget_time_elapsed, formatWidgetTime(lastPositionMs))
            views.setTextViewText(R.id.widget_time_total, formatWidgetTime(lastDurationMs))

            val progressMax = 1000
            val progressVal = if (lastDurationMs > 0L) {
                ((lastPositionMs.toDouble() / lastDurationMs.toDouble()) * progressMax)
                    .toInt()
                    .coerceIn(0, progressMax)
            } else {
                0
            }
            views.setProgressBar(R.id.widget_progress_bar, progressMax, progressVal, false)

            views.setImageViewResource(
                R.id.widget_btn_play_pause,
                if (lastIsPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )

            val bmp = if (lastArtworkUrl != null && lastArtworkUrl == cachedArtUrl) cachedArtBitmap else null
            if (bmp != null && !bmp.isRecycled) {
                views.setImageViewBitmap(R.id.widget_album_art, bmp)
            } else {
                views.setImageViewResource(R.id.widget_album_art, R.drawable.trubble_icon_1024)
            }

            // Tap artwork or title/artist area -> open Trubble app
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                1001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppPending)
            views.setOnClickPendingIntent(R.id.widget_album_art, openAppPending)
            views.setOnClickPendingIntent(R.id.widget_meta_container, openAppPending)

            // Playback controls
            views.setOnClickPendingIntent(
                R.id.widget_btn_prev,
                buildBroadcastPendingIntent(context, ACTION_WIDGET_PREV, 1002)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_play_pause,
                buildBroadcastPendingIntent(context, ACTION_WIDGET_PLAY_PAUSE, 1003)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_next,
                buildBroadcastPendingIntent(context, ACTION_WIDGET_NEXT, 1004)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_output,
                buildBroadcastPendingIntent(context, ACTION_WIDGET_OUTPUT, 1005)
            )

            runCatching {
                appWidgetIds.forEach { widgetId ->
                    manager.updateAppWidget(widgetId, views)
                }
            }
        }

        private fun buildBroadcastPendingIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, TrubblePlayerWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun fetchRoundedArtwork(url: String): Bitmap? = runCatching {
            val req = Request.Builder().url(url).get().build()
            artClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val bytes = resp.body?.bytes() ?: return@use null
                val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@use null
                val sizePx = 192
                val square = Bitmap.createScaledBitmap(raw, sizePx, sizePx, true)
                if (square != raw) raw.recycle()
                val rounded = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(rounded)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                val rect = Rect(0, 0, sizePx, sizePx)
                val rectF = RectF(rect)
                val radiusPx = 36f // Crisp 12dp look on xhdpi/xxhdpi
                canvas.drawARGB(0, 0, 0, 0)
                canvas.drawRoundRect(rectF, radiusPx, radiusPx, paint)
                paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
                canvas.drawBitmap(square, rect, rect, paint)
                square.recycle()
                rounded
            }
        }.getOrNull()

        private fun formatWidgetTime(ms: Long): String {
            val totalSeconds = (ms.coerceAtLeast(0L) / 1000L).toInt()
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }
}
