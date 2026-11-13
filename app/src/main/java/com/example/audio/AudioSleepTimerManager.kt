package com.example.audio

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SleepTimerState(
    val isActive: Boolean = false,
    val totalMinutes: Int = 0,
    val remainingSeconds: Int = 0,
    val stopAtEndOfSurah: Boolean = false
) {
    val formattedRemaining: String
        get() {
            if (!isActive) return ""
            if (stopAtEndOfSurah) return "عند نهاية السورة"
            val m = remainingSeconds / 60
            val s = remainingSeconds % 60
            return String.format("%02d:%02d", m, s)
        }
}

class AudioSleepTimerManager {

    private val scope = CoroutineScope(Dispatchers.Main)
    private var timerJob: Job? = null

    private val _timerState = MutableStateFlow(SleepTimerState())
    val timerState: StateFlow<SleepTimerState> = _timerState.asStateFlow()

    var onTimerExpired: (() -> Unit)? = null

    fun startTimerMinutes(minutes: Int) {
        cancelTimer()
        if (minutes <= 0) return

        val totalSeconds = minutes * 60
        _timerState.value = SleepTimerState(
            isActive = true,
            totalMinutes = minutes,
            remainingSeconds = totalSeconds,
            stopAtEndOfSurah = false
        )

        timerJob = scope.launch {
            var remaining = totalSeconds
            while (isActive && remaining > 0) {
                delay(1000L)
                remaining -= 1
                _timerState.value = _timerState.value.copy(remainingSeconds = remaining)
            }
            if (remaining <= 0) {
                _timerState.value = SleepTimerState()
                onTimerExpired?.invoke()
            }
        }
    }

    fun setStopAtEndOfSurah() {
        cancelTimer()
        _timerState.value = SleepTimerState(
            isActive = true,
            totalMinutes = 0,
            remainingSeconds = 0,
            stopAtEndOfSurah = true
        )
    }

    fun onSurahFinished() {
        if (_timerState.value.isActive && _timerState.value.stopAtEndOfSurah) {
            cancelTimer()
            onTimerExpired?.invoke()
        }
    }

    fun cancelTimer() {
        timerJob?.cancel()
        timerJob = null
        _timerState.value = SleepTimerState()
    }
}
