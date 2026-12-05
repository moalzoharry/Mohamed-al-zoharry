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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RawatibItem(
    val id: String,
    val title: String,
    val rakaat: Int,
    val timing: String,
    val virtue: String
)

data class SunnahRawatibState(
    val completedIdsToday: Set<String> = emptySet(),
    val bonusCompletedToday: Set<String> = emptySet(),
    val totalDaysCompleted12Rakaat: Int = 0,
    val autoPostPrayerEnabled: Boolean = true,
    val postPrayerDelayMinutes: Int = 12
) {
    val totalRawatibRakaatDone: Int
        get() = SunnahRawatibCatalog.rawatibList
            .filter { completedIdsToday.contains(it.id) }
            .sumOf { it.rakaat }

    val isPalaceInParadiseEarnedToday: Boolean
        get() = totalRawatibRakaatDone >= 12
}

object SunnahRawatibCatalog {
    val rawatibList = listOf(
        RawatibItem(
            id = "fajr_before",
            title = "سُنّة الفجر القبلية",
            rakaat = 2,
            timing = "ركعتان قبل صلاة الفجر",
            virtue = "«ركعتا الفجر خيرٌ من الدنيا وما فيها» — رواه مسلم"
        ),
        RawatibItem(
            id = "dhuhr_before",
            title = "سُنّة الظهر القبلية",
            rakaat = 4,
            timing = "٤ ركعات (مثنى مثنى) قبل الظهر",
            virtue = "من حافظ عليها بُني له بها بيتٌ في الجنة"
        ),
        RawatibItem(
            id = "dhuhr_after",
            title = "سُنّة الظهر البعدية",
            rakaat = 2,
            timing = "ركعتان بعد صلاة الظهر",
            virtue = "تُكمل النقص في الفريضة وترفع الدرجات"
        ),
        RawatibItem(
            id = "maghrib_after",
            title = "سُنّة المغرب البعدية",
            rakaat = 2,
            timing = "ركعتان بعد صلاة المغرب",
            virtue = "مستحب أن يُقرأ فيها بـ (قل يا أيها الكافرون) و(الإخلاص)"
        ),
        RawatibItem(
            id = "isha_after",
            title = "سُنّة العشاء البعدية",
            rakaat = 2,
            timing = "ركعتان بعد صلاة العشاء",
            virtue = "تمام الاثنتي عشرة ركعة في اليوم والليلة"
        )
    )

    val bonusSunnahList = listOf(
        RawatibItem(
            id = "duha",
            title = "صلاة الضحى (صلاة الأوابين)",
            rakaat = 2,
            timing = "من بعد الشروق بـ ١٥ دقيقة حتى قبيل الظهر",
            virtue = "تُجزئ صدقة عن ٣٦٠ مفصلاً في جسمك كل يوم"
        ),
        RawatibItem(
            id = "witr",
            title = "قيام الليل والوتر",
            rakaat = 3,
            timing = "من بعد العشاء إلى طلوع الفجر",
            virtue = "«اجعلوا آخر صلاتكم بالليل وتراً» — متفق عليه"
        )
    )
}

object SunnahRawatibRepository {
    private const val PREFS_NAME = "sunnah_rawatib_prefs"

    private val _state = MutableStateFlow<SunnahRawatibState?>(null)

    private fun todayKey(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun getStateFlow(context: Context): StateFlow<SunnahRawatibState> {
        if (_state.value == null) {
            _state.value = loadFromPrefs(context.applicationContext)
        }
        @Suppress("UNCHECKED_CAST")
        return _state.asStateFlow() as StateFlow<SunnahRawatibState>
    }

    fun loadFromPrefs(context: Context): SunnahRawatibState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedDate = prefs.getString("last_date", "")
        val today = todayKey()
        val completed = if (savedDate == today) {
            prefs.getStringSet("completed_today", emptySet())?.toSet() ?: emptySet()
        } else {
            emptySet()
        }
        val bonus = if (savedDate == today) {
            prefs.getStringSet("bonus_today", emptySet())?.toSet() ?: emptySet()
        } else {
            emptySet()
        }
        return SunnahRawatibState(
            completedIdsToday = completed,
            bonusCompletedToday = bonus,
            totalDaysCompleted12Rakaat = prefs.getInt("total_palace_days", 0),
            autoPostPrayerEnabled = prefs.getBoolean("auto_post_prayer_enabled", true),
            postPrayerDelayMinutes = prefs.getInt("post_prayer_delay_mins", 12)
        )
    }

    fun toggleRawatib(context: Context, id: String) {
        val appCtx = context.applicationContext
        val current = loadFromPrefs(appCtx)
        val wasComplete = current.isPalaceInParadiseEarnedToday
        val nextSet = if (current.completedIdsToday.contains(id)) {
            current.completedIdsToday - id
        } else {
            current.completedIdsToday + id
        }
        val nextRakaat = SunnahRawatibCatalog.rawatibList
            .filter { nextSet.contains(it.id) }
            .sumOf { it.rakaat }
        val isNowComplete = nextRakaat >= 12
        var totalDays = current.totalDaysCompleted12Rakaat
        if (!wasComplete && isNowComplete) {
            totalDays += 1
        } else if (wasComplete && !isNowComplete && totalDays > 0) {
            totalDays -= 1
        }

        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("last_date", todayKey())
            .putStringSet("completed_today", nextSet)
            .putInt("total_palace_days", totalDays)
            .apply()

        _state.value = current.copy(
            completedIdsToday = nextSet,
            totalDaysCompleted12Rakaat = totalDays
        )
    }

    fun toggleBonus(context: Context, id: String) {
        val appCtx = context.applicationContext
        val current = loadFromPrefs(appCtx)
        val nextBonus = if (current.bonusCompletedToday.contains(id)) {
            current.bonusCompletedToday - id
        } else {
            current.bonusCompletedToday + id
        }
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("last_date", todayKey())
            .putStringSet("bonus_today", nextBonus)
            .apply()
        _state.value = current.copy(bonusCompletedToday = nextBonus)
    }

    fun updatePostPrayerConfig(context: Context, enabled: Boolean, delayMinutes: Int) {
        val appCtx = context.applicationContext
        val current = loadFromPrefs(appCtx)
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean("auto_post_prayer_enabled", enabled)
            .putInt("post_prayer_delay_mins", delayMinutes)
            .apply()
        _state.value = current.copy(
            autoPostPrayerEnabled = enabled,
            postPrayerDelayMinutes = delayMinutes
        )
    }
}

object PostPrayerAdhkarScheduler {
    const val CHANNEL_ID = "post_prayer_adhkar_channel"
    const val ACTION_OPEN_AFTER_PRAYER_ADHKAR = "com.example.quran.ACTION_OPEN_AFTER_PRAYER_ADHKAR"
    const val ACTION_OPEN_SUNNAH_RAWATIB = "com.example.quran.ACTION_OPEN_SUNNAH_RAWATIB"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"

    fun scheduleAfterPrayer(context: Context, prayerId: String, prayerName: String) {
        if (prayerId.equals("SUNRISE", ignoreCase = true) || prayerName.contains("الشروق")) return

        val state = SunnahRawatibRepository.loadFromPrefs(context)
        if (!state.autoPostPrayerEnabled) return

        val delayMillis = state.postPrayerDelayMinutes.coerceIn(1, 60) * 60_000L
        val triggerAt = System.currentTimeMillis() + delayMillis

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, PostPrayerAdhkarReceiver::class.java).apply {
            putExtra(EXTRA_PRAYER_NAME, prayerName)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ("post_$prayerId").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun showNotificationNow(context: Context, prayerName: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "منبه أذكار ما بعد الصلاة",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيه لطيف بعد انتهاء وقت الصلاة لقراءة أذكار بعد الصلاة والسنن الرواتب"
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }

        val openAdhkarIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_AFTER_PRAYER_ADHKAR
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAdhkarPending = PendingIntent.getActivity(
            context,
            7301,
            openAdhkarIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openRawatibIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_SUNNAH_RAWATIB
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openRawatibPending = PendingIntent.getActivity(
            context,
            7302,
            openRawatibIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = "تقبّل الله صلاة $prayerName 🤲 لا تنسَ أذكار دُبُر الصلاة (سبحان الله ٣٣، الحمد لله ٣٣، الله أكبر ٣٣، وآية الكرسي) وسنتك الراتبة!"

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_furqan_mosque)
            .setColor(0xFF0B6B46.toInt())
            .setContentTitle("أذكار بعد صلاة $prayerName والسنن الرواتب ✨")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAdhkarPending)
            .addAction(android.R.drawable.ic_menu_agenda, "أذكار بعد الصلاة 📿", openAdhkarPending)
            .addAction(android.R.drawable.ic_menu_today, "السنن الرواتب 🕌", openRawatibPending)

        com.example.prayer.AdhanSettingsStore.getRoyalLargeIconBitmap(context)?.let { builder.setLargeIcon(it) }
        NotificationPolicyManager.applyAutoDismissTimeout(context, builder, isPersistent = false)

        try {
            NotificationManagerCompat.from(context).notify(7300 + prayerName.hashCode(), builder.build())
        } catch (_: SecurityException) {}
    }
}

class PostPrayerAdhkarReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra(PostPrayerAdhkarScheduler.EXTRA_PRAYER_NAME) ?: "المفروضة"
        PostPrayerAdhkarScheduler.showNotificationNow(context, prayerName)
    }
}
