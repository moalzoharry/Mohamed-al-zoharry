package com.example.tasbih

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-wide Tasbih counter state synchronized across UI (TasbihScreen),
 * hardware volume buttons (MainActivity.onKeyDown), and lock screen notification actions.
 */
object TasbihSharedController {

    private const val PREFS_NAME = "tasbih_shared_state"

    @Volatile
    private var initialized = false
    private lateinit var prefs: SharedPreferences
    private var soundManager: TasbihSoundManager? = null

    private val _count = MutableStateFlow(0)
    val count: StateFlow<Int> = _count.asStateFlow()

    private val _totalCount = MutableStateFlow(0)
    val totalCount: StateFlow<Int> = _totalCount.asStateFlow()

    private val _cycles = MutableStateFlow(0)
    val cycles: StateFlow<Int> = _cycles.asStateFlow()

    private val _targetLimit = MutableStateFlow(33) // 0 = open/unlimited
    val targetLimit: StateFlow<Int> = _targetLimit.asStateFlow()

    private val _selectedDhikr = MutableStateFlow("سُبْحَانَ اللَّهِ")
    val selectedDhikr: StateFlow<String> = _selectedDhikr.asStateFlow()

    fun ensureInitialized(context: Context): TasbihSoundManager {
        val appCtx = context.applicationContext
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    _count.value = prefs.getInt("count", 0)
                    _totalCount.value = prefs.getInt("total_count", 0)
                    _cycles.value = prefs.getInt("cycles", 0)
                    _targetLimit.value = prefs.getInt("target_limit", 33)
                    _selectedDhikr.value = prefs.getString("selected_dhikr", "سُبْحَانَ اللَّهِ") ?: "سُبْحَانَ اللَّهِ"
                    soundManager = TasbihSoundManager(appCtx)
                    initialized = true
                }
            }
        }
        return soundManager!!
    }

    private fun persist() {
        if (!initialized) return
        prefs.edit()
            .putInt("count", _count.value)
            .putInt("total_count", _totalCount.value)
            .putInt("cycles", _cycles.value)
            .putInt("target_limit", _targetLimit.value)
            .putString("selected_dhikr", _selectedDhikr.value)
            .apply()
    }

    fun increment(context: Context): Boolean {
        val sm = ensureInitialized(context)
        val next = _count.value + 1
        _totalCount.value += 1
        val limit = _targetLimit.value
        var completedCycle = false

        if (limit > 0) {
            if (next >= limit) {
                _count.value = 0
                _cycles.value += 1
                completedCycle = true
                sm.performCompletionVibration()
                sm.playCompletionPhrase()
            } else {
                _count.value = next
                sm.performClickVibration()
            }
        } else {
            _count.value = next
            sm.performClickVibration()
            if (next % 33 == 0) {
                completedCycle = true
                sm.performCompletionVibration()
                sm.playCompletionPhrase()
            }
        }

        persist()
        if (sm.isLockScreenTasbihEnabled.value) {
            LockScreenTasbihManager.update(context)
        }
        return completedCycle
    }

    fun decrement(context: Context) {
        val sm = ensureInitialized(context)
        if (_count.value > 0) {
            _count.value -= 1
            if (_totalCount.value > 0) _totalCount.value -= 1
            sm.performClickVibration()
            persist()
            if (sm.isLockScreenTasbihEnabled.value) {
                LockScreenTasbihManager.update(context)
            }
        }
    }

    fun reset(context: Context, resetTotal: Boolean = false) {
        val sm = ensureInitialized(context)
        _count.value = 0
        _cycles.value = 0
        if (resetTotal) _totalCount.value = 0
        persist()
        if (sm.isLockScreenTasbihEnabled.value) {
            LockScreenTasbihManager.update(context)
        }
    }

    fun setTarget(context: Context, target: Int) {
        val sm = ensureInitialized(context)
        _targetLimit.value = target
        _count.value = 0
        persist()
        if (sm.isLockScreenTasbihEnabled.value) {
            LockScreenTasbihManager.update(context)
        }
    }

    fun setDhikr(context: Context, dhikr: String) {
        val sm = ensureInitialized(context)
        _selectedDhikr.value = dhikr
        _count.value = 0
        persist()
        if (sm.isLockScreenTasbihEnabled.value) {
            LockScreenTasbihManager.update(context)
        }
    }

    fun setLockScreenEnabled(context: Context, enabled: Boolean) {
        val sm = ensureInitialized(context)
        sm.setLockScreenTasbihEnabled(enabled)
        if (enabled) {
            LockScreenTasbihManager.update(context)
        } else {
            LockScreenTasbihManager.cancel(context)
        }
    }
}
