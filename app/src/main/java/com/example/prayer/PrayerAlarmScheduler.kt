package com.example.prayer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar
import java.util.TimeZone

object PrayerAlarmScheduler {

    fun rescheduleAll(context: Context) {
        val prefs = context.getSharedPreferences("prayer_prefs", Context.MODE_PRIVATE)
        val isMasterAlertEnabled = prefs.getBoolean("adhan_master_enabled", true)
        if (!isMasterAlertEnabled) return

        val lat = prefs.getFloat("city_lat", PresetCities.defaultCity.latitude.toFloat()).toDouble()
        val lng = prefs.getFloat("city_lng", PresetCities.defaultCity.longitude.toFloat()).toDouble()
        val cityName = prefs.getString("city_name", PresetCities.defaultCity.nameArabic) ?: PresetCities.defaultCity.nameArabic
        val methodName = prefs.getString("calc_method", CalculationMethod.EGYPTIAN.name) ?: CalculationMethod.EGYPTIAN.name
        val method = try { CalculationMethod.valueOf(methodName) } catch (_: Exception) { CalculationMethod.EGYPTIAN }
        val timeZoneId = prefs.getString("city_tz", PresetCities.defaultCity.timeZoneId) ?: PresetCities.defaultCity.timeZoneId
        val tz = try { TimeZone.getTimeZone(timeZoneId) } catch (_: Exception) { TimeZone.getDefault() }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val settings = AdhanSettingsStore.load(context)

        val now = System.currentTimeMillis()
        val todayCal = Calendar.getInstance(tz)
        val todayRaw = PrayerTimesCalculator.calculate(lat, lng, todayCal, method)

        val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrowRaw = PrayerTimesCalculator.calculate(lat, lng, tomorrowCal, method)

        for (prayer in AdhanSettingsStore.configurablePrayers) {
            val cfg = settings.configFor(prayer)

            if (cfg.alertMode == AdhanAlertMode.MUTED) {
                cancelAlarm(context, prayer.id.hashCode())
                cancelAlarm(context, "pre_${prayer.id}".hashCode())
                continue
            }

            val todayAdjusted = todayRaw[prayer]?.let {
                PrayerTimesCalculator.applyManualOffset(it, cfg.manualOffsetMinutes, tz)
            }
            val tomorrowAdjusted = tomorrowRaw[prayer]?.let {
                PrayerTimesCalculator.applyManualOffset(it, cfg.manualOffsetMinutes, tz)
            }

            val recentlyFiredTargetMs = prefs.getLong("last_fired_target_ms_${prayer.id}", 0L)
            var targetTimeMillis = todayAdjusted?.timestampMillis ?: 0L
            if (
                targetTimeMillis <= now + 5_000L ||
                (recentlyFiredTargetMs > 0L && kotlin.math.abs(targetTimeMillis - recentlyFiredTargetMs) < 180_000L)
            ) {
                targetTimeMillis = tomorrowAdjusted?.timestampMillis ?: 0L
            }

            if (targetTimeMillis > now) {
                scheduleExact(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = prayer.id.hashCode(),
                    prayer = prayer,
                    cityName = cityName,
                    alertMode = cfg.alertMode,
                    triggerAtMillis = targetTimeMillis,
                    isPreAdhan = false,
                    preMinutes = 0
                )
            }

            // Pre-Adhan Reminder Alarm
            if (cfg.preAdhanMinutes > 0) {
                val preOffsetMs = cfg.preAdhanMinutes * 60_000L
                val recentPreTargetMs = prefs.getLong("last_fired_target_ms_pre_${prayer.id}", 0L)
                var preTriggerMillis = (todayAdjusted?.timestampMillis ?: 0L) - preOffsetMs
                if (
                    preTriggerMillis <= now + 5_000L ||
                    (recentPreTargetMs > 0L && kotlin.math.abs(preTriggerMillis - recentPreTargetMs) < 180_000L)
                ) {
                    preTriggerMillis = (tomorrowAdjusted?.timestampMillis ?: 0L) - preOffsetMs
                }
                if (preTriggerMillis > now) {
                    scheduleExact(
                        context = context,
                        alarmManager = alarmManager,
                        requestCode = "pre_${prayer.id}".hashCode(),
                        prayer = prayer,
                        cityName = cityName,
                        alertMode = cfg.alertMode,
                        triggerAtMillis = preTriggerMillis,
                        isPreAdhan = true,
                        preMinutes = cfg.preAdhanMinutes
                    )
                }
            } else {
                cancelAlarm(context, "pre_${prayer.id}".hashCode())
            }
        }

        // Daily Year-Round Imsak Alert (Fajr - imsakOffsetMinutes)
        if (settings.imsakMode != ImsakReminderMode.OFF) {
            val fajrOffset = settings.configFor(PrayerType.FAJR).manualOffsetMinutes
            val imsakOffset = settings.imsakOffsetMinutes.coerceIn(5, 45)
            val todayFajrAdjusted = todayRaw[PrayerType.FAJR]?.let {
                PrayerTimesCalculator.applyManualOffset(it, fajrOffset - imsakOffset, tz)
            }
            val tomorrowFajrAdjusted = tomorrowRaw[PrayerType.FAJR]?.let {
                PrayerTimesCalculator.applyManualOffset(it, fajrOffset - imsakOffset, tz)
            }
            val recentImsakTargetMs = prefs.getLong("last_fired_target_ms_imsak", 0L)
            var imsakTriggerMillis = todayFajrAdjusted?.timestampMillis ?: 0L
            if (
                imsakTriggerMillis <= now + 5_000L ||
                (recentImsakTargetMs > 0L && kotlin.math.abs(imsakTriggerMillis - recentImsakTargetMs) < 180_000L)
            ) {
                imsakTriggerMillis = tomorrowFajrAdjusted?.timestampMillis ?: 0L
            }
            if (imsakTriggerMillis > now) {
                scheduleExact(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = "imsak_daily".hashCode(),
                    prayer = PrayerType.FAJR,
                    cityName = cityName,
                    alertMode = AdhanAlertMode.NOTIFICATION_ONLY,
                    triggerAtMillis = imsakTriggerMillis,
                    isPreAdhan = false,
                    preMinutes = imsakOffset,
                    isImsak = true
                )
            }
        } else {
            cancelAlarm(context, "imsak_daily".hashCode())
        }
    }

    private fun scheduleExact(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        prayer: PrayerType,
        cityName: String,
        alertMode: AdhanAlertMode,
        triggerAtMillis: Long,
        isPreAdhan: Boolean,
        preMinutes: Int,
        isImsak: Boolean = false
    ) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = "com.example.quran.ACTION_PRAYER_ALARM"
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_ID, prayer.id)
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME, prayer.titleArabic)
            putExtra(PrayerAlarmReceiver.EXTRA_CITY_NAME, cityName)
            putExtra(PrayerAlarmReceiver.EXTRA_ALERT_MODE, alertMode.name)
            putExtra(PrayerAlarmReceiver.EXTRA_IS_PRE_ADHAN, isPreAdhan)
            putExtra(PrayerAlarmReceiver.EXTRA_PRE_MINUTES, preMinutes)
            putExtra(PrayerAlarmReceiver.EXTRA_IS_IMSAK_ALARM, isImsak)
            putExtra(PrayerAlarmReceiver.EXTRA_TARGET_TIMESTAMP_MS, triggerAtMillis)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: Exception) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun cancelAlarm(context: Context, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = "com.example.quran.ACTION_PRAYER_ALARM"
        }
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
}
