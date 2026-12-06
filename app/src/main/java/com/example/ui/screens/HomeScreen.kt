package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.filled.Info
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.components.MuslimMunaUpcomingPrayerBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.ui.components.AudioBottomPlayer
import com.example.ui.components.ContentProtectionWarningDialog
import com.example.ui.components.DailyWirdCard
import com.example.ui.components.DailyWirdReminderSheet
import com.example.ui.components.CommunityInviteCard
import com.example.ui.components.PeriodicDhikrReminderSheet
import com.example.ui.components.AllSajdahsCatalogDialog
import com.example.ui.components.formatArabicNumber
import androidx.compose.material.icons.filled.Share
import com.example.ui.components.PrayerCountdownCard
import com.example.ui.components.ReciterSelectionBottomSheet
import com.example.ui.components.RoyalJeweledEmblem
import com.example.ui.components.SleepTimerSelectionDialog
import com.example.ui.components.DailyTadabburCard
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ReadingProgressEntity
import com.example.data.model.JuzInfo
import com.example.data.model.PeriodicDhikrReminder
import com.example.data.repository.QuranStaticData
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.QuranGold
import com.example.ui.theme.TajawalFontFamily
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.viewmodel.QuranViewModel
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: QuranViewModel,
    onNavigateToSurahIndex: () -> Unit = {},
    onNavigateToReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToBookmarks: () -> Unit,
    onNavigateToDuaaKhatm: () -> Unit,
    onNavigateToPrayerTimes: () -> Unit,
    onNavigateToQibla: () -> Unit = {},
    onNavigateToAdhkar: () -> Unit = {},
    onNavigateToTasbih: () -> Unit = {},
    onNavigateToMustajabDuaa: () -> Unit = {},
    onNavigateToNamesOfAllah: () -> Unit = {},
    onNavigateToShaarawyTafsir: () -> Unit = {},
    onNavigateToMorningEveningWird: (isEvening: Boolean) -> Unit = {},
    onNavigateToReverentRecitations: () -> Unit = {},
    onNavigateToFridaySermon: () -> Unit = {},
    onNavigateToCustomAdhans: () -> Unit = {},
    onNavigateToHijriCalendar: () -> Unit = {},
    onNavigateToIslamicHeritage: () -> Unit = {},
    onNavigateToQuranVirtues: () -> Unit = {},
    onNavigateToGreetingCards: () -> Unit = {},
    onNavigateToKhatmahTracker: () -> Unit = {},
    onNavigateToWaqfDedication: () -> Unit = {},
    onNavigateToMushafPages: (page: Int) -> Unit = {},
    onNavigateToSunnahRawatib: () -> Unit = {},
    onNavigateToSleepCompanion: () -> Unit = {},
    onNavigateToHifz: () -> Unit = {},
    onNavigateToZakat: () -> Unit = {},
    onOpenOccasionsSettings: () -> Unit = {},
    onOpenDonationSheet: () -> Unit = {},
    onCheckUpdates: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showProtectionDialog by remember { mutableStateOf(false) }
    val lastRead by viewModel.lastRead.collectAsState()
    val allReadingProgress by viewModel.allReadingProgress.collectAsState()
    val khatmahState by viewModel.khatmahState.collectAsState()
    var showSajdahCatalogDialog by remember { mutableStateOf(false) }
    val settings by viewModel.settings.collectAsState()
    val wirdReminder by viewModel.dailyWirdReminder.collectAsState()
    val periodicDhikrReminder by viewModel.periodicDhikrReminder.collectAsState()
    var showReciterSheet by remember { mutableStateOf(false) }
    val reciterSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showWirdSheet by remember { mutableStateOf(false) }
    val wirdSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showPeriodicDhikrSheet by remember { mutableStateOf(false) }
    val periodicDhikrSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showSleepTimerDialog by remember { mutableStateOf(false) }

    val homeNotificationLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val lr = viewModel.lastRead.value
            com.example.prayer.LockScreenPrayerManager.update(
                context = context,
                schedule = viewModel.prayerSchedule.value,
                lastReadSurah = lr?.surahNumber ?: 1,
                lastReadAyah = lr?.ayahNumber ?: 1,
                lastReadSurahName = lr?.surahName ?: "الفاتحة",
                forceUpdate = true
            )
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) {
                val permPrefs = context.getSharedPreferences("perm_prefs", Context.MODE_PRIVATE)
                if (!permPrefs.getBoolean("asked_post_notifications_v1", false)) {
                    permPrefs.edit().putBoolean("asked_post_notifications_v1", true).apply()
                    homeNotificationLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RoyalJeweledEmblem(
                            size = 42.dp,
                            showHalo = false,
                            enablePulse = true
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "الفرقان بلس | Al-Furqan Plus",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "القرآن الكريم • مواقيت وأذان • أدعية وأذكار",
                                fontFamily = TajawalFontFamily,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                },
                actions = {
                    val isNight = settings.theme.isDark

                    IconButton(
                        onClick = { showWirdSheet = true },
                        modifier = Modifier.testTag("home_wird_reminder_button")
                    ) {
                        Icon(
                            imageVector = if (wirdReminder.isEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                            contentDescription = if (wirdReminder.isEnabled) "منبه الورد القرآني (مفعّل)" else "ضبط منبه الورد اليومي",
                            tint = if (wirdReminder.isEnabled) QuranGold else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = { viewModel.toggleQuickNightMode() },
                        modifier = Modifier.testTag("home_quick_night_mode_button")
                    ) {
                        Icon(
                            imageVector = if (isNight) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (isNight) "تبديل إلى الوضع النهاري" else "الوضع الليلي السريع لتقليل إجهاد العين",
                            tint = if (isNight) QuranGold else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = onNavigateToBookmarks,
                        modifier = Modifier.testTag("bookmarks_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = "قائمة الحفظ ومواضع القراءة",
                            tint = QuranGold
                        )
                    }

                    IconButton(
                        onClick = onNavigateToSearch,
                        modifier = Modifier.testTag("search_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "البحث في القرآن والتفسير",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = onNavigateToPrayerTimes,
                        modifier = Modifier.testTag("home_prayer_times_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mosque,
                            contentDescription = "مواقيت الصلاة والأذان",
                            tint = QuranGold
                        )
                    }

                    IconButton(
                        onClick = { viewModel.communityRepo.shareGeneral(context) },
                        modifier = Modifier.testTag("home_share_app_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "دعوة الأصدقاء ومشاركة الخير",
                            tint = QuranGold
                        )
                    }

                    IconButton(
                        onClick = onOpenDonationSheet,
                        modifier = Modifier.testTag("home_donation_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.VolunteerActivism,
                            contentDescription = "المساهمة في الصدقة الجارية",
                            tint = Color(0xFF22C55E)
                        )
                    }

                    IconButton(
                        onClick = onCheckUpdates,
                        modifier = Modifier.testTag("home_check_updates_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = "التحقق من التحديثات",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = onOpenAbout,
                        modifier = Modifier.testTag("about_app_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "حول البرنامج والمطور (م. محمد الزهري)",
                            tint = QuranGold
                        )
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("settings_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "إعدادات القراءة",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            val audioState by viewModel.audioPlayerState.collectAsState()
            val sleepTimerState by viewModel.sleepTimerState.collectAsState()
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
        modifier = modifier.testTag("home_screen")
    ) { paddingValues ->
        val presetWpId = remember {
            context.getSharedPreferences("islamic_wallpaper_prefs", Context.MODE_PRIVATE)
                .getString("preset_wallpaper_id", null)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            val bgRes = when (presetWpId) {
                "wp_kaaba_gold" -> R.drawable.islamic_wallpaper_kaaba
                "wp_madina_glow" -> R.drawable.islamic_wallpaper_madina
                "wp_museum_relics" -> R.drawable.islamic_museum_banner
                else -> null
            }
            if (bgRes != null) {
                Image(
                    painter = painterResource(id = bgRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.06f)
                )
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize()
            ) {
            // #1 STANDALONE HERO ICON: SPARKLING LUXURY HOLY QURAN BOOK -> FULL SURAH & JUZ INDEX
            item(key = "sparkling_quran_book_hero") {
                SparklingQuranBookHeroCard(
                    lastRead = lastRead,
                    onClick = onNavigateToSurahIndex
                )
            }

            // 0. INTRODUCTORY CARD: DEDICATION & PRAYER FOR LIVING AND DECEASED MUSLIMS & RECITING AL-FATIHAH
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("muslims_prayer_intro_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        // Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(QuranGold.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "۞",
                                        fontSize = 16.sp,
                                        color = QuranGold
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "إهداء ودعاء لأموات وأحياء المسلمين",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = QuranGold.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "صدقة جارية",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = QuranGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Heartfelt Duaa Text
                        Text(
                            text = "«اللَّهُمَّ اغْفِرْ لِأَحْيَائِنَا وَأَمْوَاتِنَا، وَشَاهِدِنَا وَغَائِبِنَا، وَصَغِيرِنَا وَكَبِيرِنَا، وَذَكَرِنَا وَأُنْثَانَا. اللَّهُمَّ اغْفِرْ لِجَمِيعِ مَوْتَى الْمُسْلِمِينَ الَّذِينَ شَهِدُوا لَكَ بِالْوَحْدَانِيَّةِ وَلِنَبِيِّكَ بِالرِّسَالَةِ وَمَاتُوا عَلَى ذَلِكَ، اللَّهُمَّ ارْحَمْهُمْ وَعَافِهِمْ وَاعْفُ عَنْهُمْ، وَاجْعَلْ قُبُورَهُمْ رَوْضَةً مِنْ رِيَاضِ الْجَنَّةِ، وَارْحَمْنَا إِذَا صِرْنَا إِلَى مَا صَارُوا إِلَيْهِ»",
                            fontFamily = AmiriFontFamily,
                            fontSize = 16.sp,
                            lineHeight = 25.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Right,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Action Buttons: Read Al-Fatihah & Duaa Khatm Al-Quran
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // 1. Recite Al-Fatihah
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onNavigateToReader(1, 1) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoStories,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "قراءة الفاتحة لأرواحهم",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color.White
                                    )
                                }
                            }

                            // 2. Duaa Khatm Al-Quran
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = CardDefaults.outlinedCardBorder(),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(onClick = onNavigateToDuaaKhatm)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "🤲 دعاء ختم القرآن",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 0.45. MUSLIM MUNA UPCOMING PRAYER TICKER / REMINDER TAB
            item(key = "upcoming_prayer_bar") {
                val prayerSchedule by viewModel.prayerSchedule.collectAsState()
                val muezzin by viewModel.selectedMuezzin.collectAsState()
                MuslimMunaUpcomingPrayerBar(
                    schedule = prayerSchedule,
                    muezzinName = muezzin.nameArabic,
                    onOpenLiveAdhan = { prayerType ->
                        viewModel.openAdhanOverlay(prayerType)
                    },
                    onToggleAlertMode = { prayerType ->
                        viewModel.togglePrayerAlert(prayerType)
                    },
                    onClickBar = onNavigateToPrayerTimes,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // 0.5. LIVE PRAYER COUNTDOWN & ADHAN CARD
            item(key = "prayer_countdown_card") {
                val prayerSchedule by viewModel.prayerSchedule.collectAsState()
                PrayerCountdownCard(
                    schedule = prayerSchedule,
                    onClick = onNavigateToPrayerTimes
                )
            }

            // 0.52. DAILY TADABBUR CARD
            item {
                DailyTadabburCard(
                    viewModel = viewModel,
                    onOpenInReader = onNavigateToReader
                )
            }

            // 0.55. COMMUNITY LIVE COUNTER & INVITE FRIENDS ROYAL CARD
            item {
                val communityStats by viewModel.communityStats.collectAsState()
                CommunityInviteCard(
                    stats = communityStats,
                    communityRepo = viewModel.communityRepo
                )
            }

            // 0.6. ISLAMIC SERVICES & WORSHIP QUICK GRID
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("islamic_services_grid_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = CardDefaults.outlinedCardBorder(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "بوابة العبادات والأدعية المباركة",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "خدمات إسلامية متكاملة",
                                fontFamily = TajawalFontFamily,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Row 1
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IslamicQuickServiceTile(
                                iconText = "🕋",
                                title = "بوصلة القبلة",
                                subtitle = "مستشعرات الهاتف",
                                onClick = onNavigateToQibla,
                                modifier = Modifier.weight(1f),
                                testTag = "home_qibla_tile"
                            )
                            IslamicQuickServiceTile(
                                iconText = "📿",
                                title = "السبحة",
                                subtitle = "عداد مفتوح وحر",
                                onClick = onNavigateToTasbih,
                                modifier = Modifier.weight(1f),
                                testTag = "home_tasbih_tile"
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Row 2
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IslamicQuickServiceTile(
                                iconText = "☀️",
                                title = "الأذكار",
                                subtitle = "الصباح والمساء",
                                onClick = onNavigateToAdhkar,
                                modifier = Modifier.weight(1f),
                                testTag = "home_adhkar_tile"
                            )
                            IslamicQuickServiceTile(
                                iconText = "🤲",
                                title = "أدعية مستجابة",
                                subtitle = "الكنز والشعراوي",
                                onClick = onNavigateToMustajabDuaa,
                                modifier = Modifier.weight(1f),
                                testTag = "home_mustajab_duaa_tile"
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Row 3: أسماء الله الحسنى + خواطر وتفسير الشيخ الشعراوي
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IslamicQuickServiceTile(
                                iconText = "✨",
                                title = "أسماء الله الحسنى",
                                subtitle = "الشرح والفوائد ٩٩",
                                onClick = onNavigateToNamesOfAllah,
                                modifier = Modifier.weight(1f),
                                testTag = "home_names_of_allah_tile"
                            )
                            IslamicQuickServiceTile(
                                iconText = "🎙️",
                                title = "تفسير الشعراوي",
                                subtitle = "خواطر إمام الدعاة",
                                onClick = onNavigateToShaarawyTafsir,
                                modifier = Modifier.weight(1f),
                                testTag = "home_shaarawy_tile"
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Row 4: أوراد ١٠ص و ٥م (بصوت إسلام صبحي) + تلاوات خاشعة نادرة
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IslamicQuickServiceTile(
                                iconText = "☀️",
                                title = "أوراد ١٠ص و ٥م",
                                subtitle = "إسلام صبحي والكرسي",
                                onClick = {
                                    val nowHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                                    val isEve = nowHour >= 14 // After 2 PM open Evening Wird
                                    onNavigateToMorningEveningWird(isEve)
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "home_wird_companion_tile"
                            )
                            IslamicQuickServiceTile(
                                iconText = "🎧",
                                title = "تلاوات نادرة وخاشعة",
                                subtitle = "بث كبار القراء",
                                onClick = onNavigateToReverentRecitations,
                                modifier = Modifier.weight(1f),
                                testTag = "home_reverent_recitations_tile"
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Row 5: تسجيل خطبة الجمعة + رفع وإدارة الأذان المتعدد
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IslamicQuickServiceTile(
                                iconText = "🕌",
                                title = "تسجيل خطبة الجمعة",
                                subtitle = "حفظ بالهاتف أو الذاكرة",
                                onClick = onNavigateToFridaySermon,
                                modifier = Modifier.weight(1f),
                                testTag = "home_friday_sermon_tile"
                            )
                            IslamicQuickServiceTile(
                                iconText = "📢",
                                title = "ملفات الأذان المخصصة",
                                subtitle = "رفع وتخصيص لكل صلاة",
                                onClick = onNavigateToCustomAdhans,
                                modifier = Modifier.weight(1f),
                                testTag = "home_custom_adhans_tile"
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Row 6: التقويم الهجري والمناسبات + الصدقة الجارية والدعم
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IslamicQuickServiceTile(
                                iconText = "📅",
                                title = "التقويم الهجري",
                                subtitle = "الأيام البيض وسنن الصيام",
                                onClick = onNavigateToHijriCalendar,
                                modifier = Modifier.weight(1f),
                                testTag = "home_hijri_calendar_tile"
                            )
                            IslamicQuickServiceTile(
                                iconText = "💚",
                                title = "الصدقة الجارية",
                                subtitle = "دعم التطبيق والنشر",
                                onClick = onOpenDonationSheet,
                                modifier = Modifier.weight(1f),
                                testTag = "home_donation_tile"
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Row 7: موسوعة فضائل وأسرار سور القرآن الـ 114 والآيات المنجية
                        IslamicQuickServiceTile(
                            iconText = "💎",
                            title = "فضائل وأسرار سور القرآن الكريم (١١٤ سورة)",
                            subtitle = "الآيات المنجية • أسرار الواقعة والكهف • أقوال السلف والحديث",
                            onClick = onNavigateToQuranVirtues,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "home_quran_virtues_tile"
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Row 8: المتحف والتراث الإسلامي الشامل
                        IslamicQuickServiceTile(
                            iconText = "🏛️",
                            title = "المتحف والتراث الإسلامي الشامل",
                            subtitle = "الآثار النبوية الشريفة • فرسان الصحابة • محراب الخلفيات",
                            onClick = onNavigateToIslamicHeritage,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "home_islamic_heritage_tile"
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Row 9: محراب التهاني وتكبيرات العيد المباركة
                        IslamicQuickServiceTile(
                            iconText = "👑",
                            title = "محراب التهاني وتكبيرات العيد المباركة",
                            subtitle = "تكبيرات الحرم ومصر كاملة • بطاقات مذهبة ثلاثية الأبعاد • إهداء ومشاركة",
                            onClick = onNavigateToGreetingCards,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "home_greeting_cards_tile"
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Row 10: تنبيهات سنن الصيام والمواسم المباركة
                        IslamicQuickServiceTile(
                            iconText = "🌙",
                            title = "تنبيهات سنن الصيام والمواسم المباركة",
                            subtitle = "صيام الاثنين والخميس • الأيام البيض • رمضان وعرفة • تحكم كامل ومشاركة",
                            onClick = onOpenOccasionsSettings,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "home_occasions_settings_tile"
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Row 11: سجل الختمات وسجدات التلاوة
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IslamicQuickServiceTile(
                                iconText = "🏆",
                                title = "سجل الختمات المباركة",
                                subtitle = "كم ختمة ختمت • الـ ٣٠ جزءاً",
                                onClick = onNavigateToKhatmahTracker,
                                modifier = Modifier.weight(1f),
                                testTag = "home_khatmat_service_tile"
                            )
                            IslamicQuickServiceTile(
                                iconText = "۩",
                                title = "سجدات التلاوة الـ ١٥",
                                subtitle = "المواضع والدعاء المأثور",
                                onClick = { showSajdahCatalogDialog = true },
                                modifier = Modifier.weight(1f),
                                testTag = "home_sajdahs_service_tile"
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Row 12: وقف الوالدين وإهداء الختمات المباركة
                        IslamicQuickServiceTile(
                            iconText = "🤲",
                            title = "وقف الوالدين وإهداء الختمات",
                            subtitle = "إهداء ثواب التلاوة والختمة للأموات والأحياء • شهادة إهداء ملكية",
                            onClick = onNavigateToWaqfDedication,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "home_waqf_dedication_tile"
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Row 13: المصحف صفحة بصفحة (604) + السنن الرواتب ومنبه الأذكار
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IslamicQuickServiceTile(
                                iconText = "📖",
                                title = "المصحف صفحة بصفحة",
                                subtitle = "٦٠٤ صفحة عثمانية • تظليل الآية",
                                onClick = {
                                    val lastSurahPage = lastRead?.let { QuranStaticData.getSurah(it.surahNumber)?.startPage } ?: 1
                                    onNavigateToMushafPages(lastSurahPage)
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "home_mushaf_pages_tile"
                            )
                            IslamicQuickServiceTile(
                                iconText = "🕌",
                                title = "السنن الرواتب والمنبه",
                                subtitle = "١٢ ركعة • أذكار بعد الصلاة",
                                onClick = onNavigateToSunnahRawatib,
                                modifier = Modifier.weight(1f),
                                testTag = "home_sunnah_rawatib_tile"
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Row 14: رفيق النوم النبوي (الملك + الكرسي + خواتيم البقرة)
                        IslamicQuickServiceTile(
                            iconText = "🌙",
                            title = "رفيق النوم النبوي (سورة الملك وآية الكرسي)",
                            subtitle = "تشغيل بضغطة واحدة مع مؤقت النوم • خواتيم البقرة والمعوذات",
                            onClick = onNavigateToSleepCompanion,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "home_sleep_companion_tile"
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Row 15: وضع الحفظ والمراجعة الذكي + حاسبة الزكاة والصدقات
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IslamicQuickServiceTile(
                                iconText = "🧠",
                                title = "وضع الحفظ الذكي",
                                subtitle = "تكرار النطاق وإخفاء الآيات",
                                onClick = onNavigateToHifz,
                                modifier = Modifier.weight(1f),
                                testTag = "home_hifz_tile"
                            )
                            IslamicQuickServiceTile(
                                iconText = "💰",
                                title = "حاسبة الزكاة",
                                subtitle = "المال والذهب والنصاب",
                                onClick = onNavigateToZakat,
                                modifier = Modifier.weight(1f),
                                testTag = "home_zakat_tile"
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // الدرع الأمني لحماية النص القرآني والأذكار ضد التعديل أو الحذف
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = IslamicGreen.copy(alpha = 0.08f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, IslamicGreen.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showProtectionDialog = true }
                                .testTag("home_integrity_shield_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = IslamicGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "🔒 نظام حماية النص الشريف مفعّل: المصحف والأذكار محمية برمجياً ضد التعديل أو الحذف",
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 11.sp,
                                        color = IslamicGreen
                                    )
                                }
                                Text(
                                    text = "تفاصيل الحماية ℹ",
                                    fontFamily = TajawalFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IslamicGreen
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Periodic Dhikr Reminder Dedicated Row
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (periodicDhikrReminder.isEnabled) IslamicGreen.copy(alpha = 0.12f) else QuranGold.copy(alpha = 0.12f),
                            border = CardDefaults.outlinedCardBorder().copy(
                                brush = androidx.compose.ui.graphics.SolidColor(if (periodicDhikrReminder.isEnabled) IslamicGreen else QuranGold.copy(alpha = 0.4f))
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showPeriodicDhikrSheet = true }
                                .testTag("home_periodic_dhikr_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Text(text = "📿", fontSize = 22.sp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "منبه الأذكار والصلاة على النبي ﷺ",
                                                fontFamily = TajawalFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (periodicDhikrReminder.isEnabled) IslamicGreen else MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Text(
                                                    text = if (periodicDhikrReminder.isEnabled) "مفعّل" else "ضبط ⚙",
                                                    fontFamily = TajawalFontFamily,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (periodicDhikrReminder.isEnabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (periodicDhikrReminder.isEnabled)
                                                "يتكرر: ${periodicDhikrReminder.formatIntervalArabic()} • «${periodicDhikrReminder.selectedDhikrText.take(24)}...»"
                                            else
                                                "تنبيه دوري تلقائي كل 5 دقائق أو مدة مخصصة بالذكر الذي تحبه",
                                            fontFamily = TajawalFontFamily,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = if (periodicDhikrReminder.isEnabled) IslamicGreen else QuranGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 1. LAST READ BANNER / HERO
            item {
                lastRead?.let { progress ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .testTag("continue_reading_card")
                            .clickable {
                                onNavigateToReader(progress.surahNumber, progress.ayahNumber)
                            },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(IslamicGreen, Color(0xFF0A442A))
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.AutoStories,
                                            contentDescription = null,
                                            tint = QuranGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "واصل القراءة",
                                            fontFamily = TajawalFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = QuranGold
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(Color.White.copy(alpha = 0.2f))
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "متابعة الآن ➔",
                                            fontFamily = TajawalFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "سورة ${progress.surahName} : آية ${progress.ayahNumber}",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = Color.White
                                )

                                if (progress.ayahTextPreview.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "﴿ ${progress.ayahTextPreview.take(65)}... ﴾",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 15.sp,
                                        color = Color.White.copy(alpha = 0.9f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1.2. TWIN HERO CARDS: SAVED STOPS (قائمة الحفظ ومواضع القراءة) & KHATMAH TRACKER (سجل الختمات)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Twin Card 1: مواضع القراءة وقائمة الحفظ
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onNavigateToBookmarks)
                            .testTag("home_saved_stops_twin_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = CardDefaults.outlinedCardBorder()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(text = "📌", fontSize = 20.sp)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = QuranGold.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "${allReadingProgress.size} سورة",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = QuranGold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "مواضع الوقوف والحفظ",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "استئناف السور التي قرأت بها فوراً",
                                fontFamily = TajawalFontFamily,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    // Twin Card 2: سجل وإحصائيات الختمات
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onNavigateToKhatmahTracker)
                            .testTag("home_khatmah_tracker_twin_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, QuranGold.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(text = "🏆", fontSize = 20.sp)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = IslamicGreen.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "${(khatmahState.progressPercent * 100).toInt()}%",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = IslamicGreen,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "سجل الختمات القرآنية",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${formatArabicNumber(khatmahState.completedKhatmatCount)} ختمات • الـ ٣٠ جزءاً",
                                fontFamily = TajawalFontFamily,
                                fontSize = 10.sp,
                                color = QuranGold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 1.5. DAILY WIRD REMINDER HERO CARD
            item {
                DailyWirdCard(
                    reminder = wirdReminder,
                    onToggle = { viewModel.toggleDailyWirdReminder() },
                    onConfigureClick = { showWirdSheet = true },
                    onTestNotificationClick = { viewModel.testDailyWirdNotification() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            item {
                Spacer(modifier = Modifier.height(40.dp))
            }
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

        if (showWirdSheet) {
            DailyWirdReminderSheet(
                reminder = wirdReminder,
                sheetState = wirdSheetState,
                onDismissRequest = { showWirdSheet = false },
                onSaveReminder = { updatedReminder ->
                    viewModel.updateDailyWirdReminder(updatedReminder)
                    showWirdSheet = false
                },
                onTestNotification = {
                    viewModel.testDailyWirdNotification()
                }
            )
        }

        if (showPeriodicDhikrSheet) {
            PeriodicDhikrReminderSheet(
                reminder = periodicDhikrReminder,
                sheetState = periodicDhikrSheetState,
                onDismissRequest = { showPeriodicDhikrSheet = false },
                onSaveReminder = { updatedReminder ->
                    viewModel.updatePeriodicDhikrReminder(updatedReminder)
                    showPeriodicDhikrSheet = false
                },
                onTestNotification = {
                    viewModel.testPeriodicDhikrNotification()
                }
            )
        }

        if (showProtectionDialog) {
            ContentProtectionWarningDialog(
                onDismissRequest = { showProtectionDialog = false },
                targetItemName = "القرآن الكريم والأذكار النبوية"
            )
        }

        if (showSajdahCatalogDialog) {
            AllSajdahsCatalogDialog(
                onDismiss = { showSajdahCatalogDialog = false },
                onNavigateToAyah = { surahNum, ayahNum ->
                    onNavigateToReader(surahNum, ayahNum)
                }
            )
        }

        if (showSleepTimerDialog) {
            val currentSleepTimerState by viewModel.sleepTimerState.collectAsState()
            SleepTimerSelectionDialog(
                sleepTimerState = currentSleepTimerState,
                onSelectMinutes = { mins -> viewModel.startSleepTimer(mins) },
                onSelectEndOfSurah = { viewModel.setSleepTimerEndOfSurah() },
                onCancelTimer = { viewModel.cancelSleepTimer() },
                onDismiss = { showSleepTimerDialog = false }
            )
        }
    }
}

@Composable
fun JuzItemCard(
    juz: JuzInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${juz.juzNumber}",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = juz.nameArabic,
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "يبدأ من سورة ${juz.startSurahName} (آية ${juz.startAyahNumber})",
                        fontFamily = TajawalFontFamily,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "قراءة ➔",
                fontFamily = TajawalFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun IslamicQuickServiceTile(
    iconText: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = iconText,
                fontSize = 24.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                fontFamily = TajawalFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                fontFamily = TajawalFontFamily,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun SparklingQuranBookHeroCard(
    lastRead: ReadingProgressEntity?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "quran_hero_sparkle")
    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_sweep"
    )
    val twinkleA by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twinkle_a"
    )
    val twinkleB by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1650, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twinkle_b"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.26f,
        targetValue = 0.56f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_pulse"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("home_quran_book_hero_card")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.6.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFB6892B),
                    Color(0xFFFFE599),
                    QuranGold,
                    Color(0xFFFFF4CC)
                )
            )
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0A5C3D),
                            Color(0xFF07422B),
                            Color(0xFF04291B)
                        )
                    )
                )
        ) {
            // Animated diagonal golden shimmer sheen across the card
            Canvas(modifier = Modifier.matchParentSize()) {
                val sweepX = (size.width + 240f) * shimmerPhase - 120f
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFFFFE7A3).copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        start = Offset(sweepX - 90f, 0f),
                        end = Offset(sweepX + 90f, size.height)
                    ),
                    start = Offset(sweepX, -40f),
                    end = Offset(sweepX - 140f, size.height + 40f),
                    strokeWidth = 110f
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Custom Ornate Sparkling Open Golden Mushaf Illustration
                SparklingGoldenMushafEmblem(
                    twinkleA = twinkleA,
                    twinkleB = twinkleB,
                    glowPulse = glowPulse,
                    modifier = Modifier.size(92.dp)
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = QuranGold.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color(0xFFFFE49E).copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "✨ المصحف الشريف المتلألئ",
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color(0xFFFFE7A3),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "سور القرآن الكريم",
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        color = Color.White
                    )

                    Text(
                        text = "﴿ وَنُنَزِّلُ مِنَ الْقُرْآنِ مَا هُوَ شِفَاءٌ وَرَحْمَةٌ ﴾",
                        fontFamily = AmiriFontFamily,
                        fontSize = 13.sp,
                        color = Color(0xFFFFE08A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = lastRead?.let {
                            "١١٤ سورة • ٣٠ جزءاً • آخر موضع: ${it.surahName} (${formatArabicNumber(it.ayahNumber)})"
                        } ?: "تصفّح الـ ١١٤ سورة كاملة والأجزاء الـ ٣٠ ببحث فوري",
                        fontFamily = TajawalFontFamily,
                        fontSize = 11.sp,
                        color = Color(0xFFD9F3E6),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFD4AF37),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "فتح فهرس السور والأجزاء 📖",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFF062C1D)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color(0xFF062C1D),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SparklingGoldenMushafEmblem(
    twinkleA: Float,
    twinkleB: Float,
    glowPulse: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.52f

        // Warm Golden Radial Aura behind the Holy Quran
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFE38E).copy(alpha = glowPulse),
                    Color(0xFFD4AF37).copy(alpha = glowPulse * 0.38f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = w * 0.52f
            ),
            radius = w * 0.52f,
            center = Offset(cx, cy)
        )

        // Subtle Islamic Octagram Ring behind the Book
        val frameR = w * 0.43f
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFF2B2), Color(0xFFD4AF37), Color(0xFF9E700A))
            ),
            radius = frameR,
            center = Offset(cx, cy),
            style = Stroke(width = 2.6f)
        )
        drawRect(
            color = Color(0xFFFFE394).copy(alpha = 0.28f),
            topLeft = Offset(cx - frameR * 0.65f, cy - frameR * 0.65f),
            size = androidx.compose.ui.geometry.Size(frameR * 1.3f, frameR * 1.3f),
            style = Stroke(width = 1.6f)
        )

        // Helper for luminous creamy natural Pearl
        fun drawMushafPearl(center: Offset, radius: Float, phase: Float) {
            drawCircle(
                color = Color(0xFFB8860B),
                radius = radius * 1.24f,
                center = center
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White,
                        Color(0xFFFFFBF0),
                        Color(0xFFE8DFC8),
                        Color(0xFFC4B69C)
                    ),
                    center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                    radius = radius * 1.4f
                ),
                radius = radius,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.65f + 0.35f * phase),
                radius = radius * 0.32f,
                center = Offset(center.x - radius * 0.3f, center.y - radius * 0.3f)
            )
        }

        // Helper for faceted royal Jewel (Emerald, Ruby, Diamond) + twinkling 4-point flare
        fun drawMushafJewel(center: Offset, radius: Float, gemColor: Color, twinkle: Float) {
            drawCircle(
                color = Color(0xFFFFD54F),
                radius = radius * 1.32f,
                center = center
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.92f),
                        gemColor,
                        gemColor.copy(alpha = 0.72f)
                    ),
                    center = Offset(center.x - radius * 0.2f, center.y - radius * 0.2f),
                    radius = radius * 1.25f
                ),
                radius = radius,
                center = center
            )
            val flareR = radius * (1.35f + twinkle * 1.15f)
            val path = Path().apply {
                moveTo(center.x, center.y - flareR)
                lineTo(center.x + flareR * 0.16f, center.y - flareR * 0.16f)
                lineTo(center.x + flareR, center.y)
                lineTo(center.x + flareR * 0.16f, center.y + flareR * 0.16f)
                lineTo(center.x, center.y + flareR)
                lineTo(center.x - flareR * 0.16f, center.y + flareR * 0.16f)
                lineTo(center.x - flareR, center.y)
                lineTo(center.x - flareR * 0.16f, center.y - flareR * 0.16f)
                close()
            }
            drawPath(path, color = Color.White.copy(alpha = 0.35f + 0.65f * twinkle))
        }

        // Golden Outer Cover (Open Book Base)
        val coverLeft = w * 0.14f
        val coverRight = w * 0.86f
        val coverTop = h * 0.34f
        val coverBottom = h * 0.77f
        val coverPath = Path().apply {
            moveTo(coverLeft, coverTop)
            lineTo(cx, coverTop + h * 0.05f)
            lineTo(coverRight, coverTop)
            lineTo(coverRight, coverBottom)
            quadraticTo(w * 0.72f, coverBottom - h * 0.04f, cx, coverBottom + h * 0.03f)
            quadraticTo(w * 0.28f, coverBottom - h * 0.04f, coverLeft, coverBottom)
            close()
        }
        drawPath(
            path = coverPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFE7C15A), Color(0xFFB48120))
            )
        )

        // Luminous Parchment Pages (Left & Right)
        val leftPage = Path().apply {
            moveTo(cx - w * 0.015f, coverTop + h * 0.035f)
            quadraticTo(w * 0.31f, coverTop - h * 0.07f, coverLeft + w * 0.045f, coverTop + h * 0.02f)
            lineTo(coverLeft + w * 0.045f, coverBottom - h * 0.04f)
            quadraticTo(w * 0.31f, coverBottom - h * 0.11f, cx - w * 0.015f, coverBottom - h * 0.01f)
            close()
        }
        val rightPage = Path().apply {
            moveTo(cx + w * 0.015f, coverTop + h * 0.035f)
            quadraticTo(w * 0.69f, coverTop - h * 0.07f, coverRight - w * 0.045f, coverTop + h * 0.02f)
            lineTo(coverRight - w * 0.045f, coverBottom - h * 0.04f)
            quadraticTo(w * 0.69f, coverBottom - h * 0.11f, cx + w * 0.015f, coverBottom - h * 0.01f)
            close()
        }

        val pageBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFFBF0), Color(0xFFF6E7C3))
        )
        drawPath(leftPage, brush = pageBrush)
        drawPath(rightPage, brush = pageBrush)

        // Crisp Gold Trim on Pages
        val trimStroke = Stroke(width = 1.6f, join = StrokeJoin.Round, cap = StrokeCap.Round)
        drawPath(leftPage, color = Color(0xFFB6892B), style = trimStroke)
        drawPath(rightPage, color = Color(0xFFB6892B), style = trimStroke)

        // Quran Script Lines on Both Pages
        val lineColor = Color(0xFF0A5C3D).copy(alpha = 0.55f)
        for (i in 0..3) {
            val y = coverTop + h * (0.11f + i * 0.068f)
            drawLine(
                color = lineColor,
                start = Offset(coverLeft + w * 0.10f, y),
                end = Offset(cx - w * 0.06f, y),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = lineColor,
                start = Offset(cx + w * 0.06f, y),
                end = Offset(coverRight - w * 0.10f, y),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )
        }

        // Hanging Silk Bookmark Ribbon under Center Spine
        val ribbon = Path().apply {
            moveTo(cx - w * 0.028f, coverBottom - h * 0.01f)
            lineTo(cx + w * 0.028f, coverBottom - h * 0.01f)
            lineTo(cx + w * 0.028f, h * 0.87f)
            lineTo(cx, h * 0.82f)
            lineTo(cx - w * 0.028f, h * 0.87f)
            close()
        }
        drawPath(ribbon, color = Color(0xFFFFD86B))

        // Jeweled & Pearl Crown Halo encircling the Holy Mushaf
        val jewelR = w * 0.044f
        val pearlR = w * 0.030f
        for (idx in 0 until 12) {
            val angleDeg = idx * 30.0 - 90.0
            val rad = Math.toRadians(angleDeg)
            val px = cx + (frameR * cos(rad)).toFloat()
            val py = cy + (frameR * sin(rad)).toFloat()
            when (idx % 3) {
                0 -> {
                    val gemColor = when (idx) {
                        0, 6 -> Color(0xFF10B981) // Emerald top & bottom
                        3, 9 -> Color(0xFFE11D48) // Ruby left & right
                        else -> Color(0xFFE0F7FA) // Diamond
                    }
                    val twinkle = if (idx % 2 == 0) twinkleA else twinkleB
                    drawMushafJewel(Offset(px, py), jewelR, gemColor, twinkle)
                }
                else -> {
                    val pearlGlow = if (idx % 2 == 0) twinkleB else twinkleA
                    drawMushafPearl(Offset(px, py), pearlR, pearlGlow)
                }
            }
        }

        // Corner faceted Diamonds flanking the Golden Mushaf
        drawMushafJewel(Offset(w * 0.19f, h * 0.18f), jewelR * 0.85f, Color(0xFFE0F7FA), twinkleA)
        drawMushafJewel(Offset(w * 0.81f, h * 0.18f), jewelR * 0.85f, Color(0xFFE0F7FA), twinkleB)
    }
}


