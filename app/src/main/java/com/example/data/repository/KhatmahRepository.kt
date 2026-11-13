package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.ActiveKhatmahState
import com.example.data.model.CompletedKhatmah
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class KhatmahRepository(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("khatmah_tracker_prefs", Context.MODE_PRIVATE)

    private val _khatmahState = MutableStateFlow(loadState())
    val khatmahState: StateFlow<ActiveKhatmahState> = _khatmahState.asStateFlow()

    private fun loadState(): ActiveKhatmahState {
        val startTimestamp = prefs.getLong("khatmah_start_time", System.currentTimeMillis())
        val targetDays = prefs.getInt("khatmah_target_days", 30)
        val count = prefs.getInt("completed_khatmat_count", 0)

        val juzStr = prefs.getString("completed_juz_set", "") ?: ""
        val juzSet = if (juzStr.isBlank()) emptySet() else juzStr.split(",").mapNotNull { it.toIntOrNull() }.toSet()

        val historyJson = prefs.getString("khatmat_history_json", "[]") ?: "[]"
        val historyList = mutableListOf<CompletedKhatmah>()
        try {
            val jsonArray = JSONArray(historyJson)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                historyList.add(
                    CompletedKhatmah(
                        id = obj.getString("id"),
                        completionTimestamp = obj.getLong("timestamp"),
                        durationDays = obj.getInt("durationDays"),
                        title = obj.getString("title"),
                        note = obj.optString("note", "")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return ActiveKhatmahState(
            startTimestamp = startTimestamp,
            targetDays = targetDays,
            completedJuzSet = juzSet,
            completedKhatmatCount = count,
            completedKhatmatHistory = historyList
        )
    }

    private fun saveState(state: ActiveKhatmahState) {
        val jsonArray = JSONArray()
        state.completedKhatmatHistory.forEach { khatmah ->
            val obj = JSONObject().apply {
                put("id", khatmah.id)
                put("timestamp", khatmah.completionTimestamp)
                put("durationDays", khatmah.durationDays)
                put("title", khatmah.title)
                put("note", khatmah.note)
            }
            jsonArray.put(obj)
        }

        prefs.edit()
            .putLong("khatmah_start_time", state.startTimestamp)
            .putInt("khatmah_target_days", state.targetDays)
            .putInt("completed_khatmat_count", state.completedKhatmatCount)
            .putString("completed_juz_set", state.completedJuzSet.joinToString(","))
            .putString("khatmat_history_json", jsonArray.toString())
            .apply()

        _khatmahState.value = state
    }

    fun toggleJuz(juzNumber: Int) {
        val current = _khatmahState.value
        val newSet = if (current.completedJuzSet.contains(juzNumber)) {
            current.completedJuzSet - juzNumber
        } else {
            current.completedJuzSet + juzNumber
        }
        saveState(current.copy(completedJuzSet = newSet))
    }

    fun completeCurrentKhatmah(note: String = ""): CompletedKhatmah {
        val current = _khatmahState.value
        val newCount = current.completedKhatmatCount + 1
        val newKhatmah = CompletedKhatmah(
            id = UUID.randomUUID().toString(),
            completionTimestamp = System.currentTimeMillis(),
            durationDays = current.elapsedDays,
            title = "ختمة مباركة رقم $newCount",
            note = note.ifBlank { "تمت بحمد الله وتوفيقه" }
        )

        val updatedHistory = listOf(newKhatmah) + current.completedKhatmatHistory
        val newState = ActiveKhatmahState(
            startTimestamp = System.currentTimeMillis(),
            targetDays = current.targetDays,
            completedJuzSet = emptySet(),
            completedKhatmatCount = newCount,
            completedKhatmatHistory = updatedHistory
        )
        saveState(newState)
        return newKhatmah
    }

    fun startNewKhatmah(targetDays: Int) {
        val current = _khatmahState.value
        val newState = current.copy(
            startTimestamp = System.currentTimeMillis(),
            targetDays = targetDays,
            completedJuzSet = emptySet()
        )
        saveState(newState)
    }

    fun resetProgress() {
        val current = _khatmahState.value
        saveState(current.copy(completedJuzSet = emptySet(), startTimestamp = System.currentTimeMillis()))
    }
}
