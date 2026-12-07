package com.example.tasbih

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Available voice phrases announced when the Tasbih target cycle is reached.
 */
data class TasbihCompletionVoice(
    val id: String,
    val titleArabic: String,
    val spokenText: String
)

object PresetTasbihVoices {
    val list: List<TasbihCompletionVoice> = listOf(
        TasbihCompletionVoice(
            id = "hamd_waffaqana",
            titleArabic = "«الْحَمْدُ لِلَّهِ الَّذِي وَفَّقَنَا لِهَٰذَا»",
            spokenText = "الْحَمْدُ لِلَّهِ الَّذِي وَفَّقَنَا لِهَٰذَا وَهَدَانَا لِهَٰذَا، تَقَبَّلَ اللَّهُ مِنَّا وَمِنْكُمْ"
        ),
        TasbihCompletionVoice(
            id = "subhan_allah_bihamdihi",
            titleArabic = "«سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ»",
            spokenText = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ ، سُبْحَانَ اللَّهِ الْعَظِيمِ"
        ),
        TasbihCompletionVoice(
            id = "takbeer_kabira",
            titleArabic = "«اللَّهُ أَكْبَرُ كَبِيرًا»",
            spokenText = "اللَّهُ أَكْبَرُ كَبِيرًا ، وَالْحَمْدُ لِلَّهِ كَثِيرًا"
        ),
        TasbihCompletionVoice(
            id = "tahlil_kamel",
            titleArabic = "«لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ»",
            spokenText = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ"
        ),
        TasbihCompletionVoice(
            id = "yunus_duaa",
            titleArabic = "«لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ»",
            spokenText = "سُبْحَانَكَ اللَّهُمَّ لَا إِلَهَ إِلَّا أَنْتَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ"
        ),
        TasbihCompletionVoice(
            id = "istighfar",
            titleArabic = "«أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ»",
            spokenText = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ"
        ),
        TasbihCompletionVoice(
            id = "salawat",
            titleArabic = "«اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ»",
            spokenText = "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى سَيِّدِنَا مُحَمَّدٍ"
        )
    )
}

/**
 * Manages audio, speech synthesis (TTS), custom local MP3/audio file playback,
 * and multi-level haptic vibration for the smart Tasbih counter.
 */
class TasbihSoundManager(private val context: Context) : TextToSpeech.OnInitListener {

    private val prefs: SharedPreferences = context.getSharedPreferences("tasbih_voice_prefs", Context.MODE_PRIVATE)

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var isTtsInitRequested = false
    @Volatile
    private var isReleased = false
    private var pendingSpeakText: String? = null
    private var mediaPlayer: MediaPlayer? = null

    private val _selectedVoiceId = MutableStateFlow(prefs.getString("selected_voice_id", "hamd_waffaqana") ?: "hamd_waffaqana")
    val selectedVoiceId: StateFlow<String> = _selectedVoiceId.asStateFlow()

    private val _isVoiceEnabled = MutableStateFlow(prefs.getBoolean("voice_completion_enabled", true))
    val isVoiceEnabled: StateFlow<Boolean> = _isVoiceEnabled.asStateFlow()

    private val _isVibrationEnabled = MutableStateFlow(prefs.getBoolean("tasbih_vibration_enabled", true))
    val isVibrationEnabled: StateFlow<Boolean> = _isVibrationEnabled.asStateFlow()

    private val _vibrationIntensity = MutableStateFlow(prefs.getString("vibration_intensity", "MEDIUM") ?: "MEDIUM")
    val vibrationIntensity: StateFlow<String> = _vibrationIntensity.asStateFlow()

    private val _isVolumeKeyTasbihEnabled = MutableStateFlow(prefs.getBoolean("volume_key_tasbih_enabled", true))
    val isVolumeKeyTasbihEnabled: StateFlow<Boolean> = _isVolumeKeyTasbihEnabled.asStateFlow()

    private val _isLockScreenTasbihEnabled = MutableStateFlow(prefs.getBoolean("lock_screen_tasbih_enabled", false))
    val isLockScreenTasbihEnabled: StateFlow<Boolean> = _isLockScreenTasbihEnabled.asStateFlow()

    private val _customAudioFilePath = MutableStateFlow(prefs.getString("custom_voice_path", "") ?: "")
    val customAudioFilePath: StateFlow<String> = _customAudioFilePath.asStateFlow()

    private val _customAudioName = MutableStateFlow(prefs.getString("custom_voice_name", "") ?: "")
    val customAudioName: StateFlow<String> = _customAudioName.asStateFlow()

    init {
        try {
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                if (!isReleased) ensureTtsInitialized()
            }, 1800L)
        } catch (_: Exception) {}
    }

    private fun ensureTtsInitialized() {
        if (isReleased || isTtsInitRequested) return
        isTtsInitRequested = true
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (_: Exception) {}
    }

    override fun onInit(status: Int) {
        if (isReleased) return
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("ar"))
            isTtsReady = (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED)
            tts?.setSpeechRate(0.92f)
            tts?.setPitch(1.05f)
            val queued = pendingSpeakText
            pendingSpeakText = null
            if (isTtsReady && !queued.isNullOrEmpty()) {
                speakText(queued)
            }
        }
    }

    fun setVoiceEnabled(enabled: Boolean) {
        _isVoiceEnabled.value = enabled
        prefs.edit().putBoolean("voice_completion_enabled", enabled).apply()
    }

    fun setVibrationEnabled(enabled: Boolean) {
        _isVibrationEnabled.value = enabled
        prefs.edit().putBoolean("tasbih_vibration_enabled", enabled).apply()
    }

    fun setVibrationIntensity(intensity: String) {
        _vibrationIntensity.value = intensity
        prefs.edit().putString("vibration_intensity", intensity).apply()
    }

    fun setVolumeKeyTasbihEnabled(enabled: Boolean) {
        _isVolumeKeyTasbihEnabled.value = enabled
        prefs.edit().putBoolean("volume_key_tasbih_enabled", enabled).apply()
    }

    fun setLockScreenTasbihEnabled(enabled: Boolean) {
        _isLockScreenTasbihEnabled.value = enabled
        prefs.edit().putBoolean("lock_screen_tasbih_enabled", enabled).apply()
    }

    fun selectPresetVoice(voiceId: String) {
        _selectedVoiceId.value = voiceId
        prefs.edit()
            .putString("selected_voice_id", voiceId)
            .apply()
    }

    /**
     * Copies selected audio file from Uri to app internal files dir so it always remains accessible
     * even after reboots or permission expiry.
     */
    fun importAudioFromUri(uri: Uri, displayName: String): Boolean {
        return try {
            val dir = File(context.filesDir, "tasbih_audio")
            if (!dir.exists()) dir.mkdirs()
            val destFile = File(dir, "custom_tasbih_completion.mp3")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            setCustomAudioFile(destFile.absolutePath, displayName)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun setCustomAudioFile(path: String, name: String) {
        _customAudioFilePath.value = path
        _customAudioName.value = name
        _selectedVoiceId.value = "custom_file"
        prefs.edit()
            .putString("selected_voice_id", "custom_file")
            .putString("custom_voice_path", path)
            .putString("custom_voice_name", name)
            .apply()
    }

    fun clearCustomAudio() {
        _customAudioFilePath.value = ""
        _customAudioName.value = ""
        _selectedVoiceId.value = "hamd_waffaqana"
        prefs.edit()
            .putString("selected_voice_id", "hamd_waffaqana")
            .putString("custom_voice_path", "")
            .putString("custom_voice_name", "")
            .apply()
    }

    /**
     * Tactile haptic feedback on each tasbih click.
     */
    fun performClickVibration() {
        if (!_isVibrationEnabled.value) return
        val vibrator = getVibrator() ?: return

        val duration = when (_vibrationIntensity.value) {
            "LIGHT" -> 22L
            "STRONG" -> 55L
            else -> 35L // MEDIUM
        }

        val amplitude = when (_vibrationIntensity.value) {
            "LIGHT" -> 80
            "STRONG" -> 255
            else -> 160
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(duration, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(duration)
            }
        } catch (_: Exception) {}
    }

    /**
     * Celebratory haptic triple pulse when reaching target count (33, 100, or custom).
     */
    fun performCompletionVibration() {
        if (!_isVibrationEnabled.value) return
        val vibrator = getVibrator() ?: return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 100, 70, 120, 70, 220)
                val amplitudes = intArrayOf(0, 200, 0, 230, 0, 255)
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, 100, 80, 150, 80, 250), -1)
            }
        } catch (_: Exception) {}
    }

    /**
     * Plays the celebratory audio phrase (either TTS or user's custom file).
     */
    fun playCompletionPhrase() {
        if (!_isVoiceEnabled.value) return
        playVoiceById(_selectedVoiceId.value)
    }

    fun previewVoice(voiceId: String) {
        playVoiceById(voiceId)
    }

    private fun playVoiceById(voiceId: String) {
        if (voiceId == "custom_file" && _customAudioFilePath.value.isNotEmpty()) {
            playLocalAudioFile(_customAudioFilePath.value)
            return
        }

        val preset = PresetTasbihVoices.list.find { it.id == voiceId }
            ?: PresetTasbihVoices.list.first()

        speakText(preset.spokenText)
    }

    private fun speakText(text: String) {
        ensureTtsInitialized()
        if (tts != null && isTtsReady) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "TASBIH_COMPLETION")
                } else {
                    @Suppress("DEPRECATION")
                    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null)
                }
            } catch (_: Exception) {}
        } else {
            pendingSpeakText = text
        }
    }

    private fun playLocalAudioFile(filePath: String) {
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                if (filePath.startsWith("content://")) {
                    setDataSource(context, Uri.parse(filePath))
                } else {
                    setDataSource(filePath)
                }
                prepare()
                start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            speakText(PresetTasbihVoices.list.first().spokenText)
        }
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun release() {
        isReleased = true
        try {
            tts?.stop()
            tts?.shutdown()
            mediaPlayer?.release()
        } catch (_: Exception) {}
    }
}
