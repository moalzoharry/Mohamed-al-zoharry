package com.example.ui.screens

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.RoyalShareActionRow
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.QuranGold
import com.example.ui.theme.TajawalFontFamily
import kotlin.concurrent.thread
import kotlin.math.sin

enum class CardOpticalTheme(
    val nameArabic: String,
    val iconEmoji: String,
    val primaryGradient: List<Color>,
    val borderGradient: List<Color>,
    val jewelColor: Color,
    val textColor: Color
) {
    EMERALD_GOLD(
        nameArabic = "الزمرد والذهب الملكي",
        iconEmoji = "💎",
        primaryGradient = listOf(Color(0xFF042013), Color(0xFF0B4628), Color(0xFF042013)),
        borderGradient = listOf(Color(0xFFFFDF73), Color(0xFFD4AF37), Color(0xFF997A15)),
        jewelColor = Color(0xFF50C878),
        textColor = Color(0xFFFFF7D6)
    ),
    RUBY_DIAMONDS(
        nameArabic = "الياقوت والألماس",
        iconEmoji = "👑",
        primaryGradient = listOf(Color(0xFF2A080C), Color(0xFF5B111B), Color(0xFF2A080C)),
        borderGradient = listOf(Color(0xFFFFC0CB), Color(0xFFE0115F), Color(0xFFFFD700)),
        jewelColor = Color(0xFFE0115F),
        textColor = Color(0xFFFFF0F5)
    ),
    MIDNIGHT_SAPPHIRE(
        nameArabic = "الليالي النورانية (اللازورد)",
        iconEmoji = "🌌",
        primaryGradient = listOf(Color(0xFF08142B), Color(0xFF132B5B), Color(0xFF08142B)),
        borderGradient = listOf(Color(0xFF80D8FF), Color(0xFF00B0FF), Color(0xFFFFD700)),
        jewelColor = Color(0xFF00B0FF),
        textColor = Color(0xFFE1F5FE)
    ),
    ANDALUSIAN_TURQUOISE(
        nameArabic = "الفيروز الأندلسي",
        iconEmoji = "🕌",
        primaryGradient = listOf(Color(0xFF022B28), Color(0xFF085B55), Color(0xFF022B28)),
        borderGradient = listOf(Color(0xFF80CBC4), Color(0xFF26A69A), Color(0xFFFFD54F)),
        jewelColor = Color(0xFF4DB6AC),
        textColor = Color(0xFFE0F2F1)
    )
}

enum class OccasionCategory(
    val titleArabic: String,
    val defaultGreeting: String,
    val emoji: String
) {
    EID_FITR(
        titleArabic = "عيد الفطر المبارك",
        defaultGreeting = "تقبل الله منا ومنكم صالح الأعمال، وعيدكم مبارك سعيد وكل عام وأنتم إلى الله أقرب وعن النار أبعد وفي الجنة أسعد.",
        emoji = "🎉"
    ),
    EID_ADHA(
        titleArabic = "عيد الأضحى وعرفة",
        defaultGreeting = "أعاده الله عليكم باليمن والبركات، ورزقكم حج بيته الحرام وصالح الطاعات، وجعل أيامكم كلها تكبيراً وفرحاً وسلاماً.",
        emoji = "🕋"
    ),
    RAMADAN(
        titleArabic = "استقبال شهر رمضان",
        defaultGreeting = "مبارك عليكم شهر الرحمة والمغفرة والرضوان، نسأل الله أن يبارك لنا ولكم في أيامه ولياليه، وأن يرزقنا صيامه وقيامه وعتقاً من النيران.",
        emoji = "🏮"
    ),
    BLESSED_FRIDAY(
        titleArabic = "يوم الجمعة المباركة",
        defaultGreeting = "جمعة طيبة مباركة عامرة بالصلاة على الحبيب المصطفى ﷺ، ونوراً ما بين الجمعتين بتلاوة سورة الكهف الشريفة.",
        emoji = "✨"
    )
}

object IslamicTakbeerPlayer {
    private var isPlaying = false
    private var track: AudioTrack? = null

    fun toggleTakbeerChant(onStateChange: (Boolean) -> Unit) {
        if (isPlaying) {
            stop()
            onStateChange(false)
        } else {
            isPlaying = true
            onStateChange(true)
            thread {
                playHarmonicTakbeerChant()
                isPlaying = false
                onStateChange(false)
            }
        }
    }

    fun stop() {
        isPlaying = false
        try {
            track?.stop()
            track?.release()
            track = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun playHarmonicTakbeerChant() {
        val sampleRate = 22050
        val bufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferSize * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        track?.play()

        // Harmonic notes (Maqam Rast / Bayati spiritual chant cadence: C4, D4, E4, F4, G4)
        val melodyFrequencies = listOf(
            261.63, 293.66, 329.63, 261.63, // Allahu Akbar, Allahu Akbar
            329.63, 349.23, 392.00, 329.63, // Allahu Akbar, La Ilaha Illallah
            392.00, 349.23, 329.63, 293.66, 261.63 // Allahu Akbar, Wa Lillahil Hamd
        )

        val noteDurationMs = 380
        val numSamplesPerNote = (sampleRate * (noteDurationMs / 1000.0)).toInt()

        for (cycle in 0 until 3) {
            if (!isPlaying) break
            for (freq in melodyFrequencies) {
                if (!isPlaying) break
                val buffer = ShortArray(numSamplesPerNote)
                for (i in 0 until numSamplesPerNote) {
                    val angle = 2.0 * Math.PI * i / (sampleRate / freq)
                    // Harmonic overtone for resonant bell/chime quality
                    val sample = (sin(angle) * 0.7 + sin(angle * 2.0) * 0.2 + sin(angle * 3.0) * 0.1)
                    val envelope = if (i < 500) i / 500.0 else (numSamplesPerNote - i).toDouble() / numSamplesPerNote
                    buffer[i] = (sample * envelope * 24000).toInt().toShort()
                }
                track?.write(buffer, 0, buffer.size)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicGreetingCardsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf(OccasionCategory.EID_FITR) }
    var selectedTheme by remember { mutableStateOf(CardOpticalTheme.EMERALD_GOLD) }
    var senderName by remember { mutableStateOf("") }
    var recipientName by remember { mutableStateOf("") }
    var customMessage by remember { mutableStateOf("") }
    var isTakbeerPlaying by remember { mutableStateOf(false) }
    var takbeerCounter by remember { mutableIntStateOf(33) }

    DisposableEffect(Unit) {
        onDispose {
            IslamicTakbeerPlayer.stop()
        }
    }

    // 3D Optical Illusion Shimmer & Glint Animation
    val infiniteTransition = rememberInfiniteTransition(label = "3d_illusion")
    val glintRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glint_rotation"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "👑", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "محراب التهاني وتكبيرات العيد",
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = QuranGold
                            )
                            Text(
                                text = "بطاقات ملكية ثلاثية الأبعاد • إهداء ومشاركة",
                                fontFamily = TajawalFontFamily,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = QuranGold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. TAKBEERAT AL-EID ROYAL AUDIO & COUNTER CARD
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF081C12)),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, QuranGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(6.dp, RoundedCornerShape(20.dp))
                        .testTag("takbeerat_player_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "🕌", fontSize = 22.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "تكبيرات العيد المباركة كاملة",
                                        fontFamily = AmiriFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = QuranGold
                                    )
                                    Text(
                                        text = "الصيغة الشرعية الكبرى والمصرية الجامعة",
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                }
                            }

                            // Play / Stop Button
                            Surface(
                                shape = CircleShape,
                                color = if (isTakbeerPlaying) Color(0xFFE0115F) else QuranGold,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        IslamicTakbeerPlayer.toggleTakbeerChant { isTakbeerPlaying = it }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isTakbeerPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = "تشغيل التكبيرات",
                                        tint = Color.Black,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Full Takbeerat Text in Decorative Scroll Box
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Black.copy(alpha = 0.45f),
                            border = androidx.compose.foundation.BorderStroke(0.5.dp, QuranGold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "«اللهُ أَكْبَرُ، اللهُ أَكْبَرُ، اللهُ أَكْبَرُ، لاَ إِلَهَ إِلاَّ اللهُ، اللهُ أَكْبَرُ، اللهُ أَكْبَرُ، وَللهِ الْحَمْدُ.\n" +
                                            "اللهُ أَكْبَرُ كَبِيرًا، وَالْحَمْدُ للهِ كَثِيرًا، وَسُبْحَانَ اللهِ بُكْرَةً وَأَصِيلاً.\n" +
                                            "لاَ إِلَهَ إِلاَّ اللهُ وَحْدَهُ، صَدَقَ وَعْدَهُ، وَنَصَرَ عَبْدَهُ، وَأَعَزَّ جُنْدَهُ، وَهَزَمَ الأَحْزَابَ وَحْدَهُ.\n" +
                                            "لاَ إِلَهَ إِلاَّ اللهُ، وَلاَ نَعْبُدُ إِلاَّ إِيَّاهُ، مُخْلِصِينَ لَهُ الدِّينَ وَلَوْ كَرِهَ الْكَافِرُونَ.\n" +
                                            "اللَّهُمَّ صَلِّ عَلَى سَيِّدِنَا مُحَمَّدٍ، وَعَلَى آلِ سَيِّدِنَا مُحَمَّدٍ، وَعَلَى أَصْحَابِ سَيِّدِنَا مُحَمَّدٍ، وَعَلَى أَنْصَارِ سَيِّدِنَا مُحَمَّدٍ، وَعَلَى أَزْوَاجِ سَيِّدِنَا مُحَمَّدٍ، وَعَلَى ذُرِّيَّةِ سَيِّدِنَا مُحَمَّدٍ، وَسَلِّمْ تَسْلِيمًا كَثِيرًا»",
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 15.sp,
                                    lineHeight = 26.sp,
                                    textAlign = TextAlign.Center,
                                    color = Color(0xFFFFF6D6),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Takbeer Clicker / Counter
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "مرات التكبير: $takbeerCounter",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = QuranGold
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = QuranGold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { takbeerCounter++ }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = "✨", fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "كبِّر الآن (الله أكبر)",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color.Black
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. OCCASION CATEGORIES TABS
            item {
                Text(
                    text = "١. اختر المناسبة المباركة:",
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(OccasionCategory.values()) { cat ->
                        val isSelected = selectedCategory == cat
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, QuranGold) else null,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedCategory = cat }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = cat.emoji, fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = cat.titleArabic,
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // 3. OPTICAL THEMES SELECTOR
            item {
                Text(
                    text = "٢. اختر الطابع الفني والوهم البصري (أحجار كريمة وذهب):",
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(CardOpticalTheme.values()) { theme ->
                        val isSelected = selectedTheme == theme
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = theme.jewelColor.copy(alpha = 0.2f),
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isSelected) 2.dp else 0.5.dp,
                                color = if (isSelected) QuranGold else theme.jewelColor
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedTheme = theme }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = theme.iconEmoji, fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = theme.nameArabic,
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isSelected) QuranGold else MaterialTheme.colorScheme.onSurface
                                )
                                if (isSelected) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = QuranGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. PERSONALIZATION INPUTS
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = CardDefaults.outlinedCardBorder(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "٣. تخصيص الإهداء والأسماء:",
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = senderName,
                                onValueChange = { senderName = it },
                                label = { Text("إهداء من (اسمك)", fontFamily = TajawalFontFamily, fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = QuranGold,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                )
                            )
                            OutlinedTextField(
                                value = recipientName,
                                onValueChange = { recipientName = it },
                                label = { Text("إلى الغالي/ة (المرسل له)", fontFamily = TajawalFontFamily, fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = QuranGold,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = customMessage,
                            onValueChange = { customMessage = it },
                            label = { Text("نص التهنئة (أو اتركها للرسالة الملكية التلقائية)", fontFamily = TajawalFontFamily, fontSize = 11.sp) },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = QuranGold,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )
                    }
                }
            }

            // 5. THE 3D OPTICAL ILLUSION ROYAL CARD PREVIEW
            item {
                Text(
                    text = "٤. المعاينة الحية للبطاقة الملكية (جاهزة للمشاركة الفورية):",
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))

                val finalGreeting = customMessage.ifBlank { selectedCategory.defaultGreeting }
                val fromText = if (senderName.isNotBlank()) "من: $senderName" else ""
                val toText = if (recipientName.isNotBlank()) "إلى: $recipientName" else ""

                // 3D Visual Depth Layered Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(12.dp, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.radialGradient(selectedTheme.primaryGradient))
                        .border(
                            width = 2.dp,
                            brush = Brush.sweepGradient(selectedTheme.borderGradient),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top Golden Crown & Occasion Badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(text = "👑", fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = selectedCategory.titleArabic,
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = QuranGold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = selectedCategory.emoji, fontSize = 20.sp)
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "✨ عِيدُكُمْ مُبَارَكٌ وَكُلُّ عَامٍ وَأَنْتُمْ بِخَيْرٍ ✨",
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = selectedTheme.jewelColor
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Recipient Tag
                        if (toText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                border = androidx.compose.foundation.BorderStroke(0.5.dp, QuranGold.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "🌸 $toText",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        // Main Greeting Message
                        Text(
                            text = finalGreeting,
                            fontFamily = AmiriFontFamily,
                            fontSize = 17.sp,
                            lineHeight = 28.sp,
                            textAlign = TextAlign.Center,
                            color = selectedTheme.textColor,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Sender Tag
                        if (fromText.isNotBlank()) {
                            Text(
                                text = "✍️ $fromText",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = QuranGold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        // Sacred Islamic Footer
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.4f),
                            border = androidx.compose.foundation.BorderStroke(0.5.dp, QuranGold.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "🤲 «اللَّهُمَّ اغْفِرْ لِأَمْوَاتِنَا وَأَحْيَائِنَا وَاجْعَلْ أَيَّامَنَا كُلَّهَا رِضًا وَبَرَكَةً»",
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 13.sp,
                                    color = Color(0xFFFFE082),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "لا تنسوا الدعاء للمسلمين وقراءة الفاتحة لأرواحهم الطاهرة",
                                    fontFamily = TajawalFontFamily,
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 6. ROYAL SHARE ACTION ROW FOR THE CARD
                val shareText = buildString {
                    append("👑 ${selectedCategory.titleArabic} 👑\n")
                    append("✨ عِيدُكُمْ مُبَارَكٌ وَكُلُّ عَامٍ وَأَنْتُمْ بِخَيْرٍ ✨\n\n")
                    if (toText.isNotBlank()) append("$toText\n")
                    append("$finalGreeting\n")
                    if (fromText.isNotBlank()) append("\n$fromText\n")
                    append("\n🕌 تكبيرات العيد:\n«اللهُ أَكْبَرُ، اللهُ أَكْبَرُ، لاَ إِلَهَ إِلاَّ اللهُ، اللهُ أَكْبَرُ، اللهُ أَكْبَرُ، وَللهِ الْحَمْدُ»\n")
                }

                RoyalShareActionRow(
                    context = context,
                    shareContent = shareText,
                    title = "تهنئة ${selectedCategory.titleArabic}",
                    testTagPrefix = "greeting_card_share"
                )
            }
        }
    }
}
