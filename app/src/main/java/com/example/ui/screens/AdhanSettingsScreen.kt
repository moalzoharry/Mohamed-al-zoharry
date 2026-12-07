package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.prayer.AdhanAlertMode
import com.example.prayer.AdhanAudioCacheManager
import com.example.prayer.AdhanSettingsStore
import com.example.prayer.AdhanVibrationDuration
import com.example.prayer.AdhanWallpaperStyle
import com.example.prayer.ImsakReminderMode
import com.example.prayer.LockScreenPrayerManager
import com.example.prayer.PrayerAlarmReceiver
import com.example.prayer.PrayerAlarmScheduler
import com.example.prayer.PrayerType
import com.example.prayer.PreAdhanReminderOption
import com.example.reminder.NotificationPolicyManager
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.QuranGold
import com.example.ui.theme.TajawalFontFamily
import com.example.ui.viewmodel.QuranViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdhanSettingsScreen(
    viewModel: QuranViewModel,
    onBack: () -> Unit,
    onOpenMuezzinSelector: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val schedule by viewModel.prayerSchedule.collectAsState()
    val advSettings by viewModel.adhanSettings.collectAsState()
    val selectedMuezzin by viewModel.selectedMuezzin.collectAsState()
    val customMuezzin by viewModel.customMuezzin.collectAsState()
    val adhanPlayerState by viewModel.adhanPlayerState.collectAsState()
    val lastRead by viewModel.lastRead.collectAsState()
    val notifPolicy by NotificationPolicyManager.observe(context).collectAsState()

    val configurablePrayers = AdhanSettingsStore.configurablePrayers
    var selectedPrayerId by rememberSaveable { mutableStateOf(PrayerType.FAJR.id) }
    val selectedPrayer = remember(selectedPrayerId) {
        configurablePrayers.firstOrNull { it.id == selectedPrayerId } ?: PrayerType.FAJR
    }
    val activeConfig = advSettings.configFor(selectedPrayer)
    val activeScheduleItem = schedule.items.firstOrNull { it.type == selectedPrayer }

    var showVibrationDropdown by remember { mutableStateOf(false) }
    var showPreAdhanSheet by remember { mutableStateOf(false) }
    var showWallpaperSheet by remember { mutableStateOf(false) }
    val preAdhanSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val wallpaperSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isLockScreenBarEnabled by remember {
        mutableStateOf(LockScreenPrayerManager.isEnabled(context))
    }

    var notificationsGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                NotificationManagerCompat.from(context).areNotificationsEnabled()
            }
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
        if (granted) {
            LockScreenPrayerManager.update(
                context = context,
                schedule = schedule,
                lastReadSurah = lastRead?.surahNumber ?: 1,
                lastReadAyah = lastRead?.ayahNumber ?: 1,
                lastReadSurahName = lastRead?.surahName ?: "الفاتحة",
                forceUpdate = true
            )
            Toast.makeText(context, "تم تفعيل إشعارات الصلاة وشاشة القفل بنجاح 🕌", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "يمكنك تفعيل الإشعارات من إعدادات النظام", Toast.LENGTH_LONG).show()
        }
    }

    var isBatteryUnrestricted by remember {
        mutableStateOf(
            try {
                val pm = context.getSystemService(PowerManager::class.java)
                pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
            } catch (_: Exception) {
                true
            }
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                } else {
                    NotificationManagerCompat.from(context).areNotificationsEnabled()
                }
                isBatteryUnrestricted = try {
                    val pm = context.getSystemService(PowerManager::class.java)
                    pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
                } catch (_: Exception) {
                    true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val headerEmerald = Color(0xFF0A5C3C)

    Scaffold(
        modifier = modifier.testTag("adhan_settings_screen"),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF07462E), headerEmerald)
                        )
                    )
            ) {
                // Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("adhan_settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "إعدادات الأذان",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color.White
                    )
                }

                // Prayer Tabs Strip (الفجر | الشروق | الظهر | العصر | المغرب | العشاء)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    configurablePrayers.forEach { prayer ->
                        val isSelected = prayer == selectedPrayer
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                                .clickable { selectedPrayerId = prayer.id }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("adhan_tab_${prayer.id}")
                        ) {
                            Text(
                                text = prayer.titleArabic,
                                fontFamily = TajawalFontFamily,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 15.sp,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.72f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) QuranGold else Color.Transparent)
                            )
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }

                // 0. NOTIFICATION PERMISSION & SAMSUNG / ONE UI DELIVERY CHECK
                if (!notificationsGranted || !isBatteryUnrestricted) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (!notificationsGranted) {
                                    Color(0xFFFEF3C7)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                }
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (!notificationsGranted) Color(0xFFF59E0B) else IslamicGreen.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (!notificationsGranted) Icons.Default.WarningAmber else Icons.Default.BatteryChargingFull,
                                        contentDescription = null,
                                        tint = if (!notificationsGranted) Color(0xFFB45309) else IslamicGreen,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (!notificationsGranted) {
                                            "تنبيه مهم: إذن الإشعارات غير مفعّل بعد"
                                        } else {
                                            "تحسين ظهور شريط الصلاة في الخلفية وعلى شاشة القفل"
                                        },
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (!notificationsGranted) Color(0xFF78350F) else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (!notificationsGranted) {
                                        "لن يظهر شريط الفرقان بلس في منطقة التنبيهات أو عند قفل الشاشة دون منح إذن الإشعارات."
                                    } else {
                                        "لضمان استمرار شريط الصلاة في منطقة التذكير تلقائياً بعد إعادة تشغيل الهاتف وعدم إيقافه في الخلفية، اختر «غير مقيد» من إعدادات البطارية للتطبيق."
                                    },
                                    fontFamily = TajawalFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = if (!notificationsGranted) Color(0xFF92400E) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!notificationsGranted) {
                                        Button(
                                            onClick = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                } else {
                                                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                    }
                                                    context.startActivity(intent)
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.testTag("grant_notifications_button")
                                        ) {
                                            Text(
                                                text = "تفعيل الإشعارات الآن",
                                                fontFamily = TajawalFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    } else if (!isBatteryUnrestricted) {
                                        Button(
                                            onClick = {
                                                val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                                try {
                                                    context.startActivity(batteryIntent)
                                                } catch (_: Exception) {
                                                    val detailsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                        data = Uri.fromParts("package", context.packageName, null)
                                                    }
                                                    try {
                                                        context.startActivity(detailsIntent)
                                                    } catch (_: Exception) {}
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.testTag("battery_unrestricted_button")
                                        ) {
                                            Text(
                                                text = "إعدادات البطارية (غير مقيد)",
                                                fontFamily = TajawalFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                            }
                                            try {
                                                context.startActivity(intent)
                                            } catch (_: Exception) {
                                                val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                    data = Uri.fromParts("package", context.packageName, null)
                                                }
                                                context.startActivity(fallback)
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = "إعدادات إشعارات النظام",
                                            fontFamily = TajawalFontFamily,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 1. PER-PRAYER ALERT ENABLE CARD (تشغيل منبه الأذان)
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = CardDefaults.outlinedCardBorder(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "تشغيل منبه الأذان (${selectedPrayer.titleArabic})",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (selectedPrayer == PrayerType.SUNRISE) {
                                            "تنبيه بنهاية وقت الفجر ودخول وقت الضحى"
                                        } else {
                                            activeConfig.alertMode.titleArabic
                                        },
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = activeConfig.isEnabled,
                                    onCheckedChange = { enabled ->
                                        viewModel.setPrayerAlertEnabled(selectedPrayer, enabled)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = IslamicGreen
                                    ),
                                    modifier = Modifier.testTag("adhan_enable_switch")
                                )
                            }

                            if (activeConfig.isEnabled && selectedPrayer.hasAdhan) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        AdhanAlertMode.FULL_ADHAN to "أذان كامل",
                                        AdhanAlertMode.TAKBEER_ONLY to "تكبيرات هادئة",
                                        AdhanAlertMode.NOTIFICATION_ONLY to "إشعار صامت"
                                    ).forEach { (mode, label) ->
                                        val selected = activeConfig.alertMode == mode
                                        FilterChip(
                                            selected = selected,
                                            onClick = { viewModel.setPrayerAlertMode(selectedPrayer, mode) },
                                            label = {
                                                Text(
                                                    text = label,
                                                    fontFamily = TajawalFontFamily,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = IslamicGreen.copy(alpha = 0.16f),
                                                selectedLabelColor = IslamicGreen
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. MANUAL TIME CORRECTIONS CARD (التصحيحات اليدوية)
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = CardDefaults.outlinedCardBorder(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "التصحيحات اليدوية",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (activeConfig.manualOffsetMinutes != 0) {
                                        IslamicGreen.copy(alpha = 0.15f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = activeConfig.manualOffsetMinutes != 0) {
                                            viewModel.setPrayerManualOffset(selectedPrayer, 0)
                                        }
                                        .testTag("adhan_offset_reset_button")
                                ) {
                                    Text(
                                        text = "إعادة التعيين",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (activeConfig.manualOffsetMinutes != 0) IslamicGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Prayer icon + Name + Live adjusted time
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = when (selectedPrayer) {
                                            PrayerType.FAJR, PrayerType.ISHA -> Icons.Default.DarkMode
                                            PrayerType.MAGHRIB, PrayerType.SUNSET -> Icons.Default.WbTwilight
                                            else -> Icons.Default.WbSunny
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        val timeDisplay = activeScheduleItem?.let {
                                            if (it.timeFormattedLong.isNotEmpty()) it.timeFormattedLong else it.timeFormatted12h
                                        } ?: "--:--"
                                        Text(
                                            text = "${selectedPrayer.titleArabic}  $timeDisplay",
                                            fontFamily = TajawalFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (activeConfig.manualOffsetMinutes != 0) {
                                            val sign = if (activeConfig.manualOffsetMinutes > 0) "+" else ""
                                            Text(
                                                text = "تعديل يدوي: $sign${activeConfig.manualOffsetMinutes} دقيقة",
                                                fontFamily = TajawalFontFamily,
                                                fontSize = 11.sp,
                                                color = IslamicGreen
                                            )
                                        }
                                    }
                                }

                                // Stepper [-   0   +]
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                viewModel.setPrayerManualOffset(selectedPrayer, activeConfig.manualOffsetMinutes + 1)
                                            },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .testTag("adhan_offset_plus")
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, IslamicGreen.copy(alpha = 0.5f)),
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Default.Add,
                                                        contentDescription = "تقديم دقيقة",
                                                        tint = IslamicGreen,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = activeConfig.manualOffsetMinutes.toString(),
                                            fontFamily = TajawalFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.widthIn(min = 34.dp)
                                        )

                                        IconButton(
                                            onClick = {
                                                viewModel.setPrayerManualOffset(selectedPrayer, activeConfig.manualOffsetMinutes - 1)
                                            },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .testTag("adhan_offset_minus")
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, IslamicGreen.copy(alpha = 0.5f)),
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Default.Remove,
                                                        contentDescription = "تأخير دقيقة",
                                                        tint = IslamicGreen,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. VOLUME, GRADUAL FADE-IN, VIBRATION, FLIP-TO-SILENCE, VOLUME KEYS CARD
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = CardDefaults.outlinedCardBorder(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Volume Header + Slider + Preview
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "حجم الصوت",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = IslamicGreen.copy(alpha = 0.14f),
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clickable {
                                                if (adhanPlayerState.isPlaying) {
                                                    viewModel.stopAdhanPreview()
                                                } else if (customMuezzin.isEnabled && customMuezzin.filePath.isNotEmpty()) {
                                                    viewModel.playCustomMuezzinPreview()
                                                } else {
                                                    viewModel.playMuezzinPreview(selectedMuezzin)
                                                }
                                            }
                                            .testTag("adhan_volume_preview_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (adhanPlayerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = "تجربة الصوت",
                                                tint = IslamicGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "${advSettings.volumePercent}%",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = IslamicGreen
                                )
                            }

                            Slider(
                                value = advSettings.volumePercent.toFloat(),
                                onValueChange = { viewModel.setAdhanVolumePercent(it.roundToInt()) },
                                valueRange = 0f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = IslamicGreen,
                                    activeTrackColor = IslamicGreen,
                                    inactiveTrackColor = IslamicGreen.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("adhan_volume_slider")
                            )

                            // Gradual Fade-In Bonus
                            AdhanSwitchRow(
                                title = "الصوت المتصاعد التدريجي",
                                subtitle = "يبدأ الصوت هادئاً ثم يرتفع تدريجياً لإيقاظ لطيف ومريح",
                                checked = advSettings.fadeInEnabled,
                                onCheckedChange = { checked ->
                                    viewModel.updateAdhanSettings { it.copy(fadeInEnabled = checked) }
                                },
                                testTag = "adhan_fade_in_switch"
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            // Vibration Duration Selector (وقت الاهتزاز)
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable { showVibrationDropdown = true }
                                        .padding(vertical = 6.dp)
                                        .testTag("adhan_vibration_row"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "وقت الاهتزاز",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = advSettings.vibrationDuration.titleArabic,
                                            fontFamily = TajawalFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = IslamicGreen
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showVibrationDropdown,
                                    onDismissRequest = { showVibrationDropdown = false }
                                ) {
                                    AdhanVibrationDuration.values().forEach { duration ->
                                        DropdownMenuItem(
                                            text = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = duration.titleArabic,
                                                        fontFamily = TajawalFontFamily,
                                                        fontWeight = if (duration == advSettings.vibrationDuration) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                    if (duration == advSettings.vibrationDuration) {
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IslamicGreen, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            },
                                            onClick = {
                                                viewModel.updateAdhanSettings { it.copy(vibrationDuration = duration) }
                                                showVibrationDropdown = false
                                            }
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            // Flip to Silence (اقلب لكتم الصوت)
                            AdhanSwitchRow(
                                title = "اقلب لكتم الصوت",
                                subtitle = "اقلب الهاتف على وجهه لإيقاف صوت الأذان فوراً",
                                checked = advSettings.flipToSilence,
                                onCheckedChange = { checked ->
                                    viewModel.updateAdhanSettings { it.copy(flipToSilence = checked) }
                                },
                                testTag = "adhan_flip_silence_switch"
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            // Stop with Volume Buttons vs Volume Control
                            AdhanSwitchRow(
                                title = "إيقاف الأذان عند الضغط على أزرار الصوت",
                                subtitle = "عند الإيقاف (الافتراضي): تتحكم أزرار تعلية وخفض الصوت في صوت الأذان حتى لو كان الهاتف مقفلاً",
                                checked = advSettings.stopWithVolumeKeys,
                                onCheckedChange = { checked ->
                                    viewModel.updateAdhanSettings { it.copy(stopWithVolumeKeys = checked) }
                                },
                                testTag = "adhan_volume_keys_stop_switch"
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            // Smart Stream Safety + Phone Alarm Volume Check
                            AdhanSwitchRow(
                                title = "حماية الصوت التلقائية من الكتم",
                                subtitle = "إذا كان صوت منبه الهاتف مكتوماً يحوّل الأذان لقناة الوسائط حتى تسمع صوت المؤذن دائماً",
                                checked = advSettings.smartAudioStreamSafety,
                                onCheckedChange = { checked ->
                                    viewModel.updateAdhanSettings { it.copy(smartAudioStreamSafety = checked) }
                                },
                                testTag = "adhan_smart_audio_safety_switch"
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedButton(
                                onClick = {
                                    AdhanAudioCacheManager.showSystemAlarmVolumePanel(context)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("adhan_settings_check_alarm_volume")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = null,
                                    tint = IslamicGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "فحص وضبط مستوى صوت المنبه في الهاتف 🔊",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // 4. FLOATING ALERT + LOCKSCREEN OVERLAY + DEDICATED FAJR ADHAN + POST-ADHAN DUAA VOICE
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = CardDefaults.outlinedCardBorder(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            AdhanSwitchRow(
                                title = "منبه الأذان العائم",
                                subtitle = "فتح شاشة الأذان بالخلفيات الإسلامية وأزرار الصلاة والقرآن عند دخول الوقت",
                                checked = advSettings.floatingAdhanEnabled,
                                onCheckedChange = { checked ->
                                    viewModel.updateAdhanSettings { it.copy(floatingAdhanEnabled = checked) }
                                },
                                testTag = "adhan_floating_switch"
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            AdhanSwitchRow(
                                title = "عدم مقاطعة الألعاب والفيديوهات أثناء الأذان",
                                subtitle = "عند التفعيل (موصى به): يصدح الأذان بصوت المؤذن مع إشعار لطيف دون إغلاق اللعبة أو الفيديو، وتظهر الخلفية الكاملة عند قفل الهاتف فقط",
                                checked = advSettings.doNotInterruptActiveApps,
                                onCheckedChange = { checked ->
                                    viewModel.updateAdhanSettings { it.copy(doNotInterruptActiveApps = checked) }
                                },
                                testTag = "adhan_no_interrupt_switch"
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            AdhanSwitchRow(
                                title = "إظهار خلفيات الأذان فوق شاشة القفل",
                                subtitle = "تضيء شاشة القفل تلقائياً بخلفية الأذان المختارة وتُغلق فور انتهاء الأذان تلقائياً",
                                checked = advSettings.wakeLockScreenOnAdhan,
                                onCheckedChange = { checked ->
                                    viewModel.updateAdhanSettings { it.copy(wakeLockScreenOnAdhan = checked) }
                                },
                                testTag = "adhan_wake_lockscreen_switch"
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            AdhanSwitchRow(
                                title = "تخصيص أذان الفجر تلقائياً",
                                subtitle = "تشغيل أذان الفجر المخصوص «الصلاة خير من النوم» لصلاة الفجر",
                                checked = advSettings.fajrDedicatedAdhan,
                                onCheckedChange = { checked ->
                                    viewModel.updateAdhanSettings { it.copy(fajrDedicatedAdhan = checked) }
                                },
                                testTag = "adhan_fajr_dedicated_switch"
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            AdhanSwitchRow(
                                title = "إشعار دعاء ما بعد الأذان تلقائياً",
                                subtitle = "إظهار دعاء «اللهم رب هذه الدعوة التامة» في تنبيه لطيف عقب الأذان",
                                checked = advSettings.autoPostAdhanDuaa,
                                onCheckedChange = { checked ->
                                    viewModel.updateAdhanSettings { it.copy(autoPostAdhanDuaa = checked) }
                                },
                                testTag = "adhan_post_duaa_switch"
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            AdhanSwitchRow(
                                title = "سماع دعاء ما بعد الأذان بصوت الشيخ الشعراوي 🎙️",
                                subtitle = "يتلو «اللهم رب هذه الدعوة التامة والصلاة القائمة...» صوتياً تلقائياً بعد انتهاء كل أذان",
                                checked = advSettings.postAdhanVoiceEnabled,
                                onCheckedChange = { checked ->
                                    viewModel.updateAdhanSettings { it.copy(postAdhanVoiceEnabled = checked) }
                                },
                                testTag = "adhan_post_voice_switch"
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedButton(
                                onClick = {
                                    viewModel.previewPostAdhanDuaa()
                                    Toast.makeText(context, "جاري تشغيل دعاء ما بعد الأذان بصوت الشيخ الشعراوي 🎙️", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("adhan_preview_shaarawy_duaa_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = IslamicGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "تجربة دعاء ما بعد الأذان (الشيخ الشعراوي) 🎙️",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // 5. PRE-ADHAN REMINDER CARD (التنبيه قبل الأذان)
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = CardDefaults.outlinedCardBorder(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPreAdhanSheet = true }
                            .testTag("adhan_pre_alert_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "التنبيه قبل الأذان (${selectedPrayer.titleArabic})",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "تذكير هادئ للوضوء والتهيؤ للصلاة قبل دخول وقتها",
                                    fontFamily = TajawalFontFamily,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = PreAdhanReminderOption.fromMinutes(activeConfig.preAdhanMinutes).titleArabic,
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = IslamicGreen
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 6. ADHAN WALLPAPER CARD (خلفية الأذان)
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = CardDefaults.outlinedCardBorder(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showWallpaperSheet = true }
                            .testTag("adhan_wallpaper_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.linearGradient(
                                                advSettings.wallpaperStyle.previewColors.map { Color(it) }
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Wallpaper,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "خلفية الأذان",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = advSettings.wallpaperStyle.titleArabic,
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 12.sp,
                                        color = IslamicGreen,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "سيتم تطبيق الخلفية على كل صلاة.",
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 7. MUEZZIN VOICE + LOCK SCREEN SHADE BAR TOGGLE
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = CardDefaults.outlinedCardBorder(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenMuezzinSelector() },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(QuranGold.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.RecordVoiceOver,
                                            contentDescription = null,
                                            tint = QuranGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "صوت المؤذن المعتمد",
                                            fontFamily = TajawalFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (customMuezzin.isEnabled && customMuezzin.filePath.isNotEmpty()) {
                                                customMuezzin.name
                                            } else {
                                                selectedMuezzin.nameArabic
                                            },
                                            fontFamily = TajawalFontFamily,
                                            fontSize = 12.sp,
                                            color = IslamicGreen,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = IslamicGreen.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = "تغيير",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = IslamicGreen,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            AdhanSwitchRow(
                                title = "إظهار شريط الصلاة في التنبيهات وشاشة القفل",
                                subtitle = "عدّ تنازلي مباشر للصلاة القادمة وأزرار المصحف والقبلة والأذكار",
                                checked = isLockScreenBarEnabled,
                                onCheckedChange = { enabled ->
                                    isLockScreenBarEnabled = enabled
                                    LockScreenPrayerManager.setEnabled(context, enabled)
                                    if (enabled) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            LockScreenPrayerManager.update(
                                                context = context,
                                                schedule = schedule,
                                                lastReadSurah = lastRead?.surahNumber ?: 1,
                                                lastReadAyah = lastRead?.ayahNumber ?: 1,
                                                lastReadSurahName = lastRead?.surahName ?: "الفاتحة",
                                                forceUpdate = true
                                            )
                                            Toast.makeText(context, "تم تفعيل شريط التنبيهات وشاشة القفل 🕌", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                testTag = "adhan_lock_screen_bar_switch"
                            )
                        }
                    }
                }

                // 8. DAILY YEAR-ROUND IMSAK ALERT (منبه الإمساك اليومي طوال العام)
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = QuranGold.copy(alpha = 0.09f)),
                        border = BorderStroke(1.dp, QuranGold.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("adhan_settings_imsak_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "🍽️ منبه الإمساك اليومي (طوال العام)",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "ينبهك قبل الفجر طوال السنة لمن يصوم الفرض أو التطوع",
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = schedule.imsakTimeFormattedLong.ifBlank { schedule.imsakTimeFormatted12h },
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color(0xFFB45309)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ImsakReminderMode.values().forEach { mode ->
                                    val selected = advSettings.imsakMode == mode
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            viewModel.updateAdhanSettings { it.copy(imsakMode = mode) }
                                        },
                                        label = {
                                            Text(
                                                text = mode.titleArabic,
                                                fontFamily = TajawalFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = IslamicGreen.copy(alpha = 0.16f),
                                            selectedLabelColor = IslamicGreen
                                        )
                                    )
                                }
                            }

                            if (advSettings.imsakMode != ImsakReminderMode.OFF) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "الموعد قبل أذان الفجر بـ:",
                                    fontFamily = TajawalFontFamily,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(5, 10, 15, 20, 30).forEach { mins ->
                                        val selected = advSettings.imsakOffsetMinutes == mins
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) QuranGold else MaterialTheme.colorScheme.surface,
                                            border = if (selected) null else CardDefaults.outlinedCardBorder(),
                                            modifier = Modifier.clickable {
                                                viewModel.updateAdhanSettings { it.copy(imsakOffsetMinutes = mins) }
                                            }
                                        ) {
                                            Text(
                                                text = "$mins دقائق",
                                                fontFamily = TajawalFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedButton(
                                onClick = {
                                    PrayerAlarmReceiver.showImsakNotificationNow(
                                        context = context,
                                        cityName = schedule.cityName,
                                        offsetMinutes = advSettings.imsakOffsetMinutes,
                                        isTest = true
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "🔔 تجربة تنبيه الإمساك الآن",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // 9. SMART NOTIFICATION AUTO-DISMISS + PERSISTENT WAQIAH & FRIDAY-EVE KAHF
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = CardDefaults.outlinedCardBorder(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("adhan_settings_notification_policy_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "🧹 الاختفاء الذكي للتنبيهات وبقاء السور المباركة",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "لتخفيف العبء عن شريط الإشعارات، تختفي التنبيهات العادية تلقائياً بعد المدة المختارة، ولا يبقى إلا تنبيها سورة الواقعة والكهف.",
                                fontFamily = TajawalFontFamily,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "مدة بقاء التنبيهات العادية قبل اختفائها:",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = IslamicGreen
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                NotificationPolicyManager.autoDismissOptions.forEach { (secs, label) ->
                                    val selected = notifPolicy.autoDismissSeconds == secs
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) IslamicGreen else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.clickable {
                                            NotificationPolicyManager.update(context) { it.copy(autoDismissSeconds = secs) }
                                        }
                                    ) {
                                        Text(
                                            text = label,
                                            fontFamily = TajawalFontFamily,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 11.sp,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            AdhanSwitchRow(
                                title = "💎 بقاء تنبيه سورة الواقعة يومياً (لا يختفي)",
                                subtitle = "يظهر مساءً ويبقى ظاهراً حتى تقرأها أو تغلقه بنفسك",
                                checked = notifPolicy.persistentWaqiahEnabled,
                                onCheckedChange = { checked ->
                                    NotificationPolicyManager.update(context) { it.copy(persistentWaqiahEnabled = checked) }
                                },
                                testTag = "policy_persistent_waqiah_switch"
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            AdhanSwitchRow(
                                title = "🕌 بقاء تنبيه سورة الكهف ليلة الجمعة (بعد عشاء الخميس)",
                                subtitle = "ينطلق تلقائياً بعد أذان عشاء الخميس حسب توقيت مدينتك ويبقى ظاهراً",
                                checked = notifPolicy.persistentKahfFridayEveEnabled,
                                onCheckedChange = { checked ->
                                    NotificationPolicyManager.update(context) { it.copy(persistentKahfFridayEveEnabled = checked) }
                                },
                                testTag = "policy_persistent_kahf_switch"
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { NotificationPolicyManager.showPersistentWaqiahNotification(context, isTest = true) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(text = "تجربة الواقعة 💎", fontFamily = TajawalFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { NotificationPolicyManager.showPersistentKahfNotification(context, isTest = true) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(text = "تجربة الكهف 🕌", fontFamily = TajawalFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    // PRE-ADHAN REMINDER BOTTOM SHEET
    if (showPreAdhanSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPreAdhanSheet = false },
            sheetState = preAdhanSheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "التنبيه قبل أذان ${selectedPrayer.titleArabic}",
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "اختر المدة المناسبة للتذكير قبل دخول وقت الصلاة",
                    fontFamily = TajawalFontFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))

                PreAdhanReminderOption.values().forEach { opt ->
                    val isSelected = activeConfig.preAdhanMinutes == opt.minutes
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) IslamicGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = if (isSelected) BorderStroke(1.5.dp, IslamicGreen) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                viewModel.setPrayerPreAdhanMinutes(selectedPrayer, opt.minutes)
                                showPreAdhanSheet = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = opt.titleArabic,
                                fontFamily = TajawalFontFamily,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 15.sp,
                                color = if (isSelected) IslamicGreen else MaterialTheme.colorScheme.onSurface
                            )
                            if (isSelected) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IslamicGreen)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        viewModel.applyPreAdhanToAllPrayers(activeConfig.preAdhanMinutes)
                        Toast.makeText(context, "تم تعميم التنبيه على جميع الصلوات", Toast.LENGTH_SHORT).show()
                        showPreAdhanSheet = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "تطبيق نفس المدة (${PreAdhanReminderOption.fromMinutes(activeConfig.preAdhanMinutes).titleArabic}) على جميع الصلوات",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    // ADHAN WALLPAPER BOTTOM SHEET
    if (showWallpaperSheet) {
        ModalBottomSheet(
            onDismissRequest = { showWallpaperSheet = false },
            sheetState = wallpaperSheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "اختيار خلفية الأذان",
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Text(
                    text = "سيتم تطبيق الخلفية على شاشة الأذان لجميع الصلوات",
                    fontFamily = TajawalFontFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))

                AdhanWallpaperStyle.values().forEach { style ->
                    val isSelected = advSettings.wallpaperStyle == style
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) IslamicGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = if (isSelected) BorderStroke(1.5.dp, IslamicGreen) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clickable {
                                viewModel.updateAdhanSettings { it.copy(wallpaperStyle = style) }
                                showWallpaperSheet = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Brush.linearGradient(style.previewColors.map { Color(it) }))
                                        .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = style.titleArabic,
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = style.subtitleArabic,
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IslamicGreen)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        showWallpaperSheet = false
                        viewModel.openAdhanOverlay(if (selectedPrayer.hasAdhan) selectedPrayer else PrayerType.DHUHR)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "معاينة شاشة الأذان الآن بالخلفية المختارة",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun AdhanSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                fontFamily = TajawalFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    fontFamily = TajawalFontFamily,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = IslamicGreen
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
