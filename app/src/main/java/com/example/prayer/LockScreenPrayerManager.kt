package com.example.prayer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R

/**
 * Manages the persistent, elegant prayer bar that stays visible on the status bar
 * and lock screen, displaying a native ticking countdown to the next prayer and quick action buttons.
 */
object LockScreenPrayerManager {

    const val CHANNEL_ID = "lock_screen_prayer_bar_channel_v2"
    private const val NOTIFICATION_ID = 88001

    const val ACTION_OPEN_READER = "com.example.quran.ACTION_OPEN_READER"
    const val ACTION_OPEN_QIBLA = "com.example.quran.ACTION_OPEN_QIBLA"
    const val ACTION_OPEN_ADHKAR = "com.example.quran.ACTION_OPEN_ADHKAR"
    const val ACTION_OPEN_KHATMAH = "com.example.quran.ACTION_OPEN_KHATMAH"

    const val EXTRA_TARGET_SCREEN = "TARGET_SCREEN"
    const val EXTRA_SURAH_NUM = "SURAH_NUM"
    const val EXTRA_AYAH_NUM = "AYAH_NUM"

    private const val PREFS_NAME = "prayer_bar_prefs"
    private const val KEY_ENABLED = "lock_screen_prayer_bar_enabled"
    private const val KEY_LAST_SURAH_NUM = "last_read_surah_num"
    private const val KEY_LAST_AYAH_NUM = "last_read_ayah_num"
    private const val KEY_LAST_SURAH_NAME = "last_read_surah_name"

    @Volatile
    private var channelCreated = false

    @Volatile
    private var lastNotificationSignature: String = ""

    fun isEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()

        lastNotificationSignature = ""
        if (!enabled) {
            cancel(context)
            PrayerBarBootAndKeepAliveReceiver.cancelKeepAlive(context)
        } else {
            ensureVisibleStandalone(context, force = true)
            PrayerBarBootAndKeepAliveReceiver.scheduleKeepAlive(context)
        }
    }

    fun resetSignature() {
        lastNotificationSignature = ""
    }

    fun isActuallyDisplayed(context: Context): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return try {
            manager.activeNotifications.any { it.id == NOTIFICATION_ID }
        } catch (_: Exception) {
            false
        }
    }

    fun ensureVisibleStandalone(context: Context, force: Boolean = false) {
        if (!isEnabled(context)) return
        val currentlyVisible = isActuallyDisplayed(context)
        if (!force && currentlyVisible && lastNotificationSignature.isNotEmpty()) {
            PrayerBarBootAndKeepAliveReceiver.scheduleKeepAlive(context)
            return
        }
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedSurah = prefs.getInt(KEY_LAST_SURAH_NUM, 1).coerceIn(1, 114)
            val savedAyah = prefs.getInt(KEY_LAST_AYAH_NUM, 1).coerceAtLeast(1)
            val savedName = prefs.getString(KEY_LAST_SURAH_NAME, "الفاتحة") ?: "الفاتحة"
            val freshSchedule = PrayerTimesRepository.buildScheduleStandalone(context)
            update(
                context = context,
                schedule = freshSchedule,
                lastReadSurah = savedSurah,
                lastReadAyah = savedAyah,
                lastReadSurahName = savedName,
                forceUpdate = force || !currentlyVisible
            )
            PrayerBarBootAndKeepAliveReceiver.scheduleKeepAlive(context)
        } catch (_: Exception) {}
    }

    private fun createNotificationChannel(context: Context) {
        if (channelCreated) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "شريط الصلاة وشاشة القفل الدائم",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "يعرض الصلاة القادمة والعد التنازلي وأزرار المصحف على شاشة القفل ومنطقة التنبيهات"
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
                enableLights(false)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
        channelCreated = true
    }

    fun update(
        context: Context,
        schedule: PrayerSchedule,
        lastReadSurah: Int = 1,
        lastReadAyah: Int = 1,
        lastReadSurahName: String = "الفاتحة",
        forceUpdate: Boolean = false
    ) {
        if (!isEnabled(context)) return

        // Persist last-read location so background & reboot restores display accurate Wird info
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_LAST_SURAH_NUM, lastReadSurah)
            .putInt(KEY_LAST_AYAH_NUM, lastReadAyah)
            .putString(KEY_LAST_SURAH_NAME, lastReadSurahName)
            .apply()

        val next = schedule.nextPrayer
        val nextTitle = next?.type?.titleArabic ?: "الصلاة القادمة"
        val nextTime = next?.let {
            if (it.timeFormattedLong.isNotEmpty()) it.timeFormattedLong else it.timeFormatted12h
        } ?: ""
        val nextTimestamp = next?.timestampMillis ?: 0L

        val signature = "$nextTitle|$nextTime|$nextTimestamp|${schedule.cityName}|$lastReadSurah:$lastReadAyah"
        val currentlyDisplayed = isActuallyDisplayed(context)
        if (!forceUpdate && currentlyDisplayed && signature == lastNotificationSignature) return
        lastNotificationSignature = signature

        createNotificationChannel(context)
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val mainTitle = "🕌 $nextTitle في $nextTime • ${schedule.cityName}"
        val shortSummary = "انقر لعرض أوقات الصلاة الكاملة والتسبيح"

        val prayersLine = schedule.items
            .filter { it.type.hasAdhan }
            .joinToString("  |  ") { item ->
                val prefix = if (item.isNext) "⭐ " else ""
                "$prefix${item.type.titleArabic}: ${item.timeFormatted12h}"
            }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val readerIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_READER
            putExtra(EXTRA_TARGET_SCREEN, "reader")
            putExtra(EXTRA_SURAH_NUM, lastReadSurah)
            putExtra(EXTRA_AYAH_NUM, lastReadAyah)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val readerPendingIntent = PendingIntent.getActivity(
            context,
            1,
            readerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val qiblaIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_QIBLA
            putExtra(EXTRA_TARGET_SCREEN, "qibla")
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val qiblaPendingIntent = PendingIntent.getActivity(
            context,
            2,
            qiblaIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val adhkarIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_ADHKAR
            putExtra(EXTRA_TARGET_SCREEN, "adhkar")
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val adhkarPendingIntent = PendingIntent.getActivity(
            context,
            3,
            adhkarIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // If user accidentally swipes away the ongoing bar on Android 14+, restore it automatically
        val restoreIntent = Intent(context, PrayerBarBootAndKeepAliveReceiver::class.java).apply {
            action = PrayerBarBootAndKeepAliveReceiver.ACTION_RESTORE_PRAYER_BAR
        }
        val restorePendingIntent = PendingIntent.getBroadcast(
            context,
            88011,
            restoreIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bigText = StringBuilder()
            .append("📍 ${schedule.cityName} • ${schedule.dateHijriFormatted}\n")
            .append(prayersLine).append("\n")
            .append("📖 وردك: سورة $lastReadSurahName (آية $lastReadAyah)")
            .toString()

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_furqan_mosque)
            .setColor(0xFF0B6B46.toInt())
            .setContentTitle(mainTitle)
            .setContentText(shortSummary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setContentIntent(openAppPendingIntent)
            .setDeleteIntent(restorePendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .addAction(0, "📖 ورد $lastReadSurahName", readerPendingIntent)
            .addAction(0, "🕋 القبلة", qiblaPendingIntent)
            .addAction(0, "🤲 الأذكار", adhkarPendingIntent)

        AdhanSettingsStore.getRoyalLargeIconBitmap(context)?.let { badge ->
            builder.setLargeIcon(badge)
        }

        if (nextTimestamp > System.currentTimeMillis()) {
            builder.setWhen(nextTimestamp)
                .setShowWhen(true)
                .setUsesChronometer(true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                builder.setChronometerCountDown(true)
            }
        } else {
            builder.setShowWhen(false)
        }

        try {
            manager.notify(NOTIFICATION_ID, builder.build())
        } catch (_: Exception) {
            // Permission not granted yet on Android 13+
        }
    }

    fun cancel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(NOTIFICATION_ID)
    }
}
