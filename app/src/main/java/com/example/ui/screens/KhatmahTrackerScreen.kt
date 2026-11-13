package com.example.ui.screens

import android.content.Context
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CompletedKhatmah
import com.example.data.repository.QuranStaticData
import com.example.ui.components.RoyalShareActionRow
import com.example.ui.components.formatArabicNumber
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.QuranGold
import com.example.ui.theme.TajawalFontFamily
import com.example.ui.viewmodel.QuranViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KhatmahTrackerScreen(
    viewModel: QuranViewModel,
    onBack: () -> Unit,
    onNavigateToDuaaKhatm: () -> Unit,
    onNavigateToSurah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    val khatmahState by viewModel.khatmahState.collectAsState()

    var showCompleteKhatmahDialog by remember { mutableStateOf(false) }
    var khatmahNoteInput by remember { mutableStateOf("") }

    var showNewKhatmahDialog by remember { mutableStateOf(false) }
    var selectedPlanDays by remember { mutableStateOf(30) }

    var shareKhatmahInfo by remember { mutableStateOf<CompletedKhatmah?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "سجل وإحصائيات الختمات المباركة",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("khatmah_tracker_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "الرجوع"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        modifier = modifier.testTag("khatmah_tracker_screen")
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // 1. Royal Overall Statistics Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .testTag("khatmat_overall_stats_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, QuranGold.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(QuranGold.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = QuranGold,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "إجمالي الختمات المكتملة",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${formatArabicNumber(khatmahState.completedKhatmatCount)} ختمات مباركة 👑",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 20.sp,
                                        color = QuranGold
                                    )
                                }
                            }

                            Button(
                                onClick = onNavigateToDuaaKhatm,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "دعاء الختم 🤲",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Active Khatmah Progress Section
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "تقدم الختمة الحالية المستمرة:",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${(khatmahState.progressPercent * 100).toInt()}% (${formatArabicNumber(khatmahState.completedJuzSet.size)} / ٣٠ جزء)",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = IslamicGreen
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                LinearProgressIndicator(
                                    progress = { khatmahState.progressPercent },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp)),
                                    color = IslamicGreen,
                                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "المتبقي: ${formatArabicNumber(khatmahState.remainingJuzCount)} أجزاء • مرت ${formatArabicNumber(khatmahState.elapsedDays)} أيام",
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "الخطة: ${formatArabicNumber(khatmahState.targetDays)} يوماً",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp,
                                        color = QuranGold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Action Buttons: Finish Khatmah Now & New Plan
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showCompleteKhatmahDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("complete_khatmah_now_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "إتمام الختمة وتسجيلها 🌟",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }

                            OutlinedButton(
                                onClick = { showNewKhatmahDialog = true },
                                modifier = Modifier
                                    .weight(0.9f)
                                    .testTag("plan_new_khatmah_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "خطة ختمة جديدة",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            // 2. 30 Juz Checklist & Progress Header
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        text = "📖 قائمة أجزاء القرآن الثلاثين (اضغط للتحديد أو القراءة):",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // 30 Juz List Items
            val allJuzInfo = QuranStaticData.juzList
            items(allJuzInfo, key = { it.juzNumber }) { juz ->
                val isCompleted = khatmahState.completedJuzSet.contains(juz.juzNumber)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { viewModel.toggleKhatmahJuz(juz.juzNumber) }
                        .testTag("khatmah_juz_card_${juz.juzNumber}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCompleted) IslamicGreen.copy(alpha = 0.09f) else MaterialTheme.colorScheme.surface
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        width = 1.dp,
                        color = if (isCompleted) IslamicGreen.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            // Check Circle
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isCompleted) IslamicGreen else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isCompleted) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "تم",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text(
                                        text = "${juz.juzNumber}",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = juz.nameArabic,
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (isCompleted) IslamicGreen else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "يبدأ من سورة ${juz.startSurahName} (الآية ${juz.startAyahNumber})",
                                    fontFamily = TajawalFontFamily,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Read button
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.clickable {
                                onNavigateToSurah(juz.startSurahNumber, juz.startAyahNumber)
                            }
                        ) {
                            Text(
                                text = "قراءة الجزء 📖",
                                fontFamily = TajawalFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // 3. Completed Khatmat History Section
            if (khatmahState.completedKhatmatHistory.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "🏆 سجل الختمات السابقة المباركة (${khatmahState.completedKhatmatHistory.size} ختمة):",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                items(khatmahState.completedKhatmatHistory, key = { it.id }) { khatmah ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .testTag("completed_khatmah_item_${khatmah.id}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        border = CardDefaults.outlinedCardBorder()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Text(text = "👑", fontSize = 22.sp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = khatmah.title,
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = QuranGold
                                    )
                                    Text(
                                        text = "${khatmah.formatFormattedDate()} • استغرقت ${formatArabicNumber(khatmah.durationDays)} يوماً",
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (khatmah.note.isNotEmpty()) {
                                        Text(
                                            text = "«${khatmah.note}»",
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            IconButton(onClick = { shareKhatmahInfo = khatmah }) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "مشاركة شهادة الختم",
                                    tint = QuranGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog 1: Complete Khatmah Confirmation & Dedication
    if (showCompleteKhatmahDialog) {
        AlertDialog(
            onDismissRequest = { showCompleteKhatmahDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "👑", fontSize = 22.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "مبارك! إتمام وختم القرآن الكريم",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            },
            text = {
                Column {
                    Text(
                        text = "هنيئاً لك ختم كتاب الله عز وجل، نسأل الله أن يجعله شفيعاً لك يوم القيامة ونوراً في قلبك وقبرك.",
                        fontFamily = TajawalFontFamily,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = khatmahNoteInput,
                        onValueChange = { khatmahNoteInput = it },
                        label = { Text("إهداء أو ملاحظة الختمة (اختياري)", fontFamily = TajawalFontFamily) },
                        placeholder = { Text("مثال: إهداء لوالدي الكريم ولأرواح أموات المسلمين", fontFamily = TajawalFontFamily, fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newKhatmah = viewModel.completeCurrentKhatmah(khatmahNoteInput)
                        showCompleteKhatmahDialog = false
                        khatmahNoteInput = ""
                        Toast.makeText(context, "تم تسجيل الختمة المباركة بنجاح! هنيئاً لك 👑", Toast.LENGTH_LONG).show()
                        shareKhatmahInfo = newKhatmah
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("تأكيد الختمة والانتقال لدعاء الختم 🤲", fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCompleteKhatmahDialog = false }) {
                    Text("إلغاء", fontFamily = TajawalFontFamily)
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Dialog 2: Plan New Khatmah
    if (showNewKhatmahDialog) {
        AlertDialog(
            onDismissRequest = { showNewKhatmahDialog = false },
            title = {
                Text(
                    text = "تحديد خطة الختمة الجديدة",
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column {
                    Text(
                        text = "اختر المدة الزمنية المستهدفة لختم القرآن الكريم:",
                        fontFamily = TajawalFontFamily,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    listOf(
                        15 to "١٥ يوماً (بواقع جزأين يومياً)",
                        30 to "٣٠ يوماً (بواقع جزء واحد يومياً - سنة السلف)",
                        60 to "٦٠ يوماً (بواقع نصف جزء يومياً)",
                        90 to "٩٠ يوماً (ورد هادئ وتدبر)"
                    ).forEach { (days, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selectedPlanDays == days) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                )
                                .clickable { selectedPlanDays = days }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (selectedPlanDays == days) "🔘" else "⚪",
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = label,
                                fontFamily = TajawalFontFamily,
                                fontWeight = if (selectedPlanDays == days) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.startNewKhatmah(selectedPlanDays)
                        showNewKhatmahDialog = false
                        Toast.makeText(context, "بدأت خطة الختمة المباركة ($selectedPlanDays يوماً). بارك الله في وقتك ووردك!", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("بدء الخطة المباركة", fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewKhatmahDialog = false }) {
                    Text("إلغاء", fontFamily = TajawalFontFamily)
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Share Khatmah Royal Dialog
    shareKhatmahInfo?.let { khatmah ->
        val shareBody = StringBuilder()
            .append("👑 بحمد الله وتوفيقه تم إتمام ").append(khatmah.title).append(" في ").append(khatmah.durationDays).append(" يوماً!\n\n")
            .append("«اللَّهُمَّ ارْحَمْنِي بِالْقُرْآنِ وَاجْعَلْهُ لِي إِمَاماً وَنُوراً وَهُدًى وَرَحْمَةً»\n")
            .append(if (khatmah.note.isNotEmpty()) "الإهداء: ${khatmah.note}\n\n" else "\n")
            .append("من تطبيق القرآن الكريم والمؤذن 📖")
            .toString()

        AlertDialog(
            onDismissRequest = { shareKhatmahInfo = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "👑", fontSize = 22.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "شهادة إتمام ختمة القرآن الكريم",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            },
            text = {
                Column {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = QuranGold.copy(alpha = 0.1f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, QuranGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = shareBody,
                            fontFamily = AmiriFontFamily,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    RoyalShareActionRow(
                        context = context,
                        shareContent = shareBody,
                        title = "شهادة إتمام ختمة القرآن الكريم",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { shareKhatmahInfo = null }) {
                    Text("إغلاق", fontFamily = TajawalFontFamily)
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }
}
