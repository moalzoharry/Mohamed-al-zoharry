package com.example.prayer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.VolumeProvider
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale

data class AdhanServicePlaybackState(
    val isActive: Boolean = false,
    val isAudioStarted: Boolean = false,
    val isPostAdhan: Boolean = false,
    val prayerName: String = "",
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val completedAtMs: Long = 0L
)

/**
 * Foreground Service dedicated to playing the Adhan cleanly without interruption:
 * - Custom volume + smooth gradual fade-in support
 * - Hardware volume button adjustment even when phone screen is off/locked (via MediaSession VolumeProvider)
 * - Customizable vibration duration (Off, 5s, 10s, 15s, Continuous)
 * - Accelerometer flip-phone-to-silence detection
 * - Automatic Sheikh Al-Shaarawy Post-Adhan Duaa audio (+ Arabic TTS offline fallback) + notification upon completion
 * - Monochrome small icon + royal badge large icon for Samsung / Android system tray
 */
class AdhanPlaybackService : Service(), SensorEventListener {

    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var vibrator: Vibrator? = null
    private var mediaSession: MediaSession? = null
    private var volumeProvider: VolumeProvider? = null
    private var postAdhanTts: TextToSpeech? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeSettings: AdhanAdvancedSettings = AdhanAdvancedSettings()
    private var currentPrayerName: String = "الصلاة"
    private var isPlayingPostAdhan: Boolean = false
    private var activeAdhanStartedAtMs: Long = 0L

    private var flipEnabled = false
    private var sawFaceUp = false
    private var faceDownStartMs = 0L

    private var fadeRunnable: Runnable? = null
    private var stopVibRunnable: Runnable? = null
    private var prepareTimeoutRunnable: Runnable? = null
    private var postAdhanSafetyRunnable: Runnable? = null
    private var progressTickRunnable: Runnable? = null
    private var resolvedUsage: Int = AudioAttributes.USAGE_ALARM

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action

        if (action == ACTION_STOP_ADHAN) {
            stopAdhanAndSelf(completedNaturally = false)
            return START_NOT_STICKY
        }

        if (action == ACTION_UPDATE_VOLUME) {
            val newVol = intent.getIntExtra(EXTRA_VOLUME_PERCENT, -1)
            if (newVol in 0..100 && isServicePlaying) {
                applyVolumePercentDirect(newVol)
            }
            return START_NOT_STICKY
        }

        if (action == ACTION_TEST_POST_ADHAN_DUAA) {
            stopPreviousPlaybackOnly()
            activeSettings = AdhanSettingsStore.load(this)
            currentPrayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "الظهر"
            resolvedUsage = resolveAdhanUsage()
            isServicePlaying = true
            isPlayingPostAdhan = true
            _playbackStateFlow.value = AdhanServicePlaybackState(
                isActive = true,
                isAudioStarted = false,
                isPostAdhan = true,
                prayerName = currentPrayerName
            )
            acquireWakeLock()
            val notif = buildForegroundNotification(currentPrayerName, "دعاء ما بعد الأذان", "الشيخ محمد متولي الشعراوي")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIFICATION_ID, notif)
            }
            requestAlarmAudioFocus(resolvedUsage)
            setupMediaSession()
            playPostAdhanShaarawyVoice()
            return START_NOT_STICKY
        }

        val prayerName = intent?.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
        val cityName = intent?.getStringExtra(EXTRA_CITY_NAME) ?: "مدينتك"
        val muezzinId = intent?.getStringExtra(EXTRA_MUEZZIN_ID)
        val muezzinName = intent?.getStringExtra(EXTRA_MUEZZIN_NAME) ?: AdhanMuezzin.NASSER_AL_QATAMI.nameArabic
        val audioUrl = intent?.getStringExtra(EXTRA_AUDIO_URL)
        val fallbackUrls = intent?.getStringArrayExtra(EXTRA_FALLBACK_URLS)?.toList() ?: emptyList()
        val customAudioPath = intent?.getStringExtra(EXTRA_CUSTOM_AUDIO_PATH)
        val forceRestart = intent?.getBooleanExtra(EXTRA_FORCE_RESTART, false) == true

        val now = System.currentTimeMillis()
        if (!forceRestart && isServicePlaying && !isPlayingPostAdhan && currentPrayerName == prayerName && (now - activeAdhanStartedAtMs) < 120_000L) {
            return START_NOT_STICKY
        }

        stopPreviousPlaybackOnly()
        currentPrayerName = prayerName
        activeAdhanStartedAtMs = now
        activeSettings = AdhanSettingsStore.load(this)
        resolvedUsage = resolveAdhanUsage()
        isPlayingPostAdhan = false
        isServicePlaying = true
        _playbackStateFlow.value = AdhanServicePlaybackState(
            isActive = true,
            isAudioStarted = false,
            isPostAdhan = false,
            prayerName = prayerName
        )

        if (activeSettings.postAdhanVoiceEnabled) {
            AdhanAudioCacheManager.prefetchCustomAsync(
                this,
                AdhanAudioCacheManager.CUSTOM_KEY_SHAARAWY_DUAA,
                AdhanAudioCacheManager::buildShaarawyPostAdhanCandidates
            )
        }

        acquireWakeLock()

        val notification = buildForegroundNotification(prayerName, cityName, muezzinName)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        requestAlarmAudioFocus(resolvedUsage)
        setupMediaSession()
        startVibrationIfEnabled(activeSettings.vibrationDuration)
        registerFlipDetector(activeSettings.flipToSilence)

        startPlayback(muezzinId, audioUrl, fallbackUrls, customAudioPath)

        return START_NOT_STICKY
    }

    private fun stopPreviousPlaybackOnly() {
        stopProgressTicker()
        cancelPrepareTimeout()
        postAdhanSafetyRunnable?.let { mainHandler.removeCallbacks(it) }
        postAdhanSafetyRunnable = null
        fadeRunnable?.let { mainHandler.removeCallbacks(it) }
        fadeRunnable = null
        stopVibration()
        unregisterFlipDetector()
        try { mediaPlayer?.stop() } catch (_: Exception) {}
        try { mediaPlayer?.release() } catch (_: Exception) {}
        mediaPlayer = null
        try {
            postAdhanTts?.stop()
            postAdhanTts?.shutdown()
        } catch (_: Exception) {}
        postAdhanTts = null
    }

    private fun setupMediaSession() {
        releaseMediaSession()
        try {
            val provider = object : VolumeProvider(
                VOLUME_CONTROL_RELATIVE,
                100,
                activeSettings.volumePercent.coerceIn(0, 100)
            ) {
                override fun onAdjustVolume(direction: Int) {
                    if (direction == 0) return
                    mainHandler.post { handleHardwareVolumeAdjust(direction) }
                }

                override fun onSetVolumeTo(volume: Int) {
                    mainHandler.post { applyVolumePercentDirect(volume.coerceIn(0, 100)) }
                }
            }
            volumeProvider = provider

            val session = MediaSession(this, "AlFurqanAdhanSession").apply {
                setPlaybackToRemote(provider)
                setPlaybackState(
                    PlaybackState.Builder()
                        .setActions(PlaybackState.ACTION_STOP or PlaybackState.ACTION_PAUSE)
                        .setState(PlaybackState.STATE_PLAYING, 0L, 1f)
                        .build()
                )
                setCallback(object : MediaSession.Callback() {
                    override fun onStop() {
                        stopAdhanAndSelf(completedNaturally = false)
                    }

                    override fun onPause() {
                        stopAdhanAndSelf(completedNaturally = false)
                    }
                })
                isActive = true
            }
            mediaSession = session
        } catch (_: Exception) {}
    }

    private fun releaseMediaSession() {
        try { mediaSession?.isActive = false } catch (_: Exception) {}
        try { mediaSession?.release() } catch (_: Exception) {}
        mediaSession = null
        volumeProvider = null
    }

    private fun handleHardwareVolumeAdjust(direction: Int) {
        activeSettings = AdhanSettingsStore.load(this)
        if (activeSettings.stopWithVolumeKeys) {
            stopAdhanAndSelf(completedNaturally = false)
            return
        }
        val step = if (direction > 0) 10 else -10
        val nextVol = (activeSettings.volumePercent + step).coerceIn(0, 100)
        applyVolumePercentDirect(nextVol)
        AdhanSettingsStore.update(this) { it.copy(volumePercent = nextVol) }
        try {
            val stream = if (resolvedUsage == AudioAttributes.USAGE_MEDIA) {
                AudioManager.STREAM_MUSIC
            } else {
                AudioManager.STREAM_ALARM
            }
            audioManager?.adjustStreamVolume(stream, direction, AudioManager.FLAG_SHOW_UI)
        } catch (_: Exception) {}
    }

    private fun applyVolumePercentDirect(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        activeSettings = activeSettings.copy(volumePercent = clamped)
        fadeRunnable?.let { mainHandler.removeCallbacks(it) }
        fadeRunnable = null
        val v = (clamped / 100f).coerceIn(0f, 1f)
        try {
            mediaPlayer?.setVolume(v, v)
        } catch (_: Exception) {}
        try {
            volumeProvider?.currentVolume = clamped
        } catch (_: Exception) {}
    }

    private fun resolveAdhanUsage(): Int {
        if (activeSettings.smartAudioStreamSafety) {
            val alarmVol = try {
                audioManager?.getStreamVolume(AudioManager.STREAM_ALARM) ?: 1
            } catch (_: Exception) {
                1
            }
            if (alarmVol == 0) {
                return AudioAttributes.USAGE_MEDIA
            }
        }
        return AudioAttributes.USAGE_ALARM
    }

    private fun buildPlaybackAttributes(): AudioAttributes {
        val contentType = if (resolvedUsage == AudioAttributes.USAGE_MEDIA) {
            AudioAttributes.CONTENT_TYPE_MUSIC
        } else {
            AudioAttributes.CONTENT_TYPE_SPEECH
        }
        return AudioAttributes.Builder()
            .setContentType(contentType)
            .setUsage(resolvedUsage)
            .build()
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AdhanApp::AdhanPlaybackWakeLock").apply {
                setReferenceCounted(false)
                acquire(10 * 60 * 1000L)
            }
        } catch (_: Exception) {}
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {}
        wakeLock = null
    }

    private fun requestAlarmAudioFocus(usage: Int) {
        val am = audioManager ?: return
        val audioAttributes = buildPlaybackAttributes()
        val legacyStream = if (usage == AudioAttributes.USAGE_MEDIA) {
            AudioManager.STREAM_MUSIC
        } else {
            AudioManager.STREAM_ALARM
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(audioAttributes)
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener { focusChange ->
                    if (focusChange == AudioManager.AUDIOFOCUS_LOSS) {
                        stopAdhanAndSelf(completedNaturally = false)
                    }
                }
                .build()
            audioFocusRequest = focusRequest
            am.requestAudioFocus(focusRequest)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                { focusChange ->
                    if (focusChange == AudioManager.AUDIOFOCUS_LOSS) {
                        stopAdhanAndSelf(completedNaturally = false)
                    }
                },
                legacyStream,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE
            )
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(null)
        }
    }

    private fun startVibrationIfEnabled(duration: AdhanVibrationDuration) {
        stopVibration()
        if (duration == AdhanVibrationDuration.OFF) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return

        try {
            val pattern = longArrayOf(0L, 600L, 600L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(pattern, 0)
            }
            if (duration.durationSeconds > 0) {
                val r = Runnable { stopVibration() }
                stopVibRunnable = r
                mainHandler.postDelayed(r, duration.durationSeconds * 1000L)
            }
        } catch (_: Exception) {}
    }

    private fun stopVibration() {
        stopVibRunnable?.let { mainHandler.removeCallbacks(it) }
        stopVibRunnable = null
        try {
            vibrator?.cancel()
        } catch (_: Exception) {}
    }

    private fun registerFlipDetector(enable: Boolean) {
        unregisterFlipDetector()
        flipEnabled = enable
        sawFaceUp = false
        faceDownStartMs = 0L
        if (enable && accelerometer != null) {
            try {
                sensorManager?.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
            } catch (_: Exception) {}
        }
    }

    private fun unregisterFlipDetector() {
        flipEnabled = false
        try {
            sensorManager?.unregisterListener(this)
        } catch (_: Exception) {}
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!flipEnabled || event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        val z = event.values.getOrNull(2) ?: return
        if (z > 6.5f) {
            sawFaceUp = true
            faceDownStartMs = 0L
        } else if (sawFaceUp && z < -7.2f) {
            val now = System.currentTimeMillis()
            if (faceDownStartMs == 0L) {
                faceDownStartMs = now
            } else if (now - faceDownStartMs >= 400L) {
                unregisterFlipDetector()
                stopAdhanAndSelf(completedNaturally = false)
            }
        } else {
            faceDownStartMs = 0L
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun applyVolumeWithOptionalFadeIn(mp: MediaPlayer) {
        fadeRunnable?.let { mainHandler.removeCallbacks(it) }
        val targetVol = (activeSettings.volumePercent / 100f).coerceIn(0f, 1f)
        if (!activeSettings.fadeInEnabled || targetVol <= 0.08f) {
            try { mp.setVolume(targetVol, targetVol) } catch (_: Exception) {}
            return
        }

        val startVol = (targetVol * 0.1f).coerceAtLeast(0.03f)
        try { mp.setVolume(startVol, startVol) } catch (_: Exception) {}

        val steps = 18
        var currentStep = 0
        val runnable = object : Runnable {
            override fun run() {
                val activeMp = mediaPlayer ?: return
                currentStep++
                val fraction = (currentStep.toFloat() / steps.toFloat()).coerceIn(0f, 1f)
                val v = startVol + (targetVol - startVol) * fraction
                try {
                    activeMp.setVolume(v, v)
                } catch (_: Exception) {
                    return
                }
                if (currentStep < steps && isServicePlaying) {
                    mainHandler.postDelayed(this, 450L)
                }
            }
        }
        fadeRunnable = runnable
        mainHandler.postDelayed(runnable, 450L)
    }

    private fun startPlayback(
        muezzinId: String?,
        audioUrl: String?,
        fallbackUrls: List<String>,
        customAudioPath: String?
    ) {
        try {
            mediaPlayer?.release()
            mediaPlayer = null

            if (!customAudioPath.isNullOrEmpty()) {
                val customFile = File(customAudioPath)
                if (customFile.exists() && customFile.length() > 0) {
                    playUri(Uri.fromFile(customFile))
                    return
                }
            }

            // Priority 1: Locally cached offline Adhan recording (zero latency, works offline!)
            val cachedMuezzinFile = AdhanAudioCacheManager.getCachedFileIfValid(this, muezzinId)
            if (cachedMuezzinFile != null) {
                playUri(Uri.fromFile(cachedMuezzinFile))
                return
            }

            // Kick off background cache if possible for future prayers
            val muezzinEnum = AdhanMuezzin.values().firstOrNull { it.id == muezzinId }
            if (muezzinEnum != null) {
                AdhanAudioCacheManager.prefetchAsync(this, muezzinEnum)
            }

            val candidateUrls = buildList {
                if (muezzinEnum != null) {
                    addAll(AdhanAudioCacheManager.buildCandidateUrls(muezzinEnum))
                } else {
                    if (!audioUrl.isNullOrBlank()) add(audioUrl)
                    fallbackUrls.filter { it.isNotBlank() && it != audioUrl }.forEach { add(it) }
                }
            }.distinct()

            if (candidateUrls.isNotEmpty()) {
                tryStreamCandidate(candidateUrls, 0)
                return
            }

            playLocalFallback()
        } catch (_: Exception) {
            playLocalFallback()
        }
    }

    private fun startProgressTicker() {
        stopProgressTicker()
        val r = object : Runnable {
            override fun run() {
                if (!isServicePlaying) return
                val mp = mediaPlayer
                if (mp != null) {
                    try {
                        if (mp.isPlaying) {
                            val pos = mp.currentPosition.coerceAtLeast(0)
                            val dur = mp.duration.coerceAtLeast(0)
                            _playbackStateFlow.value = _playbackStateFlow.value.copy(
                                isActive = true,
                                isAudioStarted = true,
                                isPostAdhan = isPlayingPostAdhan,
                                prayerName = currentPrayerName,
                                positionMs = pos,
                                durationMs = dur
                            )
                        }
                    } catch (_: Exception) {}
                }
                if (isServicePlaying) {
                    mainHandler.postDelayed(this, 350L)
                }
            }
        }
        progressTickRunnable = r
        mainHandler.postDelayed(r, 350L)
    }

    private fun stopProgressTicker() {
        progressTickRunnable?.let { mainHandler.removeCallbacks(it) }
        progressTickRunnable = null
    }

    private fun tryStreamCandidate(urls: List<String>, index: Int) {
        if (!isServicePlaying) return
        if (index >= urls.size) {
            playLocalFallback()
            return
        }
        try {
            try { mediaPlayer?.release() } catch (_: Exception) {}
            mediaPlayer = null

            var isPrepared = false
            val mp = MediaPlayer().apply {
                setAudioAttributes(buildPlaybackAttributes())
                val headers = mapOf("User-Agent" to "Mozilla/5.0 (Android; Mobile)")
                setDataSource(applicationContext, Uri.parse(urls[index]), headers)
                setOnPreparedListener { player ->
                    isPrepared = true
                    cancelPrepareTimeout()
                    if (!isServicePlaying) {
                        try { player.release() } catch (_: Exception) {}
                        return@setOnPreparedListener
                    }
                    applyVolumeWithOptionalFadeIn(player)
                    player.start()
                    val dur = try { player.duration.coerceAtLeast(0) } catch (_: Exception) { 0 }
                    _playbackStateFlow.value = AdhanServicePlaybackState(
                        isActive = true,
                        isAudioStarted = true,
                        isPostAdhan = false,
                        prayerName = currentPrayerName,
                        positionMs = 0,
                        durationMs = dur
                    )
                    startProgressTicker()
                }
                setOnCompletionListener {
                    stopAdhanAndSelf(completedNaturally = true)
                }
                setOnErrorListener { _, _, _ ->
                    cancelPrepareTimeout()
                    tryStreamCandidate(urls, index + 1)
                    true
                }
            }
            mediaPlayer = mp
            schedulePrepareTimeout(4500L) {
                if (isServicePlaying && !isPrepared) {
                    try { mp.release() } catch (_: Exception) {}
                    if (mediaPlayer === mp) mediaPlayer = null
                    tryStreamCandidate(urls, index + 1)
                }
            }
            mp.prepareAsync()
        } catch (_: Exception) {
            cancelPrepareTimeout()
            tryStreamCandidate(urls, index + 1)
        }
    }

    private fun playUri(uri: Uri) {
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(buildPlaybackAttributes())
                setDataSource(applicationContext, uri)
                setOnPreparedListener { player ->
                    applyVolumeWithOptionalFadeIn(player)
                    player.start()
                    val dur = try { player.duration.coerceAtLeast(0) } catch (_: Exception) { 0 }
                    _playbackStateFlow.value = AdhanServicePlaybackState(
                        isActive = true,
                        isAudioStarted = true,
                        isPostAdhan = false,
                        prayerName = currentPrayerName,
                        positionMs = 0,
                        durationMs = dur
                    )
                    startProgressTicker()
                }
                setOnCompletionListener {
                    stopAdhanAndSelf(completedNaturally = true)
                }
                setOnErrorListener { _, _, _ ->
                    playLocalFallback()
                    true
                }
            }
            mediaPlayer = mp
            mp.prepareAsync()
        } catch (_: Exception) {
            playLocalFallback()
        }
    }

    private fun playLocalFallback() {
        cancelPrepareTimeout()
        try {
            mediaPlayer?.release()
            mediaPlayer = null

            val mp = MediaPlayer().apply {
                setAudioAttributes(buildPlaybackAttributes())
                val afd = applicationContext.resources.openRawResourceFd(R.raw.adhan_takbeer)
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setOnPreparedListener { player ->
                    applyVolumeWithOptionalFadeIn(player)
                    player.start()
                    val dur = try { player.duration.coerceAtLeast(0) } catch (_: Exception) { 0 }
                    _playbackStateFlow.value = AdhanServicePlaybackState(
                        isActive = true,
                        isAudioStarted = true,
                        isPostAdhan = false,
                        prayerName = currentPrayerName,
                        positionMs = 0,
                        durationMs = dur
                    )
                    startProgressTicker()
                }
                setOnCompletionListener {
                    stopAdhanAndSelf(completedNaturally = true)
                }
                setOnErrorListener { _, _, _ ->
                    stopAdhanAndSelf(completedNaturally = false)
                    true
                }
            }
            mediaPlayer = mp
            mp.prepareAsync()
        } catch (_: Exception) {
            stopAdhanAndSelf(completedNaturally = false)
        }
    }

    /**
     * Plays Sheikh Al-Shaarawy's Post-Adhan Duaa ("اللهم رب هذه الدعوة التامة...")
     * from offline cache or verified Archive stream, with instant Arabic TTS fallback if offline.
     */
    private fun playPostAdhanShaarawyVoice() {
        if (!isServicePlaying) return
        stopVibration()
        cancelPrepareTimeout()
        stopProgressTicker()

        _playbackStateFlow.value = _playbackStateFlow.value.copy(
            isActive = true,
            isAudioStarted = true,
            isPostAdhan = true,
            prayerName = currentPrayerName,
            positionMs = 0,
            durationMs = 0
        )

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        try {
            nm.notify(
                NOTIFICATION_ID,
                buildForegroundNotification(currentPrayerName, "دعاء ما بعد الأذان", "الشيخ محمد متولي الشعراوي")
            )
        } catch (_: Exception) {}

        postAdhanSafetyRunnable?.let { mainHandler.removeCallbacks(it) }
        val safetyRunnable = Runnable {
            if (isPlayingPostAdhan && isServicePlaying) {
                stopAdhanAndSelf(completedNaturally = false)
            }
        }
        postAdhanSafetyRunnable = safetyRunnable
        mainHandler.postDelayed(safetyRunnable, 120_000L)

        val cachedShaarawy = AdhanAudioCacheManager.getCustomCachedFileIfValid(
            this,
            AdhanAudioCacheManager.CUSTOM_KEY_SHAARAWY_DUAA
        )
        if (cachedShaarawy != null) {
            playPostAdhanAudioSource(Uri.fromFile(cachedShaarawy), headers = null) {
                speakPostAdhanTtsFallback()
            }
            return
        }

        AdhanAudioCacheManager.prefetchCustomAsync(
            this,
            AdhanAudioCacheManager.CUSTOM_KEY_SHAARAWY_DUAA,
            AdhanAudioCacheManager::buildShaarawyPostAdhanCandidates
        )

        Thread {
            val candidates = try {
                AdhanAudioCacheManager.buildShaarawyPostAdhanCandidates()
            } catch (_: Exception) {
                emptyList()
            }
            mainHandler.post {
                if (!isServicePlaying || !isPlayingPostAdhan) return@post
                if (candidates.isNotEmpty()) {
                    tryStreamPostAdhanCandidates(candidates, 0)
                } else {
                    speakPostAdhanTtsFallback()
                }
            }
        }.start()
    }

    private fun tryStreamPostAdhanCandidates(urls: List<String>, index: Int) {
        if (!isServicePlaying || !isPlayingPostAdhan) return
        if (index >= urls.size || index >= 4) {
            speakPostAdhanTtsFallback()
            return
        }
        playPostAdhanAudioSource(
            uri = Uri.parse(urls[index]),
            headers = mapOf("User-Agent" to "Mozilla/5.0 (Android; Mobile)")
        ) {
            tryStreamPostAdhanCandidates(urls, index + 1)
        }
    }

    private fun playPostAdhanAudioSource(
        uri: Uri,
        headers: Map<String, String>?,
        onSourceFailed: () -> Unit
    ) {
        try {
            try { mediaPlayer?.release() } catch (_: Exception) {}
            mediaPlayer = null

            var isPrepared = false
            val mp = MediaPlayer().apply {
                setAudioAttributes(buildPlaybackAttributes())
                if (headers != null) {
                    setDataSource(applicationContext, uri, headers)
                } else {
                    setDataSource(applicationContext, uri)
                }
                setOnPreparedListener { player ->
                    isPrepared = true
                    cancelPrepareTimeout()
                    if (!isServicePlaying || !isPlayingPostAdhan) {
                        try { player.release() } catch (_: Exception) {}
                        return@setOnPreparedListener
                    }
                    val v = (activeSettings.volumePercent / 100f).coerceIn(0f, 1f)
                    try { player.setVolume(v, v) } catch (_: Exception) {}
                    player.start()
                    val dur = try { player.duration.coerceAtLeast(0) } catch (_: Exception) { 0 }
                    _playbackStateFlow.value = AdhanServicePlaybackState(
                        isActive = true,
                        isAudioStarted = true,
                        isPostAdhan = true,
                        prayerName = currentPrayerName,
                        positionMs = 0,
                        durationMs = dur
                    )
                    startProgressTicker()
                }
                setOnCompletionListener {
                    stopAdhanAndSelf(completedNaturally = false)
                }
                setOnErrorListener { _, _, _ ->
                    cancelPrepareTimeout()
                    onSourceFailed()
                    true
                }
            }
            mediaPlayer = mp
            schedulePrepareTimeout(4500L) {
                if (isServicePlaying && isPlayingPostAdhan && !isPrepared) {
                    try { mp.release() } catch (_: Exception) {}
                    if (mediaPlayer === mp) mediaPlayer = null
                    onSourceFailed()
                }
            }
            mp.prepareAsync()
        } catch (_: Exception) {
            onSourceFailed()
        }
    }

    private fun speakPostAdhanTtsFallback() {
        if (!isServicePlaying || !isPlayingPostAdhan) return
        val fullDuaa = "اللَّهُمَّ رَبَّ هَذِهِ الدَّعْوَةِ التَّامَّةِ، وَالصَّلَاةِ الْقَائِمَةِ، آتِ سَيِّدَنَا مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ، وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِي وَعَدْتَهُ"
        _playbackStateFlow.value = _playbackStateFlow.value.copy(
            isActive = true,
            isAudioStarted = true,
            isPostAdhan = true,
            prayerName = currentPrayerName
        )
        try {
            postAdhanTts?.stop()
            postAdhanTts?.shutdown()
        } catch (_: Exception) {}

        var ttsRef: TextToSpeech? = null
        ttsRef = TextToSpeech(applicationContext) { status ->
            mainHandler.post {
                if (!isServicePlaying || !isPlayingPostAdhan) {
                    try { ttsRef?.shutdown() } catch (_: Exception) {}
                    return@post
                }
                if (status != TextToSpeech.SUCCESS) {
                    stopAdhanAndSelf(completedNaturally = false)
                    return@post
                }
                val engine = ttsRef ?: return@post
                try {
                    engine.language = Locale("ar")
                    engine.setAudioAttributes(buildPlaybackAttributes())
                    engine.setSpeechRate(0.86f)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) {
                            mainHandler.post { stopAdhanAndSelf(completedNaturally = false) }
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post { stopAdhanAndSelf(completedNaturally = false) }
                        }
                        override fun onError(utteranceId: String?, errorCode: Int) {
                            mainHandler.post { stopAdhanAndSelf(completedNaturally = false) }
                        }
                    })
                    val params = Bundle().apply {
                        putFloat(
                            TextToSpeech.Engine.KEY_PARAM_VOLUME,
                            (activeSettings.volumePercent / 100f).coerceIn(0.15f, 1f)
                        )
                    }
                    val res = engine.speak(fullDuaa, TextToSpeech.QUEUE_FLUSH, params, "post_adhan_duaa_utt")
                    if (res == TextToSpeech.ERROR) {
                        stopAdhanAndSelf(completedNaturally = false)
                    }
                } catch (_: Exception) {
                    stopAdhanAndSelf(completedNaturally = false)
                }
            }
        }
        postAdhanTts = ttsRef
    }

    private fun schedulePrepareTimeout(delayMs: Long, onTimeout: () -> Unit) {
        cancelPrepareTimeout()
        val r = Runnable { onTimeout() }
        prepareTimeoutRunnable = r
        mainHandler.postDelayed(r, delayMs)
    }

    private fun cancelPrepareTimeout() {
        prepareTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        prepareTimeoutRunnable = null
    }

    private fun showPostAdhanDuaaNotification() {
        if (!activeSettings.autoPostAdhanDuaa) return
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val duaaChannelId = "post_adhan_duaa_channel_v1"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ch = NotificationChannel(
                    duaaChannelId,
                    "دعاء ما بعد الأذان",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "يعرض الدعاء النبوي المأثور فور انتهاء الأذان"
                }
                nm.createNotificationChannel(ch)
            }

            val openIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                this,
                9055,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val duaaText = "«اللَّهُمَّ رَبَّ هَذِهِ الدَّعْوَةِ التَّامَّةِ، وَالصَّلَاةِ الْقَائِمَةِ، آتِ سَيِّدَنَا مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ، وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِي وَعَدْتَهُ»"
            val builder = NotificationCompat.Builder(this, duaaChannelId)
                .setSmallIcon(R.drawable.ic_stat_furqan_mosque)
                .setColor(0xFF0B6B46.toInt())
                .setContentTitle("🤲 دعاء ما بعد أذان $currentPrayerName")
                .setContentText("اللهم رب هذه الدعوة التامة والصلاة القائمة...")
                .setStyle(NotificationCompat.BigTextStyle().bigText(duaaText))
                .setAutoCancel(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openPending)

            AdhanSettingsStore.getRoyalLargeIconBitmap(this)?.let { builder.setLargeIcon(it) }
            com.example.reminder.NotificationPolicyManager.applyAutoDismissTimeout(this, builder, isPersistent = false)
            nm.notify(9055, builder.build())
        } catch (_: Exception) {}
    }

    private fun stopAdhanAndSelf(completedNaturally: Boolean = false) {
        if (completedNaturally && !isPlayingPostAdhan && activeSettings.postAdhanVoiceEnabled) {
            isPlayingPostAdhan = true
            _playbackStateFlow.value = _playbackStateFlow.value.copy(
                isActive = true,
                isAudioStarted = true,
                isPostAdhan = true,
                positionMs = 0,
                durationMs = 0
            )
            try { mediaPlayer?.stop() } catch (_: Exception) {}
            try { mediaPlayer?.release() } catch (_: Exception) {}
            mediaPlayer = null
            showPostAdhanDuaaNotification()
            playPostAdhanShaarawyVoice()
            return
        }

        isPlayingPostAdhan = false
        isServicePlaying = false
        stopProgressTicker()
        _playbackStateFlow.value = AdhanServicePlaybackState(
            isActive = false,
            isAudioStarted = false,
            isPostAdhan = false,
            prayerName = currentPrayerName,
            positionMs = 0,
            durationMs = 0,
            completedAtMs = System.currentTimeMillis()
        )
        cancelPrepareTimeout()
        postAdhanSafetyRunnable?.let { mainHandler.removeCallbacks(it) }
        postAdhanSafetyRunnable = null
        fadeRunnable?.let { mainHandler.removeCallbacks(it) }
        fadeRunnable = null
        stopVibration()
        unregisterFlipDetector()

        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {}
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null

        try {
            postAdhanTts?.stop()
            postAdhanTts?.shutdown()
        } catch (_: Exception) {}
        postAdhanTts = null

        releaseMediaSession()
        abandonAudioFocus()
        releaseWakeLock()

        if (completedNaturally) {
            showPostAdhanDuaaNotification()
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "تشغيل الأذان المبارك",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "خدمة تشغيل الأذان الصوتي ومواقيت الصلاة"
                setSound(null, null)
                enableVibration(false) // Service manages vibration duration directly
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundNotification(
        prayerName: String,
        cityName: String,
        muezzinName: String
    ): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            1001,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AdhanPlaybackService::class.java).apply {
            action = ACTION_STOP_ADHAN
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1002,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isPlayingPostAdhan) {
            "🤲 دعاء ما بعد أذان $prayerName"
        } else {
            "حان الآن موعد أذان $prayerName"
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_furqan_mosque)
            .setColor(0xFF0B6B46.toInt())
            .setContentTitle(title)
            .setContentText("أقم صلاتك • $muezzinName ($cityName)")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "$title ($cityName)\n" +
                    "بصوت: $muezzinName\n" +
                    "«اللهم رب هذه الدعوة التامة والصلاة القائمة، آت سيدنا محمداً الوسيلة والفضيلة»"
                )
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setContentIntent(openPendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "✕ إيقاف", stopPendingIntent)

        AdhanSettingsStore.getRoyalLargeIconBitmap(this)?.let { builder.setLargeIcon(it) }
        return builder.build()
    }

    override fun onDestroy() {
        stopAdhanAndSelf(completedNaturally = false)
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "prayer_adhan_playback_v3"
        const val NOTIFICATION_ID = 9001

        const val ACTION_START_ADHAN = "com.example.prayer.ACTION_START_ADHAN"
        const val ACTION_STOP_ADHAN = "com.example.prayer.ACTION_STOP_ADHAN"
        const val ACTION_UPDATE_VOLUME = "com.example.prayer.ACTION_UPDATE_VOLUME"
        const val ACTION_TEST_POST_ADHAN_DUAA = "com.example.prayer.ACTION_TEST_POST_ADHAN_DUAA"

        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_CITY_NAME = "extra_city_name"
        const val EXTRA_MUEZZIN_ID = "extra_muezzin_id"
        const val EXTRA_MUEZZIN_NAME = "extra_muezzin_name"
        const val EXTRA_AUDIO_URL = "extra_audio_url"
        const val EXTRA_FALLBACK_URLS = "extra_fallback_urls"
        const val EXTRA_CUSTOM_AUDIO_PATH = "extra_custom_audio_path"
        const val EXTRA_VOLUME_PERCENT = "extra_volume_percent"
        const val EXTRA_FORCE_RESTART = "extra_force_restart"

        private val _playbackStateFlow = MutableStateFlow(AdhanServicePlaybackState())
        val playbackStateFlow: StateFlow<AdhanServicePlaybackState> = _playbackStateFlow.asStateFlow()

        @Volatile
        var isServicePlaying: Boolean = false
            private set

        fun start(
            context: Context,
            prayerName: String,
            cityName: String,
            muezzinName: String,
            audioUrl: String?,
            fallbackUrls: Array<String> = emptyArray(),
            customAudioPath: String? = null,
            muezzinId: String? = null,
            forceRestart: Boolean = false
        ) {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_START_ADHAN
                putExtra(EXTRA_PRAYER_NAME, prayerName)
                putExtra(EXTRA_CITY_NAME, cityName)
                putExtra(EXTRA_MUEZZIN_ID, muezzinId)
                putExtra(EXTRA_MUEZZIN_NAME, muezzinName)
                putExtra(EXTRA_AUDIO_URL, audioUrl)
                putExtra(EXTRA_FALLBACK_URLS, fallbackUrls)
                putExtra(EXTRA_CUSTOM_AUDIO_PATH, customAudioPath)
                putExtra(EXTRA_FORCE_RESTART, forceRestart)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun updateVolume(context: Context, volumePercent: Int) {
            if (!isServicePlaying) return
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_UPDATE_VOLUME
                putExtra(EXTRA_VOLUME_PERCENT, volumePercent.coerceIn(0, 100))
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {}
        }

        fun playPostAdhanPreview(context: Context, prayerName: String = "الظهر") {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_TEST_POST_ADHAN_DUAA
                putExtra(EXTRA_PRAYER_NAME, prayerName)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) {}
        }

        fun stop(context: Context) {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_STOP_ADHAN
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {}
        }
    }
}
