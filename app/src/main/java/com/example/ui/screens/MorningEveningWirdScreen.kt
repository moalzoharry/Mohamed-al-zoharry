package com.example.ui.screens

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adhkar.AdhkarCategory
import com.example.adhkar.AdhkarData
import com.example.adhkar.DhikrItem
import com.example.data.repository.QuranStaticData
import com.example.prayer.AdhanAudioCacheManager
import com.example.ui.components.ContentProtectionBadge
import com.example.ui.components.ContentProtectionWarningDialog
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.QuranGold
import com.example.ui.theme.TajawalFontFamily
import java.util.Locale

private const val OPENING_INVOCATION_AR =
    "«بِسْمِ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَالصَّلَاةُ وَالسَّلَامُ عَلَى رَسُولِ اللَّهِ ﷺ»"
private const val OPENING_INVOCATION_SPOKEN =
    "بِسْمِ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَالصَّلَاةُ وَالسَّلَامُ عَلَى رَسُولِ اللَّهِ"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MorningEveningWirdScreen(
    isEvening: Boolean = false,
    onCloseScreen: () -> Unit,
    onNavigateToReader: (surahNumber: Int, ayahNumber: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    BackHandler { onCloseScreen() }

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showProtectionDialog by remember { mutableStateOf(false) }

    // Audio state
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var isSpeakingIntro by remember { mutableStateOf(false) }
    var currentPhase by remember { mutableStateOf("الاستفتاح المبارك وآية الكرسي • الشيخ إسلام صبحي") }
    var audioProgress by remember { mutableFloatStateOf(0f) }
    var durationMs by remember { mutableIntStateOf(165000) }
    var currentPositionMs by remember { mutableIntStateOf(0) }

    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var sessionId by remember { mutableIntStateOf(0) }
    val handler = remember { Handler(Looper.getMainLooper()) }

    fun stopAllAudio() {
        sessionId++
        isSpeakingIntro = false
        isBuffering = false
        isPlaying = false
        handler.removeCallbacksAndMessages(null)
        try { ttsEngine?.stop() } catch (_: Exception) {}
        try { mediaPlayer?.stop() } catch (_: Exception) {}
        try { mediaPlayer?.release() } catch (_: Exception) {}
        mediaPlayer = null
    }

    fun tryPlayKursiCandidates(candidates: List<String>, index: Int, activeSession: Int) {
        if (activeSession != sessionId) return
        if (index >= candidates.size) {
            isBuffering = false
            isPlaying = false
            Toast.makeText(context, "يرجى التأكد من اتصال الإنترنت لسماع التلاوة أول مرة", Toast.LENGTH_SHORT).show()
            return
        }
        val url = candidates[index]
        var timeoutFired = false
        try {
            try { mediaPlayer?.release() } catch (_: Exception) {}
            mediaPlayer = null

            val timeoutRunnable = Runnable {
                if (activeSession != sessionId || timeoutFired) return@Runnable
                timeoutFired = true
                try { mediaPlayer?.release() } catch (_: Exception) {}
                mediaPlayer = null
                tryPlayKursiCandidates(candidates, index + 1, activeSession)
            }
            handler.postDelayed(timeoutRunnable, 5000L)

            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                val headers = mapOf("User-Agent" to "Mozilla/5.0 (Android; Mobile)")
                setDataSource(context.applicationContext, Uri.parse(url), headers)
                setOnPreparedListener { preparedMp ->
                    handler.removeCallbacks(timeoutRunnable)
                    if (activeSession != sessionId || timeoutFired) {
                        try { preparedMp.release() } catch (_: Exception) {}
                        return@setOnPreparedListener
                    }
                    isBuffering = false
                    durationMs = preparedMp.duration.coerceAtLeast(1000)
                    preparedMp.start()
                    isPlaying = true
                    currentPhase = "تلاوة آية الكرسي خاشعة • الشيخ إسلام صبحي 🎙️"
                }
                setOnCompletionListener {
                    isPlaying = false
                    audioProgress = 1f
                    currentPositionMs = durationMs
                    currentPhase = "اكتملت التلاوة المباركة والحمد لله"
                }
                setOnErrorListener { _, _, _ ->
                    handler.removeCallbacks(timeoutRunnable)
                    if (!timeoutFired && activeSession == sessionId) {
                        timeoutFired = true
                        tryPlayKursiCandidates(candidates, index + 1, activeSession)
                    }
                    true
                }
            }
            mediaPlayer = mp
            mp.prepareAsync()
        } catch (_: Exception) {
            tryPlayKursiCandidates(candidates, index + 1, activeSession)
        }
    }

    fun startKursiRecitation(activeSession: Int) {
        if (activeSession != sessionId) return
        isSpeakingIntro = false
        isBuffering = true
        currentPhase = "جاري تجهيز آية الكرسي بصوت الشيخ إسلام صبحي..."

        val cachedFile = AdhanAudioCacheManager.getCustomCachedFileIfValid(
            context,
            AdhanAudioCacheManager.CUSTOM_KEY_ISLAM_KURSI
        )
        if (cachedFile != null) {
            try {
                mediaPlayer?.release()
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(context.applicationContext, Uri.fromFile(cachedFile))
                    setOnPreparedListener { preparedMp ->
                        if (activeSession != sessionId) {
                            try { preparedMp.release() } catch (_: Exception) {}
                            return@setOnPreparedListener
                        }
                        isBuffering = false
                        durationMs = preparedMp.duration.coerceAtLeast(1000)
                        preparedMp.start()
                        isPlaying = true
                        currentPhase = "تلاوة آية الكرسي خاشعة • الشيخ إسلام صبحي 🎙️"
                    }
                    setOnCompletionListener {
                        isPlaying = false
                        audioProgress = 1f
                        currentPositionMs = durationMs
                        currentPhase = "اكتملت التلاوة المباركة والحمد لله"
                    }
                    setOnErrorListener { _, _, _ ->
                        isBuffering = false
                        isPlaying = false
                        true
                    }
                }
                mediaPlayer = mp
                mp.prepareAsync()
                return
            } catch (_: Exception) {}
        }

        AdhanAudioCacheManager.prefetchCustomAsync(
            context,
            AdhanAudioCacheManager.CUSTOM_KEY_ISLAM_KURSI,
            AdhanAudioCacheManager::buildIslamSobhiKursiCandidates
        )

        Thread {
            val candidates = AdhanAudioCacheManager.buildIslamSobhiKursiCandidates()
            handler.post {
                if (activeSession == sessionId) {
                    tryPlayKursiCandidates(candidates, 0, activeSession)
                }
            }
        }.start()
    }

    fun startOpeningThenKursi() {
        stopAllAudio()
        val activeSession = sessionId
        isSpeakingIntro = true
        isBuffering = true
        currentPhase = "قراءة الاستفتاح: بسم الله، والحمد لله، والصلاة والسلام على رسول الله ﷺ"

        var transitioned = false
        val proceedOnce = {
            if (!transitioned && activeSession == sessionId) {
                transitioned = true
                startKursiRecitation(activeSession)
            }
        }

        // Safety timeout so recitation starts smoothly even if TTS fails to answer quickly
        handler.postDelayed({ proceedOnce() }, 5000L)

        try {
            ttsEngine?.shutdown()
        } catch (_: Exception) {}

        var ref: TextToSpeech? = null
        ref = TextToSpeech(context.applicationContext) { status ->
            handler.post {
                if (activeSession != sessionId) {
                    try { ref?.shutdown() } catch (_: Exception) {}
                    return@post
                }
                if (status != TextToSpeech.SUCCESS) {
                    proceedOnce()
                    return@post
                }
                val engine = ref ?: return@post
                try {
                    engine.language = Locale("ar")
                    engine.setSpeechRate(0.88f)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) {
                            handler.post { proceedOnce() }
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            handler.post { proceedOnce() }
                        }
                        override fun onError(utteranceId: String?, errorCode: Int) {
                            handler.post { proceedOnce() }
                        }
                    })
                    val res = engine.speak(
                        OPENING_INVOCATION_SPOKEN,
                        TextToSpeech.QUEUE_FLUSH,
                        Bundle(),
                        "wird_opening_utt_$activeSession"
                    )
                    if (res == TextToSpeech.ERROR) {
                        proceedOnce()
                    }
                } catch (_: Exception) {
                    proceedOnce()
                }
            }
        }
        ttsEngine = ref
    }

    DisposableEffect(Unit) {
        onDispose {
            stopAllAudio()
            try { ttsEngine?.shutdown() } catch (_: Exception) {}
            ttsEngine = null
        }
    }

    // Progress updater loop
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) {
                    val pos = mp.currentPosition
                    val dur = mp.duration.coerceAtLeast(1)
                    currentPositionMs = pos
                    durationMs = dur
                    audioProgress = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                }
            }
            kotlinx.coroutines.delay(500)
        }
    }

    val pageTitle = if (isEvening) "ورد المساء المبارك (٥:٠٠ م)" else "ورد الصباح المبارك (١٠:٠٠ ص)"
    val wirdSubtitle = if (isEvening) "أذكار المساء وآية الكرسي وتلاوة ما تيسر من القرآن" else "أذكار الصباح وآية الكرسي وتلاوة ما تيسر من القرآن"

    val adhkarList = remember(isEvening) {
        if (isEvening) AdhkarData.getAdhkarForCategory(AdhkarCategory.EVENING)
        else AdhkarData.getAdhkarForCategory(AdhkarCategory.MORNING)
    }

    if (showProtectionDialog) {
        ContentProtectionWarningDialog(
            onDismissRequest = { showProtectionDialog = false },
            targetItemName = "أوراد الصباح والمساء وآيات القرآن"
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = pageTitle,
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = wirdSubtitle,
                            fontFamily = TajawalFontFamily,
                            fontSize = 11.sp,
                            color = QuranGold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onCloseScreen,
                        modifier = Modifier.testTag("wird_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إغلاق التذكير والعودة",
                            tint = Color(0xFFDC2626)
                        )
                    }
                },
                actions = {
                    ContentProtectionBadge(
                        onClick = { showProtectionDialog = true },
                        modifier = Modifier.padding(end = 8.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        modifier = modifier.testTag("morning_evening_wird_screen")
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 1. AUDIO PLAYER CARD (الاستفتاح المبارك وآية الكرسي بصوت الشيخ إسلام صبحي)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = IslamicGreen.copy(alpha = 0.12f)),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(IslamicGreen.copy(alpha = 0.4f))
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(QuranGold.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🎙️", fontSize = 18.sp)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "الاستفتاح وآية الكرسي • الشيخ إسلام صبحي",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = currentPhase,
                                fontFamily = TajawalFontFamily,
                                fontSize = 11.sp,
                                color = IslamicGreen,
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Text of the opening invocation requested by the user
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = OPENING_INVOCATION_AR,
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                lineHeight = 24.sp,
                                color = IslamicGreen,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "يُقرأ الاستفتاح أولاً ثم تُتلى آية الكرسي بصوت الشيخ إسلام صبحي حفظه الله",
                                fontFamily = TajawalFontFamily,
                                fontSize = 11.sp,
                                color = QuranGold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (isBuffering || isSpeakingIntro) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp),
                            color = QuranGold
                        )
                    } else {
                        Slider(
                            value = audioProgress,
                            onValueChange = { newProgress ->
                                audioProgress = newProgress
                                mediaPlayer?.let { mp ->
                                    val targetMs = (newProgress * durationMs).toInt()
                                    mp.seekTo(targetMs)
                                }
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = QuranGold,
                                activeTrackColor = IslamicGreen
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val currentSec = currentPositionMs / 1000
                        val durSec = durationMs / 1000
                        Text(
                            text = String.format("%02d:%02d / %02d:%02d", currentSec / 60, currentSec % 60, durSec / 60, durSec % 60),
                            fontFamily = TajawalFontFamily,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                startOpeningThenKursi()
                            }) {
                                Icon(imageVector = Icons.Default.Replay, contentDescription = "إعادة", tint = QuranGold)
                            }

                            Surface(
                                shape = CircleShape,
                                color = IslamicGreen,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clickable {
                                        if (isSpeakingIntro || isBuffering) {
                                            stopAllAudio()
                                            currentPhase = "تم إيقاف الصوت مؤقتاً"
                                        } else if (mediaPlayer == null) {
                                            startOpeningThenKursi()
                                        } else {
                                            mediaPlayer?.let { mp ->
                                                if (mp.isPlaying) {
                                                    mp.pause()
                                                    isPlaying = false
                                                } else {
                                                    mp.start()
                                                    isPlaying = true
                                                }
                                            }
                                        }
                                    }
                                    .testTag("wird_audio_play_pause")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlaying || isSpeakingIntro || isBuffering) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (isPlaying || isSpeakingIntro) "إيقاف مؤقت" else "تشغيل الاستماع",
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }

                        // Close button on card for quick cancel
                        Button(
                            onClick = onCloseScreen,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "إغلاق التذكير ✕",
                                fontFamily = TajawalFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. TABS: Tab 1 = قراءة الأذكار | Tab 2 = قراءة ما تيسر من القرآن
            PrimaryTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = IslamicGreen,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = {
                        Text(
                            text = if (isEvening) "📿 قراءة أذكار المساء" else "📿 قراءة أذكار الصباح",
                            fontFamily = TajawalFontFamily,
                            fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.sp
                        )
                    }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = {
                        Text(
                            text = "📖 قراءة ما تيسر من القرآن",
                            fontFamily = TajawalFontFamily,
                            fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.sp
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Tab Content
            when (selectedTabIndex) {
                0 -> {
                    // Adhkar Reading list with interactive counters
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(adhkarList, key = { it.id }) { dhikr ->
                            WirdDhikrCard(dhikr = dhikr)
                        }
                        item {
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = onCloseScreen,
                                colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("finish_wird_btn")
                            ) {
                                Icon(imageVector = Icons.Default.Done, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "تمّ إتمام الورد والحمد لله ✓",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }
                }
                1 -> {
                    // Quran Reading: Recommended morning/evening surahs (Al-Fatihah, Ayat Al-Kursi, Al-Kahf / Yasin / Al-Mulk, Al-Ikhlas, Al-Falaq, An-Nas)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = QuranGold.copy(alpha = 0.12f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "سُور وآيات مستحبة في هذا الورد المبارك (انقر لفتح المصحف مباشرة):",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = QuranGold,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        val recommendedSurahs = listOf(
                            Triple(1, "سورة الفاتحة", "أم الكتاب والسبع المثاني والشفاء التام"),
                            Triple(2, "آية الكرسي (سورة البقرة)", "سيدة آي القرآن والحفظ من كل شيطان"),
                            Triple(if (isEvening) 67 else 18, if (isEvening) "سورة الملك" else "سورة الكهف", if (isEvening) "المنجية من عذاب القبر" else "نور ما بين الجمعتين وحصن الفتن"),
                            Triple(112, "سورة الإخلاص", "تعدل ثلث القرآن وبراءة من الشرك"),
                            Triple(113, "سورة الفلق", "الحفظ والوقاية من شر ما خلق والحاسدين"),
                            Triple(114, "سورة الناس", "الاستعاذة برب الناس من الوسواس الخناس")
                        )

                        items(recommendedSurahs) { (num, name, desc) ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = CardDefaults.outlinedCardBorder(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToReader(num, 1) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(IslamicGreen.copy(alpha = 0.15f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$num",
                                                fontFamily = TajawalFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = IslamicGreen
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = name,
                                                fontFamily = TajawalFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = desc,
                                                fontFamily = TajawalFontFamily,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = IslamicGreen.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = "قراءة الآن 📖",
                                            fontFamily = TajawalFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = IslamicGreen,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onCloseScreen,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "إغلاق شاشة الورد والعودة للرئيسية ✕",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WirdDhikrCard(
    dhikr: DhikrItem,
    modifier: Modifier = Modifier
) {
    var count by remember { mutableIntStateOf(0) }
    val isCompleted = count >= dhikr.targetCount

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) IslamicGreen.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
        ),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = if (isCompleted) androidx.compose.ui.graphics.SolidColor(IslamicGreen)
            else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                if (count < dhikr.targetCount) count++
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = dhikr.textArabic,
                fontFamily = AmiriFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                lineHeight = 26.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (dhikr.virtueArabic.isNotBlank()) {
                Text(
                    text = "الفضل: ${dhikr.virtueArabic}",
                    fontFamily = TajawalFontFamily,
                    fontSize = 11.sp,
                    color = QuranGold
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isCompleted) IslamicGreen else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (isCompleted) "اكتمل الورد ✓" else "التكرار: $count / ${dhikr.targetCount}",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = if (isCompleted) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (isCompleted) IslamicGreen else QuranGold.copy(alpha = 0.2f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "+1",
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isCompleted) Color.White else QuranGold
                        )
                    }
                }
            }
        }
    }
}
