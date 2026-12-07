package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Ayah
import com.example.data.repository.QuranStaticData
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.QuranGold
import com.example.ui.theme.TajawalFontFamily
import com.example.ui.viewmodel.QuranViewModel
import java.util.Calendar

private data class DailyTadabburEntry(
    val surahNumber: Int,
    val ayahNumber: Int,
    val title: String,
    val reflection: String
)

private object DailyTadabburCatalog {
    val entries = listOf(
        DailyTadabburEntry(94, 5, "اليُسر بعد العُسر", "بُشرى ربانية مؤكدة بأن أي ضيق يمر بك يحوطه يُسران، فثق بتدبير الله ولا تقنط."),
        DailyTadabburEntry(2, 186, "قرب الله من الداعين", "لم يقل سبحانه فقل إني قريب، بل قال مباشرة: (فَإِنِّي قَرِيبٌ)، ليرفع كل حجاب بين قلبك ومناجاته."),
        DailyTadabburEntry(65, 3, "التوكل ومفاتيح الرزق", "من فوض أمره إلى الله بصدق القلب كفاه الله ما أهمه وساق إليه أسباب السعة من حيث لا يحتسب."),
        DailyTadabburEntry(39, 53, "سعة الرحمة والأمل", "باب التوبة والرجوع إلى الله مفتوح مهما عظمت الذنوب، فالله يغفر لمن أناب إليه."),
        DailyTadabburEntry(13, 28, "طمأنينة القلوب", "السكينة الحقيقية لا تُشترى ولا تُطلب من البشر، إنما تنزل على القلب عند ذكر الله وتلاوة كتابه."),
        DailyTadabburEntry(14, 7, "بركة الشكر", "الامتنان والشكر على النعم الموجودة هو الضمان الإلهي لحفظها وزيادتها وبركتها."),
        DailyTadabburEntry(2, 286, "رحمة التكليف", "ربك يعلم طاقتك أكثر منك، فلا يكلفك من الأمور إلا ما تحتمله، ويعفو عن الزلل والنسيان."),
        DailyTadabburEntry(3, 159, "التوكل بعد الأخذ بالأسباب", "اشترك في العمل الصالح والشورى، ثم اترك النتائج لرب العالمين فإنه يحب المتوكلين."),
        DailyTadabburEntry(16, 97, "سر الحياة الطيبة", "السعادة الحقيقية والحياة الطيبة مقرونة بالإيمان الصادق والعمل الصالح، مهما كانت الظروف."),
        DailyTadabburEntry(40, 60, "وعد الإجابة", "الدعاء عبادة ومناجاة مضمونة الإجابة؛ إما أن يُعطى السائل، أو يُصرف عنه سوء، أو يُدخر له في الآخرة.")
    )

    fun entryForToday(): DailyTadabburEntry {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return entries[dayOfYear % entries.size]
    }
}

@Composable
fun DailyTadabburCard(
    viewModel: QuranViewModel,
    onOpenInReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val entry = remember { DailyTadabburCatalog.entryForToday() }
    val surahName = remember(entry) { QuranStaticData.getSurah(entry.surahNumber)?.nameArabic ?: "" }
    var ayah by remember { mutableStateOf<Ayah?>(null) }

    LaunchedEffect(entry) {
        ayah = viewModel.getSingleAyah(entry.surahNumber, entry.ayahNumber)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("daily_tadabbur_card"),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.2.dp, QuranGold.copy(alpha = 0.55f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            QuranGold.copy(alpha = 0.08f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = QuranGold.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "💡 تدبّر آية اليوم",
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = QuranGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = entry.title,
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = {
                        val verseTxt = ayah?.textWithTashkeel ?: ""
                        val shareTxt = "📖 تدبّر آية اليوم — تطبيق الفرقان بلس\n\n" +
                            "﴿ $verseTxt ﴾\n" +
                            "— سورة $surahName (آية ${entry.ayahNumber})\n\n" +
                            "💡 ${entry.title}:\n${entry.reflection}"
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareTxt)
                        }
                        try {
                            context.startActivity(Intent.createChooser(shareIntent, "مشاركة تدبر اليوم"))
                        } catch (_: Exception) {}
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = QuranGold, modifier = Modifier.size(18.dp))
                }
            }

            ayah?.let { loadedAyah ->
                Text(
                    text = "﴿ ${loadedAyah.textWithTashkeel} ﴾",
                    fontFamily = AmiriFontFamily,
                    fontSize = 20.sp,
                    lineHeight = 32.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text(
                text = "سورة $surahName • الآية ${formatArabicNumber(entry.ayahNumber)}",
                fontFamily = TajawalFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = QuranGold
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(IslamicGreen.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = entry.reflection,
                    fontFamily = TajawalFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.playAyahByNumbers(entry.surahNumber, entry.ayahNumber) },
                    colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("استماع للآية", fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = { onOpenInReader(entry.surahNumber, entry.ayahNumber) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("فتح وتفسير", fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}
