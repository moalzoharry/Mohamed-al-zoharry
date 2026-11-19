package com.example.prayer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

/**
 * Manages the persistent, elegant prayer bar that stays visible on the status bar
 * and lock screen, displaying the upcoming prayer countdown and quick action buttons.
 */
object LockScreenPrayerManager {

    const val CHANNEL_ID = "lock_screen_prayer_bar_channel"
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

        if (!enabled) {
            lastNotificationSignature = ""
            cancel(context)
        }
    }

    private fun createNotificationChannel(context: Context) {
        if (channelCreated) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "شريط الصلاة وشاشة القفل المضيء",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "يعرض الصلاة القادمة والوقت المتبقي وأزرار سريعة للمصحف على شاشة القفل"
                setShowBadge(false)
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
        lastReadSurahName: String = "الفاتحة"
    ) {
        if (!isEnabled(context)) return

        val next = schedule.nextPrayer
        val nextTitle = next?.type?.titleArabic ?: "الصلاة القادمة"
        val nextTime = next?.timeFormatted12h ?: ""
        // Strip seconds so SystemUI NotificationManager isn't spammed every 1 second
        val countdownRaw = schedule.countdownFormatted
        val countdownMinuteOnly = if (countdownRaw.count { it == ':' } >= 2) {
            countdownRaw.substringBeforeLast(":")
        } else {
            countdownRaw
        }
        val signature = "$nextTitle|$nextTime|$countdownMinuteOnly|${schedule.cityName}|$lastReadSurah:$lastReadAyah"
        if (signature == lastNotificationSignature) return
        lastNotificationSignature = signature

        createNotificationChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val mainTitle = "🕌 صلاة $nextTitle ($nextTime) • متبقي: $countdownMinuteOnly"
        val shortSummary = "📍 ${schedule.cityName} • ${schedule.dateHijriFormatted}"

        // Build 5 prayers line
        val prayersLine = schedule.items
            .filter { it.type.hasAdhan }
            .joinToString("  |  ") { item ->
                val prefix = if (item.isNext) "⭐ " else ""
                "$prefix${item.type.titleArabic}: ${item.timeFormatted12h}"
            }

        // Tap notification -> opens MainActivity
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action 1: Resume Wird / Last read Surah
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

        // Action 2: Qibla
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

        // Action 3: Adhkar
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

        val bigText = StringBuilder()
            .append("📍 المدينة: ${schedule.cityName} • التاريخ: ${schedule.dateHijriFormatted}\n")
            .append(prayersLine).append("\n")
            .append("📖 آخر موضع وقوف: سورة $lastReadSurahName (الآية $lastReadAyah)")
            .toString()

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_quran_royal_jewel)
            .setContentTitle(mainTitle)
            .setContentText(shortSummary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setContentIntent(openAppPendingIntent)
            .setOngoing(true) // Pinned persistent status
            .setPriority(NotificationCompat.PRIORITY_LOW) // Silent ongoing, no annoying buzz
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC) // Always show full content on lock screen!
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .addAction(
                0,
                "📖 ورد $lastReadSurahName",
                readerPendingIntent
            )
            .addAction(
                0,
                "🕋 القبلة",
                qiblaPendingIntent
            )
            .addAction(
                0,
                "🤲 الأذكار",
                adhkarPendingIntent
            )
            .build()

        try {
            manager.notify(NOTIFICATION_ID, notification)
        } catch (_: Exception) {
            // Graceful fallback if notification permission not yet granted
        }
    }

    fun cancel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(NOTIFICATION_ID)
    }
}
