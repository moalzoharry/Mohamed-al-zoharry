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
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.prayer.AdhanSettingsStore
import com.example.prayer.CalculationMethod
import com.example.prayer.PrayerTimesCalculator
import com.example.prayer.PrayerType
import com.example.prayer.PresetCities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import java.util.TimeZone

data class NotificationPolicySettings(
    val autoDismissSeconds: Int = 60,
    val persistentWaqiahEnabled: Boolean = true,
    val waqiahHour: Int = 21,
    val waqiahMinute: Int = 0,
    val persistentKahfFridayEveEnabled: Boolean = true
) {
    fun formatAutoDismissArabic(): String = when (autoDismissSeconds) {
        30 -> "30 ثانية"
        60 -> "دقيقة واحدة (الافتراضي)"
        180 -> "3 دقائق"
        300 -> "5 دقائق"
        0 -> "دائمة حتى أغلقها"
        else -> "$autoDismissSeconds ثانية"
    }
}

/**
 * Central policy manager controlling:
 * 1) Smart auto-dismiss timeout for all non-essential notifications so the shade stays clean.
 * 2) Persistent (non-expiring) daily Surah Al-Waqiah & Thursday-after-Isha Surah Al-Kahf alerts.
 */
object NotificationPolicyManager {

    private const val PREFS_NAME = "notification_policy_prefs"
    private const val KEY_AUTO_DISMISS_SECONDS = "auto_dismiss_seconds"
    private const val KEY_PERSISTENT_WAQIAH = "persistent_waqiah_enabled"
    private const val KEY_WAQIAH_HOUR = "waqiah_hour"
    private const val KEY_WAQIAH_MINUTE = "waqiah_minute"
    private const val KEY_PERSISTENT_KAHF = "persistent_kahf_friday_eve"

    const val CHANNEL_ID_PERSISTENT_SURAHS = "persistent_sacred_surahs_v1"
    const val NOTIFICATION_ID_WAQIAH = 3556
    const val NOTIFICATION_ID_KAHF = 3518
    const val REQUEST_CODE_WAQIAH = 9003
    const val REQUEST_CODE_KAHF = 9004

    const val ACTION_PERSISTENT_WAQIAH = "com.example.quran.ACTION_PERSISTENT_WAQIAH_ALARM"
    const val ACTION_PERSISTENT_KAHF = "com.example.quran.ACTION_PERSISTENT_KAHF_ALARM"

    val autoDismissOptions: List<Pair<Int, String>> = listOf(
        30 to "30 ثانية",
        60 to "دقيقة واحدة (الافتراضي)",
        180 to "3 دقائق",
        300 to "5 دقائق",
        0 to "دائمة (لا تختفي)"
    )

    private val mutableSettings = MutableStateFlow<NotificationPolicySettings?>(null)

    fun observe(context: Context): StateFlow<NotificationPolicySettings> {
        if (mutableSettings.value == null) {
            mutableSettings.value = load(context)
        }
        @Suppress("UNCHECKED_CAST")
        return mutableSettings.asStateFlow() as StateFlow<NotificationPolicySettings>
    }

    fun getCurrent(context: Context): NotificationPolicySettings {
        return mutableSettings.value ?: load(context).also { mutableSettings.value = it }
    }

    fun load(context: Context): NotificationPolicySettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return NotificationPolicySettings(
            autoDismissSeconds = prefs.getInt(KEY_AUTO_DISMISS_SECONDS, 60).coerceIn(0, 3600),
            persistentWaqiahEnabled = prefs.getBoolean(KEY_PERSISTENT_WAQIAH, true),
            waqiahHour = prefs.getInt(KEY_WAQIAH_HOUR, 21).coerceIn(0, 23),
            waqiahMinute = prefs.getInt(KEY_WAQIAH_MINUTE, 0).coerceIn(0, 59),
            persistentKahfFridayEveEnabled = prefs.getBoolean(KEY_PERSISTENT_KAHF, true)
        )
    }

    fun save(context: Context, settings: NotificationPolicySettings) {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_AUTO_DISMISS_SECONDS, settings.autoDismissSeconds.coerceIn(0, 3600))
            .putBoolean(KEY_PERSISTENT_WAQIAH, settings.persistentWaqiahEnabled)
            .putInt(KEY_WAQIAH_HOUR, settings.waqiahHour.coerceIn(0, 23))
            .putInt(KEY_WAQIAH_MINUTE, settings.waqiahMinute.coerceIn(0, 59))
            .putBoolean(KEY_PERSISTENT_KAHF, settings.persistentKahfFridayEveEnabled)
            .apply()
        mutableSettings.value = settings
        schedulePersistentSurahReminders(appCtx)
    }

    fun update(context: Context, transform: (NotificationPolicySettings) -> NotificationPolicySettings): NotificationPolicySettings {
        val updated = transform(getCurrent(context))
        save(context, updated)
        return updated
    }

    /**
     * Applies Android's native auto-dismiss timeout to non-persistent notifications so they never clutter the shade.
     */
    fun applyAutoDismissTimeout(
        context: Context,
        builder: NotificationCompat.Builder,
        isPersistent: Boolean = false
    ): NotificationCompat.Builder {
        if (isPersistent) return builder
        val seconds = getCurrent(context).autoDismissSeconds
        if (seconds > 0) {
            builder.setTimeoutAfter(seconds * 1000L)
        }
        return builder
    }

    fun createPersistentSurahsChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID_PERSISTENT_SURAHS,
                "سورة الواقعة وسورة الكهف (تنبيهات باقية)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات باقية لا تختفي تلقائياً لقراءة سورة الواقعة يومياً وسورة الكهف ليلة الجمعة بعد العشاء"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 200, 300)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
            nm.createNotificationChannel(channel)
        }
    }

    /**
     * Computes exact trigger timestamp for the next Thursday right after calculated Isha prayer (+1 min).
     */
    fun computeNextThursdayIshaMillis(context: Context): Long {
        val prefs = context.getSharedPreferences("prayer_prefs", Context.MODE_PRIVATE)
        val lat = prefs.getFloat("city_lat", PresetCities.defaultCity.latitude.toFloat()).toDouble()
        val lng = prefs.getFloat("city_lng", PresetCities.defaultCity.longitude.toFloat()).toDouble()
        val methodName = prefs.getString("calc_method", CalculationMethod.EGYPTIAN.name) ?: CalculationMethod.EGYPTIAN.name
        val method = try { CalculationMethod.valueOf(methodName) } catch (_: Exception) { CalculationMethod.EGYPTIAN }
        val tzId = prefs.getString("city_tz", PresetCities.defaultCity.timeZoneId) ?: PresetCities.defaultCity.timeZoneId
        val tz = try { TimeZone.getTimeZone(tzId) } catch (_: Exception) { TimeZone.getDefault() }

        val ishaOffset = AdhanSettingsStore.load(context).configFor(PrayerType.ISHA).manualOffsetMinutes
        val now = System.currentTimeMillis()
        val probeCal = Calendar.getInstance(tz)

        for (dayOffset in 0..7) {
            val cal = (probeCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
            if (cal.get(Calendar.DAY_OF_WEEK) == Calendar.THURSDAY) {
                val raw = PrayerTimesCalculator.calculate(lat, lng, cal, method)[PrayerType.ISHA]
                if (raw != null) {
                    val adjusted = PrayerTimesCalculator.applyManualOffset(raw, ishaOffset, tz)
                    val trigger = adjusted.timestampMillis + 60_000L // Right after Thursday Isha enters
                    if (trigger > now) {
                        return trigger
                    }
                }
            }
        }

        // Fallback Thursday 20:00
        return Calendar.getInstance(tz).apply {
            set(Calendar.DAY_OF_WEEK, Calendar.THURSDAY)
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now) add(Calendar.WEEK_OF_YEAR, 1)
        }.timeInMillis
    }

    fun isWithinFridayEveOrFridayWindow(context: Context): Boolean {
        val prefs = context.getSharedPreferences("prayer_prefs", Context.MODE_PRIVATE)
        val lat = prefs.getFloat("city_lat", PresetCities.defaultCity.latitude.toFloat()).toDouble()
        val lng = prefs.getFloat("city_lng", PresetCities.defaultCity.longitude.toFloat()).toDouble()
        val methodName = prefs.getString("calc_method", CalculationMethod.EGYPTIAN.name) ?: CalculationMethod.EGYPTIAN.name
        val method = try { CalculationMethod.valueOf(methodName) } catch (_: Exception) { CalculationMethod.EGYPTIAN }
        val tzId = prefs.getString("city_tz", PresetCities.defaultCity.timeZoneId) ?: PresetCities.defaultCity.timeZoneId
        val tz = try { TimeZone.getTimeZone(tzId) } catch (_: Exception) { TimeZone.getDefault() }

        val cal = Calendar.getInstance(tz)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        if (dow == Calendar.FRIDAY) return true
        if (dow == Calendar.THURSDAY) {
            val ishaOffset = AdhanSettingsStore.load(context).configFor(PrayerType.ISHA).manualOffsetMinutes
            val raw = PrayerTimesCalculator.calculate(lat, lng, cal, method)[PrayerType.ISHA]
            if (raw != null) {
                val adjusted = PrayerTimesCalculator.applyManualOffset(raw, ishaOffset, tz)
                return System.currentTimeMillis() >= adjusted.timestampMillis
            }
            return cal.get(Calendar.HOUR_OF_DAY) >= 19
        }
        return false
    }

    fun schedulePersistentSurahReminders(context: Context) {
        val settings = getCurrent(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        // 1. Daily Surah Al-Waqiah (persistent)
        if (settings.persistentWaqiahEnabled) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, settings.waqiahHour)
                set(Calendar.MINUTE, settings.waqiahMinute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            scheduleBroadcastAlarm(context, alarmManager, ACTION_PERSISTENT_WAQIAH, REQUEST_CODE_WAQIAH, cal.timeInMillis)
        } else {
            cancelBroadcastAlarm(context, alarmManager, ACTION_PERSISTENT_WAQIAH, REQUEST_CODE_WAQIAH)
        }

        // 2. Thursday-after-Isha Surah Al-Kahf (Leilat Al-Jumu'ah persistent)
        if (settings.persistentKahfFridayEveEnabled) {
            val triggerMillis = computeNextThursdayIshaMillis(context)
            scheduleBroadcastAlarm(context, alarmManager, ACTION_PERSISTENT_KAHF, REQUEST_CODE_KAHF, triggerMillis)
        } else {
            cancelBroadcastAlarm(context, alarmManager, ACTION_PERSISTENT_KAHF, REQUEST_CODE_KAHF)
        }
    }

    private fun scheduleBroadcastAlarm(
        context: Context,
        alarmManager: AlarmManager,
        actionName: String,
        requestCode: Int,
        triggerAtMillis: Long
    ) {
        val intent = Intent(context, DailyWirdAlarmReceiver::class.java).apply {
            action = actionName
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (_: Exception) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun cancelBroadcastAlarm(
        context: Context,
        alarmManager: AlarmManager,
        actionName: String,
        requestCode: Int
    ) {
        val intent = Intent(context, DailyWirdAlarmReceiver::class.java).apply {
            action = actionName
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun showPersistentWaqiahNotification(context: Context, isTest: Boolean = false) {
        createPersistentSurahsChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("TARGET_SURAH_NUMBER", 56)
        }
        val openPending = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_WAQIAH,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val donePending = buildActionPending(context, NotificationActionReceiver.ACTION_DONE, NOTIFICATION_ID_WAQIAH, 1)
        val dismissPending = buildActionPending(context, NotificationActionReceiver.ACTION_DISMISS, NOTIFICATION_ID_WAQIAH, 2)

        val title = if (isTest) {
            "🔔 اختبار التنبيه الباقي: 💎 سورة الواقعة"
        } else {
            "💎 سورة الواقعة اليومية (مانعة الفقر)"
        }
        val body = "اضغط لفتح سورة الواقعة مباشرة • قال ﷺ: «مَنْ قَرَأَ سُورَةَ الْوَاقِعَةِ كُلَّ لَيْلَةٍ لَمْ تُصِبْهُ فَاقَةٌ أَبَدًا» — سيبقى هذا التنبيه حتى تتم قراءتها أو تغلقه"

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_PERSISTENT_SURAHS)
            .setSmallIcon(R.drawable.ic_stat_furqan_mosque)
            .setColor(0xFF0B6B46.toInt())
            .setContentTitle(title)
            .setContentText("اضغط لقراءة سورة الواقعة الآن 💎")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_media_play, "قراءة الواقعة 📖", openPending)
            .addAction(android.R.drawable.checkbox_on_background, "تمّت القراءة ✓", donePending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "إغلاق", dismissPending)

        AdhanSettingsStore.getRoyalLargeIconBitmap(context)?.let { builder.setLargeIcon(it) }
        // Persistent by design: NO setTimeoutAfter() call here!

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_WAQIAH, builder.build())
        } catch (_: SecurityException) {}
    }

    fun showPersistentKahfNotification(context: Context, isTest: Boolean = false) {
        createPersistentSurahsChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("TARGET_SURAH_NUMBER", 18)
        }
        val openPending = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_KAHF,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val donePending = buildActionPending(context, NotificationActionReceiver.ACTION_DONE, NOTIFICATION_ID_KAHF, 1)
        val dismissPending = buildActionPending(context, NotificationActionReceiver.ACTION_DISMISS, NOTIFICATION_ID_KAHF, 2)

        val title = if (isTest) {
            "🔔 اختبار التنبيه الباقي: 🕌 سورة الكهف ليلة الجمعة"
        } else {
            "🕌 دخلت ليلة الجمعة • سورة الكهف (نور الجمعتين)"
        }
        val body = "بعد عشاء الخميس المبارك • قال ﷺ: «مَنْ قَرَأَ سُورَةَ الْكَهْفِ فِي يَوْمِ الْجُمُعَةِ أَضَاءَ لَهُ مِنَ النُّورِ مَا بَيْنَ الْجُمُعَتَيْنِ» — سيبقى التنبيه ظاهراً حتى قراءتها"

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_PERSISTENT_SURAHS)
            .setSmallIcon(R.drawable.ic_stat_furqan_mosque)
            .setColor(0xFF0B6B46.toInt())
            .setContentTitle(title)
            .setContentText("اضغط لفتح سورة الكهف الآن 🕌")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_media_play, "قراءة الكهف 📖", openPending)
            .addAction(android.R.drawable.checkbox_on_background, "تمّت القراءة ✓", donePending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "إغلاق", dismissPending)

        AdhanSettingsStore.getRoyalLargeIconBitmap(context)?.let { builder.setLargeIcon(it) }
        // Persistent by design: NO setTimeoutAfter() call here!

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_KAHF, builder.build())
        } catch (_: SecurityException) {}
    }

    private fun buildActionPending(
        context: Context,
        actionName: String,
        notificationId: Int,
        offset: Int
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = actionName
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        return PendingIntent.getBroadcast(
            context,
            notificationId + offset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
