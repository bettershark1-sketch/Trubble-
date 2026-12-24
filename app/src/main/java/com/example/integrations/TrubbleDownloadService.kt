package com.example.integrations

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground service (`dataSync`) keeping offline downloads running in the background with a live
 * progress notification showing title, percentage, speed (MB/s), queue count, and a Cancel action.
 */
class TrubbleDownloadService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val engine = TrubbleDownloadEngine.getInstance(applicationContext)
        if (intent?.action == ACTION_CANCEL_ALL) {
            engine.cancelAllActive()
            stopForegroundSafely()
            stopSelf()
            return START_NOT_STICKY
        }

        val initialNotif = buildNotification(engine.notificationState.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                initialNotif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotif)
        }

        if (collectorJob == null) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            collectorJob = scope.launch {
                engine.notificationState.collectLatest { snap ->
                    if (!snap.isRunning) {
                        stopForegroundSafely()
                        stopSelf()
                    } else {
                        nm.notify(NOTIFICATION_ID, buildNotification(snap))
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        collectorJob?.cancel()
        collectorJob = null
        scope.cancel()
        super.onDestroy()
    }

    private fun stopForegroundSafely() {
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun buildNotification(snap: DownloadNotificationSnapshot): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(this, TrubbleDownloadService::class.java).apply {
            action = ACTION_CANCEL_ALL
        }
        val cancelPi = PendingIntent.getService(
            this,
            1,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val speedText = if (snap.speedBytesPerSec > 0L) {
            val mbps = snap.speedBytesPerSec / (1024.0 * 1024.0)
            if (mbps >= 0.1) String.format(Locale.US, " · %.1f MB/s", mbps)
            else String.format(Locale.US, " · %d KB/s", snap.speedBytesPerSec / 1024L)
        } else ""

        val queueSuffix = if (snap.queuedCount > 0) " (+${snap.queuedCount} queued)" else ""
        val title = snap.currentTitle.ifBlank { "Preparing download..." }
        val text = "${snap.progressPercent}%$speedText$queueSuffix"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_trubble_note)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentPi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, snap.progressPercent.coerceIn(0, 100), snap.progressPercent == 0)
            .addAction(0, "Cancel", cancelPi)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "trubble_downloads"
        private const val NOTIFICATION_ID = 4407
        private const val ACTION_START = "com.example.action.DOWNLOAD_START"
        private const val ACTION_CANCEL_ALL = "com.example.action.DOWNLOAD_CANCEL_ALL"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Offline Downloads",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Shows progress for offline song downloads"
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }

        fun start(context: Context) {
            runCatching {
                ensureChannel(context)
                val intent = Intent(context, TrubbleDownloadService::class.java).apply {
                    action = ACTION_START
                }
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stopIfIdle(context: Context) {
            runCatching {
                context.stopService(Intent(context, TrubbleDownloadService::class.java))
            }
        }
    }
}
