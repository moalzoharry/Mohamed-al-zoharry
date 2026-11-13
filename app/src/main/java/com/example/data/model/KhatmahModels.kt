package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CompletedKhatmah(
    val id: String,
    val completionTimestamp: Long,
    val durationDays: Int,
    val title: String,
    val note: String = ""
) {
    fun formatFormattedDate(): String {
        val sdf = SimpleDateFormat("yyyy/MM/dd - hh:mm a", Locale("ar"))
        return sdf.format(Date(completionTimestamp))
    }
}

data class ActiveKhatmahState(
    val id: String = "active_khatmah",
    val startTimestamp: Long = System.currentTimeMillis(),
    val targetDays: Int = 30, // Default 30-day Khatmah
    val completedJuzSet: Set<Int> = emptySet(),
    val completedKhatmatCount: Int = 0,
    val completedKhatmatHistory: List<CompletedKhatmah> = emptyList()
) {
    val progressPercent: Float
        get() = (completedJuzSet.size / 30f).coerceIn(0f, 1f)

    val remainingJuzCount: Int
        get() = (30 - completedJuzSet.size).coerceAtLeast(0)

    val elapsedDays: Int
        get() {
            val diffMs = System.currentTimeMillis() - startTimestamp
            return (diffMs / (1000 * 60 * 60 * 24)).toInt().coerceAtLeast(1)
        }
}
