package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.data.model.QuranReciter
import com.example.data.model.RepeatMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioPlayerState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentSurah: Int = 1,
    val currentAyah: Int = 1,
    val surahName: String = "",
    val reciter: QuranReciter = QuranReciter.ALAFASY,
    val repeatMode: RepeatMode = RepeatMode.ONCE,
    val currentRepeatCount: Int = 1,
    val error: String? = null
)

class QuranAudioPlayer(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private val _playerState = MutableStateFlow(AudioPlayerState())
    val playerState: StateFlow<AudioPlayerState> = _playerState.asStateFlow()

    var onAyahChanged: ((Int, Int) -> Unit)? = null
    var onSurahCompleted: (() -> Unit)? = null
    private var totalAyahsInCurrentSurah: Int = 7

    // Hifz range repeat state (-1 means inactive)
    private var activeRangeStart: Int = -1
    private var activeRangeEnd: Int = -1
    private var activeRangeRepeatTotal: Int = 1 // -1 means infinite loop
    private var activeRangeIteration: Int = 1

    fun clearRange() {
        activeRangeStart = -1
        activeRangeEnd = -1
        activeRangeRepeatTotal = 1
        activeRangeIteration = 1
    }

    fun playAyahRange(
        surahNumber: Int,
        startAyah: Int,
        endAyah: Int,
        surahName: String,
        totalAyahs: Int,
        rangeRepeatCount: Int = 3,
        perAyahRepeat: RepeatMode = _playerState.value.repeatMode,
        reciter: QuranReciter = _playerState.value.reciter
    ) {
        val safeStart = startAyah.coerceIn(1, totalAyahs)
        val safeEnd = endAyah.coerceIn(safeStart, totalAyahs)
        activeRangeStart = safeStart
        activeRangeEnd = safeEnd
        activeRangeRepeatTotal = rangeRepeatCount
        activeRangeIteration = 1
        playAyahInternal(
            surahNumber = surahNumber,
            ayahNumber = safeStart,
            surahName = surahName,
            totalAyahs = totalAyahs,
            reciter = reciter,
            repeatMode = perAyahRepeat,
            repeatCount = 1,
            preserveRange = true
        )
    }

    fun setReciter(reciter: QuranReciter) {
        val currentState = _playerState.value
        _playerState.value = currentState.copy(reciter = reciter)
        if (currentState.isPlaying || currentState.isBuffering) {
            playAyah(
                surahNumber = currentState.currentSurah,
                ayahNumber = currentState.currentAyah,
                surahName = currentState.surahName,
                totalAyahs = totalAyahsInCurrentSurah,
                reciter = reciter,
                repeatMode = currentState.repeatMode
            )
        }
    }

    fun setRepeatMode(repeatMode: RepeatMode) {
        _playerState.value = _playerState.value.copy(
            repeatMode = repeatMode,
            currentRepeatCount = 1
        )
    }

    fun cycleRepeatMode(): RepeatMode {
        val current = _playerState.value.repeatMode
        val allModes = RepeatMode.values()
        val nextIndex = (allModes.indexOf(current) + 1) % allModes.size
        val nextMode = allModes[nextIndex]
        setRepeatMode(nextMode)
        return nextMode
    }

    fun playAyah(
        surahNumber: Int,
        ayahNumber: Int,
        surahName: String,
        totalAyahs: Int,
        reciter: QuranReciter = _playerState.value.reciter,
        repeatMode: RepeatMode = _playerState.value.repeatMode,
        repeatCount: Int = 1
    ) {
        playAyahInternal(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            surahName = surahName,
            totalAyahs = totalAyahs,
            reciter = reciter,
            repeatMode = repeatMode,
            repeatCount = repeatCount,
            preserveRange = false
        )
    }

    private fun playAyahInternal(
        surahNumber: Int,
        ayahNumber: Int,
        surahName: String,
        totalAyahs: Int,
        reciter: QuranReciter,
        repeatMode: RepeatMode,
        repeatCount: Int,
        preserveRange: Boolean
    ) {
        if (!preserveRange) {
            clearRange()
        }
        totalAyahsInCurrentSurah = totalAyahs
        _playerState.value = _playerState.value.copy(
            isBuffering = true,
            isPlaying = false,
            currentSurah = surahNumber,
            currentAyah = ayahNumber,
            surahName = surahName,
            reciter = reciter,
            repeatMode = repeatMode,
            currentRepeatCount = repeatCount,
            error = null
        )

        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null

            val surahFormatted = String.format("%03d", surahNumber)
            val ayahFormatted = String.format("%03d", ayahNumber)
            val audioUrl = if (reciter.isSurahLevel) {
                "${reciter.baseUrl}$surahFormatted.mp3"
            } else {
                "${reciter.baseUrl}$surahFormatted$ayahFormatted.mp3"
            }

            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(audioUrl)
                setOnPreparedListener { mp ->
                    mp.start()
                    _playerState.value = _playerState.value.copy(
                        isPlaying = true,
                        isBuffering = false
                    )
                    onAyahChanged?.invoke(surahNumber, ayahNumber)
                }
                setOnCompletionListener {
                    handleAyahCompletion(surahNumber, ayahNumber, surahName, totalAyahs)
                }
                setOnErrorListener { _, _, _ ->
                    _playerState.value = _playerState.value.copy(
                        isPlaying = false,
                        isBuffering = false,
                        error = "تعذر تشغيل التلاوة الصوتية، يرجى التحقق من الاتصال بالإنترنت"
                    )
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            _playerState.value = _playerState.value.copy(
                isPlaying = false,
                isBuffering = false,
                error = e.localizedMessage ?: "خطأ في تشغيل الصوت"
            )
        }
    }

    private fun handleAyahCompletion(
        surahNumber: Int,
        ayahNumber: Int,
        surahName: String,
        totalAyahs: Int
    ) {
        val currentState = _playerState.value
        val repeatMode = currentState.repeatMode
        val currentRepeat = currentState.currentRepeatCount
        val inRange = activeRangeStart > 0 && activeRangeEnd >= activeRangeStart

        if (repeatMode == RepeatMode.INFINITE) {
            playAyahInternal(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                surahName = surahName,
                totalAyahs = totalAyahs,
                reciter = currentState.reciter,
                repeatMode = repeatMode,
                repeatCount = currentRepeat + 1,
                preserveRange = inRange
            )
        } else if (currentRepeat < repeatMode.count) {
            playAyahInternal(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                surahName = surahName,
                totalAyahs = totalAyahs,
                reciter = currentState.reciter,
                repeatMode = repeatMode,
                repeatCount = currentRepeat + 1,
                preserveRange = inRange
            )
        } else if (inRange && !currentState.reciter.isSurahLevel) {
            if (ayahNumber < activeRangeEnd) {
                playAyahInternal(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber + 1,
                    surahName = surahName,
                    totalAyahs = totalAyahs,
                    reciter = currentState.reciter,
                    repeatMode = repeatMode,
                    repeatCount = 1,
                    preserveRange = true
                )
            } else if (activeRangeRepeatTotal == -1 || activeRangeIteration < activeRangeRepeatTotal) {
                activeRangeIteration += 1
                playAyahInternal(
                    surahNumber = surahNumber,
                    ayahNumber = activeRangeStart,
                    surahName = surahName,
                    totalAyahs = totalAyahs,
                    reciter = currentState.reciter,
                    repeatMode = repeatMode,
                    repeatCount = 1,
                    preserveRange = true
                )
            } else {
                clearRange()
                _playerState.value = currentState.copy(isPlaying = false, currentRepeatCount = 1)
                onSurahCompleted?.invoke()
            }
        } else {
            // Move to next ayah in surah (unless reciter plays full surah track or last ayah reached)
            if (!currentState.reciter.isSurahLevel && ayahNumber < totalAyahs) {
                playAyahInternal(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber + 1,
                    surahName = surahName,
                    totalAyahs = totalAyahs,
                    reciter = currentState.reciter,
                    repeatMode = repeatMode,
                    repeatCount = 1,
                    preserveRange = false
                )
            } else {
                _playerState.value = currentState.copy(isPlaying = false, currentRepeatCount = 1)
                onSurahCompleted?.invoke()
            }
        }
    }

    fun togglePlayPause() {
        mediaPlayer?.let { player ->
            if (player.isPlaying) {
                player.pause()
                _playerState.value = _playerState.value.copy(isPlaying = false)
            } else {
                player.start()
                _playerState.value = _playerState.value.copy(isPlaying = true)
            }
        }
    }

    fun stop() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
        _playerState.value = _playerState.value.copy(
            isPlaying = false,
            isBuffering = false,
            currentRepeatCount = 1
        )
    }

    fun nextAyah() {
        val state = _playerState.value
        if (state.currentAyah < totalAyahsInCurrentSurah) {
            playAyah(
                surahNumber = state.currentSurah,
                ayahNumber = state.currentAyah + 1,
                surahName = state.surahName,
                totalAyahs = totalAyahsInCurrentSurah,
                reciter = state.reciter,
                repeatMode = state.repeatMode,
                repeatCount = 1
            )
        }
    }

    fun previousAyah() {
        val state = _playerState.value
        if (state.currentAyah > 1) {
            playAyah(
                surahNumber = state.currentSurah,
                ayahNumber = state.currentAyah - 1,
                surahName = state.surahName,
                totalAyahs = totalAyahsInCurrentSurah,
                reciter = state.reciter,
                repeatMode = state.repeatMode,
                repeatCount = 1
            )
        }
    }

    fun release() {
        stop()
    }
}
