package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.util.AppLogger
import java.util.Calendar

data class ReminderMessage(
    val title: String,
    val body: String
)

/**
 * Manages Trubble's high-importance notification channel (`trubble_reminders`),
 * one-time first-launch Welcome notification (`welcome_notif_sent`), and rotating
 * periodic background reminders with deep-launch into Trubble.
 */
object TrubbleReminderNotifications {

    private const val TAG = "TrubbleReminders"
    const val CHANNEL_ID = "trubble_reminders"
    private const val CHANNEL_NAME = "Trubble Music Reminders"
    private const val CHANNEL_DESC = "Welcome alerts, trending song drops, mood prompts, and recently played reminders"
    private const val WELCOME_NOTIFICATION_ID = 4107
    private const val REMINDER_NOTIFICATION_ID = 4108
    private const val PREFS_NAME = "trubble_reminder_state"
    private const val KEY_WELCOME_NOTIF_SENT = "welcome_notif_sent"
    private const val KEY_ROTATION_INDEX = "rotation_index"
    private const val KEY_LAST_TRACK_TITLE = "last_track_title"
    private const val KEY_LAST_TRACK_ARTIST = "last_track_artist"
    const val EXTRA_OPENED_FROM_REMINDER = "extra_opened_from_reminder"

    private const val ELECTRIC_INDIGO_INT = 0xFFD4D4D8.toInt()

    private val generalMessages = listOf(
        ReminderMessage(
            title = "Need a quick music break? 🎧",
            body = "Take five minutes with fresh trending tracks curated for your vibe on Trubble."
        ),
        ReminderMessage(
            title = "Trending hits are waiting",
            body = "Top 50 India, Punjabi anthems, and Global Viral tracks are ready to play."
        ),
        ReminderMessage(
            title = "Your soundtrack misses you",
            body = "Jump back into Trubble for seamless full-length music and synced lyrics."
        ),
        ReminderMessage(
            title = "Discover something new today",
            body = "Explore hand-picked New Releases and Song Mixes tailored to your mood."
        ),
        ReminderMessage(
            title = "Press play & unwind",
            body = "Plug in your headphones and let Smart Auto-Play keep the good music flowing."
        ),
        ReminderMessage(
            title = "Sing along with synced lyrics",
            body = "Open Trubble and vibe to your favorite Bollywood, Punjabi, and Pop hits."
        )
    )

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = CHANNEL_DESC
            enableVibration(true)
            enableLights(true)
            lightColor = ELECTRIC_INDIGO_INT
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun isWelcomeNotificationSent(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_WELCOME_NOTIF_SENT, false)
    }

    /**
     * Fires the instant first-launch welcome notification once right after permission is granted
     * (or immediately on Android 12 and below).
     */
    fun triggerWelcomeNotificationIfNeeded(context: Context): Boolean {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_WELCOME_NOTIF_SENT, false)) {
            return false
        }
        if (!hasNotificationPermission(appContext)) {
            return false
        }

        val posted = postNotification(
            context = appContext,
            notificationId = WELCOME_NOTIFICATION_ID,
            title = "Welcome to Trubble! 🎧",
            body = "Your vibe is ready — tap to start listening."
        )
        if (posted) {
            prefs.edit().putBoolean(KEY_WELCOME_NOTIF_SENT, true).apply()
            AppLogger.d(TAG, "Posted first-launch welcome notification")
        }
        return posted
    }

    fun saveLastPlayedTrack(context: Context, title: String, artist: String) {
        val cleanTitle = title.trim()
        val cleanArtist = artist.trim()
        if (cleanTitle.isBlank()) return
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_TRACK_TITLE, cleanTitle)
            .putString(KEY_LAST_TRACK_ARTIST, cleanArtist)
            .apply()
    }

    fun showNextReminder(context: Context): Boolean {
        val appContext = context.applicationContext
        if (!hasNotificationPermission(appContext)) {
            AppLogger.d(TAG, "Skipping periodic reminder: notification permission not granted")
            return false
        }
        val message = pickNextRotatingMessage(appContext)
        return postNotification(
            context = appContext,
            notificationId = REMINDER_NOTIFICATION_ID,
            title = message.title,
            body = message.body
        )
    }

    private fun postNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ): Boolean {
        val appContext = context.applicationContext
        ensureChannel(appContext)

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPENED_FROM_REMINDER, true)
        }

        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val contentPendingIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            launchIntent,
            pendingIntentFlags
        )

        val largeIcon = runCatching {
            BitmapFactory.decodeResource(appContext.resources, R.drawable.trubble_icon_1024)
        }.getOrNull()

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_trubble_note)
            .setLargeIcon(largeIcon)
            .setColor(ELECTRIC_INDIGO_INT)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(appContext).notify(notificationId, notification)
            true
        } catch (se: SecurityException) {
            AppLogger.w(TAG, "Notification permission denied at post time: ${se.message}")
            false
        } catch (e: Exception) {
            AppLogger.w(TAG, "Failed to post notification: ${e.message}")
            false
        }
    }

    private fun pickNextRotatingMessage(context: Context): ReminderMessage {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val index = prefs.getInt(KEY_ROTATION_INDEX, 0)
        prefs.edit().putInt(KEY_ROTATION_INDEX, (index + 1) % 1000).apply()

        val lastTitle = prefs.getString(KEY_LAST_TRACK_TITLE, null)?.takeIf { it.isNotBlank() }
        val lastArtist = prefs.getString(KEY_LAST_TRACK_ARTIST, null)?.takeIf { it.isNotBlank() }

        if (index % 3 == 1 && lastTitle != null) {
            val byPart = if (lastArtist != null) " by $lastArtist" else ""
            return ReminderMessage(
                title = "Back for \"$lastTitle\"?",
                body = "Continue vibing to $lastTitle$byPart or explore similar songs on Trubble."
            )
        }

        if (index % 3 == 2) {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            return when (hour) {
                in 5..11 -> ReminderMessage(
                    title = "Start your morning with music",
                    body = "Kick off the day with upbeat hits and fresh New Releases on Trubble."
                )
                in 12..16 -> ReminderMessage(
                    title = "Need a quick music break?",
                    body = "Recharge your afternoon with trending melodies and smooth focus beats."
                )
                in 17..20 -> ReminderMessage(
                    title = "Evening chill vibes are ready",
                    body = "Unwind after a busy day with romantic ballads, Punjabi grooves, and acoustic mixes."
                )
                else -> ReminderMessage(
                    title = "Late night Lo-Fi & Chill",
                    body = "Settle in with calm late-night vibes and synced lyrics on Trubble."
                )
            }
        }

        return generalMessages[index % generalMessages.size]
    }
}
