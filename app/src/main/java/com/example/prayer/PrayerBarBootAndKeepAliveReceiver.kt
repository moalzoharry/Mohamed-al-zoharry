package com.example.prayer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.reminder.DailyWirdScheduler
import com.example.reminder.IslamicOccasionsScheduler
import com.example.reminder.NotificationPolicyManager
import com.example.reminder.PeriodicDhikrScheduler
import com.example.reminder.WirdCompanionScheduler
import com.example.tasbih.LockScreenTasbihManager
import com.example.tasbih.TasbihSharedController

/**
 * Ensures the persistent notification bar, lock-screen prayer bar, tasbih bar,
 * and all prayer/dhikr/wird alarms survive device restarts, app updates, time changes,
 * process kills, and accidental swipe-dismissals on Android 14+.
 */
class PrayerBarBootAndKeepAliveReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val appCtx = context.applicationContext
        val pendingResult = goAsync()

        Thread {
            try {
                when (action) {
                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_MY_PACKAGE_REPLACED,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED,
                    "android.intent.action.QUICKBOOT_POWERON",
                    "com.htc.intent.action.QUICKBOOT_POWERON",
                    "android.intent.action.REBOOT" -> {
                        restoreEverythingAfterBootOrTimeChange(appCtx)
                    }
                    ACTION_RESTORE_PRAYER_BAR -> {
                        // Triggered by notification deleteIntent (accidental swipe on Android 14+)
                        if (LockScreenPrayerManager.isEnabled(appCtx) && canAutoRestoreNow(appCtx, KEY_LAST_PRAYER_RESTORE_MS)) {
                            LockScreenPrayerManager.resetSignature()
                            LockScreenPrayerManager.ensureVisibleStandalone(appCtx, force = true)
                        }
                        scheduleKeepAlive(appCtx)
                    }
                    ACTION_KEEP_ALIVE_TICK -> {
                        // Periodic watchdog: if bar or tasbih was cleared by OEM cleaner, bring it right back
                        LockScreenPrayerManager.ensureVisibleStandalone(appCtx, force = false)
                        restoreTasbihBarIfEnabled(appCtx)
                        try {
                            com.example.widget.PrayerTimesWidgetProvider.updateAllWidgets(appCtx)
                        } catch (_: Exception) {}
                        scheduleKeepAlive(appCtx)
                    }
                }
            } catch (_: Exception) {
                // Prevent crash inside broadcast thread
            } finally {
                try {
                    pendingResult.finish()
                } catch (_: Exception) {}
            }
        }.start()
    }

    private fun restoreEverythingAfterBootOrTimeChange(context: Context) {
        // 1. Immediately restore the persistent prayer bar on status bar & lock screen
        LockScreenPrayerManager.resetSignature()
        LockScreenPrayerManager.ensureVisibleStandalone(context, force = true)

        // 2. Restore lock screen Tasbih bar if user had it enabled
        restoreTasbihBarIfEnabled(context)

        // 3. Reschedule all prayer & reminder alarms
        PrayerAlarmScheduler.rescheduleAll(context)
        WirdCompanionScheduler.scheduleDailyWirds(context)
        NotificationPolicyManager.schedulePersistentSurahReminders(context)
        IslamicOccasionsScheduler.scheduleAll(context)

        try {
            val repo = com.example.data.repository.QuranRepository(context)
            val dailyWird = repo.loadDailyWirdReminder()
            if (dailyWird.isEnabled) {
                DailyWirdScheduler.schedule(context, dailyWird)
            }
            val periodicDhikr = repo.loadPeriodicDhikrReminder()
            if (periodicDhikr.isEnabled) {
                PeriodicDhikrScheduler.schedule(context, periodicDhikr)
            }
        } catch (_: Exception) {}

        // 4. Refresh home-screen widgets
        try {
            com.example.widget.PrayerTimesWidgetProvider.updateAllWidgets(context)
        } catch (_: Exception) {}

        // 5. Arm periodic keep-alive watchdog
        scheduleKeepAlive(context)
    }

    private fun restoreTasbihBarIfEnabled(context: Context) {
        try {
            val sm = TasbihSharedController.ensureInitialized(context)
            if (sm.isLockScreenTasbihEnabled.value) {
                LockScreenTasbihManager.update(context)
            }
        } catch (_: Exception) {}
    }

    companion object {
        const val ACTION_RESTORE_PRAYER_BAR = "com.example.prayer.ACTION_RESTORE_PRAYER_BAR"
        const val ACTION_KEEP_ALIVE_TICK = "com.example.prayer.ACTION_KEEP_ALIVE_TICK"

        private const val REQUEST_CODE_KEEP_ALIVE = 88901
        private const val KEEP_ALIVE_INTERVAL_MS = 20L * 60L * 1000L // Every 20 minutes
        private const val PREFS_NAME = "prayer_bar_prefs"
        private const val KEY_LAST_PRAYER_RESTORE_MS = "last_prayer_restore_ms"

        private fun canAutoRestoreNow(context: Context, key: String): Boolean {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val last = prefs.getLong(key, 0L)
            // Guard against tight loops if system revokes notification visibility
            if (now - last < 2_000L) return false
            prefs.edit().putLong(key, now).apply()
            return true
        }

        fun scheduleKeepAlive(context: Context) {
            if (!LockScreenPrayerManager.isEnabled(context)) {
                cancelKeepAlive(context)
                return
            }

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, PrayerBarBootAndKeepAliveReceiver::class.java).apply {
                action = ACTION_KEEP_ALIVE_TICK
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_KEEP_ALIVE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val now = System.currentTimeMillis()
            var nextTriggerAt = now + KEEP_ALIVE_INTERVAL_MS

            // Also align with the next prayer transition (+3s) so the notification updates promptly
            try {
                val schedule = PrayerTimesRepository.buildScheduleStandalone(context)
                val nextPrayerMs = schedule.nextPrayer?.timestampMillis ?: 0L
                if (nextPrayerMs > now && nextPrayerMs + 3_000L < nextTriggerAt) {
                    nextTriggerAt = nextPrayerMs + 3_000L
                }
            } catch (_: Exception) {}

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTriggerAt, pendingIntent)
                } else {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, nextTriggerAt, pendingIntent)
                }
            } catch (_: Exception) {}
        }

        fun cancelKeepAlive(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, PrayerBarBootAndKeepAliveReceiver::class.java).apply {
                action = ACTION_KEEP_ALIVE_TICK
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_KEEP_ALIVE,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }
}
