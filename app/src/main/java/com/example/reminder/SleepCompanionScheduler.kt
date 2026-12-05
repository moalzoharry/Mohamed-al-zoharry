package com.example.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

data class SleepCompanionSettings(
    val isReminderEnabled: Boolean = false,
    val hour: Int = 22,
    val minute: Int = 30
)

object SleepCompanionScheduler {
    const val CHANNEL_ID = "sleep_companion_channel"
    const val NOTIFICATION_ID = 6701
    const val ACTION_OPEN_SLEEP_COMPANION = "com.example.quran.ACTION_OPEN_SLEEP_COMPANION"
    private const val PREFS_NAME = "sleep_companion_prefs"

    fun loadSettings(context: Context): SleepCompanionSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return SleepCompanionSettings(
            isReminderEnabled = prefs.getBoolean("reminder_enabled", false),
            hour = prefs.getInt("reminder_hour", 22),
            minute = prefs.getInt("reminder_minute", 30)
        )
    }

    fun saveAndSchedule(context: Context, settings: SleepCompanionSettings) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean("reminder_enabled", settings.isReminderEnabled)
            .putInt("reminder_hour", settings.hour)
            .putInt("reminder_minute", settings.minute)
            .apply()

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, SleepCompanionAlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            6702,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!settings.isReminderEnabled) {
            alarmManager.cancel(pending)
            return
        }

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, settings.hour)
            set(Calendar.MINUTE, settings.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pending)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pending)
            }
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pending)
        }
    }

    fun showNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "رفيق النوم النبوي (الملك والكرسي)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تذكير قبل النوم بقراءة أو سماع سورة الملك وآية الكرسي وخواتيم البقرة"
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_SLEEP_COMPANION
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            6703,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = "لا تنم قبل تحصيل الحصن النبوي: سورة الملك (المانعة من عذاب القبر) • آية الكرسي • خواتيم البقرة • المعوذات وأذكار النوم 🌙"

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_furqan_mosque)
            .setColor(0xFF0B6B46.toInt())
            .setContentTitle("رفيق النوم النبوي 🌙 — سورة الملك وآية الكرسي")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_media_play, "فتح رفيق النوم 🌙", openPending)

        com.example.prayer.AdhanSettingsStore.getRoyalLargeIconBitmap(context)?.let { builder.setLargeIcon(it) }
        NotificationPolicyManager.applyAutoDismissTimeout(context, builder, isPersistent = false)

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {}
    }
}

class SleepCompanionAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        SleepCompanionScheduler.showNotification(context)
        val current = SleepCompanionScheduler.loadSettings(context)
        if (current.isReminderEnabled) {
            SleepCompanionScheduler.saveAndSchedule(context, current)
        }
    }
}
