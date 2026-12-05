package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RevelationType
import com.example.data.repository.QuranStaticData
import com.example.ui.components.SurahItemCard
import com.example.ui.components.formatArabicNumber
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.QuranGold
import com.example.ui.theme.TajawalFontFamily
import com.example.ui.viewmodel.QuranViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahIndexScreen(
    viewModel: QuranViewModel,
    onBack: () -> Unit,
    onNavigateToReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onNavigateToMushafPages: (page: Int) -> Unit = {},
    onNavigateToSearch: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val surahs = viewModel.allSurahs
    val lastRead by viewModel.lastRead.collectAsState()
    val selectedTabIndex by viewModel.homeSelectedTabIndex.collectAsState()
    val filterQuery by viewModel.homeFilterQuery.collectAsState()
    var revelationFilter by remember { mutableIntStateOf(0) } // 0=الكل, 1=مكية, 2=مدنية

    val filteredSurahs = remember(surahs, filterQuery, revelationFilter) {
        val byRev = when (revelationFilter) {
            1 -> surahs.filter { it.revelationType == RevelationType.MAKKI }
            2 -> surahs.filter { it.revelationType == RevelationType.MADANI }
            else -> surahs
        }
        if (filterQuery.isBlank()) byRev
        else {
            val normalized = QuranStaticData.normalizeArabic(filterQuery)
            byRev.filter {
                QuranStaticData.normalizeArabic(it.nameArabic).contains(normalized) ||
                    it.nameEnglish.contains(filterQuery, ignoreCase = true) ||
                    it.number.toString() == filterQuery.trim()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "القرآن الكريم • فهرس السور",
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "١١٤ سورة مباركة • ٣٠ جزءاً • مصحف عثماني",
                            fontFamily = TajawalFontFamily,
                            fontSize = 11.sp,
                            color = QuranGold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("surah_index_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "الرجوع للصفحة الرئيسية",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val page = lastRead?.let { QuranStaticData.getSurah(it.surahNumber)?.startPage } ?: 1
                            onNavigateToMushafPages(page)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("surah_index_mushaf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = "فتح المصحف صفحة بصفحة",
                            tint = QuranGold
                        )
                    }
                    IconButton(
                        onClick = onNavigateToSearch,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("surah_index_adv_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "البحث المتقدم في الآيات والتفسير",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        modifier = modifier.testTag("surah_index_screen")
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Quick Resume Banner inside the Sacred Book Index
            lastRead?.let { progress ->
                item(key = "surah_index_resume_card") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("surah_index_continue_reading_card")
                            .clickable { onNavigateToReader(progress.surahNumber, progress.ayahNumber) },
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, QuranGold.copy(alpha = 0.55f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(IslamicGreen, Color(0xFF0A3E27))
                                    )
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoStories,
                                        contentDescription = null,
                                        tint = QuranGold,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "استئناف تلاوتك الحالية",
                                            fontFamily = TajawalFontFamily,
                                            fontSize = 11.sp,
                                            color = QuranGold
                                        )
                                        Text(
                                            text = "سورة ${progress.surahName} • آية ${formatArabicNumber(progress.ayahNumber)}",
                                            fontFamily = AmiriFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = QuranGold.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, QuranGold.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = "متابعة ➔",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFFFFF4D4),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Search Input
            item(key = "surah_index_search_box") {
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { viewModel.homeFilterQuery.value = it },
                    placeholder = {
                        Text(
                            text = "ابحث عن اسم السورة أو رقمها...",
                            fontFamily = TajawalFontFamily,
                            fontSize = 14.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (filterQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.homeFilterQuery.value = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "مسح البحث",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = QuranGold
                    ),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("surah_index_search_input")
                )
            }

            // Tabs: Surahs vs Juz
            item(key = "surah_index_tabs") {
                PrimaryTabRow(
                    selectedTabIndex = selectedTabIndex,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("surah_index_tab_row")
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { viewModel.homeSelectedTabIndex.value = 0 },
                        text = {
                            Text(
                                text = "فهرس السور (${filteredSurahs.size})",
                                fontFamily = TajawalFontFamily,
                                fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp
                            )
                        }
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { viewModel.homeSelectedTabIndex.value = 1 },
                        text = {
                            Text(
                                text = "فهرس الأجزاء (30 جزء)",
                                fontFamily = TajawalFontFamily,
                                fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp
                            )
                        }
                    )
                }
            }

            // Revelation Filter Chips (on Surahs tab)
            if (selectedTabIndex == 0) {
                item(key = "surah_revelation_filters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val chipOptions = listOf(
                            0 to "الكل (١١٤)",
                            1 to "مكية",
                            2 to "مدنية"
                        )
                        chipOptions.forEach { (id, label) ->
                            FilterChip(
                                selected = revelationFilter == id,
                                onClick = { revelationFilter = id },
                                label = {
                                    Text(
                                        text = label,
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = if (revelationFilter == id) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IslamicGreen.copy(alpha = 0.16f),
                                    selectedLabelColor = IslamicGreen
                                ),
                                modifier = Modifier.testTag("surah_filter_chip_$id")
                            )
                        }
                    }
                }
            }

            // List Content
            if (selectedTabIndex == 0) {
                if (filteredSurahs.isEmpty()) {
                    item(key = "surah_empty_state") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "📖",
                                fontSize = 40.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "لا توجد سورة مطابقة لبحثك",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            TextButton(
                                onClick = {
                                    viewModel.homeFilterQuery.value = ""
                                    revelationFilter = 0
                                }
                            ) {
                                Text(
                                    text = "إظهار جميع السور الـ ١١٤",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    items(filteredSurahs, key = { it.number }) { surah ->
                        SurahItemCard(
                            surah = surah,
                            onClick = { onNavigateToReader(surah.number, 1) }
                        )
                    }
                }
            } else {
                items(QuranStaticData.juzList, key = { it.juzNumber }) { juz ->
                    JuzItemCard(
                        juz = juz,
                        onClick = { onNavigateToReader(juz.startSurahNumber, juz.startAyahNumber) }
                    )
                }
            }
        }
    }
}
