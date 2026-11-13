package com.example.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.model.IslamicOccasionType

class IslamicOccasionAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val typeName = intent.getStringExtra("OCCASION_TYPE") ?: return
        try {
            val occasionType = IslamicOccasionType.valueOf(typeName)
            IslamicOccasionsScheduler.showNotification(context, occasionType, isTest = false)
            // Re-schedule for next week
            IslamicOccasionsScheduler.scheduleAll(context)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
