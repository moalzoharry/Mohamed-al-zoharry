package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.adhkar.AdhkarCategory
import com.example.ui.components.AboutAppBottomSheet
import com.example.ui.components.ReadingSettingsBottomSheet
import com.example.ui.screens.AdhanLiveOverlayScreen
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.AdvancedSearchScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.DuaaKhatmScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MustajabDuaaScreen
import com.example.ui.screens.NamesOfAllahScreen
import com.example.ui.screens.MorningEveningWirdScreen
import com.example.ui.screens.ReverentRecitationsScreen
import com.example.ui.screens.ShaarawyTafsirScreen
import com.example.ui.screens.CustomAdhansScreen
import com.example.ui.screens.FridaySermonScreen
import android.content.Context
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.QiblaCompassScreen
import com.example.ui.screens.SurahReaderScreen
import com.example.ui.screens.TasbihScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.IslamicHeritageScreen
import com.example.ui.screens.QuranVirtuesEncyclopediaScreen
import com.example.ui.screens.IslamicGreetingCardsScreen
import com.example.ui.screens.KhatmahTrackerScreen
import com.example.ui.screens.WaqfDedicationScreen
import com.example.ui.screens.MushafPageReaderScreen
import com.example.ui.screens.SunnahRawatibScreen
import com.example.ui.screens.SleepCompanionScreen
import com.example.ui.screens.HifzMemorizationScreen
import com.example.ui.screens.ZakatCalculatorScreen
import com.example.ui.components.IslamicOccasionsSettingsSheet
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.HijriCalendarScreen
import com.example.ui.components.DonationSadaqahSheet
import com.example.ui.components.AppUpdateDialog
import com.example.update.AppUpdateManager
import com.example.ui.theme.QuranAppTheme
import com.example.ui.viewmodel.QuranViewModel

sealed interface QuranScreen {
    object Splash : QuranScreen
    object Onboarding : QuranScreen
    object Home : QuranScreen
    object SurahIndex : QuranScreen
    data class Reader(val surahNumber: Int, val initialAyah: Int = 1) : QuranScreen
    object Search : QuranScreen
    object Bookmarks : QuranScreen
    object DuaaKhatm : QuranScreen
    object KhatmahTracker : QuranScreen
    object WaqfDedication : QuranScreen
    object PrayerTimes : QuranScreen
    object Qibla : QuranScreen
    data class Adhkar(val category: AdhkarCategory = AdhkarCategory.MORNING) : QuranScreen
    object Tasbih : QuranScreen
    object MustajabDuaa : QuranScreen
    object NamesOfAllah : QuranScreen
    data class MorningEveningWird(val isEvening: Boolean = false) : QuranScreen
    object ReverentRecitations : QuranScreen
    object ShaarawyTafsir : QuranScreen
    object FridaySermon : QuranScreen
    object CustomAdhans : QuranScreen
    object HijriCalendar : QuranScreen
    object IslamicHeritage : QuranScreen
    object QuranVirtues : QuranScreen
    object IslamicGreetingCards : QuranScreen
    data class MushafReader(val initialPage: Int = 1) : QuranScreen
    object SunnahRawatib : QuranScreen
    object SleepCompanion : QuranScreen
    data class HifzMemorization(val initialSurahNumber: Int = 78) : QuranScreen
    object ZakatCalculator : QuranScreen
    object AdhanSettings : QuranScreen
}

class MainActivity : ComponentActivity() {

    private val viewModel: QuranViewModel by viewModels()
    private val pendingScreenRoute = kotlinx.coroutines.flow.MutableStateFlow<QuranScreen?>(null)
    private val launchedForAdhanOverlayState = kotlinx.coroutines.flow.MutableStateFlow(false)

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        when (intent.action) {
            com.example.prayer.LockScreenPrayerManager.ACTION_OPEN_READER -> {
                launchedForAdhanOverlayState.value = false
                val surah = intent.getIntExtra(com.example.prayer.LockScreenPrayerManager.EXTRA_SURAH_NUM, 1)
                val ayah = intent.getIntExtra(com.example.prayer.LockScreenPrayerManager.EXTRA_AYAH_NUM, 1)
                viewModel.loadSurah(surah, ayah)
                pendingScreenRoute.value = QuranScreen.Reader(surah, ayah)
            }
            com.example.prayer.LockScreenPrayerManager.ACTION_OPEN_QIBLA -> {
                launchedForAdhanOverlayState.value = false
                pendingScreenRoute.value = QuranScreen.Qibla
            }
            com.example.prayer.LockScreenPrayerManager.ACTION_OPEN_ADHKAR -> {
                launchedForAdhanOverlayState.value = false
                pendingScreenRoute.value = QuranScreen.Adhkar()
            }
            com.example.prayer.LockScreenPrayerManager.ACTION_OPEN_KHATMAH -> {
                launchedForAdhanOverlayState.value = false
                pendingScreenRoute.value = QuranScreen.KhatmahTracker
            }
            com.example.tasbih.LockScreenTasbihManager.ACTION_OPEN_TASBIH -> {
                launchedForAdhanOverlayState.value = false
                pendingScreenRoute.value = QuranScreen.Tasbih
            }
            com.example.reminder.PostPrayerAdhkarScheduler.ACTION_OPEN_AFTER_PRAYER_ADHKAR -> {
                launchedForAdhanOverlayState.value = false
                pendingScreenRoute.value = QuranScreen.Adhkar(AdhkarCategory.AFTER_PRAYER)
            }
            com.example.reminder.PostPrayerAdhkarScheduler.ACTION_OPEN_SUNNAH_RAWATIB -> {
                launchedForAdhanOverlayState.value = false
                pendingScreenRoute.value = QuranScreen.SunnahRawatib
            }
            com.example.reminder.SleepCompanionScheduler.ACTION_OPEN_SLEEP_COMPANION -> {
                launchedForAdhanOverlayState.value = false
                pendingScreenRoute.value = QuranScreen.SleepCompanion
            }
            com.example.prayer.PrayerAlarmReceiver.ACTION_OPEN_ADHAN_OVERLAY -> {
                val fromAlarm = intent.getBooleanExtra(com.example.prayer.PrayerAlarmReceiver.EXTRA_LAUNCHED_FROM_ALARM, false)
                launchedForAdhanOverlayState.value = fromAlarm
                val prayerId = intent.getStringExtra(com.example.prayer.PrayerAlarmReceiver.EXTRA_PRAYER_ID)
                val pType = com.example.prayer.PrayerType.values().firstOrNull { it.id == prayerId }
                    ?: com.example.prayer.PrayerType.DHUHR
                updateLockScreenAdhanWindowFlags(viewModel.adhanSettings.value.wakeLockScreenOnAdhan)
                viewModel.activeAdhanOverlayPrayer.value = pType
                pendingScreenRoute.value = QuranScreen.PrayerTimes
            }
            com.example.reminder.WirdCompanionScheduler.ACTION_OPEN_WIRD -> {
                launchedForAdhanOverlayState.value = false
                val isEve = intent.getBooleanExtra(com.example.reminder.WirdCompanionScheduler.EXTRA_IS_EVENING, false)
                pendingScreenRoute.value = QuranScreen.MorningEveningWird(isEve)
            }
            else -> {
                launchedForAdhanOverlayState.value = false
                when {
                    intent.hasExtra("TARGET_SURAH_NUMBER") -> {
                        val surah = intent.getIntExtra("TARGET_SURAH_NUMBER", 1).coerceIn(1, 114)
                        viewModel.loadSurah(surah, 1)
                        pendingScreenRoute.value = QuranScreen.Reader(surah, 1)
                    }
                    intent.getBooleanExtra("OPEN_SETTINGS", false) -> {
                        pendingScreenRoute.value = QuranScreen.AdhanSettings
                    }
                    intent.hasExtra("OPEN_ISLAMIC_OCCASION") -> {
                        pendingScreenRoute.value = QuranScreen.IslamicGreetingCards
                    }
                }
            }
        }
    }

    private fun updateLockScreenAdhanWindowFlags(enabled: Boolean) {
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
                setShowWhenLocked(enabled)
                setTurnScreenOn(enabled)
            } else {
                @Suppress("DEPRECATION")
                if (enabled) {
                    window.addFlags(
                        android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                            android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    )
                } else {
                    window.clearFlags(
                        android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                            android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    )
                }
            }
            if (enabled) {
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        } catch (_: Exception) {}
    }

    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        if (keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP || keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN) {
            val adhanPlaying = com.example.prayer.AdhanPlaybackService.isServicePlaying ||
                viewModel.adhanPlayerState.value.isPlaying ||
                viewModel.activeAdhanOverlayPrayer.value != null
            if (adhanPlaying) {
                if (viewModel.adhanSettings.value.stopWithVolumeKeys) {
                    viewModel.stopAdhanPreview()
                    viewModel.closeAdhanOverlay()
                } else {
                    val direction = if (keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP) {
                        android.media.AudioManager.ADJUST_RAISE
                    } else {
                        android.media.AudioManager.ADJUST_LOWER
                    }
                    viewModel.adjustActiveAdhanVolume(direction)
                }
                return true
            }
            if (viewModel.isVolumeKeyTasbihEnabled.value) {
                viewModel.incrementTasbih()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsState()
            val isDarkTheme = settings.theme.isDark
            val systemInDark = androidx.compose.foundation.isSystemInDarkTheme()

            androidx.compose.runtime.LaunchedEffect(Unit) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    try {
                        // Schedule 10:00 AM and 5:00 PM Wird Alarms
                        com.example.reminder.WirdCompanionScheduler.scheduleDailyWirds(this@MainActivity)
                        // Schedule Islamic Sunnah fasts (Mon/Thu, White days) and holy seasons
                        com.example.reminder.IslamicOccasionsScheduler.scheduleAll(this@MainActivity)
                        // Schedule persistent daily Surah Al-Waqiah & Thursday-after-Isha Surah Al-Kahf alerts
                        com.example.reminder.NotificationPolicyManager.schedulePersistentSurahReminders(this@MainActivity)
                        // Ensure persistent prayer & tasbih bars and self-healing keep-alive watchdog are active
                        com.example.prayer.LockScreenPrayerManager.ensureVisibleStandalone(this@MainActivity)
                        com.example.tasbih.LockScreenTasbihManager.update(this@MainActivity)
                    } catch (_: Exception) {}
                }
            }

            androidx.compose.runtime.LaunchedEffect(systemInDark, settings.autoNightMode) {
                viewModel.checkAutoNightMode(isSystemInDark = systemInDark)
            }

            val initialStack = remember {
                when {
                    intent?.action == com.example.prayer.LockScreenPrayerManager.ACTION_OPEN_READER -> {
                        val surah = intent?.getIntExtra(com.example.prayer.LockScreenPrayerManager.EXTRA_SURAH_NUM, 1) ?: 1
                        val ayah = intent?.getIntExtra(com.example.prayer.LockScreenPrayerManager.EXTRA_AYAH_NUM, 1) ?: 1
                        viewModel.loadSurah(surah, ayah)
                        listOf(QuranScreen.Home, QuranScreen.Reader(surah, ayah))
                    }
                    intent?.action == com.example.prayer.LockScreenPrayerManager.ACTION_OPEN_QIBLA -> {
                        listOf(QuranScreen.Home, QuranScreen.Qibla)
                    }
                    intent?.action == com.example.prayer.LockScreenPrayerManager.ACTION_OPEN_ADHKAR -> {
                        listOf(QuranScreen.Home, QuranScreen.Adhkar())
                    }
                    intent?.action == com.example.prayer.LockScreenPrayerManager.ACTION_OPEN_KHATMAH -> {
                        listOf(QuranScreen.Home, QuranScreen.KhatmahTracker)
                    }
                    intent?.action == com.example.tasbih.LockScreenTasbihManager.ACTION_OPEN_TASBIH -> {
                        listOf(QuranScreen.Home, QuranScreen.Tasbih)
                    }
                    intent?.action == com.example.reminder.PostPrayerAdhkarScheduler.ACTION_OPEN_AFTER_PRAYER_ADHKAR -> {
                        listOf(QuranScreen.Home, QuranScreen.Adhkar(AdhkarCategory.AFTER_PRAYER))
                    }
                    intent?.action == com.example.reminder.PostPrayerAdhkarScheduler.ACTION_OPEN_SUNNAH_RAWATIB -> {
                        listOf(QuranScreen.Home, QuranScreen.SunnahRawatib)
                    }
                    intent?.action == com.example.reminder.SleepCompanionScheduler.ACTION_OPEN_SLEEP_COMPANION -> {
                        listOf(QuranScreen.Home, QuranScreen.SleepCompanion)
                    }
                    intent?.action == com.example.reminder.WirdCompanionScheduler.ACTION_OPEN_WIRD -> {
                        val isEve = intent?.getBooleanExtra(com.example.reminder.WirdCompanionScheduler.EXTRA_IS_EVENING, false) ?: false
                        listOf(QuranScreen.Home, QuranScreen.MorningEveningWird(isEve))
                    }
                    intent?.action == com.example.prayer.PrayerAlarmReceiver.ACTION_OPEN_ADHAN_OVERLAY -> {
                        launchedForAdhanOverlayState.value = intent?.getBooleanExtra(
                            com.example.prayer.PrayerAlarmReceiver.EXTRA_LAUNCHED_FROM_ALARM,
                            false
                        ) == true
                        val prayerId = intent?.getStringExtra(com.example.prayer.PrayerAlarmReceiver.EXTRA_PRAYER_ID)
                        val pType = com.example.prayer.PrayerType.values().firstOrNull { it.id == prayerId }
                            ?: com.example.prayer.PrayerType.DHUHR
                        viewModel.activeAdhanOverlayPrayer.value = pType
                        listOf(QuranScreen.Home, QuranScreen.PrayerTimes)
                    }
                    intent?.hasExtra("TARGET_SURAH_NUMBER") == true -> {
                        val surah = intent?.getIntExtra("TARGET_SURAH_NUMBER", 1)?.coerceIn(1, 114) ?: 1
                        viewModel.loadSurah(surah, 1)
                        listOf(QuranScreen.Home, QuranScreen.Reader(surah, 1))
                    }
                    intent?.getBooleanExtra("OPEN_SETTINGS", false) == true -> {
                        listOf(QuranScreen.Home, QuranScreen.AdhanSettings)
                    }
                    intent?.hasExtra("OPEN_ISLAMIC_OCCASION") == true -> {
                        listOf(QuranScreen.Home, QuranScreen.IslamicGreetingCards)
                    }
                    else -> {
                        listOf<QuranScreen>(QuranScreen.Splash)
                    }
                }
            }
            var screenStack by remember { mutableStateOf(initialStack) }
            val currentScreen = screenStack.lastOrNull() ?: QuranScreen.Home

            val pendingRoute by pendingScreenRoute.collectAsState()
            androidx.compose.runtime.LaunchedEffect(pendingRoute) {
                pendingRoute?.let { target ->
                    screenStack = listOf(QuranScreen.Home, target)
                    pendingScreenRoute.value = null
                }
            }

            var showSettingsSheet by remember { mutableStateOf(false) }
            val settingsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

            var showAboutSheet by remember { mutableStateOf(false) }
            val aboutSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

            var showDonationSheet by remember { mutableStateOf(false) }
            var showOccasionsSettingsSheet by remember { mutableStateOf(false) }
            val occasionsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val updateInfo by AppUpdateManager.updateState.collectAsState()
            val saveableStateHolder = rememberSaveableStateHolder()
            var previousStackKeys by remember { mutableStateOf(emptyList<String>()) }

            val currentStackKeys = remember(screenStack) {
                screenStack.mapIndexed { index, screen -> "${index}_${screen}" }
            }

            LaunchedEffect(currentStackKeys) {
                val activeSet = currentStackKeys.toSet()
                previousStackKeys.forEach { oldKey ->
                    if (oldKey !in activeSet) {
                        saveableStateHolder.removeState(oldKey)
                    }
                }
                previousStackKeys = currentStackKeys
            }

            val activeAdhanOverlayPrayer by viewModel.activeAdhanOverlayPrayer.collectAsState()
            val adhanAdvSettings by viewModel.adhanSettings.collectAsState()
            val adhanPlayerState by viewModel.adhanPlayerState.collectAsState()
            val servicePlaybackState by com.example.prayer.AdhanPlaybackService.playbackStateFlow.collectAsState()
            val launchedForAdhanOverlay by launchedForAdhanOverlayState.collectAsState()

            val isAdhanAudioCurrentlyRunning =
                servicePlaybackState.isActive || adhanPlayerState.isPlaying || adhanPlayerState.isBuffering

            var sawPlaybackStartForOverlay by remember(activeAdhanOverlayPrayer) { mutableStateOf(false) }
            var postCompletionCountdownSeconds by remember(activeAdhanOverlayPrayer) { mutableStateOf<Int?>(null) }

            LaunchedEffect(activeAdhanOverlayPrayer, isAdhanAudioCurrentlyRunning) {
                if (activeAdhanOverlayPrayer != null && isAdhanAudioCurrentlyRunning) {
                    sawPlaybackStartForOverlay = true
                    postCompletionCountdownSeconds = null
                }
            }

            // Hold wake/lockscreen window flags while Adhan overlay is active or during its 30s closing countdown
            LaunchedEffect(
                activeAdhanOverlayPrayer,
                adhanAdvSettings.wakeLockScreenOnAdhan,
                isAdhanAudioCurrentlyRunning,
                postCompletionCountdownSeconds
            ) {
                val keepLit = activeAdhanOverlayPrayer != null &&
                    adhanAdvSettings.wakeLockScreenOnAdhan &&
                    (isAdhanAudioCurrentlyRunning || postCompletionCountdownSeconds != null)
                updateLockScreenAdhanWindowFlags(keepLit)
            }

            // Wait ~30 seconds after Adhan & Shaarawy Duaa finish before auto-closing the overlay
            LaunchedEffect(
                activeAdhanOverlayPrayer,
                isAdhanAudioCurrentlyRunning,
                sawPlaybackStartForOverlay,
                launchedForAdhanOverlay
            ) {
                if (activeAdhanOverlayPrayer == null) {
                    postCompletionCountdownSeconds = null
                    return@LaunchedEffect
                }

                val closeAndRelease = {
                    postCompletionCountdownSeconds = null
                    viewModel.closeAdhanOverlay()
                    updateLockScreenAdhanWindowFlags(false)
                    if (launchedForAdhanOverlayState.value) {
                        launchedForAdhanOverlayState.value = false
                        try { moveTaskToBack(true) } catch (_: Exception) {}
                        if (intent?.action == com.example.prayer.PrayerAlarmReceiver.ACTION_OPEN_ADHAN_OVERLAY) {
                            try { finish() } catch (_: Exception) {}
                        }
                    }
                }

                if (sawPlaybackStartForOverlay && !isAdhanAudioCurrentlyRunning) {
                    for (sec in 30 downTo 1) {
                        postCompletionCountdownSeconds = sec
                        kotlinx.coroutines.delay(1000L)
                    }
                    closeAndRelease()
                } else if (!sawPlaybackStartForOverlay && !isAdhanAudioCurrentlyRunning) {
                    postCompletionCountdownSeconds = null
                    kotlinx.coroutines.delay(30_000L)
                    closeAndRelease()
                } else {
                    postCompletionCountdownSeconds = null
                    // Hard failsafe: never keep screen/activity held beyond 6 minutes
                    kotlinx.coroutines.delay(360_000L)
                    closeAndRelease()
                }
            }
            val homeListState = rememberLazyListState()

            // RTL support for authentic Arabic Quranic experience
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                QuranAppTheme(darkTheme = isDarkTheme) {
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                    ) {
                        BackHandler(enabled = screenStack.size > 1) {
                            screenStack = screenStack.dropLast(1)
                        }

                        val onboardingPrefs = remember { getSharedPreferences("onboarding_prefs", Context.MODE_PRIVATE) }
                        val currentStackKey = currentStackKeys.lastOrNull() ?: "0_Home"

                        saveableStateHolder.SaveableStateProvider(key = currentStackKey) {
                        when (val screen = currentScreen) {
                            is QuranScreen.Splash -> {
                                SplashScreen(
                                    onSplashFinished = {
                                        val hasSeen = onboardingPrefs.getBoolean("has_seen_onboarding", false)
                                        if (!hasSeen) {
                                            screenStack = listOf(QuranScreen.Onboarding)
                                        } else {
                                            screenStack = listOf(QuranScreen.Home)
                                        }
                                    }
                                )
                            }
                            is QuranScreen.Onboarding -> {
                                OnboardingScreen(
                                    viewModel = viewModel,
                                    onFinish = {
                                        onboardingPrefs.edit().putBoolean("has_seen_onboarding", true).apply()
                                        screenStack = listOf(QuranScreen.Home)
                                    }
                                )
                            }
                            is QuranScreen.Home -> {
                                HomeScreen(
                                    viewModel = viewModel,
                                    listState = homeListState,
                                    onNavigateToSurahIndex = {
                                        screenStack = screenStack + QuranScreen.SurahIndex
                                    },
                                    onNavigateToReader = { surahNum, ayahNum ->
                                        viewModel.loadSurah(surahNum, ayahNum)
                                        screenStack = screenStack + QuranScreen.Reader(surahNum, ayahNum)
                                    },
                                    onNavigateToSearch = {
                                        screenStack = screenStack + QuranScreen.Search
                                    },
                                    onNavigateToBookmarks = {
                                        screenStack = screenStack + QuranScreen.Bookmarks
                                    },
                                    onNavigateToDuaaKhatm = {
                                        screenStack = screenStack + QuranScreen.DuaaKhatm
                                    },
                                    onNavigateToPrayerTimes = {
                                        screenStack = screenStack + QuranScreen.PrayerTimes
                                    },
                                    onNavigateToQibla = {
                                        screenStack = screenStack + QuranScreen.Qibla
                                    },
                                    onNavigateToAdhkar = {
                                        screenStack = screenStack + QuranScreen.Adhkar()
                                    },
                                    onNavigateToTasbih = {
                                        screenStack = screenStack + QuranScreen.Tasbih
                                    },
                                    onNavigateToMustajabDuaa = {
                                        screenStack = screenStack + QuranScreen.MustajabDuaa
                                    },
                                    onNavigateToNamesOfAllah = {
                                        screenStack = screenStack + QuranScreen.NamesOfAllah
                                    },
                                    onNavigateToShaarawyTafsir = {
                                        screenStack = screenStack + QuranScreen.ShaarawyTafsir
                                    },
                                    onNavigateToMorningEveningWird = { isEvening ->
                                        screenStack = screenStack + QuranScreen.MorningEveningWird(isEvening)
                                    },
                                    onNavigateToReverentRecitations = {
                                        screenStack = screenStack + QuranScreen.ReverentRecitations
                                    },
                                    onNavigateToFridaySermon = {
                                        screenStack = screenStack + QuranScreen.FridaySermon
                                    },
                                    onNavigateToCustomAdhans = {
                                        screenStack = screenStack + QuranScreen.CustomAdhans
                                    },
                                    onNavigateToHijriCalendar = {
                                        screenStack = screenStack + QuranScreen.HijriCalendar
                                    },
                                    onNavigateToIslamicHeritage = {
                                        screenStack = screenStack + QuranScreen.IslamicHeritage
                                    },
                                    onNavigateToQuranVirtues = {
                                        screenStack = screenStack + QuranScreen.QuranVirtues
                                    },
                                    onNavigateToGreetingCards = {
                                        screenStack = screenStack + QuranScreen.IslamicGreetingCards
                                    },
                                    onNavigateToKhatmahTracker = {
                                        screenStack = screenStack + QuranScreen.KhatmahTracker
                                    },
                                    onNavigateToWaqfDedication = {
                                        screenStack = screenStack + QuranScreen.WaqfDedication
                                    },
                                    onNavigateToMushafPages = { page ->
                                        screenStack = screenStack + QuranScreen.MushafReader(page)
                                    },
                                    onNavigateToSunnahRawatib = {
                                        screenStack = screenStack + QuranScreen.SunnahRawatib
                                    },
                                    onNavigateToSleepCompanion = {
                                        screenStack = screenStack + QuranScreen.SleepCompanion
                                    },
                                    onNavigateToHifz = {
                                        screenStack = screenStack + QuranScreen.HifzMemorization(78)
                                    },
                                    onNavigateToZakat = {
                                        screenStack = screenStack + QuranScreen.ZakatCalculator
                                    },
                                    onOpenOccasionsSettings = {
                                        showOccasionsSettingsSheet = true
                                    },
                                    onOpenDonationSheet = {
                                        showDonationSheet = true
                                    },
                                    onCheckUpdates = {
                                        AppUpdateManager.checkForUpdates(this@MainActivity, userInitiated = true)
                                    },
                                    onOpenSettings = {
                                        showSettingsSheet = true
                                    },
                                    onOpenAbout = {
                                        showAboutSheet = true
                                    }
                                )
                            }
                            is QuranScreen.SurahIndex -> {
                                com.example.ui.screens.SurahIndexScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    },
                                    onNavigateToReader = { surahNum, ayahNum ->
                                        viewModel.loadSurah(surahNum, ayahNum)
                                        screenStack = screenStack + QuranScreen.Reader(surahNum, ayahNum)
                                    },
                                    onNavigateToMushafPages = { page ->
                                        screenStack = screenStack + QuranScreen.MushafReader(page)
                                    },
                                    onNavigateToSearch = {
                                        screenStack = screenStack + QuranScreen.Search
                                    }
                                )
                            }
                            is QuranScreen.Reader -> {
                                SurahReaderScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    },
                                    onNavigateToSearch = {
                                        screenStack = screenStack + QuranScreen.Search
                                    },
                                    onNavigateToDuaaKhatm = {
                                        screenStack = screenStack + QuranScreen.DuaaKhatm
                                    },
                                    onOpenMushafPages = { pageNum ->
                                        screenStack = screenStack + QuranScreen.MushafReader(pageNum)
                                    },
                                    onOpenHifz = { surahNum ->
                                        screenStack = screenStack + QuranScreen.HifzMemorization(surahNum)
                                    }
                                )
                            }
                            is QuranScreen.Search -> {
                                AdvancedSearchScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    },
                                    onNavigateToAyah = { surahNum, ayahNum ->
                                        viewModel.loadSurah(surahNum, ayahNum)
                                        screenStack = screenStack + QuranScreen.Reader(surahNum, ayahNum)
                                    }
                                )
                            }
                            is QuranScreen.Bookmarks -> {
                                BookmarksScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    },
                                    onNavigateToAyah = { surahNum, ayahNum ->
                                        viewModel.loadSurah(surahNum, ayahNum)
                                        screenStack = screenStack + QuranScreen.Reader(surahNum, ayahNum)
                                    }
                                )
                            }
                            is QuranScreen.DuaaKhatm -> {
                                DuaaKhatmScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    }
                                )
                            }
                            is QuranScreen.PrayerTimes -> {
                                PrayerTimesScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    },
                                    onNavigateToQibla = {
                                        screenStack = screenStack + QuranScreen.Qibla
                                    },
                                    onNavigateToAdhkar = {
                                        screenStack = screenStack + QuranScreen.Adhkar(AdhkarCategory.AFTER_PRAYER)
                                    },
                                    onNavigateToCustomAdhans = {
                                        screenStack = screenStack + QuranScreen.CustomAdhans
                                    },
                                    onNavigateToAdhanSettings = {
                                        screenStack = screenStack + QuranScreen.AdhanSettings
                                    }
                                )
                            }
                            is QuranScreen.AdhanSettings -> {
                                com.example.ui.screens.AdhanSettingsScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    },
                                    onOpenMuezzinSelector = {
                                        screenStack = screenStack.dropLast(1)
                                        if (screenStack.lastOrNull() != QuranScreen.PrayerTimes) {
                                            screenStack = screenStack + QuranScreen.PrayerTimes
                                        }
                                    }
                                )
                            }
                            is QuranScreen.Qibla -> {
                                QiblaCompassScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    }
                                )
                            }
                            is QuranScreen.Adhkar -> {
                                AdhkarScreen(
                                    initialCategory = screen.category,
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    }
                                )
                            }
                            is QuranScreen.Tasbih -> {
                                TasbihScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    }
                                )
                            }
                            is QuranScreen.MustajabDuaa -> {
                                MustajabDuaaScreen(
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    }
                                )
                            }
                            is QuranScreen.NamesOfAllah -> {
                                NamesOfAllahScreen(
                                    onNavigateBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    }
                                )
                            }
                            is QuranScreen.ShaarawyTafsir -> {
                                ShaarawyTafsirScreen(
                                    onNavigateBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    },
                                    onNavigateToReader = { surahNum, ayahNum ->
                                        viewModel.loadSurah(surahNum, ayahNum)
                                        screenStack = screenStack + QuranScreen.Reader(surahNum, ayahNum)
                                    }
                                )
                            }
                            is QuranScreen.MorningEveningWird -> {
                                MorningEveningWirdScreen(
                                    isEvening = screen.isEvening,
                                    onCloseScreen = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    },
                                    onNavigateToReader = { surahNum, ayahNum ->
                                        viewModel.loadSurah(surahNum, ayahNum)
                                        screenStack = screenStack + QuranScreen.Reader(surahNum, ayahNum)
                                    }
                                )
                            }
                            is QuranScreen.ReverentRecitations -> {
                                ReverentRecitationsScreen(
                                    onNavigateBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    }
                                )
                            }
                            is QuranScreen.FridaySermon -> {
                                FridaySermonScreen(
                                    onNavigateBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    }
                                )
                            }
                            is QuranScreen.CustomAdhans -> {
                                CustomAdhansScreen(
                                    onNavigateBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    }
                                )
                            }
                            is QuranScreen.HijriCalendar -> {
                                HijriCalendarScreen(
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    }
                                )
                            }
                            is QuranScreen.IslamicHeritage -> {
                                IslamicHeritageScreen(
                                    onNavigateBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    }
                                )
                            }
                            is QuranScreen.QuranVirtues -> {
                                QuranVirtuesEncyclopediaScreen(
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    },
                                    onNavigateToSurah = { surahNumber ->
                                        viewModel.loadSurah(surahNumber, 1)
                                        screenStack = screenStack + QuranScreen.Reader(surahNumber, 1)
                                    }
                                )
                            }
                            is QuranScreen.IslamicGreetingCards -> {
                                IslamicGreetingCardsScreen(
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    }
                                )
                            }
                            is QuranScreen.KhatmahTracker -> {
                                KhatmahTrackerScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    },
                                    onNavigateToDuaaKhatm = {
                                        screenStack = screenStack + QuranScreen.DuaaKhatm
                                    },
                                    onNavigateToSurah = { surahNumber, ayahNumber ->
                                        viewModel.loadSurah(surahNumber, ayahNumber)
                                        screenStack = screenStack + QuranScreen.Reader(surahNumber, ayahNumber)
                                    }
                                )
                            }
                            is QuranScreen.WaqfDedication -> {
                                WaqfDedicationScreen(
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    }
                                )
                            }
                            is QuranScreen.MushafReader -> {
                                MushafPageReaderScreen(
                                    viewModel = viewModel,
                                    initialPage = screen.initialPage,
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    }
                                )
                            }
                            is QuranScreen.SunnahRawatib -> {
                                SunnahRawatibScreen(
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    },
                                    onNavigateToAfterPrayerAdhkar = {
                                        screenStack = screenStack + QuranScreen.Adhkar(AdhkarCategory.AFTER_PRAYER)
                                    }
                                )
                            }
                            is QuranScreen.SleepCompanion -> {
                                SleepCompanionScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    },
                                    onNavigateToReader = { surahNum, ayahNum ->
                                        viewModel.loadSurah(surahNum, ayahNum)
                                        screenStack = screenStack + QuranScreen.Reader(surahNum, ayahNum)
                                    }
                                )
                            }
                            is QuranScreen.HifzMemorization -> {
                                HifzMemorizationScreen(
                                    viewModel = viewModel,
                                    initialSurahNumber = screen.initialSurahNumber,
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    }
                                )
                            }
                            is QuranScreen.ZakatCalculator -> {
                                ZakatCalculatorScreen(
                                    onBack = {
                                        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
                                    }
                                )
                            }
                        }
                        }

                        if (showOccasionsSettingsSheet) {
                            IslamicOccasionsSettingsSheet(
                                sheetState = occasionsSheetState,
                                onDismissRequest = { showOccasionsSettingsSheet = false }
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

                        if (showAboutSheet) {
                            AboutAppBottomSheet(
                                sheetState = aboutSheetState,
                                onDismissRequest = { showAboutSheet = false },
                                onOpenOnboarding = {
                                    showAboutSheet = false
                                    screenStack = listOf(QuranScreen.Onboarding)
                                }
                            )
                        }

                        if (showDonationSheet) {
                            DonationSadaqahSheet(
                                onDismiss = { showDonationSheet = false }
                            )
                        }

                        updateInfo?.takeIf { it.hasUpdate }?.let { info ->
                            AppUpdateDialog(
                                updateInfo = info,
                                onDismiss = { AppUpdateManager.dismissUpdate() }
                            )
                        }

                        // Full-screen Islamic Adhan Overlay with Prayer Wallpaper & Actions
                        activeAdhanOverlayPrayer?.let { prayerType ->
                            val prayerSchedule by viewModel.prayerSchedule.collectAsState()
                            val selectedMuezzin by viewModel.selectedMuezzin.collectAsState()
                            val customMuezzin by viewModel.customMuezzin.collectAsState()
                            val overlayPlayerState by viewModel.adhanPlayerState.collectAsState()
                            val advSettings by viewModel.adhanSettings.collectAsState()

                            // Flip-phone face-down to silence active overlay / preview Adhan
                            androidx.compose.runtime.DisposableEffect(advSettings.flipToSilence, overlayPlayerState.isPlaying) {
                                val sm = getSystemService(Context.SENSOR_SERVICE) as? android.hardware.SensorManager
                                val accel = sm?.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)
                                var sawFaceUp = false
                                var faceDownSince = 0L
                                val listener = if (advSettings.flipToSilence && overlayPlayerState.isPlaying && accel != null) {
                                    object : android.hardware.SensorEventListener {
                                        override fun onSensorChanged(event: android.hardware.SensorEvent?) {
                                            val z = event?.values?.getOrNull(2) ?: return
                                            if (z > 6.5f) {
                                                sawFaceUp = true
                                                faceDownSince = 0L
                                            } else if (sawFaceUp && z < -7.2f) {
                                                val now = System.currentTimeMillis()
                                                if (faceDownSince == 0L) faceDownSince = now
                                                else if (now - faceDownSince >= 400L) {
                                                    viewModel.stopAdhanPreview()
                                                }
                                            } else {
                                                faceDownSince = 0L
                                            }
                                        }
                                        override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) = Unit
                                    }
                                } else null
                                if (listener != null && accel != null) {
                                    sm?.registerListener(listener, accel, android.hardware.SensorManager.SENSOR_DELAY_NORMAL)
                                }
                                onDispose {
                                    if (listener != null) sm?.unregisterListener(listener)
                                }
                            }

                            val lastReadProgress by viewModel.lastRead.collectAsState()
                            val isVoiceAudibleNow =
                                servicePlaybackState.isAudioStarted || overlayPlayerState.isPlaying
                            val isVoiceBufferingNow =
                                (servicePlaybackState.isActive && !servicePlaybackState.isAudioStarted) ||
                                    overlayPlayerState.isBuffering
                            val livePosMs = if (servicePlaybackState.isActive) {
                                servicePlaybackState.positionMs
                            } else {
                                overlayPlayerState.positionMs
                            }
                            val liveDurMs = if (servicePlaybackState.isActive) {
                                servicePlaybackState.durationMs
                            } else {
                                overlayPlayerState.durationMs
                            }

                            AdhanLiveOverlayScreen(
                                prayerType = prayerType,
                                schedule = prayerSchedule,
                                muezzinName = if (customMuezzin.isEnabled && customMuezzin.filePath.isNotEmpty()) customMuezzin.name else selectedMuezzin.nameArabic,
                                isPlaying = isVoiceAudibleNow,
                                isBuffering = isVoiceBufferingNow,
                                audioPositionMs = livePosMs,
                                audioDurationMs = liveDurMs,
                                isPostAdhanDuaa = servicePlaybackState.isActive && servicePlaybackState.isPostAdhan,
                                postCompletionSecondsRemaining = postCompletionCountdownSeconds,
                                wallpaperStyle = advSettings.wallpaperStyle,
                                onStopAdhan = {
                                    postCompletionCountdownSeconds = null
                                    viewModel.stopAdhanPreview()
                                },
                                onDismiss = {
                                    postCompletionCountdownSeconds = null
                                    viewModel.closeAdhanOverlay()
                                    updateLockScreenAdhanWindowFlags(false)
                                    if (launchedForAdhanOverlayState.value) {
                                        launchedForAdhanOverlayState.value = false
                                        try { moveTaskToBack(true) } catch (_: Exception) {}
                                        if (intent?.action == com.example.prayer.PrayerAlarmReceiver.ACTION_OPEN_ADHAN_OVERLAY) {
                                            try { finish() } catch (_: Exception) {}
                                        }
                                    }
                                },
                                onNavigateToQibla = {
                                    launchedForAdhanOverlayState.value = false
                                    viewModel.closeAdhanOverlay()
                                    updateLockScreenAdhanWindowFlags(false)
                                    screenStack = screenStack + QuranScreen.Qibla
                                },
                                onStartPrayer = {
                                    launchedForAdhanOverlayState.value = false
                                    viewModel.closeAdhanOverlay()
                                    updateLockScreenAdhanWindowFlags(false)
                                    screenStack = screenStack + QuranScreen.Adhkar(AdhkarCategory.AFTER_PRAYER)
                                },
                                onStartQuranReading = {
                                    launchedForAdhanOverlayState.value = false
                                    val targetSurah = lastReadProgress?.surahNumber ?: 1
                                    val targetAyah = lastReadProgress?.ayahNumber ?: 1
                                    viewModel.closeAdhanOverlay()
                                    updateLockScreenAdhanWindowFlags(false)
                                    viewModel.loadSurah(targetSurah, targetAyah)
                                    screenStack = screenStack + QuranScreen.Reader(targetSurah, targetAyah)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
