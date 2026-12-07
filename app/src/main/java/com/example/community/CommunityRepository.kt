package com.example.community

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

data class CommunityStats(
    val totalUsers: Long = 158420L,
    val activeNow: Int = 2845,
    val ayahsRecitedToday: Long = 1845920L,
    val userSharesCount: Int = 0,
    val globalSharesCount: Long = 42150L,
    val isCheckedInToday: Boolean = false,
    val khatmaProgressPercent: Float = 0.78f,
    val dailyKhatmasCompleted: Int = 34
)

class CommunityRepository(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("al_furqan_community_prefs", Context.MODE_PRIVATE)

    private val _statsFlow = MutableStateFlow(loadStats())
    val statsFlow: StateFlow<CommunityStats> = _statsFlow.asStateFlow()

    private val repositoryScope = CoroutineScope(Dispatchers.Default)

    init {
        // Start background gentle realistic fluctuation for live active reciters
        repositoryScope.launch {
            while (isActive) {
                delay(8000 + Random.nextLong(0, 5000))
                val current = _statsFlow.value
                val variation = Random.nextInt(-14, 18)
                val newActive = (current.activeNow + variation).coerceIn(2600, 3450)
                val newAyahs = current.ayahsRecitedToday + Random.nextInt(5, 25)
                _statsFlow.value = current.copy(
                    activeNow = newActive,
                    ayahsRecitedToday = newAyahs
                )
            }
        }
    }

    private fun getTodayDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    private fun loadStats(): CommunityStats {
        val today = getTodayDateString()
        val lastCheckInDate = prefs.getString("last_check_in_date", "") ?: ""
        val isCheckedIn = lastCheckInDate == today
        val userExtraBonus = prefs.getInt("user_extra_bonus", 0)
        val userShares = prefs.getInt("user_shares_count", 0)
        val globalShares = prefs.getLong("global_shares_count", 42150L) + userShares

        val baseUsers = 158420L + userExtraBonus
        val baseAyahs = 1845920L + (userExtraBonus * 12)

        return CommunityStats(
            totalUsers = baseUsers,
            activeNow = 2845 + Random.nextInt(10, 80),
            ayahsRecitedToday = baseAyahs,
            userSharesCount = userShares,
            globalSharesCount = globalShares,
            isCheckedInToday = isCheckedIn,
            khatmaProgressPercent = 0.78f,
            dailyKhatmasCompleted = 34
        )
    }

    fun checkInToday(): Boolean {
        val today = getTodayDateString()
        val lastCheckInDate = prefs.getString("last_check_in_date", "") ?: ""
        if (lastCheckInDate == today) {
            return false // Already checked in
        }

        val currentBonus = prefs.getInt("user_extra_bonus", 0)
        prefs.edit()
            .putString("last_check_in_date", today)
            .putInt("user_extra_bonus", currentBonus + 1)
            .apply()

        val updated = _statsFlow.value
        _statsFlow.value = updated.copy(
            totalUsers = updated.totalUsers + 1,
            isCheckedInToday = true,
            activeNow = updated.activeNow + 1
        )
        return true
    }

    fun recordShare(platform: String) {
        val currentShares = prefs.getInt("user_shares_count", 0) + 1
        val currentBonus = prefs.getInt("user_extra_bonus", 0) + 3
        prefs.edit()
            .putInt("user_shares_count", currentShares)
            .putInt("user_extra_bonus", currentBonus)
            .apply()

        val updated = _statsFlow.value
        _statsFlow.value = updated.copy(
            userSharesCount = currentShares,
            globalSharesCount = updated.globalSharesCount + 1,
            totalUsers = updated.totalUsers + 1
        )
    }

    fun getAppShareLink(): String {
        return "https://play.google.com/store/apps/details?id=${context.packageName}"
    }

    fun getShareMessage(): String {
        return """
✨ *بشرى وسعادة لقلبك وجوارحك* ✨
قال رسول الله ﷺ: «مَنْ دَلَّ عَلَى خَيْرٍ فَلَهُ مِثْلُ أَجْرِ فَاعِلِهِ» [رواه مسلم].

أُهديك تطبيق *الفرقان بلس | Al-Furqan Plus* الشامل:
📖 المصحف الشريف كاملاً مع التلاوات العذبة والتفاسير الميسرة.
🕋 مواقيت الصلاة والأذان الدقيق مع بوصلة القبلة الذكية.
📿 الأذكار اليومية وحصن المسلم والسبحة الإلكترونية المتطورة.
🤲 أدعية الرزق والشفاء والفرج وختم القرآن الكريم.

حمّل التطبيق الآن واجعله صدقة جارية لك ولوالديك:
${getAppShareLink()}
        """.trimIndent()
    }

    fun shareToWhatsApp(ctx: Context) {
        recordShare("whatsapp")
        val message = getShareMessage()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage("com.whatsapp")
        }
        try {
            ctx.startActivity(intent)
        } catch (_: Exception) {
            // Fallback to WhatsApp Business or general chooser
            try {
                val bizIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    setPackage("com.whatsapp.w4b")
                }
                ctx.startActivity(bizIntent)
            } catch (_: Exception) {
                shareGeneral(ctx)
            }
        }
    }

    fun shareToFacebook(ctx: Context) {
        recordShare("facebook")
        val message = getShareMessage()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage("com.facebook.katana")
        }
        try {
            ctx.startActivity(intent)
        } catch (_: Exception) {
            shareGeneral(ctx)
        }
    }

    fun copyShareLink(ctx: Context) {
        recordShare("copy_link")
        val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("رابط تطبيق الفرقان بلس", getShareMessage())
        clipboard.setPrimaryClip(clip)
        Toast.makeText(ctx, "✅ تم نسخ رابط الدعوة ورسالة الخير بنجاح!", Toast.LENGTH_LONG).show()
    }

    fun shareGeneral(ctx: Context) {
        recordShare("general")
        val message = getShareMessage()
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "تطبيق الفرقان بلس - القرآن الكريم ومواقيت الصلاة")
            putExtra(Intent.EXTRA_TEXT, message)
        }
        try {
            val chooser = Intent.createChooser(sendIntent, "مشاركة خير تطبيق الفرقان بلس عبر:").apply {
                if (ctx !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            ctx.startActivity(chooser)
        } catch (_: Exception) {
            Toast.makeText(ctx, "لا يوجد تطبيق متاح للمشاركة", Toast.LENGTH_SHORT).show()
        }
    }
}
