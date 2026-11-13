package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Ayah
import com.example.data.model.ReadingTheme
import com.example.data.repository.QuranStaticData
import com.example.ui.components.AudioBottomPlayer
import com.example.ui.components.BasmalahHeader
import com.example.ui.components.ReadingSettingsBottomSheet
import com.example.ui.components.ReciterSelectionBottomSheet
import com.example.ui.components.SleepTimerSelectionDialog
import com.example.ui.components.SurahBanner
import com.example.ui.components.TafsirModalBottomSheet
import com.example.ui.components.formatArabicNumber
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.QuranGold
import com.example.ui.theme.TajawalFontFamily
import com.example.ui.theme.toFontFamily
import com.example.ui.viewmodel.QuranViewModel
import com.example.util.QuranSacredColorizer
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafPageReaderScreen(
    viewModel: QuranViewModel,
    initialPage: Int = 1,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val settings by viewModel.settings.collectAsState()
    val audioState by viewModel.audioPlayerState.collectAsState()
    val sleepTimerState by viewModel.sleepTimerState.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val selectedAyahForTafsir by viewModel.selectedAyahForTafsir.collectAsState()

    val theme = settings.theme
    val bgColor = Color(theme.backgroundColorHex)
    val textColor = Color(theme.textColorHex)
    val surfaceColor = Color(theme.surfaceColorHex)
    val accentColor = Color(theme.accentColorHex)

    val safeInitialPage = initialPage.coerceIn(1, 604)
    val pagerState = rememberPagerState(initialPage = safeInitialPage - 1, pageCount = { 604 })
    val currentPageNumber = pagerState.currentPage + 1

    val pageCache = remember { mutableStateMapOf<Int, List<Ayah>>() }
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showSettingsSheet by remember { mutableStateOf(false) }
    var showReciterSheet by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var tappedAyah by remember { mutableStateOf<Ayah?>(null) }

    val settingsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val reciterSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tafsirSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Preload current page and neighbors for seamless swiping
    LaunchedEffect(currentPageNumber) {
        val pagesToLoad = listOf(currentPageNumber, currentPageNumber + 1, currentPageNumber - 1)
            .filter { it in 1..604 }
        pagesToLoad.forEach { p ->
            if (!pageCache.containsKey(p)) {
                pageCache[p] = viewModel.getPageAyahs(p)
            }
        }
    }

    // Auto-flip Mushaf page when audio advances to a verse on another page
    LaunchedEffect(audioState.currentSurah, audioState.currentAyah, audioState.isPlaying) {
        if (audioState.isPlaying && settings.autoScrollAudio) {
            val targetPage = viewModel.getPageNumberForAyah(audioState.currentSurah, audioState.currentAyah)
            if (targetPage in 1..604 && targetPage - 1 != pagerState.currentPage) {
                pagerState.animateScrollToPage(targetPage - 1)
            }
        }
    }

    val currentAyahsOnPage = pageCache[currentPageNumber].orEmpty()
    val firstAyahOnPage = currentAyahsOnPage.firstOrNull()
    val pageSurahName = firstAyahOnPage?.let { QuranStaticData.getSurah(it.surahNumber)?.nameArabic } ?: "القرآن الكريم"
    val pageJuzNumber = firstAyahOnPage?.juzNumber ?: 1

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showJumpDialog = true }
                    ) {
                        Text(
                            text = "سورة $pageSurahName",
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = textColor
                        )
                        Text(
                            text = "صفحة ${formatArabicNumber(currentPageNumber)} / ٦٠٤ • الجزء ${formatArabicNumber(pageJuzNumber)} (اضغط للانتقال)",
                            fontFamily = TajawalFontFamily,
                            fontSize = 11.sp,
                            color = QuranGold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("mushaf_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = textColor
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showJumpDialog = true },
                        modifier = Modifier.testTag("mushaf_jump_page_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = "الانتقال إلى صفحة",
                            tint = QuranGold
                        )
                    }
                    IconButton(
                        onClick = {
                            val isNowNight = viewModel.toggleQuickNightMode()
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(
                                    if (isNowNight) "🌙 وضع المصحف الليلي المريح مفعّل" else "☀️ وضع المصحف النهاري مفعّل"
                                )
                            }
                        },
                        modifier = Modifier.testTag("mushaf_night_mode_button")
                    ) {
                        Icon(
                            imageVector = if (theme.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "تبديل الوضع الليلي",
                            tint = if (theme.isDark) QuranGold else textColor
                        )
                    }
                    IconButton(
                        onClick = { showReciterSheet = true },
                        modifier = Modifier.testTag("mushaf_reciter_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RecordVoiceOver,
                            contentDescription = "اختيار القارئ",
                            tint = textColor
                        )
                    }
                    IconButton(
                        onClick = { showSettingsSheet = true },
                        modifier = Modifier.testTag("mushaf_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "إعدادات الخط والخلفية",
                            tint = textColor
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = surfaceColor)
            )
        },
        bottomBar = {
            Column {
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
            }
        },
        modifier = modifier.testTag("mushaf_page_reader_screen")
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .padding(paddingValues)
        ) {
            if (settings.eyeComfortWarmFilter) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFE89A3C).copy(alpha = 0.06f))
                )
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                key = { it }
            ) { pageIndex ->
                val pageNum = pageIndex + 1
                val pageAyahs = pageCache[pageNum]

                LaunchedEffect(pageNum) {
                    if (!pageCache.containsKey(pageNum)) {
                        pageCache[pageNum] = viewModel.getPageAyahs(pageNum)
                    }
                }

                if (pageAyahs == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = accentColor)
                    }
                } else {
                    MushafSinglePageContent(
                        pageNumber = pageNum,
                        ayahs = pageAyahs,
                        settings = settings,
                        activePlayingSurah = if (audioState.isPlaying || audioState.isBuffering) audioState.currentSurah else -1,
                        activePlayingAyah = if (audioState.isPlaying || audioState.isBuffering) audioState.currentAyah else -1,
                        onAyahTapped = { ayah -> tappedAyah = ayah },
                        onSavePageBookmark = {
                            val first = pageAyahs.firstOrNull()
                            if (first != null) {
                                val sName = QuranStaticData.getSurah(first.surahNumber)?.nameArabic ?: ""
                                viewModel.saveSurahStopAyah(
                                    surahNumber = first.surahNumber,
                                    ayahNumber = first.ayahNumber,
                                    surahName = sName,
                                    ayahText = first.textWithTashkeel
                                )
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("📌 تم حفظ صفحة ${formatArabicNumber(pageNum)} (سورة $sName) كآخر موضع قراءة")
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    // AYAH QUICK ACTION SHEET (Listen / Tafsir / Save Stop / Bookmark)
    tappedAyah?.let { ayah ->
        val surahInfo = QuranStaticData.getSurah(ayah.surahNumber)
        val surahName = surahInfo?.nameArabic ?: ""
        val isBookmarked = bookmarks.any { it.surahNumber == ayah.surahNumber && it.ayahNumber == ayah.ayahNumber }

        ModalBottomSheet(
            onDismissRequest = { tappedAyah = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "سورة $surahName • الآية ${formatArabicNumber(ayah.ayahNumber)}",
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = QuranGold
                )
                Text(
                    text = ayah.textWithTashkeel,
                    fontFamily = settings.quranFont.toFontFamily(),
                    fontSize = 18.sp,
                    maxLines = 3,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.playAyahByNumbers(ayah.surahNumber, ayah.ayahNumber)
                            tappedAyah = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تلاوة من هنا", fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.openTafsir(ayah)
                            tappedAyah = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("التفسير والخواطر", fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.saveSurahStopAyah(
                                surahNumber = ayah.surahNumber,
                                ayahNumber = ayah.ayahNumber,
                                surahName = surahName,
                                ayahText = ayah.textWithTashkeel
                            )
                            tappedAyah = null
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("📌 تم حفظ وقوفك عند سورة $surahName آية ${ayah.ayahNumber}")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حفظ الوقوف", fontFamily = TajawalFontFamily)
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.toggleBookmark(ayah, surahName)
                            tappedAyah = null
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(if (isBookmarked) "تمت إزالة العلامة" else "تمت إضافة الآية للمفضلة")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isBookmarked) "مُعلّمة" else "علامة", fontFamily = TajawalFontFamily)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // JUMP TO PAGE DIALOG
    if (showJumpDialog) {
        var pageInput by remember { mutableStateOf(currentPageNumber.toString()) }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = {
                Text("الانتقال في المصحف الشريف", fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "أدخل رقم الصفحة من ١ إلى ٦٠٤ أو اختر الجزء السريع:",
                        fontFamily = TajawalFontFamily,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = pageInput,
                        onValueChange = { str -> pageInput = str.filter { it.isDigit() } },
                        label = { Text("رقم الصفحة (١ - ٦٠٤)", fontFamily = TajawalFontFamily) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("الفاتحة" to 1, "الكهف" to 293, "يس" to 440, "الملك" to 562, "عمّ" to 582).forEach { (label, p) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = QuranGold.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        showJumpDialog = false
                                        coroutineScope.launch { pagerState.scrollToPage(p - 1) }
                                    }
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = TajawalFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = QuranGold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = pageInput.toIntOrNull()?.coerceIn(1, 604) ?: currentPageNumber
                        showJumpDialog = false
                        coroutineScope.launch { pagerState.scrollToPage(p - 1) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen)
                ) {
                    Text("انتقال", fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) {
                    Text("إلغاء", fontFamily = TajawalFontFamily)
                }
            }
        )
    }

    selectedAyahForTafsir?.let { ayah ->
        val surahName = QuranStaticData.getSurah(ayah.surahNumber)?.nameArabic ?: ""
        TafsirModalBottomSheet(
            ayah = ayah,
            surahName = surahName,
            settings = settings,
            sheetState = tafsirSheetState,
            onDismissRequest = { viewModel.closeTafsir() },
            onFontSizeChange = { newSize -> viewModel.updateSettings(settings.copy(tafsirFontSize = newSize)) }
        )
    }

    if (showSettingsSheet) {
        ReadingSettingsBottomSheet(
            settings = settings,
            sheetState = settingsSheetState,
            onDismissRequest = { showSettingsSheet = false },
            onSaveSettings = { newSettings -> viewModel.updateSettings(newSettings) }
        )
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
private fun MushafSinglePageContent(
    pageNumber: Int,
    ayahs: List<Ayah>,
    settings: com.example.data.model.ReadingSettings,
    activePlayingSurah: Int,
    activePlayingAyah: Int,
    onAyahTapped: (Ayah) -> Unit,
    onSavePageBookmark: () -> Unit
) {
    val theme = settings.theme
    val textColor = Color(theme.textColorHex)
    val surfaceColor = Color(theme.surfaceColorHex)
    val borderColor = QuranGold.copy(alpha = if (theme.isDark) 0.4f else 0.55f)
    val scrollState = rememberScrollState()

    // Group contiguous ayahs on the page by surahNumber so Surah headers render in place
    val surahSections = remember(ayahs) {
        val grouped = mutableListOf<Pair<Int, List<Ayah>>>()
        ayahs.forEach { ayah ->
            if (grouped.isEmpty() || grouped.last().first != ayah.surahNumber) {
                grouped.add(ayah.surahNumber to mutableListOf(ayah))
            } else {
                val lastList = grouped.last().second as MutableList<Ayah>
                lastList.add(ayah)
            }
        }
        grouped
    }

    val highlightBg = if (theme.isDark) {
        Color(0xFF1B5E20).copy(alpha = 0.55f)
    } else {
        Color(0xFFF6C344).copy(alpha = 0.30f)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        // Ornate Outer Manuscript Frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(surfaceColor)
                .border(
                    width = 1.8.dp,
                    brush = Brush.verticalGradient(listOf(QuranGold, borderColor, QuranGold)),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Page Top Ribbon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val firstSurah = ayahs.firstOrNull()?.let { QuranStaticData.getSurah(it.surahNumber)?.nameArabic } ?: ""
                    val juzNum = ayahs.firstOrNull()?.juzNumber ?: 1
                    Text(
                        text = "الجزء ${formatArabicNumber(juzNum)}",
                        fontFamily = TajawalFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = QuranGold
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = QuranGold.copy(alpha = 0.14f),
                        modifier = Modifier.clickable(onClick = onSavePageBookmark)
                    ) {
                        Text(
                            text = "📌 حفظ صفحة ${formatArabicNumber(pageNumber)}",
                            fontFamily = TajawalFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = QuranGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "سورة $firstSurah",
                        fontFamily = TajawalFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(theme.secondaryTextHex)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                surahSections.forEach { (surahNum, sectionAyahs) ->
                    val surahInfo = QuranStaticData.getSurah(surahNum)
                    val startsAtBeginning = sectionAyahs.firstOrNull()?.ayahNumber == 1

                    if (startsAtBeginning && surahInfo != null) {
                        SurahBanner(surahInfo = surahInfo, theme = theme)
                        if (surahNum != 1 && surahNum != 9) {
                            BasmalahHeader(theme = theme)
                        }
                    }

                    val annotatedPageText = remember(
                        sectionAyahs,
                        settings.showTashkeel,
                        theme.isDark,
                        settings.highlightSacredWords,
                        activePlayingSurah,
                        activePlayingAyah
                    ) {
                        buildAnnotatedString {
                            sectionAyahs.forEach { ayah ->
                                val isCurrentAudio = (ayah.surahNumber == activePlayingSurah && ayah.ayahNumber == activePlayingAyah)
                                val raw = if (settings.showTashkeel) ayah.textWithTashkeel else ayah.textClean
                                val colorized = QuranSacredColorizer.colorizeAyahText(
                                    rawText = raw,
                                    isDark = theme.isDark,
                                    isAyah1 = ayah.ayahNumber == 1,
                                    surahNumber = ayah.surahNumber,
                                    enabled = settings.highlightSacredWords
                                )

                                pushStringAnnotation(tag = "AYAH", annotation = "${ayah.surahNumber}:${ayah.ayahNumber}")
                                if (isCurrentAudio) {
                                    withStyle(SpanStyle(background = highlightBg)) {
                                        append(colorized)
                                        withStyle(SpanStyle(color = QuranGold, fontWeight = FontWeight.Bold)) {
                                            append(" ﴿${formatArabicNumber(ayah.ayahNumber)}﴾ ")
                                        }
                                    }
                                } else {
                                    append(colorized)
                                    withStyle(SpanStyle(color = QuranGold, fontWeight = FontWeight.Bold)) {
                                        append(" ﴿${formatArabicNumber(ayah.ayahNumber)}﴾ ")
                                    }
                                }
                                pop()
                            }
                        }
                    }

                    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

                    Text(
                        text = annotatedPageText,
                        fontFamily = settings.quranFont.toFontFamily(),
                        fontSize = settings.quranFontSize.sp,
                        lineHeight = (settings.quranFontSize * 1.72f).sp,
                        color = textColor,
                        textAlign = TextAlign.Justify,
                        onTextLayout = { textLayoutResult = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .pointerInput(annotatedPageText) {
                                detectTapGestures { offset ->
                                    textLayoutResult?.let { layout ->
                                        val charIndex = layout.getOffsetForPosition(offset)
                                        val ann = annotatedPageText
                                            .getStringAnnotations(tag = "AYAH", start = charIndex, end = charIndex)
                                            .firstOrNull()
                                        ann?.let { hit ->
                                            val parts = hit.item.split(":")
                                            if (parts.size == 2) {
                                                val s = parts[0].toIntOrNull()
                                                val a = parts[1].toIntOrNull()
                                                val matched = sectionAyahs.firstOrNull { it.surahNumber == s && it.ayahNumber == a }
                                                if (matched != null) onAyahTapped(matched)
                                            }
                                        }
                                    }
                                }
                            }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Page Footer Ornamental Medallion
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "۞ صفحة ${formatArabicNumber(pageNumber)} ۞",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = QuranGold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(80.dp))
    }
}
