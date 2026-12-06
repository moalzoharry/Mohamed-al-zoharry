package com.example.tasbih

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

object LockScreenTasbihManager {

    const val CHANNEL_ID = "lock_screen_tasbih_channel"
    private const val NOTIFICATION_ID = 88002

    const val ACTION_INCREMENT = "com.example.quran.ACTION_LOCKSCREEN_TASBIH_INC"
    const val ACTION_RESET = "com.example.quran.ACTION_LOCKSCREEN_TASBIH_RESET"
    const val ACTION_CLOSE = "com.example.quran.ACTION_LOCKSCREEN_TASBIH_CLOSE"
    const val ACTION_RESTORE = "com.example.quran.ACTION_LOCKSCREEN_TASBIH_RESTORE"
    const val ACTION_OPEN_TASBIH = "com.example.quran.ACTION_OPEN_TASBIH"

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "مسبحة شاشة القفل الذكية",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "يتيح لك التسبيح مباشرة من شاشة القفل مع الاهتزاز والصوت"
                setShowBadge(false)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun update(context: Context) {
        val sm = TasbihSharedController.ensureInitialized(context)
        if (!sm.isLockScreenTasbihEnabled.value) return
        createChannel(context)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val count = TasbihSharedController.count.value
        val target = TasbihSharedController.targetLimit.value
        val total = TasbihSharedController.totalCount.value
        val cycles = TasbihSharedController.cycles.value
        val dhikr = TasbihSharedController.selectedDhikr.value

        val progressText = if (target > 0) "$count / $target" else "$count (مفتوح ♾️)"
        val title = "📿 $dhikr • $progressText"
        val subtitle = "الدورات: $cycles • الإجمالي: $total"

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_TASBIH
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            200,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val incIntent = Intent(context, TasbihLockScreenReceiver::class.java).apply {
            action = ACTION_INCREMENT
        }
        val incPending = PendingIntent.getBroadcast(
            context,
            201,
            incIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val resetIntent = Intent(context, TasbihLockScreenReceiver::class.java).apply {
            action = ACTION_RESET
        }
        val resetPending = PendingIntent.getBroadcast(
            context,
            202,
            resetIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val closeIntent = Intent(context, TasbihLockScreenReceiver::class.java).apply {
            action = ACTION_CLOSE
        }
        val closePending = PendingIntent.getBroadcast(
            context,
            203,
            closeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val restoreIntent = Intent(context, TasbihLockScreenReceiver::class.java).apply {
            action = ACTION_RESTORE
        }
        val restorePending = PendingIntent.getBroadcast(
            context,
            204,
            restoreIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_furqan_mosque)
            .setColor(0xFF0B6B46.toInt())
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(openPending)
            .setDeleteIntent(restorePending)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setShowWhen(false)
            .addAction(0, "📿 سبّح (+1)", incPending)
            .addAction(0, "🔄 تصفير", resetPending)
            .addAction(0, "✖️ إخفاء", closePending)
            .build()

        try {
            manager.notify(NOTIFICATION_ID, notification)
        } catch (_: Exception) {}
    }

    fun cancel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(NOTIFICATION_ID)
    }
}

class TasbihLockScreenReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            LockScreenTasbihManager.ACTION_INCREMENT -> {
                TasbihSharedController.increment(context)
            }
            LockScreenTasbihManager.ACTION_RESET -> {
                TasbihSharedController.reset(context, resetTotal = false)
            }
            LockScreenTasbihManager.ACTION_CLOSE -> {
                TasbihSharedController.setLockScreenEnabled(context, false)
            }
            LockScreenTasbihManager.ACTION_RESTORE -> {
                val prefs = context.getSharedPreferences("tasbih_voice_prefs", Context.MODE_PRIVATE)
                val now = System.currentTimeMillis()
                val last = prefs.getLong("last_tasbih_restore_ms", 0L)
                if (now - last >= 2_000L && prefs.getBoolean("lock_screen_tasbih_enabled", false)) {
                    prefs.edit().putLong("last_tasbih_restore_ms", now).apply()
                    LockScreenTasbihManager.update(context)
                }
            }
        }
    }
}
