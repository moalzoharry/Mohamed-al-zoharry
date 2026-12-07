package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.RoyalJeweledEmblem
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.QuranGold
import com.example.ui.theme.QuranGoldLight
import com.example.ui.theme.TajawalFontFamily
import kotlinx.coroutines.delay

/**
 * Grand Opening Splash Screen for "الفرقان بلس" (Al-Furqan Plus).
 * Features:
 * - Radiant animated Royal Pearl & Jewel Emblem
 * - Eye-comfortable Warm Champagne Gold illuminated Quranic Ayah:
 *   ﴿ وَنُنَزِّلُ مِنَ الْقُرْآنِ مَا هُوَ شِفَاءٌ وَرَحْمَةٌ لِّلْمُؤْمِنِينَ ۙ وَلَا يَزِيدُ الظَّالِمِينَ إِلَّا خَسَارًا ﴾ [الإسراء: ٨٢]
 * - Pure Waqf Ayah:
 *   ﴿ إِنَّمَا نُطْعِمُكُمْ لِوَجْهِ اللَّهِ لَا نُرِيدُ مِنكُمْ جَزَاءً وَلَا شُكُورًا ﴾ [الإنسان: ٩]
 * - Auto-forward to Home after delay, or instant bypass on click
 */
@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scaleAnim = remember { Animatable(0.96f) }
    val alphaAnim = remember { Animatable(0.92f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_glow")
    val glowIntensity by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "neon_glow"
    )

    // Soft, eye-soothing champagne & antique gold tones against deep emerald
    val soothingChampagneGold = Color(0xFFF7E29C)
    val warmIvoryGold = Color(0xFFFFF4D2)
    val mutedGoldCaption = Color(0xFFE5C97B)

    LaunchedEffect(Unit) {
        alphaAnim.animateTo(1f, animationSpec = tween(420))
        scaleAnim.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        delay(2600)
        onSplashFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("splash_screen")
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0F4A2F),
                        IslamicGreen,
                        Color(0xFF082D1C),
                        Color(0xFF03140C)
                    ),
                    radius = 1200f
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSplashFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 24.dp)
                .alpha(alphaAnim.value)
                .scale(scaleAnim.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // 1. Radiant Glowing Animated Pearl & Jewel App Emblem Logo
            RoyalJeweledEmblem(
                size = 152.dp,
                showHalo = true,
                enablePulse = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 2. App Name & Spiritual Tagline
            Text(
                text = "الْفُرْقَان بَلَس",
                fontFamily = AmiriFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                color = soothingChampagneGold,
                style = TextStyle(
                    shadow = Shadow(
                        color = QuranGold.copy(alpha = 0.65f * glowIntensity),
                        offset = Offset(0f, 0f),
                        blurRadius = 20f * glowIntensity
                    )
                )
            )

            Text(
                text = "Al-Furqan Plus • القرآن الكريم ومواقيت الصلاة والعبادات",
                fontFamily = TajawalFontFamily,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.85f),
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            // 3. ILLUMINATED QURANIC SANCTUARY CARD (آية الشفاء والرحمة + آية الوقف)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF041A10).copy(alpha = 0.72f),
                border = BorderStroke(
                    width = 1.4.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            QuranGold.copy(alpha = 0.25f),
                            soothingChampagneGold.copy(alpha = 0.82f * glowIntensity),
                            QuranGold.copy(alpha = 0.25f)
                        )
                    )
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = (10 * glowIntensity).dp,
                        shape = RoundedCornerShape(24.dp),
                        spotColor = QuranGold
                    )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = soothingChampagneGold,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "نُورٌ وَشِفَاءٌ وَوَقْفٌ خَالِصٌ لِلَّهِ تَعَالَى",
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = soothingChampagneGold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = soothingChampagneGold,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // PRIMARY HEALING & MERCY AYAH IN EYE-COMFORTABLE WARM CHAMPAGNE GOLD
                    Text(
                        text = "﴿ وَنُنَزِّلُ مِنَ الْقُرْآنِ مَا هُوَ شِفَاءٌ وَرَحْمَةٌ لِّلْمُؤْمِنِينَ ۙ وَلَا يَزِيدُ الظَّالِمِينَ إِلَّا خَسَارًا ﴾",
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        lineHeight = 35.sp,
                        textAlign = TextAlign.Center,
                        color = soothingChampagneGold,
                        style = TextStyle(
                            shadow = Shadow(
                                color = Color(0xFFD4AF37).copy(alpha = 0.55f * glowIntensity),
                                offset = Offset(0f, 0f),
                                blurRadius = 18f * glowIntensity
                            )
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "سورة الإسراء — الآية ٨٢",
                        fontFamily = TajawalFontFamily,
                        fontSize = 11.sp,
                        color = mutedGoldCaption,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    HorizontalDivider(
                        modifier = Modifier.fillMaxWidth(0.55f),
                        thickness = 0.8.dp,
                        color = QuranGold.copy(alpha = 0.35f)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // WAQF INTENTION AYAH IN SOFT WARM IVORY GOLD
                    Text(
                        text = "﴿ إِنَّمَا نُطْعِمُكُمْ لِوَجْهِ اللَّهِ لَا نُرِيدُ مِنكُمْ جَزَاءً وَلَا شُكُورًا ﴾",
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        lineHeight = 30.sp,
                        textAlign = TextAlign.Center,
                        color = warmIvoryGold,
                        style = TextStyle(
                            shadow = Shadow(
                                color = Color(0xFFD4AF37).copy(alpha = 0.4f * glowIntensity),
                                offset = Offset(0f, 0f),
                                blurRadius = 14f * glowIntensity
                            )
                        )
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "سورة الإنسان — الآية ٩",
                        fontFamily = TajawalFontFamily,
                        fontSize = 10.5.sp,
                        color = mutedGoldCaption.copy(alpha = 0.9f),
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // 4. Subtle loading & skip hint
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(
                    color = QuranGoldLight,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "جاري فتح التطبيق • اضغط على الشاشة للدخول فوراً",
                    fontFamily = TajawalFontFamily,
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }
        }
    }
}
