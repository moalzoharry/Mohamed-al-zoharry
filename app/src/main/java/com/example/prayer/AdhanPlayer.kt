package com.example.prayer

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class AdhanPlayerState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val activeMuezzin: AdhanMuezzin? = null,
    val isCustomActive: Boolean = false,
    val customDisplayName: String? = null,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val error: String? = null
)

class AdhanPlayer(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var fadeRunnable: Runnable? = null
    private var prepareTimeoutRunnable: Runnable? = null
    private var progressTickRunnable: Runnable? = null

    @Volatile
    private var playbackSessionId: Long = 0L

    private val _state = MutableStateFlow(AdhanPlayerState())
    val state: StateFlow<AdhanPlayerState> = _state.asStateFlow()

    private fun startProgressTicker(session: Long) {
        stopProgressTicker()
        val r = object : Runnable {
            override fun run() {
                if (session != playbackSessionId) return
                val mp = mediaPlayer ?: return
                try {
                    if (mp.isPlaying) {
                        val pos = mp.currentPosition.coerceAtLeast(0)
                        val dur = mp.duration.coerceAtLeast(0)
                        _state.value = _state.value.copy(
                            positionMs = pos,
                            durationMs = dur
                        )
                    }
                } catch (_: Exception) {}
                if (session == playbackSessionId) {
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

    private fun acquireWakeLock() {
        try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AdhanPlayer::WakeLock").apply {
                setReferenceCounted(false)
                acquire(8 * 60 * 1000L)
            }
        } catch (_: Exception) {}
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {}
        wakeLock = null
    }

    private fun resolveAudioUsage(isPreview: Boolean): Int {
        if (isPreview) {
            return AudioAttributes.USAGE_MEDIA
        }
        val settings = AdhanSettingsStore.getCurrent(context)
        if (settings.smartAudioStreamSafety) {
            val alarmVol = try {
                audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            } catch (_: Exception) {
                1
            }
            if (alarmVol == 0) {
                return AudioAttributes.USAGE_MEDIA
            }
        }
        return AudioAttributes.USAGE_ALARM
    }

    private fun buildAudioAttributes(usage: Int): AudioAttributes {
        val contentType = if (usage == AudioAttributes.USAGE_MEDIA) {
            AudioAttributes.CONTENT_TYPE_MUSIC
        } else {
            AudioAttributes.CONTENT_TYPE_SPEECH
        }
        return AudioAttributes.Builder()
            .setContentType(contentType)
            .setUsage(usage)
            .build()
    }

    private fun requestFocus(usage: Int) {
        val audioAttributes = buildAudioAttributes(usage)
        val legacyStream = if (usage == AudioAttributes.USAGE_MEDIA) {
            AudioManager.STREAM_MUSIC
        } else {
            AudioManager.STREAM_ALARM
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(audioAttributes)
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener { focus ->
                    if (focus == AudioManager.AUDIOFOCUS_LOSS) {
                        stop()
                    }
                }
                .build()
            audioFocusRequest = request
            audioManager.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                { focus -> if (focus == AudioManager.AUDIOFOCUS_LOSS) stop() },
                legacyStream,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE
            )
        }
    }

    private fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
        }
    }

    private fun applyConfiguredVolume(mp: MediaPlayer, allowFadeIn: Boolean) {
        fadeRunnable?.let { mainHandler.removeCallbacks(it) }
        fadeRunnable = null
        val settings = AdhanSettingsStore.getCurrent(context)
        val targetVol = (settings.volumePercent / 100f).coerceIn(0.05f, 1f)
        if (!allowFadeIn || !settings.fadeInEnabled || targetVol <= 0.1f) {
            try { mp.setVolume(targetVol, targetVol) } catch (_: Exception) {}
            return
        }
        val startVol = (targetVol * 0.14f).coerceAtLeast(0.05f)
        try { mp.setVolume(startVol, startVol) } catch (_: Exception) {}
        val steps = 14
        var step = 0
        val r = object : Runnable {
            override fun run() {
                val activeMp = mediaPlayer ?: return
                step++
                val fraction = (step.toFloat() / steps.toFloat()).coerceIn(0f, 1f)
                val v = startVol + (targetVol - startVol) * fraction
                try {
                    activeMp.setVolume(v, v)
                } catch (_: Exception) {
                    return
                }
                if (step < steps && (_state.value.isPlaying || _state.value.isBuffering)) {
                    mainHandler.postDelayed(this, 450L)
                }
            }
        }
        fadeRunnable = r
        mainHandler.postDelayed(r, 450L)
    }

    /**
     * Dynamically adjusts volume immediately while previewing from Settings slider.
     */
    fun updateActiveVolume(volumePercent: Int) {
        val v = (volumePercent / 100f).coerceIn(0f, 1f)
        try {
            mediaPlayer?.setVolume(v, v)
        } catch (_: Exception) {}
    }

    fun playMuezzin(
        muezzin: AdhanMuezzin,
        useFadeIn: Boolean = false,
        isPreview: Boolean = true
    ) {
        if (_state.value.isPlaying && _state.value.activeMuezzin == muezzin && !_state.value.isCustomActive) {
            stop()
            return
        }

        stop()
        val session = playbackSessionId
        val usage = resolveAudioUsage(isPreview)
        acquireWakeLock()
        requestFocus(usage)

        _state.value = AdhanPlayerState(
            isPlaying = false,
            isBuffering = true,
            activeMuezzin = muezzin,
            isCustomActive = false,
            error = null
        )

        // 1. Check offline local cache first for zero-latency playback!
        val cachedFile = AdhanAudioCacheManager.getCachedFileIfValid(context, muezzin.id)
        if (cachedFile != null) {
            playLocalFileForMuezzin(cachedFile, muezzin, useFadeIn, usage, session)
            return
        }

        // 2. Kick off background cache for offline reliability next time
        AdhanAudioCacheManager.prefetchAsync(context, muezzin)

        // 3. Stream candidate URLs immediately with 4.5s prepare timeout
        val candidates = AdhanAudioCacheManager.buildCandidateUrls(muezzin)
        tryCandidateUrl(muezzin, candidates, 0, useFadeIn, usage, session)
    }

    private fun playLocalFileForMuezzin(
        file: File,
        muezzin: AdhanMuezzin,
        useFadeIn: Boolean,
        usage: Int,
        session: Long
    ) {
        if (session != playbackSessionId) return
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(buildAudioAttributes(usage))
                setDataSource(context, Uri.fromFile(file))
                setOnPreparedListener { player ->
                    if (session != playbackSessionId) {
                        try { player.release() } catch (_: Exception) {}
                        return@setOnPreparedListener
                    }
                    cancelPrepareTimeout()
                    applyConfiguredVolume(player, useFadeIn)
                    player.start()
                    val dur = try { player.duration.coerceAtLeast(0) } catch (_: Exception) { 0 }
                    _state.value = AdhanPlayerState(
                        isPlaying = true,
                        isBuffering = false,
                        activeMuezzin = muezzin,
                        isCustomActive = false,
                        positionMs = 0,
                        durationMs = dur
                    )
                    startProgressTicker(session)
                }
                setOnCompletionListener {
                    if (session == playbackSessionId) stop()
                }
                setOnErrorListener { _, _, _ ->
                    if (session == playbackSessionId) {
                        playLocalFallback(muezzin, useFadeIn, usage, session)
                    }
                    true
                }
            }
            mediaPlayer = mp
            mp.prepareAsync()
        } catch (_: Exception) {
            playLocalFallback(muezzin, useFadeIn, usage, session)
        }
    }

    private fun tryCandidateUrl(
        muezzin: AdhanMuezzin,
        urls: List<String>,
        index: Int,
        useFadeIn: Boolean,
        usage: Int,
        session: Long
    ) {
        if (session != playbackSessionId) return
        if (index >= urls.size) {
            playLocalFallback(muezzin, useFadeIn, usage, session)
            return
        }
        try {
            try { mediaPlayer?.release() } catch (_: Exception) {}
            mediaPlayer = null

            val mp = MediaPlayer().apply {
                setAudioAttributes(buildAudioAttributes(usage))
                val headers = mapOf("User-Agent" to "Mozilla/5.0 (Android; Mobile)")
                setDataSource(context, Uri.parse(urls[index]), headers)
                setOnPreparedListener { player ->
                    if (session != playbackSessionId) {
                        try { player.release() } catch (_: Exception) {}
                        return@setOnPreparedListener
                    }
                    cancelPrepareTimeout()
                    applyConfiguredVolume(player, useFadeIn)
                    player.start()
                    val dur = try { player.duration.coerceAtLeast(0) } catch (_: Exception) { 0 }
                    _state.value = AdhanPlayerState(
                        isPlaying = true,
                        isBuffering = false,
                        activeMuezzin = muezzin,
                        isCustomActive = false,
                        positionMs = 0,
                        durationMs = dur
                    )
                    startProgressTicker(session)
                }
                setOnCompletionListener {
                    if (session == playbackSessionId) stop()
                }
                setOnErrorListener { _, _, _ ->
                    if (session == playbackSessionId) {
                        cancelPrepareTimeout()
                        tryCandidateUrl(muezzin, urls, index + 1, useFadeIn, usage, session)
                    }
                    true
                }
            }
            mediaPlayer = mp
            schedulePrepareTimeout(4500L) {
                if (session == playbackSessionId && !_state.value.isPlaying) {
                    try { mp.release() } catch (_: Exception) {}
                    if (mediaPlayer === mp) mediaPlayer = null
                    tryCandidateUrl(muezzin, urls, index + 1, useFadeIn, usage, session)
                }
            }
            mp.prepareAsync()
        } catch (_: Exception) {
            cancelPrepareTimeout()
            tryCandidateUrl(muezzin, urls, index + 1, useFadeIn, usage, session)
        }
    }

    fun playCustomAudio(
        filePathOrUri: String,
        displayName: String,
        useFadeIn: Boolean = false,
        isPreview: Boolean = true
    ) {
        if (_state.value.isPlaying && _state.value.isCustomActive) {
            stop()
            return
        }

        stop()
        val session = playbackSessionId
        val usage = resolveAudioUsage(isPreview)
        acquireWakeLock()
        requestFocus(usage)

        _state.value = AdhanPlayerState(
            isPlaying = false,
            isBuffering = true,
            activeMuezzin = null,
            isCustomActive = true,
            customDisplayName = displayName,
            error = null
        )

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(buildAudioAttributes(usage))
                val file = File(filePathOrUri)
                if (file.exists()) {
                    setDataSource(context, Uri.fromFile(file))
                } else {
                    setDataSource(context, Uri.parse(filePathOrUri))
                }
                setOnPreparedListener { player ->
                    if (session != playbackSessionId) {
                        try { player.release() } catch (_: Exception) {}
                        return@setOnPreparedListener
                    }
                    applyConfiguredVolume(player, useFadeIn)
                    player.start()
                    val dur = try { player.duration.coerceAtLeast(0) } catch (_: Exception) { 0 }
                    _state.value = AdhanPlayerState(
                        isPlaying = true,
                        isBuffering = false,
                        activeMuezzin = null,
                        isCustomActive = true,
                        customDisplayName = displayName,
                        positionMs = 0,
                        durationMs = dur
                    )
                    startProgressTicker(session)
                }
                setOnCompletionListener {
                    if (session == playbackSessionId) stop()
                }
                setOnErrorListener { _, _, _ ->
                    if (session == playbackSessionId) {
                        _state.value = AdhanPlayerState(
                            isPlaying = false,
                            isBuffering = false,
                            error = "تعذر تشغيل الملف الصوتي المخصص"
                        )
                        releaseWakeLock()
                        abandonFocus()
                    }
                    true
                }
            }
            mediaPlayer = mp
            mp.prepareAsync()
        } catch (_: Exception) {
            _state.value = AdhanPlayerState(
                isPlaying = false,
                isBuffering = false,
                error = "خطأ في قراءة ملف الأذان من الهاتف"
            )
            releaseWakeLock()
            abandonFocus()
        }
    }

    private fun playLocalFallback(
        muezzin: AdhanMuezzin,
        useFadeIn: Boolean,
        usage: Int,
        session: Long
    ) {
        if (session != playbackSessionId) return
        cancelPrepareTimeout()
        try {
            try { mediaPlayer?.release() } catch (_: Exception) {}
            mediaPlayer = null

            val mp = MediaPlayer().apply {
                setAudioAttributes(buildAudioAttributes(usage))
                val afd = context.resources.openRawResourceFd(R.raw.adhan_takbeer)
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setOnPreparedListener { player ->
                    if (session != playbackSessionId) {
                        try { player.release() } catch (_: Exception) {}
                        return@setOnPreparedListener
                    }
                    applyConfiguredVolume(player, useFadeIn)
                    player.start()
                    val dur = try { player.duration.coerceAtLeast(0) } catch (_: Exception) { 0 }
                    _state.value = AdhanPlayerState(
                        isPlaying = true,
                        isBuffering = false,
                        activeMuezzin = muezzin,
                        positionMs = 0,
                        durationMs = dur,
                        error = "تم تشغيل التكبيرات المحلية لضمان عدم الانقطاع"
                    )
                    startProgressTicker(session)
                }
                setOnCompletionListener {
                    if (session == playbackSessionId) stop()
                }
                setOnErrorListener { _, _, _ ->
                    if (session == playbackSessionId) stop()
                    true
                }
            }
            mediaPlayer = mp
            mp.prepareAsync()
        } catch (_: Exception) {
            _state.value = AdhanPlayerState(
                isPlaying = false,
                isBuffering = false,
                error = "تعذر تشغيل صوت الأذان"
            )
            releaseWakeLock()
            abandonFocus()
        }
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

    fun stop() {
        playbackSessionId++
        stopProgressTicker()
        cancelPrepareTimeout()
        fadeRunnable?.let { mainHandler.removeCallbacks(it) }
        fadeRunnable = null
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {}
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null

        releaseWakeLock()
        abandonFocus()

        _state.value = AdhanPlayerState(
            isPlaying = false,
            isBuffering = false,
            activeMuezzin = null,
            isCustomActive = false,
            customDisplayName = null,
            positionMs = 0,
            durationMs = 0,
            error = null
        )
    }

    fun release() {
        stop()
    }
}
