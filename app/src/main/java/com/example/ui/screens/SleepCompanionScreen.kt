package com.example.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.reminder.SleepCompanionScheduler
import com.example.ui.components.AudioBottomPlayer
import com.example.ui.components.ReciterSelectionBottomSheet
import com.example.ui.components.SleepTimerSelectionDialog
import com.example.ui.components.formatArabicNumber
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.QuranGold
import com.example.ui.theme.TajawalFontFamily
import com.example.ui.viewmodel.QuranViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepCompanionScreen(
    viewModel: QuranViewModel,
    onBack: () -> Unit,
    onNavigateToReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val audioState by viewModel.audioPlayerState.collectAsState()
    val sleepTimerState by viewModel.sleepTimerState.collectAsState()
    val settings by viewModel.settings.collectAsState()

    var reminderSettings by remember { mutableStateOf(SleepCompanionScheduler.loadSettings(context)) }
    var selectedTimerMins by remember { mutableIntStateOf(-1) } // -1 = end of surah
    var showReciterSheet by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    val reciterSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Authentic Ayahs loaded directly from bundled QuranRepository
    var ayatKursi by remember { mutableStateOf<Ayah?>(null) }
    var baqarah285 by remember { mutableStateOf<Ayah?>(null) }
    var baqarah286 by remember { mutableStateOf<Ayah?>(null) }

    // Interactive bedtime checklists
    var muawidhatCount by remember { mutableIntStateOf(0) }
    var mulkCompleted by remember { mutableStateOf(false) }
    var tasbihSubhan by remember { mutableIntStateOf(0) }
    var tasbihHamd by remember { mutableIntStateOf(0) }
    var tasbihAkbar by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        ayatKursi = viewModel.getSingleAyah(2, 255)
        baqarah285 = viewModel.getSingleAyah(2, 285)
        baqarah286 = viewModel.getSingleAyah(2, 286)
    }

    fun gentleTapVibration() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(22L, 90))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(22L)
            }
        } catch (_: Exception) {}
    }

    val nightPrimary = Color(0xFF0E1B2B)
    val nightSecondary = Color(0xFF172C45)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "رفيق النوم النبوي 🌙",
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "سورة الملك • آية الكرسي • خواتيم البقرة • المعوذات",
                            fontFamily = TajawalFontFamily,
                            fontSize = 11.sp,
                            color = QuranGold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("sleep_companion_back_button")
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
        modifier = modifier.testTag("sleep_companion_screen")
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            // 1. One-Tap Prophetic Night Recitation + Automatic Sleep Timer Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.5.dp, QuranGold.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(nightPrimary, nightSecondary)))
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Bedtime, contentDescription = null, tint = QuranGold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "تشغيل تلاوة النوم بضغطة واحدة",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "يتوقف الصوت تلقائياً حسب مؤقت النوم لراحة نومك",
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 11.sp,
                                        color = QuranGold
                                    )
                                }
                            }

                            // Choose sleep timer preset
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    -1 to "نهاية السورة",
                                    15 to "١٥ دقيقة",
                                    30 to "٣٠ دقيقة",
                                    45 to "٤٥ دقيقة"
                                ).forEach { (mins, label) ->
                                    val isSel = selectedTimerMins == mins
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) QuranGold else Color.White.copy(alpha = 0.1f),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { selectedTimerMins = mins }
                                    ) {
                                        Text(
                                            text = label,
                                            fontFamily = TajawalFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = if (isSel) Color.Black else Color.White,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.startSleepRecitation(67, 1, selectedTimerMins) },
                                    colors = ButtonDefaults.buttonColors(containerColor = QuranGold, contentColor = Color.Black),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("play_sleep_mulk_btn")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("سورة الملك 🌙", fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }

                                Button(
                                    onClick = { viewModel.startSleepRecitation(32, 1, selectedTimerMins) },
                                    colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("سورة السجدة ✨", fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Nightly Bedtime Reminder Configuration
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = QuranGold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "منبه قبل النوم اليومي",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "الساعة ${formatArabicNumber(if (reminderSettings.hour > 12) reminderSettings.hour - 12 else reminderSettings.hour)}:${String.format("%02d", reminderSettings.minute)} مساءً",
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = reminderSettings.isReminderEnabled,
                                onCheckedChange = { enabled ->
                                    val updated = reminderSettings.copy(isReminderEnabled = enabled)
                                    reminderSettings = updated
                                    SleepCompanionScheduler.saveAndSchedule(context, updated)
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = IslamicGreen)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple(21, 30, "٩:٣٠ م"),
                                Triple(22, 0, "١٠:٠٠ م"),
                                Triple(22, 30, "١٠:٣٠ م"),
                                Triple(23, 30, "١١:٣٠ م")
                            ).forEach { (h, m, label) ->
                                val isSel = reminderSettings.hour == h && reminderSettings.minute == m
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) IslamicGreen else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            val updated = reminderSettings.copy(hour = h, minute = m, isReminderEnabled = true)
                                            reminderSettings = updated
                                            SleepCompanionScheduler.saveAndSchedule(context, updated)
                                        }
                                ) {
                                    Text(
                                        text = label,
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

                        OutlinedButton(
                            onClick = { SleepCompanionScheduler.showNotification(context) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("تجربة إشعار رفيق النوم الآن 🔔", fontFamily = TajawalFontFamily, fontSize = 12.sp)
                        }
                    }
                }
            }

            // 3. Ayat Al-Kursi
            item {
                SleepVerseCard(
                    title = "١. آية الكرسي (البقرة: ٢٥٥)",
                    virtue = "«إذا أويت إلى فراشك فاقرأ آية الكرسي، لن يزال عليك من الله حافظ ولا يقربك شيطان حتى تصبح»",
                    verseText = ayatKursi?.textWithTashkeel ?: "",
                    onPlayClick = { viewModel.startSleepRecitation(2, 255, selectedTimerMins) },
                    onOpenSurahClick = { onNavigateToReader(2, 255) }
                )
            }

            // 4. Khawatim Al-Baqarah (285-286)
            item {
                val combinedKhawatim = listOfNotNull(
                    baqarah285?.let { "${it.textWithTashkeel} ﴿٢٨٥﴾" },
                    baqarah286?.let { "${it.textWithTashkeel} ﴿٢٨٦﴾" }
                ).joinToString(" ")

                SleepVerseCard(
                    title = "٢. خواتيم سورة البقرة (الآيتان ٢٨٥ - ٢٨٦)",
                    virtue = "«الآيتان من آخر سورة البقرة من قرأ بهما في ليلة كفتاه» — رواه البخاري ومسلم",
                    verseText = combinedKhawatim,
                    onPlayClick = { viewModel.startSleepRecitation(2, 285, selectedTimerMins) },
                    onOpenSurahClick = { onNavigateToReader(2, 285) }
                )
            }

            // 5. Al-Mu'awwidhat 3x Counter
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (muawidhatCount >= 3) IslamicGreen else QuranGold.copy(alpha = 0.5f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "٣. الإخلاص والمعوذتين (٣ مرات)",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = QuranGold
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (muawidhatCount >= 3) IslamicGreen else QuranGold.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${formatArabicNumber(muawidhatCount)} / ٣",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (muawidhatCount >= 3) Color.White else QuranGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = "اجمع كفيك وانفث فيهما واقرأ: قل هو الله أحد، وقل أعوذ برب الفلق، وقل أعوذ برب الناس، وامسح بهما ما استطعت من جسدك (٣ مرات).",
                            fontFamily = TajawalFontFamily,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Button(
                            onClick = {
                                if (muawidhatCount < 3) {
                                    muawidhatCount++
                                    gentleTapVibration()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (muawidhatCount >= 3) IslamicGreen else MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (muawidhatCount >= 3) "✅ تمت قراءة المعوذات ٣ مرات" else "اضغط بعد كل مرة (${formatArabicNumber(muawidhatCount)} / ٣)",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 6. Surah Al-Mulk Reading & Completion Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (mulkCompleted) IslamicGreen else QuranGold.copy(alpha = 0.5f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "٤. سورة الملك (تبارك - ٣٠ آية)",
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = QuranGold
                        )
                        Text(
                            text = "«هي المانعة، هي المنجية، تنجيه من عذاب القبر»",
                            fontFamily = TajawalFontFamily,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onNavigateToReader(67, 1) },
                                colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("قراءة السورة", fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    mulkCompleted = !mulkCompleted
                                    gentleTapVibration()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (mulkCompleted) IslamicGreen else Color.Gray)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (mulkCompleted) "تمت الليلة ✔" else "تحديد كمقروءة", fontFamily = TajawalFontFamily)
                            }
                        }
                    }
                }
            }

            // 7. Fatimi Bedtime Tasbih (33 / 33 / 34)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "٥. التسبيح الفاطمي عند المنام (خيرٌ من خادم)",
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = QuranGold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BedtimeTasbihPill(
                                label = "سبحان الله",
                                count = tasbihSubhan,
                                target = 33,
                                onTap = {
                                    if (tasbihSubhan < 33) {
                                        tasbihSubhan++
                                        gentleTapVibration()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            BedtimeTasbihPill(
                                label = "الحمد لله",
                                count = tasbihHamd,
                                target = 33,
                                onTap = {
                                    if (tasbihHamd < 33) {
                                        tasbihHamd++
                                        gentleTapVibration()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            BedtimeTasbihPill(
                                label = "الله أكبر",
                                count = tasbihAkbar,
                                target = 34,
                                onTap = {
                                    if (tasbihAkbar < 34) {
                                        tasbihAkbar++
                                        gentleTapVibration()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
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
private fun SleepVerseCard(
    title: String,
    virtue: String,
    verseText: String,
    onPlayClick: () -> Unit,
    onOpenSurahClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, QuranGold.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = title,
                fontFamily = TajawalFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = QuranGold
            )
            Text(
                text = virtue,
                fontFamily = TajawalFontFamily,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary
            )
            if (verseText.isNotEmpty()) {
                Text(
                    text = verseText,
                    fontFamily = AmiriFontFamily,
                    fontSize = 19.sp,
                    lineHeight = 32.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPlayClick,
                    colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("استماع للآيات", fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onOpenSurahClick,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("فتح في المصحف", fontFamily = TajawalFontFamily, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun BedtimeTasbihPill(
    label: String,
    count: Int,
    target: Int,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDone = count >= target
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isDone) IslamicGreen else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isDone) IslamicGreen else QuranGold.copy(alpha = 0.5f)),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onTap)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontFamily = TajawalFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = if (isDone) Color.White else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${formatArabicNumber(count)} / ${formatArabicNumber(target)}",
                fontFamily = TajawalFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = if (isDone) QuranGold else IslamicGreen
            )
        }
    }
}
