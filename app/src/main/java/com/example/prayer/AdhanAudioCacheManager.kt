package com.example.prayer

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Manages offline local caching and fast URL validation for Adhan Muezzin recordings.
 * Eliminates silent failures caused by slow CDN redirects, 404 HTML pages, or offline prayer times.
 */
object AdhanAudioCacheManager {

    private const val CACHE_DIR_NAME = "cached_adhans"
    private const val MIN_VALID_AUDIO_BYTES = 16_384L // 16 KB minimum to guard against HTML error pages
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _cachedMuezzinIds = MutableStateFlow<Set<String>>(emptySet())
    val cachedMuezzinIds: StateFlow<Set<String>> = _cachedMuezzinIds.asStateFlow()

    private val _downloadingMuezzinIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadingMuezzinIds: StateFlow<Set<String>> = _downloadingMuezzinIds.asStateFlow()

    private fun getCacheDir(context: Context): File {
        return File(context.applicationContext.filesDir, CACHE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    fun getCachedFile(context: Context, muezzinId: String): File {
        return File(getCacheDir(context), "${muezzinId}.audio")
    }

    fun getCachedFileIfValid(context: Context, muezzinId: String?): File? {
        if (muezzinId.isNullOrBlank()) return null
        val file = getCachedFile(context, muezzinId)
        return if (file.exists() && file.length() >= MIN_VALID_AUDIO_BYTES) file else null
    }

    fun isCached(context: Context, muezzin: AdhanMuezzin): Boolean {
        return getCachedFileIfValid(context, muezzin.id) != null
    }

    fun refreshCacheIndex(context: Context) {
        val dir = getCacheDir(context)
        val validIds = AdhanMuezzin.values()
            .filter { muezzin ->
                val f = File(dir, "${muezzin.id}.audio")
                f.exists() && f.length() >= MIN_VALID_AUDIO_BYTES
            }
            .map { it.id }
            .toSet()
        _cachedMuezzinIds.value = validIds
    }

    fun prefetchAsync(context: Context, muezzin: AdhanMuezzin, onComplete: ((Boolean) -> Unit)? = null) {
        val appCtx = context.applicationContext
        if (isCached(appCtx, muezzin)) {
            refreshCacheIndex(appCtx)
            onComplete?.invoke(true)
            return
        }
        if (_downloadingMuezzinIds.value.contains(muezzin.id)) return

        scope.launch {
            _downloadingMuezzinIds.value = _downloadingMuezzinIds.value + muezzin.id
            val success = downloadBlocking(appCtx, muezzin) != null
            _downloadingMuezzinIds.value = _downloadingMuezzinIds.value - muezzin.id
            refreshCacheIndex(appCtx)
            onComplete?.invoke(success)
        }
    }

    fun prefetchDefaultsIfNeeded(context: Context) {
        val appCtx = context.applicationContext
        refreshCacheIndex(appCtx)
        val prefs = appCtx.getSharedPreferences("prayer_prefs", Context.MODE_PRIVATE)
        val selectedId = prefs.getString("selected_muezzin", AdhanMuezzin.NASSER_AL_QATAMI.name)
            ?: AdhanMuezzin.NASSER_AL_QATAMI.name
        val selected = try {
            AdhanMuezzin.valueOf(selectedId)
        } catch (_: Exception) {
            AdhanMuezzin.NASSER_AL_QATAMI
        }
        prefetchAsync(appCtx, selected)
        val settings = AdhanSettingsStore.load(appCtx)
        if (settings.fajrDedicatedAdhan && selected != AdhanMuezzin.FAJR_SPECIAL) {
            prefetchAsync(appCtx, AdhanMuezzin.FAJR_SPECIAL)
        }
    }

    fun buildCandidateUrls(muezzin: AdhanMuezzin): List<String> {
        val base = buildList {
            add(muezzin.audioUrl)
            addAll(muezzin.fallbackUrls)
        }.distinct()
        if (muezzin == AdhanMuezzin.NASSER_AL_QATAMI) {
            val discovered = discoverArchiveNasserUrl()
            if (discovered != null && discovered !in base) {
                return listOf(discovered) + base
            }
        }
        return base
    }

    /**
     * Resolves HTTP redirects cleanly using GET with Range: bytes=0-0 (much more reliable than HEAD on CDNs)
     * and validates that the endpoint serves actual audio rather than an HTML 404/error page.
     */
    fun resolveWorkingAudioUrl(rawUrl: String): String? {
        var currentUrl = rawUrl
        var redirectCount = 0
        while (redirectCount < 5) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 4000
                    readTimeout = 4000
                    requestMethod = "GET"
                    setRequestProperty("Range", "bytes=0-0")
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile)")
                }
                val code = connection.responseCode
                if (code in 300..399) {
                    val loc = connection.getHeaderField("Location") ?: return null
                    currentUrl = if (loc.startsWith("http")) loc else URL(URL(currentUrl), loc).toString()
                    redirectCount++
                } else if (code in 200..299) {
                    val contentType = connection.contentType?.lowercase().orEmpty()
                    if (contentType.contains("text/html")) {
                        return null
                    }
                    return currentUrl
                } else {
                    return null
                }
            } catch (_: Exception) {
                return null
            } finally {
                try { connection?.disconnect() } catch (_: Exception) {}
            }
        }
        return null
    }

    fun downloadBlocking(context: Context, muezzin: AdhanMuezzin): File? {
        getCachedFileIfValid(context, muezzin.id)?.let { return it }

        val targetFile = getCachedFile(context, muezzin.id)
        val tempFile = File(getCacheDir(context), "${muezzin.id}.tmp")

        val candidates = buildCandidateUrls(muezzin)
        for (rawUrl in candidates) {
            val resolved = resolveWorkingAudioUrl(rawUrl) ?: continue
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(resolved).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 6000
                    readTimeout = 15000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile)")
                }
                val code = connection.responseCode
                val contentType = connection.contentType?.lowercase().orEmpty()
                if (code !in 200..299 || contentType.contains("text/html")) {
                    continue
                }

                connection.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(8192)
                        var bytesRead: Int
                        var checkedHeader = false
                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            if (!checkedHeader && bytesRead > 0) {
                                checkedHeader = true
                                val head = String(buffer, 0, bytesRead.coerceAtMost(64), Charsets.UTF_8).trimStart().lowercase()
                                if (head.startsWith("<!doctype") || head.startsWith("<html")) {
                                    throw IllegalStateException("HTML response instead of audio")
                                }
                            }
                            output.write(buffer, 0, bytesRead)
                        }
                        output.flush()
                    }
                }

                if (tempFile.exists() && tempFile.length() >= MIN_VALID_AUDIO_BYTES) {
                    if (targetFile.exists()) targetFile.delete()
                    if (tempFile.renameTo(targetFile)) {
                        return targetFile
                    }
                }
            } catch (_: Exception) {
                try { tempFile.delete() } catch (_: Exception) {}
            } finally {
                try { connection?.disconnect() } catch (_: Exception) {}
            }
        }
        try { tempFile.delete() } catch (_: Exception) {}
        return null
    }

    private fun discoverArchiveNasserUrl(): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL("https://archive.org/metadata/adhan.notifications/files").openConnection() as HttpURLConnection).apply {
                connectTimeout = 3500
                readTimeout = 3500
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile)")
            }
            if (connection.responseCode !in 200..299) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val result = json.optJSONArray("result") ?: return null
            var oggCandidate: String? = null
            for (i in 0 until result.length()) {
                val item = result.optJSONObject(i) ?: continue
                val name = item.optString("name")
                val lower = name.lowercase()
                if (lower.contains("nasser") || lower.contains("qatami")) {
                    if (lower.endsWith(".mp3")) {
                        return "https://archive.org/download/adhan.notifications/$name"
                    } else if (lower.endsWith(".ogg") && oggCandidate == null) {
                        oggCandidate = "https://archive.org/download/adhan.notifications/$name"
                    }
                }
            }
            oggCandidate
        } catch (_: Exception) {
            null
        } finally {
            try { connection?.disconnect() } catch (_: Exception) {}
        }
    }

    /**
     * Checks whether system Alarm or Media volume is currently silent/very low.
     * Returns (isAlarmSilentOrVeryLow, alarmPercent, mediaPercent).
     */
    fun getSystemAudioDiagnostics(context: Context): SystemAudioDiagnostics {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val alarmCur = am.getStreamVolume(AudioManager.STREAM_ALARM)
            val alarmMax = am.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
            val mediaCur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val mediaMax = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val alarmPct = ((alarmCur * 100f) / alarmMax).toInt()
            val mediaPct = ((mediaCur * 100f) / mediaMax).toInt()
            SystemAudioDiagnostics(
                alarmVolumePercent = alarmPct,
                mediaVolumePercent = mediaPct,
                isAlarmSilent = alarmCur == 0,
                isMediaSilent = mediaCur == 0
            )
        } catch (_: Exception) {
            SystemAudioDiagnostics(100, 100, false, false)
        }
    }

    fun showSystemAlarmVolumePanel(context: Context) {
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.adjustStreamVolume(AudioManager.STREAM_ALARM, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {}
        }
    }
}

data class SystemAudioDiagnostics(
    val alarmVolumePercent: Int,
    val mediaVolumePercent: Int,
    val isAlarmSilent: Boolean,
    val isMediaSilent: Boolean
)
