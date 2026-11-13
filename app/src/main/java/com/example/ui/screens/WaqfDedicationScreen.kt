package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.ui.components.RoyalShareActionRow
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.QuranGold
import com.example.ui.theme.TajawalFontFamily
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class WaqfDedicationItem(
    val id: String,
    val recipientName: String,
    val relationship: String, // الوالدين، الأب، الأم، روح متوفى، أحياء المسلمين
    val giftType: String, // ختمة قرآنية كاملة، سورة يس والواقعة، ورد يومي
    val customDuaa: String,
    val timestamp: Long
) {
    fun formatFormattedDate(): String {
        val sdf = SimpleDateFormat("yyyy/MM/dd", Locale("ar"))
        return sdf.format(Date(timestamp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaqfDedicationScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("waqf_dedications_prefs", Context.MODE_PRIVATE) }

    fun loadDedications(): List<WaqfDedicationItem> {
        val jsonStr = prefs.getString("dedications_list_json", "[]") ?: "[]"
        val list = mutableListOf<WaqfDedicationItem>()
        try {
            val arr = JSONArray(jsonStr)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    WaqfDedicationItem(
                        id = obj.getString("id"),
                        recipientName = obj.getString("name"),
                        relationship = obj.getString("relationship"),
                        giftType = obj.getString("giftType"),
                        customDuaa = obj.optString("duaa", ""),
                        timestamp = obj.getLong("timestamp")
                    )
                )
            }
        } catch (_: Exception) {}
        return list
    }

    var dedications by remember { mutableStateOf(loadDedications()) }

    fun saveDedications(newList: List<WaqfDedicationItem>) {
        val arr = JSONArray()
        newList.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("name", item.recipientName)
                put("relationship", item.relationship)
                put("giftType", item.giftType)
                put("duaa", item.customDuaa)
                put("timestamp", item.timestamp)
            }
            arr.put(obj)
        }
        prefs.edit().putString("dedications_list_json", arr.toString()).apply()
        dedications = newList
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedCertificateToShare by remember { mutableStateOf<WaqfDedicationItem?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "وقف الوالدين وإهداء الختمات المباركة",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("waqf_back_button")) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "الرجوع")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        modifier = modifier.testTag("waqf_dedication_screen")
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Header Hero Banner
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, QuranGold.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(QuranGold.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "🤲", fontSize = 22.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "«رَّبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا»",
                                    fontFamily = AmiriFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = QuranGold
                                )
                                Text(
                                    text = "إهداء ثواب الختمات وتلاوة القرآن لوالديك وأحبابك صدقة جارية",
                                    fontFamily = TajawalFontFamily,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_waqf_dedication_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "تسجيل إهداء أو وقف قرآني جديد 👑",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // Dedications List Header
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "📜 سجل وثائق الإهداء المحفوظة (${dedications.size}):",
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            if (dedications.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = "🤍", fontSize = 40.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "لم تقم بتسجيل أي إهداء بعد",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "اضغط على زر (تسجيل إهداء أو وقف قرآني جديد) لتوثيق ختمتك باسم والديك أو من تحب وتوليد وثيقة إهداء مذهبة لمشاركتها معهم.",
                                fontFamily = TajawalFontFamily,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(dedications, key = { it.id }) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .testTag("waqf_item_${item.id}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, QuranGold.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = IslamicGreen.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = item.relationship,
                                            fontFamily = TajawalFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = IslamicGreen,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = item.giftType,
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 11.sp,
                                        color = QuranGold
                                    )
                                }

                                Row {
                                    IconButton(onClick = { selectedCertificateToShare = item }) {
                                        Icon(imageVector = Icons.Default.Share, contentDescription = "مشاركة", tint = QuranGold)
                                    }
                                    IconButton(onClick = {
                                        saveDedications(dedications.filter { it.id != item.id })
                                        Toast.makeText(context, "تم حذف الوثيقة", Toast.LENGTH_SHORT).show()
                                    }) {
                                        Icon(imageVector = Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "المُهدى إليه: ${item.recipientName}",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (item.customDuaa.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "«${item.customDuaa}»",
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "تاريخ الإهداء المبارك: ${item.formatFormattedDate()}",
                                fontFamily = TajawalFontFamily,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }
        }
    }

    // Create New Dedication Dialog
    if (showCreateDialog) {
        var recipientNameInput by remember { mutableStateOf("") }
        var relationshipInput by remember { mutableStateOf("الوالدين الكريمين") }
        var giftTypeInput by remember { mutableStateOf("ختمة كاملة لكتاب الله عز وجل") }
        var customDuaaInput by remember { mutableStateOf("اللهم اجعل ثواب هذه التلاوة نوراً في صحائفهم، واغفر لهم وارحمهم وأسكنهم الفردوس الأعلى من الجنة") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "👑", fontSize = 20.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "وثيقة إهداء قرآنية مذهبة",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = recipientNameInput,
                        onValueChange = { recipientNameInput = it },
                        label = { Text("اسم المُهدى إليه", fontFamily = TajawalFontFamily) },
                        placeholder = { Text("مثال: أبي الحبيب / أمي الغالية / اسم الوالد", fontFamily = TajawalFontFamily, fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(text = "صلة القرابة:", fontFamily = TajawalFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    listOf("الوالدين الكريمين", "الأب الحبيب", "الأم الغالية", "روح متوفى من العائلة", "جميع أموات وأحياء المسلمين").forEach { rel ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { relationshipInput = rel }
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = if (relationshipInput == rel) "🔘" else "⚪", fontSize = 13.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = rel, fontFamily = TajawalFontFamily, fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = customDuaaInput,
                        onValueChange = { customDuaaInput = it },
                        label = { Text("الدعاء المبارك المُهدى", fontFamily = TajawalFontFamily) },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (recipientNameInput.isBlank()) {
                            Toast.makeText(context, "يرجى كتابة اسم المُهدى إليه", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val newItem = WaqfDedicationItem(
                            id = UUID.randomUUID().toString(),
                            recipientName = recipientNameInput.trim(),
                            relationship = relationshipInput,
                            giftType = giftTypeInput,
                            customDuaa = customDuaaInput.trim(),
                            timestamp = System.currentTimeMillis()
                        )
                        val updated = listOf(newItem) + dedications
                        saveDedications(updated)
                        showCreateDialog = false
                        selectedCertificateToShare = newItem
                        Toast.makeText(context, "تم حفظ وثيقة الإهداء المباركة بنجاح 👑", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("حفظ وتوليد الوثيقة 🌟", fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("إلغاء", fontFamily = TajawalFontFamily)
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Share Certificate Dialog
    selectedCertificateToShare?.let { cert ->
        val certBody = StringBuilder()
            .append("👑 وَثِيقَةُ إِهْدَاءٍ وَبِرٍّ قُرْآنِيَّةٍ مُبَارَكَةٍ 👑\n\n")
            .append("«رَّبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا»\n\n")
            .append("أُهْدِي ثَوَابَ ").append(cert.giftType).append(" إِلَى:\n")
            .append("🌟 ").append(cert.relationship).append(": ").append(cert.recipientName).append("\n\n")
            .append("🤲 الدُّعَاءُ: «").append(cert.customDuaa).append("»\n\n")
            .append("اللَّهُمَّ اجْعَلْهَا صَدَقَةً جَارِيَةً وَنُوراً فِي قُبُورِهِمْ وَرِفْعَةً فِي دَرَجَاتِهِمْ يَوْمَ الْقِيَامَةِ.\n")
            .append("لا تنسوا الدعاء لأموات وأحياء المسلمين وقراءة الفاتحة لأرواحهم الطاهرة 🤲")
            .toString()

        AlertDialog(
            onDismissRequest = { selectedCertificateToShare = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "👑", fontSize = 22.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "وثيقة الإهداء الملكية",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            },
            text = {
                Column {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = QuranGold.copy(alpha = 0.1f),
                        border = androidx.compose.foundation.BorderStroke(1.2.dp, QuranGold.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = certBody,
                            fontFamily = AmiriFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 22.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    RoyalShareActionRow(
                        context = context,
                        shareContent = certBody,
                        title = "وثيقة إهداء قرآنية مباركة",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedCertificateToShare = null }) {
                    Text("إغلاق", fontFamily = TajawalFontFamily)
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }
}
