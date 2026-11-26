package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.QuranGold
import com.example.ui.theme.QuranGoldLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated Royal Pearl & Jewel Quran Emblem.
 * Renders the jeweled Mushaf emblem inside a rounded-square golden bezel
 * adorned with animated luminous pearls, emeralds, rubies, diamonds,
 * a rotating metallic sweep shimmer, and twinkling star flares.
 */
@Composable
fun RoyalJeweledEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
    showHalo: Boolean = true,
    enablePulse: Boolean = true
) {
    val isCompact = size < 64.dp
    val cornerRadius = size * 0.24f
    val borderStrokeDp = if (isCompact) 2.2.dp else 4.5.dp
    val innerPadding = if (isCompact) 3.dp else 6.dp

    val infiniteTransition = rememberInfiniteTransition(label = "royal_jeweled_emblem")

    val shimmerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_angle"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = if (enablePulse) 1.035f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val sparklePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkle_phase"
    )

    Box(
        modifier = modifier
            .size(size)
            .scale(pulseScale),
        contentAlignment = Alignment.Center
    ) {
        if (showHalo) {
            val haloAlpha = 0.35f + 0.2f * ((sin(sparklePhase.toDouble()).toFloat() + 1f) * 0.5f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                QuranGoldLight.copy(alpha = haloAlpha),
                                IslamicGreen.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        val frameSize = if (showHalo) size * 0.84f else size
        val shape = RoundedCornerShape(cornerRadius)

        Box(
            modifier = Modifier
                .size(frameSize)
                .shadow(
                    elevation = if (isCompact) 6.dp else 18.dp,
                    shape = shape,
                    ambientColor = QuranGold,
                    spotColor = QuranGoldLight
                )
                .clip(shape)
                .background(Color(0xFF094730)),
            contentAlignment = Alignment.Center
        ) {
            // Core royal jeweled Quran artwork
            Image(
                painter = painterResource(id = R.drawable.ic_quran_pearl_crown_1795705829194),
                contentDescription = "شعار الفرقان بلس المرصع باللآلئ والجواهر",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .clip(RoundedCornerShape((cornerRadius - innerPadding).coerceAtLeast(4.dp)))
            )

            // Animated Gold Bezel, Pearls, Gemstones & Sparkle Overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val strokePx = borderStrokeDp.toPx()
                val crPx = cornerRadius.toPx()

                // 1. Diagonal glass light sweep across emblem face
                val sweepProgress = (shimmerAngle % 360f) / 360f
                val glintCenter = (sweepProgress * 2.2f - 0.6f) * w
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFFFFF8DC).copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        start = Offset(glintCenter - w * 0.35f, 0f),
                        end = Offset(glintCenter + w * 0.35f, h)
                    ),
                    cornerRadius = CornerRadius(crPx, crPx)
                )

                // 2. Rotating metallic 24k gold bevel frame
                val angleRad = Math.toRadians(shimmerAngle.toDouble())
                val startX = (w / 2f) + (w * 0.7f * cos(angleRad)).toFloat()
                val startY = (h / 2f) + (h * 0.7f * sin(angleRad)).toFloat()
                val endX = (w / 2f) - (w * 0.7f * cos(angleRad)).toFloat()
                val endY = (h / 2f) - (h * 0.7f * sin(angleRad)).toFloat()

                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFAA7C11),
                            QuranGoldLight,
                            Color(0xFFFFFBE6),
                            QuranGold,
                            Color(0xFF9E700A)
                        ),
                        start = Offset(startX, startY),
                        end = Offset(endX, endY)
                    ),
                    topLeft = Offset(strokePx / 2f, strokePx / 2f),
                    size = Size(w - strokePx, h - strokePx),
                    cornerRadius = CornerRadius(crPx, crPx),
                    style = Stroke(width = strokePx)
                )

                // 3. Outer Bezel Pearls & Precious Jewels (Corners & Edges)
                val inset = if (isCompact) strokePx * 0.95f else strokePx * 1.15f
                val jewelRadius = if (isCompact) w * 0.068f else w * 0.044f
                val pearlRadius = if (isCompact) w * 0.045f else w * 0.028f

                // Corner & Midpoint Jewels
                val left = inset
                val right = w - inset
                val top = inset
                val bottom = h - inset
                val midX = w / 2f
                val midY = h / 2f
                val cornerInset = inset + (crPx * 0.22f)

                // Mid-edge gemstones (Emerald & Ruby)
                drawJewel(Offset(midX, top), jewelRadius * 1.15f, Color(0xFF10B981), sparklePhase, 0f)
                drawJewel(Offset(midX, bottom), jewelRadius * 1.15f, Color(0xFF10B981), sparklePhase, 1.5f)
                drawJewel(Offset(left, midY), jewelRadius * 1.15f, Color(0xFFE11D48), sparklePhase, 0.8f)
                drawJewel(Offset(right, midY), jewelRadius * 1.15f, Color(0xFFE11D48), sparklePhase, 2.3f)

                // Corner sparkling Diamonds
                drawJewel(Offset(cornerInset, cornerInset), jewelRadius, Color(0xFFE0F7FA), sparklePhase, 0.4f)
                drawJewel(Offset(w - cornerInset, cornerInset), jewelRadius, Color(0xFFE0F7FA), sparklePhase, 1.9f)
                drawJewel(Offset(cornerInset, h - cornerInset), jewelRadius, Color(0xFFE0F7FA), sparklePhase, 2.8f)
                drawJewel(Offset(w - cornerInset, h - cornerInset), jewelRadius, Color(0xFFE0F7FA), sparklePhase, 1.1f)

                // Natural lustrous Pearls flanking every edge
                val edgeOffsets = if (isCompact) listOf(0.32f, 0.68f) else listOf(0.24f, 0.37f, 0.63f, 0.76f)
                edgeOffsets.forEachIndexed { idx, t ->
                    val px = left + (right - left) * t
                    val py = top + (bottom - top) * t
                    drawPearl(Offset(px, top), pearlRadius, sparklePhase + idx * 0.5f)
                    drawPearl(Offset(px, bottom), pearlRadius, sparklePhase + idx * 0.7f)
                    drawPearl(Offset(left, py), pearlRadius, sparklePhase + idx * 0.6f)
                    drawPearl(Offset(right, py), pearlRadius, sparklePhase + idx * 0.9f)
                }
            }
        }
    }
}

private fun DrawScope.drawPearl(
    center: Offset,
    radius: Float,
    phase: Float
) {
    // Subtle gold bezel ring
    drawCircle(
        color = Color(0xFFB8860B),
        radius = radius * 1.2f,
        center = center
    )
    // Pearl luminous spherical body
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
    // Shimmering white specular dot
    val gleamAlpha = 0.65f + 0.35f * ((sin(phase.toDouble()).toFloat() + 1f) * 0.5f)
    drawCircle(
        color = Color.White.copy(alpha = gleamAlpha),
        radius = radius * 0.32f,
        center = Offset(center.x - radius * 0.3f, center.y - radius * 0.3f)
    )
}

private fun DrawScope.drawJewel(
    center: Offset,
    radius: Float,
    gemColor: Color,
    sparklePhase: Float,
    phaseOffset: Float
) {
    // Gold prong setting
    drawCircle(
        color = Color(0xFFFFD54F),
        radius = radius * 1.28f,
        center = center
    )
    // Rich gemstone radial gradient
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.9f),
                gemColor,
                gemColor.copy(alpha = 0.7f)
            ),
            center = Offset(center.x - radius * 0.2f, center.y - radius * 0.2f),
            radius = radius * 1.2f
        ),
        radius = radius,
        center = center
    )

    // Animated 4-point diamond star flare
    val twinkle = ((sin((sparklePhase + phaseOffset).toDouble()).toFloat() + 1f) * 0.5f)
    if (twinkle > 0.25f) {
        val flareSize = radius * (1.4f + twinkle * 1.3f)
        val alpha = 0.35f + twinkle * 0.65f
        val starPath = Path().apply {
            moveTo(center.x, center.y - flareSize)
            lineTo(center.x + flareSize * 0.16f, center.y - flareSize * 0.16f)
            lineTo(center.x + flareSize, center.y)
            lineTo(center.x + flareSize * 0.16f, center.y + flareSize * 0.16f)
            lineTo(center.x, center.y + flareSize)
            lineTo(center.x - flareSize * 0.16f, center.y + flareSize * 0.16f)
            lineTo(center.x - flareSize, center.y)
            lineTo(center.x - flareSize * 0.16f, center.y - flareSize * 0.16f)
            close()
        }
        drawPath(
            path = starPath,
            color = Color.White.copy(alpha = alpha)
        )
    }
}
