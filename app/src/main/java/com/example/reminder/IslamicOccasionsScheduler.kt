package com.example.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.IslamicOccasionSettings
import com.example.data.model.IslamicOccasionType
import com.example.prayer.AdhanSettingsStore
import java.util.Calendar

object IslamicOccasionsScheduler {

    private const val TAG = "IslamicOccasions"
    const val CHANNEL_ID = "islamic_occasions_channel"
    private const val PREFS_NAME = "islamic_occasions_prefs"

    private const val KEY_MON_THU = "key_mon_thu"
    private const val KEY_WHITE_DAYS = "key_white_days"
    private const val KEY_SEASONS = "key_seasons"
    private const val KEY_EID_TAKBEER = "key_eid_takbeer"
    private const val KEY_DUAA_LIVING_DEAD = "key_duaa_living_dead"

    fun getSettings(context: Context): IslamicOccasionSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return IslamicOccasionSettings(
            remindMondayThursdayFasting = prefs.getBoolean(KEY_MON_THU, true),
            remindWhiteDaysFasting = prefs.getBoolean(KEY_WHITE_DAYS, true),
            remindSeasonsRamadanEid = prefs.getBoolean(KEY_SEASONS, true),
            autoPlayEidTakbeerat = prefs.getBoolean(KEY_EID_TAKBEER, true),
            remindDuaaLivingDeceased = prefs.getBoolean(KEY_DUAA_LIVING_DEAD, true)
        )
    }

    fun saveSettings(context: Context, settings: IslamicOccasionSettings) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_MON_THU, settings.remindMondayThursdayFasting)
            .putBoolean(KEY_WHITE_DAYS, settings.remindWhiteDaysFasting)
            .putBoolean(KEY_SEASONS, settings.remindSeasonsRamadanEid)
            .putBoolean(KEY_EID_TAKBEER, settings.autoPlayEidTakbeerat)
            .putBoolean(KEY_DUAA_LIVING_DEAD, settings.remindDuaaLivingDeceased)
            .apply()

        // Re-schedule alarms
        scheduleAll(context)
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "مناسبات وسنن الصيام والعيدين"
            val descriptionText = "تنبيهات صيام الاثنين والخميس، الأيام البيض، مواسم رمضان والعيد وتكبيرات العيد"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 200, 300)
                val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                setSound(
                    soundUri,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    fun scheduleAll(context: Context) {
        val settings = getSettings(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        // 1. Sunday evening 20:30 (for Monday fasting)
        if (settings.remindMondayThursdayFasting) {
            scheduleWeekly(context, alarmManager, Calendar.SUNDAY, 20, 30, IslamicOccasionType.MONDAY_FASTING, 5001)
            scheduleWeekly(context, alarmManager, Calendar.WEDNESDAY, 20, 30, IslamicOccasionType.THURSDAY_FASTING, 5002)
        } else {
            cancelAlarm(context, alarmManager, 5001)
            cancelAlarm(context, alarmManager, 5002)
        }
    }

    private fun scheduleWeekly(
        context: Context,
        alarmManager: AlarmManager,
        targetDayOfWeek: Int,
        hour: Int,
        minute: Int,
        type: IslamicOccasionType,
        requestCode: Int
    ) {
        val intent = Intent(context, IslamicOccasionAlarmReceiver::class.java).apply {
            putExtra("OCCASION_TYPE", type.name)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.DAY_OF_WEEK, targetDayOfWeek)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.WEEK_OF_YEAR, 1)
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
            }
        } catch (e: Exception) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
        }
    }

    private fun cancelAlarm(context: Context, alarmManager: AlarmManager, requestCode: Int) {
        val intent = Intent(context, IslamicOccasionAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun showNotification(context: Context, occasionType: IslamicOccasionType, isTest: Boolean = false) {
        createNotificationChannel(context)
        val settings = getSettings(context)

        val notifId = when (occasionType) {
            IslamicOccasionType.MONDAY_FASTING -> 6001
            IslamicOccasionType.THURSDAY_FASTING -> 6002
            IslamicOccasionType.WHITE_DAYS_FASTING -> 6003
            IslamicOccasionType.RAMADAN_EVE -> 6004
            IslamicOccasionType.DAY_OF_ARAFAH -> 6005
            IslamicOccasionType.EID_AL_FITR -> 6006
            IslamicOccasionType.EID_AL_ADHA -> 6007
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("OPEN_ISLAMIC_OCCASION", occasionType.name)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action to recite Al-Fatihah for deceased and living Muslims
        val fatihahIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("TARGET_SURAH_NUMBER", 1)
        }
        val fatihahPendingIntent = PendingIntent.getActivity(
            context,
            notifId + 50,
            fatihahIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isTest) {
            "🔔 اختبار: ${occasionType.iconEmoji} ${occasionType.titleArabic}"
        } else {
            "${occasionType.iconEmoji} ${occasionType.titleArabic}"
        }

        val bigText = buildString {
            append(occasionType.subtitleArabic)
            append("\n\n")
            append("📜 ")
            append(occasionType.hadithOrProof)
            if (settings.remindDuaaLivingDeceased) {
                append("\n\n")
                append("🤲 «لا تنسوا الدعاء لأموات وأحياء المسلمين وقراءة الفاتحة لأرواحهم الطاهرة»")
            }
            append("\n✨ تطبيق الفرقان بلس - صدقة جارية")
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_furqan_mosque)
            .setColor(0xFF0B6B46.toInt())
            .setContentTitle(title)
            .setContentText(occasionType.subtitleArabic)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .addAction(
                android.R.drawable.ic_menu_agenda,
                "📖 قراءة الفاتحة لأرواحهم",
                fatihahPendingIntent
            )

        AdhanSettingsStore.getRoyalLargeIconBitmap(context)?.let { builder.setLargeIcon(it) }
        NotificationPolicyManager.applyAutoDismissTimeout(context, builder, isPersistent = false)

        try {
            val nm = NotificationManagerCompat.from(context)
            nm.notify(notifId, builder.build())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to dispatch occasion notification", e)
        }
    }
}
