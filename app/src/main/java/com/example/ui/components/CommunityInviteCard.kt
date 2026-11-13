package com.example.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.community.CommunityRepository
import com.example.community.CommunityStats
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.IslamicGreenDark
import com.example.ui.theme.NightGold
import com.example.ui.theme.QuranGold
import com.example.ui.theme.QuranGoldDark
import com.example.ui.theme.TajawalFontFamily
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * An extraordinary, visually stunning Card combining:
 * 1. Live Interactive Ummah / Community Counter with glowing Islamic sacred geometry animations.
 * 2. Optical-illusion rotating geometry and dynamic shimmer effects.
 * 3. Dedicated one-tap Invite & Share buttons (WhatsApp, Facebook, Copy Link, Native ShareSheet).
 * 4. Daily Presence Check-in ("سجل حضورك في ركب الذاكرين") with celebration ripple.
 */
@Composable
fun CommunityInviteCard(
    stats: CommunityStats,
    communityRepo: CommunityRepository,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showDetailSheet by remember { mutableStateOf(false) }
    var celebrationVisible by remember { mutableStateOf(false) }

    // Infinite animations for visual spectacle
    val infiniteTransition = rememberInfiniteTransition(label = "community_visual_illusion")
    
    // Rotating sacred geometry
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sacred_geometry_rotation"
    )

    // Pulsing radar ripple
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    // Shimmer glow wave
    val shimmerOffset by infiniteTransition.animateFloat(
        initialValue = -300f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_glow"
    )

    val arabicFormat = remember { NumberFormat.getNumberInstance(Locale("ar")) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("community_invite_card"),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            IslamicGreenDark,
                            Color(0xFF092917),
                            Color(0xFF05170D)
                        )
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            QuranGold.copy(alpha = 0.8f),
                            Color(0xFF8A6C1D).copy(alpha = 0.3f),
                            QuranGold.copy(alpha = 0.7f)
                        )
                    ),
                    shape = RoundedCornerShape(26.dp)
                )
        ) {
            // Optical Illusion & Sacred Geometry Canvas Background
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(26.dp))
            ) {
                val centerOffset = Offset(size.width * 0.85f, size.height * 0.28f)
                val starRadius = size.minDimension * 0.45f

                // Subtle animated Islamic Star (8 points)
                rotate(degrees = rotationAngle, pivot = centerOffset) {
                    val starPath = Path()
                    val points = 8
                    for (i in 0 until points * 2) {
                        val angle = (i * PI / points).toFloat()
                        val r = if (i % 2 == 0) starRadius else starRadius * 0.55f
                        val x = centerOffset.x + r * cos(angle)
                        val y = centerOffset.y + r * sin(angle)
                        if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
                    }
                    starPath.close()

                    drawPath(
                        path = starPath,
                        color = QuranGold.copy(alpha = 0.045f),
                        style = Stroke(width = 1.5f)
                    )
                }

                // Inner sacred circle
                rotate(degrees = -rotationAngle * 0.7f, pivot = centerOffset) {
                    drawCircle(
                        color = QuranGold.copy(alpha = 0.035f),
                        radius = starRadius * 0.75f,
                        center = centerOffset,
                        style = Stroke(width = 1.2f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header: Badge & Live Active Beacon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Live Beacon Chip
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF0D3C23).copy(alpha = 0.85f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            IslamicGreen.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            // Pulsing Dot
                            Box(contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size((10 * pulseScale).dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF25D366).copy(alpha = 0.35f))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF25D366))
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "مباشر: ${arabicFormat.format(stats.activeNow)} قارئاً وذاكراً",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFFE0FFE9)
                            )
                        }
                    }

                    // Community Badge
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = QuranGold.copy(alpha = 0.18f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            QuranGold.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Groups,
                                contentDescription = null,
                                tint = QuranGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "أمة الفرقان",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = QuranGold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // The Grand Visual Counter Section
                Text(
                    text = "عائلة الفرقان بلس حول العالم",
                    fontFamily = TajawalFontFamily,
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.75f)
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${arabicFormat.format(stats.totalUsers)}+",
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 38.sp,
                        color = QuranGold,
                        lineHeight = 44.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "مستخدم ينتفع بالقرآن والذكر",
                        fontFamily = TajawalFontFamily,
                        fontSize = 13.sp,
                        color = Color(0xFFE2EDDF),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Daily Khatma Progress Bar
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "📖 الختمة الجماعية اليومية",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "(${stats.dailyKhatmasCompleted} ختمة أُنجزت)",
                                    fontFamily = TajawalFontFamily,
                                    fontSize = 11.sp,
                                    color = QuranGold
                                )
                            }
                            Text(
                                text = "${(stats.khatmaProgressPercent * 100).toInt()}%",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = QuranGold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Glowing Progress Bar
                        LinearProgressIndicator(
                            progress = { stats.khatmaProgressPercent },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50)),
                            color = QuranGold,
                            trackColor = Color(0xFF144D2F)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Check-in / Presence Button ("سجل حضورك في ركب الذاكرين")
                if (!stats.isCheckedInToday) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Transparent,
                        border = androidx.compose.foundation.BorderStroke(
                            1.2.dp,
                            QuranGold.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val success = communityRepo.checkInToday()
                                if (success) {
                                    celebrationVisible = true
                                }
                            }
                            .testTag("community_check_in_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            QuranGoldDark.copy(alpha = 0.25f),
                                            Color(0xFF0F4E2D).copy(alpha = 0.5f),
                                            QuranGoldDark.copy(alpha = 0.25f)
                                        )
                                    )
                                )
                                .padding(vertical = 11.dp, horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "🤲",
                                    fontSize = 16.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "سجّل حضورك في ركب الذاكرين اليوم (+١)",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFFFFFAEE)
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF134529).copy(alpha = 0.6f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            Color(0xFF25D366).copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF25D366),
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "تم تسجيل حضورك اليوم في ميزان حسناتك ✨ تقبل الله طاعتكم",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = Color(0xFFE2FFE9)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Divider line with Islamic Ornament
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, QuranGold.copy(alpha = 0.4f))
                                )
                            )
                    )
                    Text(
                        text = " ۞ الدال على الخير كفاعله ۞ ",
                        fontFamily = AmiriFontFamily,
                        fontSize = 13.sp,
                        color = QuranGold,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(QuranGold.copy(alpha = 0.4f), Color.Transparent)
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Fast Social Share Actions Grid (WhatsApp, Facebook, Copy Link, Native Sheet)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 1. WhatsApp Button
                    SocialShareActionButton(
                        title = "واتساب",
                        iconEmoji = "💬",
                        bgBrush = Brush.linearGradient(
                            listOf(Color(0xFF25D366), Color(0xFF128C7E))
                        ),
                        onClick = { communityRepo.shareToWhatsApp(context) },
                        modifier = Modifier.weight(1f),
                        testTag = "share_whatsapp_btn"
                    )

                    // 2. Facebook Button
                    SocialShareActionButton(
                        title = "فيسبوك",
                        iconEmoji = "🌐",
                        bgBrush = Brush.linearGradient(
                            listOf(Color(0xFF1877F2), Color(0xFF0D5BB5))
                        ),
                        onClick = { communityRepo.shareToFacebook(context) },
                        modifier = Modifier.weight(1f),
                        testTag = "share_facebook_btn"
                    )

                    // 3. Copy Link Button
                    SocialShareActionButton(
                        title = "نسخ الرابط",
                        iconEmoji = "📋",
                        bgBrush = Brush.linearGradient(
                            listOf(Color(0xFFD4AF37), Color(0xFF997A1E))
                        ),
                        onClick = { communityRepo.copyShareLink(context) },
                        modifier = Modifier.weight(1f),
                        testTag = "share_copy_link_btn"
                    )

                    // 4. More Apps Button
                    SocialShareActionButton(
                        title = "المزيد",
                        iconEmoji = "🚀",
                        bgBrush = Brush.linearGradient(
                            listOf(Color(0xFF2C3E50), Color(0xFF1A252F))
                        ),
                        onClick = { communityRepo.shareGeneral(context) },
                        modifier = Modifier.weight(0.9f),
                        testTag = "share_more_apps_btn"
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Footer banner for Hasana Multiplier details
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.05f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDetailSheet = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = QuranGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "حاسبة أجر الصدقة الجارية ومضاعفة الحسنات",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = Color(0xFFFFFAEE)
                            )
                        }
                        Text(
                            text = "عرض التفاصيل ◀",
                            fontFamily = TajawalFontFamily,
                            fontSize = 11.sp,
                            color = QuranGold
                        )
                    }
                }
            }
        }
    }

    // Hasana & Community Details BottomSheet
    if (showDetailSheet) {
        CommunityInviteModalSheet(
            stats = stats,
            communityRepo = communityRepo,
            onDismiss = { showDetailSheet = false }
        )
    }
}

@Composable
private fun SocialShareActionButton(
    title: String,
    iconEmoji: String,
    bgBrush: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .background(bgBrush)
                .padding(vertical = 10.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = iconEmoji,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityInviteModalSheet(
    stats: CommunityStats,
    communityRepo: CommunityRepository,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    var friendsCount by remember { mutableIntStateOf(5) }

    val arabicFormat = remember { NumberFormat.getNumberInstance(Locale("ar")) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "🌟 فضل نشر القرآن ودعوة الأصدقاء",
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = QuranGold.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "صدقة جارية",
                        fontFamily = TajawalFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = QuranGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hadith Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ),
                border = CardDefaults.outlinedCardBorder(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "«مَنْ دَلَّ عَلَى خَيْرٍ فَلَهُ مِثْلُ أَجْرِ فَاعِلِهِ»",
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "كل حرف يقرأه من تدعوه، وكل ركعة يؤديها، وكل تسبيحة يسبحها.. يُكتب لك مثل أجرها تماماً دون أن ينقص من أجورهم شيء!",
                        fontFamily = TajawalFontFamily,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Interactive Hasana Calculator
            Text(
                text = "🧮 حاسبة الحسنات التقديرية بدعوة أصدقائك:",
                fontFamily = TajawalFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1, 3, 5, 10, 25).forEach { count ->
                    val isSelected = friendsCount == count
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) QuranGold else Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { friendsCount = count }
                    ) {
                        Text(
                            text = "$count أصدقاء",
                            fontFamily = TajawalFontFamily,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 11.sp,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Calculation Result
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = IslamicGreen.copy(alpha = 0.08f),
                border = androidx.compose.foundation.BorderStroke(1.dp, IslamicGreen.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val estimatedAyahs = friendsCount * 50
                    val estimatedHasanat = friendsCount * 15000L
                    Text(
                        text = "إذا قرأ كل صديق صفحة واحدة فقط يومياً:",
                        fontFamily = TajawalFontFamily,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "+${arabicFormat.format(estimatedHasanat)} حسنة يومياً في ميزانك!",
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = QuranGold
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Direct Share Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF25D366),
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            communityRepo.shareToWhatsApp(context)
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(text = "💬", fontSize = 16.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "مشاركة عبر واتساب",
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.White
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF1877F2),
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            communityRepo.shareToFacebook(context)
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(text = "🌐", fontSize = 16.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "مشاركة عبر فيسبوك",
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = CardDefaults.outlinedCardBorder(),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        communityRepo.copyShareLink(context)
                        onDismiss()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "نسخ رابط ورسالة الدعوة بالكامل",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
