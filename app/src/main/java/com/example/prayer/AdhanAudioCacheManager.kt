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

    const val CUSTOM_KEY_SHAARAWY_DUAA = "post_adhan_shaarawy"
    const val CUSTOM_KEY_ISLAM_KURSI = "islam_sobhi_ayat_al_kursi"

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

    fun getCustomCachedFile(context: Context, key: String): File {
        return File(getCacheDir(context), "custom_${key}.audio")
    }

    fun getCustomCachedFileIfValid(context: Context, key: String): File? {
        if (key.isBlank()) return null
        val file = getCustomCachedFile(context, key)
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

    fun prefetchCustomAsync(
        context: Context,
        key: String,
        candidatesProvider: () -> List<String>,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        if (getCustomCachedFileIfValid(appCtx, key) != null) {
            onComplete?.invoke(true)
            return
        }
        if (_downloadingMuezzinIds.value.contains(key)) return

        scope.launch {
            _downloadingMuezzinIds.value = _downloadingMuezzinIds.value + key
            val success = downloadCustomBlocking(appCtx, key, candidatesProvider()) != null
            _downloadingMuezzinIds.value = _downloadingMuezzinIds.value - key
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
        if (settings.postAdhanVoiceEnabled) {
            prefetchCustomAsync(appCtx, CUSTOM_KEY_SHAARAWY_DUAA, ::buildShaarawyPostAdhanCandidates)
        }
        prefetchCustomAsync(appCtx, CUSTOM_KEY_ISLAM_KURSI, ::buildIslamSobhiKursiCandidates)
    }

    fun buildCandidateUrls(muezzin: AdhanMuezzin): List<String> {
        return buildList {
            add(muezzin.audioUrl)
            addAll(muezzin.fallbackUrls)
        }.distinct()
    }

    private fun buildCandidateUrlsForCache(muezzin: AdhanMuezzin): List<String> {
        val base = buildCandidateUrls(muezzin)
        if (muezzin == AdhanMuezzin.NASSER_AL_QATAMI) {
            val discovered = discoverArchiveAudioUrl("adhan.notifications", listOf("nasser", "qatami"))
            if (discovered != null && discovered !in base) {
                return listOf(discovered) + base
            }
        }
        return base
    }

    fun buildShaarawyPostAdhanCandidates(): List<String> {
        val arabicAndLatinTokens = listOf(
            "اذان",
            "الاذان",
            "الدعوه",
            "التامه",
            "shaaraw",
            "doaa",
            "dua",
            "azan"
        )
        val discovered = listOfNotNull(
            discoverArchiveAudioUrl(
                identifier = "Islamic_Tape-258_uP_bY_mUSLEm",
                matchTokens = arabicAndLatinTokens,
                fallbackTrackNumber = "24"
            ),
            discoverArchiveAudioUrl("adhan.notifications", arabicAndLatinTokens),
            discoverArchiveAudioUrl("doaa-baad-el-azan-shaarawy", arabicAndLatinTokens),
            discoverArchiveAudioUrl("shaarawy-doaa-azan", emptyList())
        )
        return (discovered + listOf(
            "https://archive.org/download/doaa-baad-el-azan-shaarawy/doaa-baad-el-azan-shaarawy.mp3",
            "https://archive.org/download/shaarawy-doaa-azan/shaarawy_doaa_azan.mp3",
            "https://ia801407.us.archive.org/20/items/doaa-baad-azan-shaarawy/doaa_shaarawy.mp3"
        )).distinct()
    }

    fun buildIslamSobhiKursiCandidates(): List<String> {
        val discovered = listOfNotNull(
            discoverArchiveAudioUrl("islam-sobhi-ayat-al-kursi", listOf("kursi", "ayat", "islam")),
            discoverArchiveAudioUrl("islam_sobhi_ayat_alkursi", listOf("kursi", "ayat"))
        )
        return (discovered + listOf(
            "https://ia801503.us.archive.org/15/items/islam-sobhi-ayat-al-kursi/ayat_al_kursi_islam_sobhi.mp3",
            "https://archive.org/download/islam-sobhi-ayat-al-kursi/ayat_al_kursi_islam_sobhi.mp3",
            "https://everyayah.com/data/Abdul_Basit_Murattal_192kbps/002255.mp3",
            "https://everyayah.com/data/Minshawy_Murattal_128kbps/002255.mp3"
        )).distinct()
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
        return downloadCandidateListToFile(buildCandidateUrlsForCache(muezzin), targetFile, tempFile)
    }

    fun downloadCustomBlocking(context: Context, key: String, candidates: List<String>): File? {
        getCustomCachedFileIfValid(context, key)?.let { return it }
        val targetFile = getCustomCachedFile(context, key)
        val tempFile = File(getCacheDir(context), "custom_${key}.tmp")
        return downloadCandidateListToFile(candidates, targetFile, tempFile)
    }

    private fun downloadCandidateListToFile(
        candidates: List<String>,
        targetFile: File,
        tempFile: File
    ): File? {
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

    private fun normalizeLookupText(raw: String): String {
        return raw.lowercase()
            .replace(Regex("[\u064B-\u065F\u0670\u0640]"), "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
    }

    private fun encodeArchivePath(fileName: String): String {
        return fileName.split("/")
            .filter { it.isNotEmpty() }
            .joinToString("/") { segment ->
                java.net.URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
            }
    }

    fun discoverArchiveAudioUrl(
        identifier: String,
        matchTokens: List<String> = emptyList(),
        fallbackTrackNumber: String? = null
    ): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL("https://archive.org/metadata/$identifier/files").openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile)")
            }
            if (connection.responseCode !in 200..299) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val result = json.optJSONArray("result") ?: return null
            val normalizedTokens = matchTokens.map { normalizeLookupText(it) }.filter { it.isNotBlank() }

            var bestMp3ByToken: String? = null
            var bestMp3ByTrack: String? = null
            var oggCandidate: String? = null

            for (i in 0 until result.length()) {
                val item = result.optJSONObject(i) ?: continue
                val name = item.optString("name")
                val lower = name.lowercase()
                val isAudioMp3OrM4a = lower.endsWith(".mp3") || lower.endsWith(".m4a")
                val isOgg = lower.endsWith(".ogg")
                if (!isAudioMp3OrM4a && !isOgg) continue

                val searchable = normalizeLookupText("$name ${item.optString("title")}")
                val tokenMatch = normalizedTokens.isEmpty() || normalizedTokens.any { token -> searchable.contains(token) }
                val trackStr = item.optString("track")
                val trackMatch = !fallbackTrackNumber.isNullOrBlank() &&
                    (trackStr == fallbackTrackNumber || name.contains(fallbackTrackNumber))

                val url = "https://archive.org/download/$identifier/${encodeArchivePath(name)}"
                if (tokenMatch) {
                    if (isAudioMp3OrM4a && bestMp3ByToken == null) {
                        bestMp3ByToken = url
                        break
                    } else if (isOgg && oggCandidate == null) {
                        oggCandidate = url
                    }
                } else if (trackMatch && isAudioMp3OrM4a && bestMp3ByTrack == null) {
                    bestMp3ByTrack = url
                }
            }
            bestMp3ByToken ?: bestMp3ByTrack ?: oggCandidate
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
