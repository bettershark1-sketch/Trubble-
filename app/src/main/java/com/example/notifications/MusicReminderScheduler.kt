package com.example.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.util.AppLogger
import java.util.concurrent.TimeUnit

/**
 * Schedules or cancels Trubble's periodic music reminder worker (every ~4 to 6 hours)
 * via AndroidX WorkManager so notifications work reliably in the background and after app close.
 */
object MusicReminderScheduler {

    private const val TAG = "MusicReminderScheduler"
    private const val UNIQUE_WORK_NAME = "trubble_periodic_music_reminders"
    private const val REPEAT_INTERVAL_HOURS = 5L
    private const val FLEX_INTERVAL_HOURS = 1L
    private const val INITIAL_DELAY_HOURS = 4L

    fun syncSchedule(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        TrubbleReminderNotifications.ensureChannel(appContext)
        val workManager = WorkManager.getInstance(appContext)
        if (!enabled) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            AppLogger.d(TAG, "Cancelled periodic music reminder schedule")
            return
        }

        val request = PeriodicWorkRequestBuilder<MusicReminderWorker>(
            REPEAT_INTERVAL_HOURS,
            TimeUnit.HOURS,
            FLEX_INTERVAL_HOURS,
            TimeUnit.HOURS
        )
            .setInitialDelay(INITIAL_DELAY_HOURS, TimeUnit.HOURS)
            .addTag(UNIQUE_WORK_NAME)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
        AppLogger.d(TAG, "Ensured periodic music reminder schedule (every 4-6h)")
    }
}
