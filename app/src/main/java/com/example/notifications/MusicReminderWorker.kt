package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.TrubblePreferencesStore
import com.example.util.AppLogger
import kotlinx.coroutines.flow.first

/**
 * WorkManager background worker that fires periodically every ~4 to 6 hours
 * even when the app is closed or in the background, honoring the user's
 * Settings toggle and Android notification permission state.
 */
class MusicReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val prefs = TrubblePreferencesStore(applicationContext).preferencesFlow.first()
            if (!prefs.musicRemindersEnabled) {
                AppLogger.d("MusicReminderWorker", "Music reminders disabled by user; skipping.")
                return Result.success()
            }
            TrubbleReminderNotifications.showNextReminder(applicationContext)
            Result.success()
        } catch (e: Exception) {
            AppLogger.w("MusicReminderWorker", "Periodic reminder worker error: ${e.message}")
            Result.success()
        }
    }
}
