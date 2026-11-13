package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tasbih.PresetTasbihVoices
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.IslamicGreenDark
import com.example.ui.theme.IslamicGreenLight
import com.example.ui.theme.QuranGold
import com.example.ui.theme.TajawalFontFamily
import com.example.ui.viewmodel.QuranViewModel
import java.text.NumberFormat
import java.util.Locale

val presetTasbihat = listOf(
    "سُبْحَانَ اللَّهِ",
    "الْحَمْدُ لِلَّهِ",
    "لَا إِلَٰهَ إِلَّا اللَّهُ",
    "اللَّهُ أَكْبَرُ",
    "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
    "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
    "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ الْعَلِيِّ الْعَظِيمِ",
    "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
    "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
    "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasbihScreen(
    viewModel: QuranViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val soundManager = viewModel.tasbihSoundManager

    val selectedDhikr by viewModel.selectedTasbihDhikr.collectAsState()
    val count by viewModel.tasbihCount.collectAsState()
    val totalCount by viewModel.tasbihTotalCount.collectAsState()
    val cyclesCompleted by viewModel.tasbihCycles.collectAsState()
    val targetLimit by viewModel.tasbihTargetLimit.collectAsState()

    val isVibrationEnabled by soundManager.isVibrationEnabled.collectAsState()
    val vibrationIntensity by soundManager.vibrationIntensity.collectAsState()
    val isVoiceEnabled by soundManager.isVoiceEnabled.collectAsState()
    val selectedVoiceId by soundManager.selectedVoiceId.collectAsState()
    val customAudioName by soundManager.customAudioName.collectAsState()
    val customAudioPath by soundManager.customAudioFilePath.collectAsState()
    val isVolumeKeyEnabled by soundManager.isVolumeKeyTasbihEnabled.collectAsState()
    val isLockScreenEnabled by soundManager.isLockScreenTasbihEnabled.collectAsState()

    var isBlindTouchMode by remember { mutableStateOf(false) }

    BackHandler {
        if (isBlindTouchMode) {
            isBlindTouchMode = false
        } else {
            onBack()
        }
    }

    var customDhikrText by remember { mutableStateOf("") }
    var showCustomDhikrDialog by remember { mutableStateOf(false) }
    var showCustomTargetDialog by remember { mutableStateOf(false) }
    var customTargetInput by remember { mutableStateOf("500") }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showVoicePickerDialog by remember { mutableStateOf(false) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = getFileDisplayName(context, uri) ?: "ملف صوتي مخصص"
            val imported = soundManager.importAudioFromUri(uri, fileName)
            if (imported) {
                soundManager.setVoiceEnabled(true)
                Toast.makeText(context, "تم تحميل الصوت المخصص بنجاح: $fileName 🎵", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "تعذر قراءة الملف الصوتي المختار", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val buttonScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.5f),
        label = "tasbihScale"
    )

    val activeVoiceTitle = remember(selectedVoiceId, customAudioName) {
        if (selectedVoiceId == "custom_file" && customAudioName.isNotEmpty()) {
            "ملف الهاتف: $customAudioName"
        } else {
            PresetTasbihVoices.list.find { it.id == selectedVoiceId }?.titleArabic
                ?: PresetTasbihVoices.list.first().titleArabic
        }
    }

    if (isBlindTouchMode) {
        // FULL-SCREEN BLIND-TOUCH NIGHT TASBIH OVERLAY (Tap anywhere without looking!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF040906))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { viewModel.incrementTasbih() }
                )
                .padding(24.dp)
                .testTag("tasbih_blind_touch_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "🌙 وضع التسبيح الخاشع (بدون نظر)",
                    fontFamily = TajawalFontFamily,
                    fontSize = 13.sp,
                    color = QuranGold.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = selectedDhikr,
                    fontFamily = AmiriFontFamily,
                    fontSize = 26.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = NumberFormat.getNumberInstance(Locale.US).format(count),
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 72.sp,
                    color = IslamicGreenLight
                )
                if (targetLimit > 0) {
                    Text(
                        text = "من $targetLimit (الدورات: $cyclesCompleted)",
                        fontFamily = TajawalFontFamily,
                        fontSize = 15.sp,
                        color = QuranGold.copy(alpha = 0.8f)
                    )
                }
                Spacer(modifier = Modifier.height(32.dp))
                Text(
                    text = "المس أي مكان في الشاشة أو اضغط أزرار الصوت (+ / -) للتسبيح",
                    fontFamily = TajawalFontFamily,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.45f),
                    textAlign = TextAlign.Center
                )
            }

            OutlinedButton(
                onClick = { isBlindTouchMode = false },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
                    .testTag("exit_blind_touch_button")
            ) {
                Text(
                    text = "العودة لشاشة السبحة الكاملة",
                    fontFamily = TajawalFontFamily,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "السبحة الذكية والمسبحة الصوتية",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("tasbih_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "الرجوع"
                        )
                    }
                },
                actions = {
                    // Blind-touch dark mode
                    IconButton(
                        onClick = { isBlindTouchMode = true },
                        modifier = Modifier.testTag("tasbih_blind_mode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DarkMode,
                            contentDescription = "وضع اللمس الأعمى بالظلام",
                            tint = QuranGold
                        )
                    }

                    // Toggle vibration
                    IconButton(
                        onClick = { soundManager.setVibrationEnabled(!isVibrationEnabled) },
                        modifier = Modifier.testTag("tasbih_vibration_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Vibration,
                            contentDescription = if (isVibrationEnabled) "الاهتزاز مفعل" else "الاهتزاز معطل",
                            tint = if (isVibrationEnabled) IslamicGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Reset with confirmation
                    IconButton(
                        onClick = {
                            if (count > 0 || totalCount > 0) {
                                showResetConfirmDialog = true
                            }
                        },
                        modifier = Modifier.testTag("tasbih_reset_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "تصفير العداد",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        modifier = modifier.testTag("tasbih_screen")
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Dhikr selection carousel
            Text(
                text = "اختر صيغة التسبيح أو اكتب ذكراً مخصصاً:",
                fontFamily = TajawalFontFamily,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                textAlign = TextAlign.Right
            )

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(presetTasbihat) { _, dhikr ->
                    val isSelected = selectedDhikr == dhikr
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setTasbihDhikr(dhikr) },
                        label = {
                            Text(
                                text = dhikr,
                                fontFamily = AmiriFontFamily,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IslamicGreen.copy(alpha = 0.2f),
                            selectedLabelColor = IslamicGreen
                        )
                    )
                }

                item {
                    OutlinedButton(
                        onClick = { showCustomDhikrDialog = true },
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("add_custom_dhikr_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "ذكر مخصص",
                            fontFamily = TajawalFontFamily,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Active Dhikr Card Banner
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("active_dhikr_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = selectedDhikr,
                        fontFamily = AmiriFontFamily,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        lineHeight = 34.sp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (targetLimit == 0) IslamicGreen.copy(alpha = 0.15f) else QuranGold.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = if (targetLimit == 0) "الوضع: مفتوح ♾️" else "الهدف: $targetLimit تسبيحة",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (targetLimit == 0) IslamicGreen else QuranGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        if (cyclesCompleted > 0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "الدورات المكتملة: $cyclesCompleted",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Target Mode Selector Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TargetChip(
                    label = "مفتوح ♾️",
                    isSelected = targetLimit == 0,
                    onClick = { viewModel.setTasbihTarget(0) }
                )
                TargetChip(
                    label = "33",
                    isSelected = targetLimit == 33,
                    onClick = { viewModel.setTasbihTarget(33) }
                )
                TargetChip(
                    label = "100",
                    isSelected = targetLimit == 100,
                    onClick = { viewModel.setTasbihTarget(100) }
                )
                TargetChip(
                    label = "تحديد عدد ✏️",
                    isSelected = targetLimit !in listOf(0, 33, 100),
                    onClick = { showCustomTargetDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 4. BIG TACTILE BEAD / COUNTER CIRCLE
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .scale(buttonScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                IslamicGreenLight,
                                IslamicGreen,
                                IslamicGreenDark
                            )
                        )
                    )
                    .border(
                        width = 6.dp,
                        brush = Brush.sweepGradient(listOf(QuranGold, IslamicGreenLight, QuranGold)),
                        shape = CircleShape
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { viewModel.incrementTasbih() }
                    )
                    .testTag("tasbih_main_tap_button"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "اضغط للتسبيح",
                        fontFamily = TajawalFontFamily,
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = NumberFormat.getNumberInstance(Locale.US).format(count),
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (count > 9999) 40.sp else 52.sp,
                        color = Color.White
                    )

                    if (targetLimit > 0) {
                        Text(
                            text = "من $targetLimit",
                            fontFamily = TajawalFontFamily,
                            fontSize = 15.sp,
                            color = QuranGold
                        )
                    } else {
                        Text(
                            text = "كل 33: تنبيه تلقائي",
                            fontFamily = TajawalFontFamily,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 5. Controls: Decrement, Total Stats, Reset
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.decrementTasbih() },
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("tasbih_decrement_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "إنقاص واحدة (-1)",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "إجمالي التسبيح الكلي",
                        fontFamily = TajawalFontFamily,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = NumberFormat.getNumberInstance(Locale.US).format(totalCount),
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = IslamicGreen
                    )
                }

                IconButton(
                    onClick = { showResetConfirmDialog = true },
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("tasbih_reset_circular_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "تصفير",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 6. SMART COMPLETION VOICE & CUSTOM AUDIO FILE CARD
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp)
                    .testTag("tasbih_completion_voice_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, QuranGold.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(QuranGold.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = QuranGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "الذكر المسموع عند إتمام العدد",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "ينطق تلقائياً عند إتمام الهدف المحدد",
                                    fontFamily = TajawalFontFamily,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = isVoiceEnabled,
                            onCheckedChange = { soundManager.setVoiceEnabled(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = IslamicGreen)
                        )
                    }

                    AnimatedVisibility(visible = isVoiceEnabled) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showVoicePickerDialog = true }
                                    .testTag("open_tasbih_voice_picker")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "الصوت أو العبارة المختارة:",
                                            fontFamily = TajawalFontFamily,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = activeVoiceTitle,
                                            fontFamily = AmiriFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(
                                            onClick = { soundManager.previewVoice(selectedVoiceId) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.VolumeUp,
                                                contentDescription = "تجربة الصوت",
                                                tint = IslamicGreen,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = QuranGold.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = "تغيير ▾",
                                                fontFamily = TajawalFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = QuranGold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedButton(
                                onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upload_tasbih_audio_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FileUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = QuranGold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "تحميل ملف صوتي من الهاتف (MP3/WAV) 📁",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            // 7. VIBRATION INTENSITY & LOCK SCREEN / VOLUME KEY CONTROLS CARD
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp)
                    .testTag("tasbih_smart_controls_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "⚙️ التحكم الذكي بالاهتزاز وشاشة القفل:",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Vibration Intensity Selector
                    if (isVibrationEnabled) {
                        Text(
                            text = "شدة اهتزاز السبحة:",
                            fontFamily = TajawalFontFamily,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("LIGHT" to "ناعم خفيف", "MEDIUM" to "متوسط متوازن", "STRONG" to "قوي واضح").forEach { (key, label) ->
                                val isSelected = vibrationIntensity == key
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) IslamicGreen else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            soundManager.setVibrationIntensity(key)
                                            soundManager.performClickVibration()
                                        }
                                ) {
                                    Text(
                                        text = label,
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Volume Keys Tasbih Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "التسبيح بأزرار الصوت (+ / -) 🔊",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "سبّح بضغط أزرار رفع وخفض الصوت بدون نظر",
                                fontFamily = TajawalFontFamily,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isVolumeKeyEnabled,
                            onCheckedChange = { soundManager.setVolumeKeyTasbihEnabled(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = IslamicGreen)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Lock Screen Persistent Tasbih Bar Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مسبحة شاشة القفل المضيئة 🔒",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "يُظهر زر (+1 سبّح) مباشرة على شاشة القفل مع الاهتزاز والصوت",
                                fontFamily = TajawalFontFamily,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isLockScreenEnabled,
                            onCheckedChange = {
                                viewModel.setLockScreenTasbihEnabled(it)
                                Toast.makeText(
                                    context,
                                    if (it) "تم تفعيل مسبحة شاشة القفل بنجاح 🔒" else "تم إخفاء مسبحة شاشة القفل",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = IslamicGreen)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Quick Blind-Touch Night Mode button
                    Button(
                        onClick = { isBlindTouchMode = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF102A1B)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("enter_blind_touch_mode_button")
                    ) {
                        Icon(imageVector = Icons.Default.DarkMode, contentDescription = null, tint = QuranGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "تشغيل وضع التسبيح باللمس في الظلام (بدون نظر) 🌙",
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }

    // Dialog: Completion Voice Picker + Custom Audio Management
    if (showVoicePickerDialog) {
        AlertDialog(
            onDismissRequest = { showVoicePickerDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "🔊", fontSize = 20.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "قائمة الذكر المسموع عند إتمام العدد",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(PresetTasbihVoices.list, key = { it.id }) { voice ->
                        val isSelected = selectedVoiceId == voice.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) IslamicGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = if (isSelected) androidx.compose.foundation.BorderStroke(1.2.dp, IslamicGreen) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    soundManager.selectPresetVoice(voice.id)
                                    soundManager.previewVoice(voice.id)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RecordVoiceOver,
                                        contentDescription = null,
                                        tint = if (isSelected) IslamicGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = voice.titleArabic,
                                        fontFamily = AmiriFontFamily,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(
                                    onClick = { soundManager.previewVoice(voice.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "استماع",
                                        tint = QuranGold
                                    )
                                }
                            }
                        }
                    }

                    // Custom Audio File entry if uploaded
                    if (customAudioPath.isNotEmpty()) {
                        item {
                            val isSelected = selectedVoiceId == "custom_file"
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) QuranGold.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = if (isSelected) androidx.compose.foundation.BorderStroke(1.2.dp, QuranGold) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        soundManager.selectPresetVoice("custom_file")
                                        soundManager.previewVoice("custom_file")
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(
                                            imageVector = Icons.Default.AudioFile,
                                            contentDescription = null,
                                            tint = QuranGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "ملف الهاتف: $customAudioName",
                                                fontFamily = TajawalFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                            Text(
                                                text = "صوت محمل من جهازك",
                                                fontFamily = TajawalFontFamily,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row {
                                        IconButton(
                                            onClick = { soundManager.previewVoice("custom_file") },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "تشغيل", tint = IslamicGreen)
                                        }
                                        IconButton(
                                            onClick = { soundManager.clearCustomAudio() },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Upload from phone button inside dialog
                    item {
                        OutlinedButton(
                            onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(imageVector = Icons.Default.FileUpload, contentDescription = null, tint = QuranGold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "اختيار وتحميل ملف صوتي من الهاتف 📁",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showVoicePickerDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("تم الحفظ", fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Dialog: Custom Dhikr
    if (showCustomDhikrDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDhikrDialog = false },
            title = {
                Text(
                    text = "كتابة ذكر مخصص",
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "اكتب الذكر أو الدعاء الذي تود التسبيح به:",
                        fontFamily = TajawalFontFamily,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customDhikrText,
                        onValueChange = { customDhikrText = it },
                        placeholder = { Text("مثال: رَبِّ اغْفِرْ لِي وَتُبْ عَلَيَّ") },
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customDhikrText.isNotBlank()) {
                            viewModel.setTasbihDhikr(customDhikrText.trim())
                        }
                        showCustomDhikrDialog = false
                    }
                ) {
                    Text("حفظ واختيار")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDhikrDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Dialog: Custom Target
    if (showCustomTargetDialog) {
        AlertDialog(
            onDismissRequest = { showCustomTargetDialog = false },
            title = {
                Text(
                    text = "تحديد عدد التسبيح المستهدف",
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "أدخل أي عدد تريده (مثل 100 أو 300 أو 1000) ليهتز وينطق الذكر المسموع عند تمامه:",
                        fontFamily = TajawalFontFamily,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customTargetInput,
                        onValueChange = { customTargetInput = it.filter { char -> char.isDigit() } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val num = customTargetInput.toIntOrNull() ?: 0
                        if (num > 0) {
                            viewModel.setTasbihTarget(num)
                        }
                        showCustomTargetDialog = false
                    }
                ) {
                    Text("تعيين")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTargetDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Dialog: Reset Confirmation
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = {
                Text(
                    text = "تأكيد تصفير العداد",
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "هل أنت متأكد من تصفير العداد الحالي؟\nالعدد الحالي: $count\nالإجمالي الكلي: $totalCount",
                    fontFamily = TajawalFontFamily,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetTasbih(resetTotal = true)
                        showResetConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("تصفير الكل")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun TargetChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) IslamicGreen else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontFamily = TajawalFontFamily,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 12.sp,
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

private fun getFileDisplayName(context: Context, uri: Uri): String? {
    var result: String? = null
    if (uri.scheme == "content") {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) result = cursor.getString(index)
            }
        }
    }
    if (result == null) {
        result = uri.path?.substringAfterLast('/')
    }
    return result
}
