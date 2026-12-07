package com.example.prayer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prayerId = intent.getStringExtra(EXTRA_PRAYER_ID) ?: return
        val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
        val cityName = intent.getStringExtra(EXTRA_CITY_NAME) ?: "مدينتك"
        val isImsak = intent.getBooleanExtra(EXTRA_IS_IMSAK_ALARM, false)
        val isPreAdhan = intent.getBooleanExtra(EXTRA_IS_PRE_ADHAN, false)
        val preMinutes = intent.getIntExtra(EXTRA_PRE_MINUTES, 0)
        val targetTimestampMs = intent.getLongExtra(EXTRA_TARGET_TIMESTAMP_MS, 0L)
        val alertModeStr = intent.getStringExtra(EXTRA_ALERT_MODE) ?: AdhanAlertMode.FULL_ADHAN.name
        val alertMode = try { AdhanAlertMode.valueOf(alertModeStr) } catch (_: Exception) { AdhanAlertMode.FULL_ADHAN }

        val prefs = context.getSharedPreferences("prayer_prefs", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val eventKey = when {
            isImsak -> "imsak"
            isPreAdhan -> "pre_$prayerId"
            else -> prayerId
        }
        val lastHandledWallMs = prefs.getLong("last_handled_wall_$eventKey", 0L)
        val lastFiredTargetMs = prefs.getLong("last_fired_target_ms_$eventKey", 0L)
        val isDuplicateWithinWindow = (now - lastHandledWallMs) in 0L..180_000L
        val isSameTargetTimestamp = targetTimestampMs > 0L &&
            lastFiredTargetMs > 0L &&
            kotlin.math.abs(targetTimestampMs - lastFiredTargetMs) < 120_000L &&
            (now - lastHandledWallMs) < 600_000L

        if (isDuplicateWithinWindow || isSameTargetTimestamp) {
            LockScreenPrayerManager.ensureVisibleStandalone(context)
            PrayerAlarmScheduler.rescheduleAll(context)
            return
        }

        prefs.edit()
            .putLong("last_handled_wall_$eventKey", now)
            .putLong("last_fired_target_ms_$eventKey", if (targetTimestampMs > 0L) targetTimestampMs else now)
            .commit()

        val settings = AdhanSettingsStore.load(context)

        if (isImsak) {
            if (shouldShowImsakToday(settings.imsakMode)) {
                showImsakNotificationNow(context, cityName, preMinutes, isTest = false)
            }
            LockScreenPrayerManager.ensureVisibleStandalone(context)
            PrayerAlarmScheduler.rescheduleAll(context)
            return
        }

        if (alertMode == AdhanAlertMode.MUTED) {
            LockScreenPrayerManager.ensureVisibleStandalone(context, force = true)
            PrayerAlarmScheduler.rescheduleAll(context)
            return
        }

        if (isPreAdhan) {
            showPreAdhanNotification(context, prayerId, prayerName, cityName, preMinutes)
            LockScreenPrayerManager.ensureVisibleStandalone(context)
            PrayerAlarmScheduler.rescheduleAll(context)
            return
        }

        val prayerType = PrayerType.values().firstOrNull { it.id == prayerId } ?: PrayerType.DHUHR
        val playsAudio = prayerType.hasAdhan &&
            (alertMode == AdhanAlertMode.FULL_ADHAN || alertMode == AdhanAlertMode.TAKBEER_ONLY)
        val lockedOrScreenOff = isDeviceLockedOrScreenOff(context)
        val shouldInterruptWithOverlay = playsAudio &&
            settings.floatingAdhanEnabled &&
            (lockedOrScreenOff || !settings.doNotInterruptActiveApps)
        val shouldWakeLockScreen = shouldInterruptWithOverlay && settings.wakeLockScreenOnAdhan && lockedOrScreenOff

        showPrayerNotification(
            context = context,
            prayerId = prayerId,
            prayerName = prayerName,
            cityName = cityName,
            openFloatingOnTap = settings.floatingAdhanEnabled && prayerType.hasAdhan,
            wakeLockScreen = shouldWakeLockScreen,
            silentNotificationChannel = playsAudio
        )

        if (playsAudio) {
            playAdhanAudio(context, prayerType, prayerName, cityName, alertMode, settings)

            if (shouldInterruptWithOverlay) {
                try {
                    val overlayIntent = Intent(context, MainActivity::class.java).apply {
                        action = ACTION_OPEN_ADHAN_OVERLAY
                        putExtra(EXTRA_PRAYER_ID, prayerId)
                        putExtra(EXTRA_LAUNCHED_FROM_ALARM, true)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    context.startActivity(overlayIntent)
                } catch (_: Exception) {
                    // On Android 10+ background activity launch restrictions, FullScreenIntent / notification tap opens overlay
                }
            }
        }

        if (prayerType.hasAdhan) {
            com.example.reminder.PostPrayerAdhkarScheduler.scheduleAfterPrayer(context, prayerId, prayerName)
        }

        // Refresh lock screen & notification bar immediately to show the upcoming prayer countdown
        LockScreenPrayerManager.ensureVisibleStandalone(context, force = true)

        // Reschedule alarms for upcoming prayers
        PrayerAlarmScheduler.rescheduleAll(context)
    }

    private fun isDeviceLockedOrScreenOff(context: Context): Boolean {
        return try {
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager
            val pm = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            val locked = km?.isKeyguardLocked == true
            val interactive = pm?.isInteractive != false
            locked || !interactive
        } catch (_: Exception) {
            false
        }
    }

    private fun showPreAdhanNotification(
        context: Context,
        prayerId: String,
        prayerName: String,
        cityName: String,
        preMinutes: Int
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "prayer_pre_adhan_channel_v1"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "تنبيه الاستعداد قبل الأذان",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "ينبهك قبل دخول وقت الصلاة للاستعداد للوضوء والسنن"
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("pre_$prayerId").hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "⏳ اقترب موعد صلاة $prayerName بعد $preMinutes دقائق"
        val body = "توقيت $cityName • بادر بالوضوء والاستعداد لعمود الدين 🕌"

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_furqan_mosque)
            .setColor(0xFF0B6B46.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        AdhanSettingsStore.getRoyalLargeIconBitmap(context)?.let { builder.setLargeIcon(it) }
        com.example.reminder.NotificationPolicyManager.applyAutoDismissTimeout(context, builder, isPersistent = false)

        try {
            nm.notify(("pre_$prayerId").hashCode(), builder.build())
        } catch (_: Exception) {}
    }

    private fun showPrayerNotification(
        context: Context,
        prayerId: String,
        prayerName: String,
        cityName: String,
        openFloatingOnTap: Boolean,
        wakeLockScreen: Boolean = false,
        silentNotificationChannel: Boolean = true
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = if (silentNotificationChannel) {
            "prayer_adhan_channel_v3"
        } else {
            "prayer_adhan_channel_v2"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                if (silentNotificationChannel) "مواقيت الصلاة والأذان (بدون نغمة إضافية)" else "مواقيت الصلاة والأذان",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات مواقيت الصلاة وصوت الأذان المبارك"
                if (silentNotificationChannel) {
                    setSound(null, null)
                    enableVibration(false)
                } else {
                    enableVibration(true)
                }
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            if (openFloatingOnTap) {
                action = ACTION_OPEN_ADHAN_OVERLAY
                putExtra(EXTRA_PRAYER_ID, prayerId)
                putExtra(EXTRA_LAUNCHED_FROM_ALARM, wakeLockScreen)
            }
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            prayerId.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val lang = com.example.util.LocalizationManager.getSavedLanguage(context)
        val notifId = prayerId.hashCode()

        val doneIntent = Intent(context, com.example.reminder.NotificationActionReceiver::class.java).apply {
            action = com.example.reminder.NotificationActionReceiver.ACTION_DONE
            putExtra(com.example.reminder.NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
        }
        val donePendingIntent = PendingIntent.getBroadcast(
            context,
            notifId + 1,
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, com.example.reminder.NotificationActionReceiver::class.java).apply {
            action = com.example.reminder.NotificationActionReceiver.ACTION_DISMISS
            putExtra(com.example.reminder.NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            notifId + 2,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val settingsIntent = Intent(context, com.example.reminder.NotificationActionReceiver::class.java).apply {
            action = com.example.reminder.NotificationActionReceiver.ACTION_SETTINGS
            putExtra(com.example.reminder.NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
        }
        val settingsPendingIntent = PendingIntent.getBroadcast(
            context,
            notifId + 3,
            settingsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = com.example.util.LocalizationManager.getPrayerNotificationTitle(lang, prayerName, cityName)
        val body = com.example.util.LocalizationManager.getPrayerNotificationBody(lang, prayerName, cityName)

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_furqan_mosque)
            .setColor(0xFF0B6B46.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "$title\n$body\n\n" +
                    "«اللهم رب هذه الدعوة التامة والصلاة القائمة، آت سيدنا محمداً الوسيلة والفضيلة وابعثه مقاماً محموداً الذي وعدته»"
                )
            )
            .setPriority(if (wakeLockScreen) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .apply {
                if (silentNotificationChannel) {
                    setSilent(true)
                    setOnlyAlertOnce(true)
                }
            }
            .addAction(
                android.R.drawable.checkbox_on_background,
                com.example.util.LocalizationManager.getActionDone(lang),
                donePendingIntent
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                if (silentNotificationChannel) "✕ إيقاف الأذان" else com.example.util.LocalizationManager.getActionDismiss(lang),
                dismissPendingIntent
            )
            .addAction(
                android.R.drawable.ic_menu_preferences,
                com.example.util.LocalizationManager.getActionSettings(lang),
                settingsPendingIntent
            )

        if (wakeLockScreen) {
            builder.setCategory(NotificationCompat.CATEGORY_ALARM)
            builder.setFullScreenIntent(pendingIntent, true)
        }

        AdhanSettingsStore.getRoyalLargeIconBitmap(context)?.let { builder.setLargeIcon(it) }
        com.example.reminder.NotificationPolicyManager.applyAutoDismissTimeout(context, builder, isPersistent = false)

        try {
            nm.notify(notifId, builder.build())
        } catch (_: Exception) {}
    }

    private fun playAdhanAudio(
        context: Context,
        prayerType: PrayerType,
        prayerName: String,
        cityName: String,
        alertMode: AdhanAlertMode,
        settings: AdhanAdvancedSettings
    ) {
        try {
            val prefs = context.getSharedPreferences("prayer_prefs", Context.MODE_PRIVATE)
            val isCustom = prefs.getBoolean("custom_muezzin_active", false)
            val customPath = prefs.getString("custom_muezzin_path", null)
            val customName = prefs.getString("custom_muezzin_name", "مؤذن مخصص من الهاتف") ?: "مؤذن مخصص"

            // Also inspect per-prayer CustomAdhanRepository
            val perPrayerCustom = try {
                CustomAdhanRepository(context).getAdhanForPrayer(prayerType)
            } catch (_: Exception) {
                null
            }

            val muezzinId = prefs.getString("selected_muezzin", AdhanMuezzin.NASSER_AL_QATAMI.name)
                ?: AdhanMuezzin.NASSER_AL_QATAMI.name
            val baseMuezzin = try {
                AdhanMuezzin.valueOf(muezzinId)
            } catch (_: Exception) {
                AdhanMuezzin.NASSER_AL_QATAMI
            }

            val resolvedMuezzin = when {
                alertMode == AdhanAlertMode.TAKBEER_ONLY -> AdhanMuezzin.TAKBEER
                prayerType == PrayerType.FAJR && settings.fajrDedicatedAdhan -> AdhanMuezzin.FAJR_SPECIAL
                else -> baseMuezzin
            }

            val customFile = when {
                alertMode == AdhanAlertMode.TAKBEER_ONLY -> null
                isCustom && !customPath.isNullOrEmpty() -> customPath
                perPrayerCustom != null -> perPrayerCustom.filePath
                else -> null
            }
            val audioUrl = if (customFile != null) null else resolvedMuezzin.audioUrl
            val fallbackUrls = if (customFile != null) emptyArray() else resolvedMuezzin.fallbackUrls.toTypedArray()
            val muezzinTitle = when {
                isCustom && !customPath.isNullOrEmpty() -> customName
                perPrayerCustom != null -> perPrayerCustom.title
                else -> resolvedMuezzin.nameArabic
            }

            AdhanPlaybackService.start(
                context = context,
                prayerName = prayerName,
                cityName = cityName,
                muezzinName = muezzinTitle,
                audioUrl = audioUrl,
                fallbackUrls = fallbackUrls,
                customAudioPath = customFile,
                muezzinId = if (customFile == null) resolvedMuezzin.id else null
            )
        } catch (_: Exception) {}
    }

    companion object {
        const val EXTRA_PRAYER_ID = "extra_prayer_id"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_CITY_NAME = "extra_city_name"
        const val EXTRA_ALERT_MODE = "extra_alert_mode"
        const val EXTRA_IS_PRE_ADHAN = "extra_is_pre_adhan"
        const val EXTRA_PRE_MINUTES = "extra_pre_minutes"
        const val EXTRA_IS_IMSAK_ALARM = "extra_is_imsak_alarm"
        const val EXTRA_TARGET_TIMESTAMP_MS = "extra_target_timestamp_ms"
        const val EXTRA_LAUNCHED_FROM_ALARM = "extra_launched_from_alarm"
        const val ACTION_OPEN_ADHAN_OVERLAY = "com.example.prayer.ACTION_OPEN_ADHAN_OVERLAY"

        private fun shouldShowImsakToday(mode: ImsakReminderMode): Boolean {
            return when (mode) {
                ImsakReminderMode.OFF -> false
                ImsakReminderMode.DAILY -> true
                ImsakReminderMode.RAMADAN_AND_SUNNAH -> {
                    val cal = java.util.Calendar.getInstance()
                    val dow = cal.get(java.util.Calendar.DAY_OF_WEEK)
                    if (dow == java.util.Calendar.MONDAY || dow == java.util.Calendar.THURSDAY) return true
                    val hijri = HijriDateConverter.gregorianToHijri(cal)
                    hijri.monthIndex == 9 ||
                        hijri.day in 13..15 ||
                        (hijri.monthIndex == 12 && hijri.day == 9) ||
                        (hijri.monthIndex == 1 && hijri.day in 9..10)
                }
            }
        }

        fun showImsakNotificationNow(
            context: Context,
            cityName: String,
            offsetMinutes: Int,
            isTest: Boolean = false
        ) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channelId = "daily_imsak_channel_v1"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    "تنبيه الإمساك اليومي للصائمين",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "تنبيه يومي قبل أذان الفجر للإمساك لمن يصوم الفرض أو التطوع طوال العام"
                    enableVibration(true)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(channel)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                8450,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val title = if (isTest) {
                "🔔 اختبار تنبيه الإمساك اليومي (قبل الفجر بـ $offsetMinutes دقائق)"
            } else {
                "🌙 حان وقت الإمساك • تهيّأ لصيام اليوم ($cityName)"
            }
            val body = "متبقي $offsetMinutes دقائق على أذان الفجر الصادق • «تسحّروا فإن في السحور بركة» — تذكير الصائمين للفرض والتطوع طوال العام 🤲"

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_furqan_mosque)
                .setColor(0xFF0B6B46.toInt())
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)

            AdhanSettingsStore.getRoyalLargeIconBitmap(context)?.let { builder.setLargeIcon(it) }
            com.example.reminder.NotificationPolicyManager.applyAutoDismissTimeout(context, builder, isPersistent = false)

            try {
                nm.notify(8450, builder.build())
            } catch (_: Exception) {}
        }
    }
}
