package com.example.prayer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AdhanVibrationDuration(
    val id: String,
    val titleArabic: String,
    val durationSeconds: Int
) {
    OFF("off", "إغلاق", 0),
    SEC_5("sec_5", "5 ثوانٍ", 5),
    SEC_10("sec_10", "10 ثوانٍ", 10),
    SEC_15("sec_15", "15 ثانية", 15),
    CONTINUOUS("continuous", "طوال الأذان", -1);

    companion object {
        fun fromId(id: String?): AdhanVibrationDuration =
            values().firstOrNull { it.id == id } ?: SEC_5
    }
}

enum class PreAdhanReminderOption(
    val minutes: Int,
    val titleArabic: String
) {
    NONE(0, "صفر"),
    MIN_5(5, "5 دقائق"),
    MIN_10(10, "10 دقائق"),
    MIN_15(15, "15 دقيقة"),
    MIN_20(20, "20 دقيقة"),
    MIN_30(30, "30 دقيقة");

    companion object {
        fun fromMinutes(minutes: Int): PreAdhanReminderOption =
            values().firstOrNull { it.minutes == minutes } ?: NONE
    }
}

enum class AdhanWallpaperStyle(
    val id: String,
    val titleArabic: String,
    val subtitleArabic: String,
    val previewColors: List<Long>
) {
    PRAYER_DYNAMIC(
        id = "prayer_dynamic",
        titleArabic = "تلقائي حسب وقت الصلاة (الموصى به)",
        subtitleArabic = "تتغير الخلفية روحانياً بين الفجر والظهر والعصر والمغرب والعشاء",
        previewColors = listOf(0xFF06231A, 0xFF0B6B46, 0xFFD4AF37)
    ),
    EMERALD_HARAM(
        id = "emerald_haram",
        titleArabic = "روضة المسجد النبوي الزمردية",
        subtitleArabic = "زمردي ملكي هادئ مع إضاءة ذهبية دافئة",
        previewColors = listOf(0xFF042217, 0xFF094730, 0xFF146C4B)
    ),
    MAKKAH_NIGHT(
        id = "makkah_night",
        titleArabic = "ليالي الحرم المكي الملكية",
        subtitleArabic = "كحلي سماوي عميق مع بريق النجوم والذهب",
        previewColors = listOf(0xFF050B14, 0xFF102340, 0xFFC4A252)
    ),
    DAWN_GOLD(
        id = "dawn_gold",
        titleArabic = "إشراقة الفجر والصفاء",
        subtitleArabic = "تدرجات شفق الفجر الفاتح المريح للعين",
        previewColors = listOf(0xFF0F2438, 0xFF285566, 0xFFB88844)
    ),
    ROSE_SUNSET(
        id = "rose_sunset",
        titleArabic = "شفق الغروب السكينة",
        subtitleArabic = "أرجواني دافئ ولحظات غروب مهيبة",
        previewColors = listOf(0xFF1E0A26, 0xFF53183C, 0xFFB54C35)
    );

    companion object {
        fun fromId(id: String?): AdhanWallpaperStyle =
            values().firstOrNull { it.id == id } ?: PRAYER_DYNAMIC
    }
}

enum class ImsakReminderMode(
    val id: String,
    val titleArabic: String,
    val subtitleArabic: String
) {
    DAILY(
        id = "daily",
        titleArabic = "يومياً طوال العام",
        subtitleArabic = "تنبيه يومي قبل الفجر لمن يصوم الفرض أو التطوع في أي يوم"
    ),
    RAMADAN_AND_SUNNAH(
        id = "ramadan_sunnah",
        titleArabic = "رمضان والسنن فقط",
        subtitleArabic = "رمضان، الاثنين والخميس، الأيام البيض، ويوم عرفة"
    ),
    OFF(
        id = "off",
        titleArabic = "إيقاف التنبيه",
        subtitleArabic = "عرض وقت الإمساك في الجدول دون تنبيه صوتي"
    );

    companion object {
        fun fromId(id: String?): ImsakReminderMode =
            values().firstOrNull { it.id == id } ?: DAILY
    }
}

data class PerPrayerAdhanConfig(
    val alertMode: AdhanAlertMode = AdhanAlertMode.FULL_ADHAN,
    val manualOffsetMinutes: Int = 0,
    val preAdhanMinutes: Int = 0
) {
    val isEnabled: Boolean
        get() = alertMode != AdhanAlertMode.MUTED
}

data class AdhanAdvancedSettings(
    val volumePercent: Int = 85,
    val fadeInEnabled: Boolean = true,
    val vibrationDuration: AdhanVibrationDuration = AdhanVibrationDuration.SEC_5,
    val flipToSilence: Boolean = false,
    val stopWithVolumeKeys: Boolean = false,
    val floatingAdhanEnabled: Boolean = true,
    val doNotInterruptActiveApps: Boolean = true,
    val wakeLockScreenOnAdhan: Boolean = true,
    val fajrDedicatedAdhan: Boolean = true,
    val autoPostAdhanDuaa: Boolean = true,
    val postAdhanVoiceEnabled: Boolean = true,
    val smartAudioStreamSafety: Boolean = true,
    val imsakMode: ImsakReminderMode = ImsakReminderMode.DAILY,
    val imsakOffsetMinutes: Int = 10,
    val wallpaperStyle: AdhanWallpaperStyle = AdhanWallpaperStyle.PRAYER_DYNAMIC,
    val perPrayer: Map<PrayerType, PerPrayerAdhanConfig> = emptyMap()
) {
    fun configFor(prayer: PrayerType): PerPrayerAdhanConfig {
        return perPrayer[prayer] ?: PerPrayerAdhanConfig(
            alertMode = if (prayer.hasAdhan) AdhanAlertMode.FULL_ADHAN else AdhanAlertMode.MUTED
        )
    }
}

/**
 * Centralized settings and notification helper shared across UI, ViewModel, AlarmReceiver, and ForegroundService.
 */
object AdhanSettingsStore {

    private const val PREFS_NAME = "prayer_prefs"

    val configurablePrayers: List<PrayerType> = listOf(
        PrayerType.FAJR,
        PrayerType.SUNRISE,
        PrayerType.DHUHR,
        PrayerType.ASR,
        PrayerType.MAGHRIB,
        PrayerType.ISHA
    )

    private val mutableSettings = MutableStateFlow<AdhanAdvancedSettings?>(null)

    fun observe(context: Context): StateFlow<AdhanAdvancedSettings> {
        if (mutableSettings.value == null) {
            mutableSettings.value = load(context)
        }
        @Suppress("UNCHECKED_CAST")
        return mutableSettings as StateFlow<AdhanAdvancedSettings>
    }

    fun getCurrent(context: Context): AdhanAdvancedSettings {
        val cached = mutableSettings.value
        if (cached != null) return cached
        return load(context).also { mutableSettings.value = it }
    }

    fun load(context: Context): AdhanAdvancedSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val perPrayerMap = configurablePrayers.associateWith { prayer ->
            val defaultMode = if (prayer.hasAdhan) AdhanAlertMode.FULL_ADHAN.name else AdhanAlertMode.MUTED.name
            val modeStr = prefs.getString("alert_mode_${prayer.id}", defaultMode) ?: defaultMode
            val mode = try { AdhanAlertMode.valueOf(modeStr) } catch (_: Exception) {
                if (prayer.hasAdhan) AdhanAlertMode.FULL_ADHAN else AdhanAlertMode.MUTED
            }
            val offset = prefs.getInt("manual_offset_${prayer.id}", 0).coerceIn(-60, 60)
            val preMin = prefs.getInt("pre_adhan_min_${prayer.id}", 0).coerceIn(0, 60)
            PerPrayerAdhanConfig(
                alertMode = mode,
                manualOffsetMinutes = offset,
                preAdhanMinutes = preMin
            )
        }

        return AdhanAdvancedSettings(
            volumePercent = prefs.getInt("adhan_volume_percent", 85).coerceIn(0, 100),
            fadeInEnabled = prefs.getBoolean("adhan_fade_in_enabled", true),
            vibrationDuration = AdhanVibrationDuration.fromId(
                prefs.getString("adhan_vibration_duration", AdhanVibrationDuration.SEC_5.id)
            ),
            flipToSilence = prefs.getBoolean("adhan_flip_to_silence", false),
            stopWithVolumeKeys = prefs.getBoolean("adhan_stop_volume_keys_v2", false),
            floatingAdhanEnabled = prefs.getBoolean("adhan_floating_enabled", true),
            doNotInterruptActiveApps = prefs.getBoolean("adhan_no_interrupt_active_apps", true),
            wakeLockScreenOnAdhan = prefs.getBoolean("adhan_wake_lock_screen", true),
            fajrDedicatedAdhan = prefs.getBoolean("adhan_fajr_dedicated", true),
            autoPostAdhanDuaa = prefs.getBoolean("adhan_auto_post_duaa", true),
            postAdhanVoiceEnabled = prefs.getBoolean("adhan_post_voice_enabled", true),
            smartAudioStreamSafety = prefs.getBoolean("adhan_smart_stream_safety", true),
            imsakMode = ImsakReminderMode.fromId(
                prefs.getString("adhan_imsak_mode", ImsakReminderMode.DAILY.id)
            ),
            imsakOffsetMinutes = prefs.getInt("adhan_imsak_offset_min", 10).coerceIn(5, 45),
            wallpaperStyle = AdhanWallpaperStyle.fromId(
                prefs.getString("adhan_wallpaper_id", AdhanWallpaperStyle.PRAYER_DYNAMIC.id)
            ),
            perPrayer = perPrayerMap
        )
    }

    fun save(context: Context, settings: AdhanAdvancedSettings) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
            .putInt("adhan_volume_percent", settings.volumePercent.coerceIn(0, 100))
            .putBoolean("adhan_fade_in_enabled", settings.fadeInEnabled)
            .putString("adhan_vibration_duration", settings.vibrationDuration.id)
            .putBoolean("adhan_flip_to_silence", settings.flipToSilence)
            .putBoolean("adhan_stop_volume_keys_v2", settings.stopWithVolumeKeys)
            .putBoolean("adhan_floating_enabled", settings.floatingAdhanEnabled)
            .putBoolean("adhan_no_interrupt_active_apps", settings.doNotInterruptActiveApps)
            .putBoolean("adhan_wake_lock_screen", settings.wakeLockScreenOnAdhan)
            .putBoolean("adhan_fajr_dedicated", settings.fajrDedicatedAdhan)
            .putBoolean("adhan_auto_post_duaa", settings.autoPostAdhanDuaa)
            .putBoolean("adhan_post_voice_enabled", settings.postAdhanVoiceEnabled)
            .putBoolean("adhan_smart_stream_safety", settings.smartAudioStreamSafety)
            .putString("adhan_imsak_mode", settings.imsakMode.id)
            .putInt("adhan_imsak_offset_min", settings.imsakOffsetMinutes.coerceIn(5, 45))
            .putString("adhan_wallpaper_id", settings.wallpaperStyle.id)

        configurablePrayers.forEach { prayer ->
            val cfg = settings.configFor(prayer)
            editor.putString("alert_mode_${prayer.id}", cfg.alertMode.name)
            editor.putInt("manual_offset_${prayer.id}", cfg.manualOffsetMinutes.coerceIn(-60, 60))
            editor.putInt("pre_adhan_min_${prayer.id}", cfg.preAdhanMinutes.coerceIn(0, 60))
        }
        editor.apply()
        mutableSettings.value = settings
    }

    fun update(context: Context, transform: (AdhanAdvancedSettings) -> AdhanAdvancedSettings): AdhanAdvancedSettings {
        val updated = transform(getCurrent(context))
        save(context, updated)
        return updated
    }

    @Volatile
    private var cachedRoyalIcon: Bitmap? = null

    fun getRoyalLargeIconBitmap(context: Context): Bitmap? {
        cachedRoyalIcon?.let { if (!it.isRecycled) return it }
        return try {
            val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
            val raw = BitmapFactory.decodeResource(context.resources, R.drawable.ic_quran_pearl_crown_1795705829194, opts)
            if (raw != null) {
                val scaled = Bitmap.createScaledBitmap(raw, 128, 128, true)
                if (scaled !== raw) raw.recycle()
                cachedRoyalIcon = scaled
                scaled
            } else null
        } catch (_: Exception) {
            null
        }
    }
}
