package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.QuranGold
import com.example.ui.theme.TajawalFontFamily

object RoyalShareUtils {
    const val SACRED_FOOTER = "\n\n🤲 «لا تنسوا الدعاء لأموات وأحياء المسلمين وقراءة الفاتحة لأرواحهم الطاهرة»\n📖 تطبيق الفرقان بلس - المصحف والتراث الإسلامي"

    fun shareToWhatsApp(context: Context, text: String) {
        val fullText = if (text.contains("لا تنسوا الدعاء")) text else text + SACRED_FOOTER
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.whatsapp")
            putExtra(Intent.EXTRA_TEXT, fullText)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            shareGeneral(context, fullText, "مشاركة عبر واتساب")
        }
    }

    fun shareToFacebook(context: Context, text: String) {
        val fullText = if (text.contains("لا تنسوا الدعاء")) text else text + SACRED_FOOTER
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, fullText)
        }
        try {
            val pm = context.packageManager
            val matches = pm.queryIntentActivities(intent, 0)
            var fbActivity = matches.firstOrNull { it.activityInfo.packageName.contains("facebook") }
            if (fbActivity != null) {
                intent.setClassName(fbActivity.activityInfo.packageName, fbActivity.activityInfo.name)
                context.startActivity(intent)
            } else {
                shareGeneral(context, fullText, "مشاركة عبر فيسبوك")
            }
        } catch (e: Exception) {
            shareGeneral(context, fullText, "مشاركة عبر فيسبوك")
        }
    }

    fun shareGeneral(context: Context, text: String, title: String = "مشاركة نفحات إسلامية") {
        val fullText = if (text.contains("لا تنسوا الدعاء")) text else text + SACRED_FOOTER
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, fullText)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun copyToClipboard(context: Context, text: String, label: String = "نفحات الفرقان") {
        val fullText = if (text.contains("لا تنسوا الدعاء")) text else text + SACRED_FOOTER
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, fullText)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "تم النسخ بنجاح! جزاك الله خيراً 🌿", Toast.LENGTH_SHORT).show()
    }
}

/**
 * Royal Gilded Share Row with WhatsApp, Facebook, General Share, and Copy buttons.
 * Crafted with jewel and 24K gold shimmer styling.
 */
@Composable
fun RoyalShareActionRow(
    context: Context,
    shareContent: String,
    title: String = "مشاركة نفحات إسلامية",
    modifier: Modifier = Modifier,
    testTagPrefix: String = "royal_share"
) {
    val infiniteTransition = rememberInfiniteTransition(label = "gold_shimmer")
    val shimmerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF0F2618),
                        Color(0xFF163824),
                        Color(0xFF0F2618)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        QuranGold.copy(alpha = 0.3f),
                        QuranGold.copy(alpha = shimmerAlpha),
                        QuranGold.copy(alpha = 0.3f)
                    )
                ),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "💎", fontSize = 14.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "انشر تؤجر • صدقة جارية",
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = QuranGold
                )
            }
            Text(
                text = "مشاركة ملكية",
                fontFamily = TajawalFontFamily,
                fontSize = 10.sp,
                color = Color.White.copy(alpha = 0.7f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 1. WhatsApp Emerald Button
            RoyalJewelButton(
                text = "واتساب",
                iconEmoji = "💬",
                gradient = Brush.verticalGradient(
                    colors = listOf(Color(0xFF25D366), Color(0xFF128C7E))
                ),
                onClick = { RoyalShareUtils.shareToWhatsApp(context, shareContent) },
                modifier = Modifier.weight(1f),
                testTag = "${testTagPrefix}_whatsapp"
            )

            // 2. Facebook Royal Navy Button
            RoyalJewelButton(
                text = "فيسبوك",
                iconEmoji = "🌐",
                gradient = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1877F2), Color(0xFF0D47A1))
                ),
                onClick = { RoyalShareUtils.shareToFacebook(context, shareContent) },
                modifier = Modifier.weight(1f),
                testTag = "${testTagPrefix}_facebook"
            )

            // 3. General Share Gilded Button
            RoyalJewelButton(
                text = "مشاركة",
                iconEmoji = "✨",
                gradient = Brush.verticalGradient(
                    colors = listOf(Color(0xFFE5A93C), Color(0xFFB8860B))
                ),
                onClick = { RoyalShareUtils.shareGeneral(context, shareContent, title) },
                modifier = Modifier.weight(1f),
                testTag = "${testTagPrefix}_general"
            )

            // 4. Copy Icon Button
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.Black.copy(alpha = 0.35f),
                border = androidx.compose.foundation.BorderStroke(1.dp, QuranGold.copy(alpha = 0.5f)),
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { RoyalShareUtils.copyToClipboard(context, shareContent) }
                    .testTag("${testTagPrefix}_copy")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "نسخ",
                        tint = QuranGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun RoyalJewelButton(
    text: String,
    iconEmoji: String,
    gradient: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        shadowElevation = 2.dp,
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .background(gradient)
                .border(0.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Text(text = iconEmoji, fontSize = 12.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = text,
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color.White
                )
            }
        }
    }
}
