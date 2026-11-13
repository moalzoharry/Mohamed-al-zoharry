package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.model.Ayah
import com.example.data.model.RepeatMode
import com.example.data.repository.QuranStaticData
import com.example.ui.components.AudioBottomPlayer
import com.example.ui.components.ReciterSelectionBottomSheet
import com.example.ui.components.SleepTimerSelectionDialog
import com.example.ui.components.formatArabicNumber
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.QuranGold
import com.example.ui.theme.TajawalFontFamily
import com.example.ui.viewmodel.QuranViewModel

enum class HifzHideMode(val label: String) {
    FULL_VISIBLE("عرض كامل"),
    HALF_WORDS("إخفاء نصف الكلمات"),
    FULLY_HIDDEN("إخفاء الآيات للاختبار")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HifzMemorizationScreen(
    viewModel: QuranViewModel,
    initialSurahNumber: Int = 78,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("hifz_mastered_prefs", Context.MODE_PRIVATE) }

    val audioState by viewModel.audioPlayerState.collectAsState()
    val sleepTimerState by viewModel.sleepTimerState.collectAsState()
    val settings by viewModel.settings.collectAsState()

    var selectedSurahNumber by remember { mutableIntStateOf(initialSurahNumber.coerceIn(1, 114)) }
    val selectedSurah = remember(selectedSurahNumber) { QuranStaticData.getSurah(selectedSurahNumber) }

    var surahAyahs by remember { mutableStateOf<List<Ayah>>(emptyList()) }
    var rangeStart by remember { mutableIntStateOf(1) }
    var rangeEnd by remember { mutableIntStateOf(5) }
    var rangeRepeatCount by remember { mutableIntStateOf(3) }
    var perAyahRepeat by remember { mutableStateOf(RepeatMode.ONCE) }
    var hideMode by remember { mutableStateOf(HifzHideMode.FULL_VISIBLE) }
    var revealedAyahs by remember { mutableStateOf(setOf<Int>()) }

    var masteredKeys by remember {
        mutableStateOf(prefs.getStringSet("mastered_ayahs_set", emptySet())?.toSet() ?: emptySet())
    }

    var showSurahPicker by remember { mutableStateOf(false) }
    var showReciterSheet by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    val reciterSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(selectedSurahNumber) {
        viewModel.loadSurah(selectedSurahNumber, 1)
    }

    val loadedSurahAyahs by viewModel.currentAyahs.collectAsState()
    val currentLoadedSurah by viewModel.currentSurah.collectAsState()
    LaunchedEffect(loadedSurahAyahs, currentLoadedSurah) {
        if (currentLoadedSurah?.number == selectedSurahNumber) {
            surahAyahs = loadedSurahAyahs
            val maxCount = loadedSurahAyahs.size.coerceAtLeast(1)
            if (rangeStart > maxCount) rangeStart = 1
            if (rangeEnd > maxCount || rangeEnd < rangeStart) rangeEnd = minOf(maxCount, rangeStart + 4)
            revealedAyahs = emptySet()
        }
    }

    fun toggleMastered(surahNum: Int, ayahNum: Int) {
        val key = "${surahNum}_$ayahNum"
        val updated = if (masteredKeys.contains(key)) masteredKeys - key else masteredKeys + key
        masteredKeys = updated
        prefs.edit().putStringSet("mastered_ayahs_set", updated).apply()
    }

    val visibleRangeAyahs = remember(surahAyahs, rangeStart, rangeEnd) {
        surahAyahs.filter { it.ayahNumber in rangeStart..rangeEnd }
    }
    val masteredInSurahCount = remember(masteredKeys, selectedSurahNumber, surahAyahs) {
        surahAyahs.count { masteredKeys.contains("${selectedSurahNumber}_${it.ayahNumber}") }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "وضع الحفظ والمراجعة الذكي",
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "متقَن من القرآن: ${formatArabicNumber(masteredKeys.size)} / ٦٢٣٦ آية",
                            fontFamily = TajawalFontFamily,
                            fontSize = 11.sp,
                            color = QuranGold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("hifz_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            AudioBottomPlayer(
                state = audioState,
                onTogglePlayPause = { viewModel.audioPlayer.togglePlayPause() },
                onNext = { viewModel.audioPlayer.nextAyah() },
                onPrevious = { viewModel.audioPlayer.previousAyah() },
                onRepeatClick = { viewModel.cycleRepeatMode() },
                onSelectReciterClick = { showReciterSheet = true },
                onStop = { viewModel.audioPlayer.stop() },
                sleepTimerState = sleepTimerState,
                onSleepTimerClick = { showSleepTimerDialog = true }
            )
        },
        modifier = modifier.testTag("hifz_memorization_screen")
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            // 1. Surah Selector & Range Audio Controller
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.2.dp, QuranGold.copy(alpha = 0.6f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Surah Dropdown Picker
                        Box {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, QuranGold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showSurahPicker = true }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "سورة ${selectedSurah?.nameArabic ?: ""} (${formatArabicNumber(selectedSurah?.ayahCount ?: 0)} آية)",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "تغيير السورة ▾",
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 12.sp,
                                        color = QuranGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showSurahPicker,
                                onDismissRequest = { showSurahPicker = false },
                                modifier = Modifier.height(340.dp)
                            ) {
                                viewModel.allSurahs.forEach { s ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "${formatArabicNumber(s.number)}. سورة ${s.nameArabic}",
                                                fontFamily = TajawalFontFamily
                                            )
                                        },
                                        onClick = {
                                            selectedSurahNumber = s.number
                                            rangeStart = 1
                                            rangeEnd = minOf(5, s.ayahCount)
                                            showSurahPicker = false
                                        }
                                    )
                                }
                            }
                        }

                        // Surah Hifz Progress Bar
                        if (surahAyahs.isNotEmpty()) {
                            val surahProgress = (masteredInSurahCount.toFloat() / surahAyahs.size.toFloat()).coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "تقدم حفظ السورة:",
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "${formatArabicNumber(masteredInSurahCount)} / ${formatArabicNumber(surahAyahs.size)} آية",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = IslamicGreen
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { surahProgress },
                                    color = IslamicGreen,
                                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            }
                        }

                        // Range Adjusters (Start Ayah .. End Ayah)
                        val maxAyah = (selectedSurah?.ayahCount ?: 7).coerceAtLeast(1)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RangeStepperBox(
                                label = "من آية",
                                value = rangeStart,
                                onDecrement = { if (rangeStart > 1) rangeStart-- },
                                onIncrement = { if (rangeStart < rangeEnd) rangeStart++ },
                                modifier = Modifier.weight(1f)
                            )
                            RangeStepperBox(
                                label = "إلى آية",
                                value = rangeEnd,
                                onDecrement = { if (rangeEnd > rangeStart) rangeEnd-- },
                                onIncrement = { if (rangeEnd < maxAyah) rangeEnd++ },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Repeat Options (Per Ayah & Whole Range)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                RepeatMode.ONCE to "آية ١×",
                                RepeatMode.THREE_TIMES to "آية ٣×",
                                RepeatMode.FIVE_TIMES to "آية ٥×"
                            ).forEach { (mode, lbl) ->
                                val isSel = perAyahRepeat == mode
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) IslamicGreen else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { perAyahRepeat = mode }
                                ) {
                                    Text(
                                        text = lbl,
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                1 to "المقطع ١×",
                                3 to "المقطع ٣×",
                                5 to "المقطع ٥×",
                                -1 to "تكرار ∞"
                            ).forEach { (cnt, lbl) ->
                                val isSel = rangeRepeatCount == cnt
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) QuranGold else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { rangeRepeatCount = cnt }
                                ) {
                                    Text(
                                        text = lbl,
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (isSel) Color.Black else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val surah = selectedSurah ?: return@Button
                                viewModel.audioPlayer.playAyahRange(
                                    surahNumber = surah.number,
                                    startAyah = rangeStart,
                                    endAyah = rangeEnd,
                                    surahName = surah.nameArabic,
                                    totalAyahs = surah.ayahCount,
                                    rangeRepeatCount = rangeRepeatCount,
                                    perAyahRepeat = perAyahRepeat,
                                    reciter = settings.selectedReciter
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hifz_play_range_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "تشغيل وتكرار المقطع (${formatArabicNumber(rangeStart)} - ${formatArabicNumber(rangeEnd)})",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 2. Hiding / Testing Mode Selector
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HifzHideMode.values().forEach { mode ->
                        val isSel = hideMode == mode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) Color(0xFF1A3A2A) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (isSel) QuranGold else Color.Transparent),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    hideMode = mode
                                    revealedAyahs = emptySet()
                                }
                        ) {
                            Text(
                                text = mode.label,
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (isSel) QuranGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }
            }

            // 3. Ayahs List for Memorization & Testing
            items(visibleRangeAyahs, key = { "${it.surahNumber}_${it.ayahNumber}" }) { ayah ->
                val isPlaying = (audioState.isPlaying || audioState.isBuffering) &&
                        audioState.currentSurah == ayah.surahNumber &&
                        audioState.currentAyah == ayah.ayahNumber
                val isMastered = masteredKeys.contains("${ayah.surahNumber}_${ayah.ayahNumber}")
                val isRevealed = hideMode == HifzHideMode.FULL_VISIBLE || revealedAyahs.contains(ayah.ayahNumber)

                val displayText = when {
                    isRevealed -> ayah.textWithTashkeel
                    hideMode == HifzHideMode.HALF_WORDS -> maskSecondHalfWords(ayah.textWithTashkeel)
                    else -> "🔒 اضغط لإظهار الآية ${formatArabicNumber(ayah.ayahNumber)} والتحقق من حفظك"
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        width = if (isPlaying) 2.dp else 1.dp,
                        color = when {
                            isPlaying -> QuranGold
                            isMastered -> IslamicGreen
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPlaying) QuranGold.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (hideMode != HifzHideMode.FULL_VISIBLE) {
                                revealedAyahs = if (revealedAyahs.contains(ayah.ayahNumber)) {
                                    revealedAyahs - ayah.ayahNumber
                                } else {
                                    revealedAyahs + ayah.ayahNumber
                                }
                            }
                        }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = QuranGold.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "الآية ${formatArabicNumber(ayah.ayahNumber)}",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = QuranGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (hideMode != HifzHideMode.FULL_VISIBLE) {
                                    IconButton(
                                        onClick = {
                                            revealedAyahs = if (revealedAyahs.contains(ayah.ayahNumber)) {
                                                revealedAyahs - ayah.ayahNumber
                                            } else {
                                                revealedAyahs + ayah.ayahNumber
                                            }
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isRevealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = "إظهار/إخفاء",
                                            tint = QuranGold
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.playAyahByNumbers(ayah.surahNumber, ayah.ayahNumber) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "تشغيل", tint = IslamicGreen)
                                }
                                IconButton(
                                    onClick = { toggleMastered(ayah.surahNumber, ayah.ayahNumber) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isMastered) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = "تحديد كمحفوظة",
                                        tint = if (isMastered) IslamicGreen else Color.Gray
                                    )
                                }
                            }
                        }

                        Text(
                            text = displayText,
                            fontFamily = if (hideMode == HifzHideMode.FULLY_HIDDEN && !isRevealed) TajawalFontFamily else AmiriFontFamily,
                            fontSize = if (hideMode == HifzHideMode.FULLY_HIDDEN && !isRevealed) 14.sp else 21.sp,
                            lineHeight = 34.sp,
                            textAlign = if (hideMode == HifzHideMode.FULLY_HIDDEN && !isRevealed) TextAlign.Center else TextAlign.Right,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(90.dp)) }
        }
    }

    if (showReciterSheet) {
        ReciterSelectionBottomSheet(
            selectedReciter = settings.selectedReciter,
            sheetState = reciterSheetState,
            onReciterSelected = { reciter -> viewModel.changeReciter(reciter) },
            onDismissRequest = { showReciterSheet = false }
        )
    }

    if (showSleepTimerDialog) {
        SleepTimerSelectionDialog(
            sleepTimerState = sleepTimerState,
            onSelectMinutes = { mins -> viewModel.startSleepTimer(mins) },
            onSelectEndOfSurah = { viewModel.setSleepTimerEndOfSurah() },
            onCancelTimer = { viewModel.cancelSleepTimer() },
            onDismiss = { showSleepTimerDialog = false }
        )
    }
}

@Composable
private fun RangeStepperBox(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onDecrement,
                modifier = Modifier.size(34.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                Text("-", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, fontFamily = TajawalFontFamily, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatArabicNumber(value), fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            OutlinedButton(
                onClick = onIncrement,
                modifier = Modifier.size(34.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                Text("+", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

private fun maskSecondHalfWords(text: String): String {
    val words = text.split(" ").filter { it.isNotBlank() }
    if (words.size <= 2) return text
    return words.mapIndexed { idx, w ->
        if (idx % 2 == 1) "••••" else w
    }.joinToString(" ")
}
