package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.QuranGold
import com.example.ui.theme.TajawalFontFamily
import java.text.NumberFormat
import java.util.Locale

private enum class ZakatCurrency(val label: String, val symbol: String, val defaultGold24Price: String) {
    EGP("جنيه مصري", "ج.م", "4300"),
    SAR("ريال سعودي", "ر.س", "325"),
    AED("درهم إماراتي", "د.إ", "320"),
    USD("دولار أمريكي", "$", "86")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZakatCalculatorScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("zakat_calc_prefs", Context.MODE_PRIVATE) }

    var currency by remember {
        val saved = prefs.getString("currency", ZakatCurrency.EGP.name) ?: ZakatCurrency.EGP.name
        mutableStateOf(try { ZakatCurrency.valueOf(saved) } catch (_: Exception) { ZakatCurrency.EGP })
    }
    var gold24PriceStr by remember { mutableStateOf(prefs.getString("gold24_price", currency.defaultGold24Price) ?: currency.defaultGold24Price) }
    var cashSavingsStr by remember { mutableStateOf(prefs.getString("cash_savings", "") ?: "") }
    var stocksInvestmentsStr by remember { mutableStateOf(prefs.getString("stocks_inv", "") ?: "") }
    var gold24GramsStr by remember { mutableStateOf("") }
    var gold21GramsStr by remember { mutableStateOf("") }
    var gold18GramsStr by remember { mutableStateOf("") }
    var silverGramsStr by remember { mutableStateOf("") }
    var debtsOwedToMeStr by remember { mutableStateOf("") }
    var myDebtsStr by remember { mutableStateOf("") }
    var isSolarYear by remember { mutableStateOf(false) }

    val gold24Price = gold24PriceStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val silverPrice = gold24Price / 80.0 // Approximate proportional silver/gold price if not entered separately
    val nisabValue = 85.0 * gold24Price

    val cash = cashSavingsStr.toDoubleOrNull() ?: 0.0
    val stocks = stocksInvestmentsStr.toDoubleOrNull() ?: 0.0
    val owedToMe = debtsOwedToMeStr.toDoubleOrNull() ?: 0.0
    val myDebts = myDebtsStr.toDoubleOrNull() ?: 0.0

    val g24 = gold24GramsStr.toDoubleOrNull() ?: 0.0
    val g21 = (gold21GramsStr.toDoubleOrNull() ?: 0.0) * (21.0 / 24.0)
    val g18 = (gold18GramsStr.toDoubleOrNull() ?: 0.0) * (18.0 / 24.0)
    val totalPureGoldValue = (g24 + g21 + g18) * gold24Price
    val silverValue = (silverGramsStr.toDoubleOrNull() ?: 0.0) * silverPrice

    val grossWealth = cash + stocks + owedToMe + totalPureGoldValue + silverValue
    val netWealth = (grossWealth - myDebts).coerceAtLeast(0.0)
    val reachesNisab = nisabValue > 0.0 && netWealth >= nisabValue
    val zakatRate = if (isSolarYear) 0.02577 else 0.025
    val zakatDue = if (reachesNisab) netWealth * zakatRate else 0.0

    val nf = remember { NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = 2 } }

    fun persistQuickValues() {
        prefs.edit()
            .putString("currency", currency.name)
            .putString("gold24_price", gold24PriceStr)
            .putString("cash_savings", cashSavingsStr)
            .putString("stocks_inv", stocksInvestmentsStr)
            .apply()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "حاسبة الزكاة والصدقات",
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "حساب دقيق للنصاب وزكاة المال والذهب",
                            fontFamily = TajawalFontFamily,
                            fontSize = 11.sp,
                            color = QuranGold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("zakat_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        modifier = modifier.testTag("zakat_calculator_screen")
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            // 1. Live Zakat Result Summary Banner
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.5.dp, QuranGold.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0E3A26), Color(0xFF1A5A3C))
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "مقدار الزكاة الواجبة",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = QuranGold
                            )
                            Text(
                                text = "${nf.format(zakatDue)} ${currency.symbol}",
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 34.sp,
                                color = Color.White
                            )
                            Text(
                                text = "صافي الثروة: ${nf.format(netWealth)} ${currency.symbol} • النصاب (٨٥ جم ذهب ٢٤): ${nf.format(nisabValue)} ${currency.symbol}",
                                fontFamily = TajawalFontFamily,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (reachesNisab) IslamicGreen else Color.White.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (reachesNisab) "✅ بلغ مالك النصاب — تجب الزكاة إذا حال عليه الحول"
                                    else "ℹ لم يبلغ صافي المال حد النصاب بعد",
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Currency & Gold 24K Price Configuration
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "العملة وسعر الذهب لحساب النصاب (٨٥ جم عيار ٢٤)",
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ZakatCurrency.values().forEach { cur ->
                                val isSel = currency == cur
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) IslamicGreen else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            currency = cur
                                            gold24PriceStr = cur.defaultGold24Price
                                            persistQuickValues()
                                        }
                                ) {
                                    Text(
                                        text = cur.label.substringBefore(" "),
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        ZakatNumericField(
                            value = gold24PriceStr,
                            onValueChange = {
                                gold24PriceStr = it
                                persistQuickValues()
                            },
                            label = "سعر جرام الذهب عيار ٢٤ الحالي (${currency.symbol})"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isSolarYear) "الحول بالميلادي (٢.٥٧٧٪)" else "الحول بالهجري - الشرعي (٢.٥٪)",
                                fontFamily = TajawalFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Switch(
                                checked = isSolarYear,
                                onCheckedChange = { isSolarYear = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = IslamicGreen)
                            )
                        }
                    }
                }
            }

            // 3. Cash, Investments & Debts
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Calculate, contentDescription = null, tint = QuranGold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "الأموال النقدية والمدخرات والاستثمارات",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        ZakatNumericField(
                            value = cashSavingsStr,
                            onValueChange = {
                                cashSavingsStr = it
                                persistQuickValues()
                            },
                            label = "الرصيد النقدي والبنكي (${currency.symbol})"
                        )
                        ZakatNumericField(
                            value = stocksInvestmentsStr,
                            onValueChange = {
                                stocksInvestmentsStr = it
                                persistQuickValues()
                            },
                            label = "أسهم وبضائع تجارية جاهزة للبيع (${currency.symbol})"
                        )
                        ZakatNumericField(
                            value = debtsOwedToMeStr,
                            onValueChange = { debtsOwedToMeStr = it },
                            label = "ديون مضمونة لك عند الآخرين (${currency.symbol})"
                        )
                        ZakatNumericField(
                            value = myDebtsStr,
                            onValueChange = { myDebtsStr = it },
                            label = "ديون مستحقة عليك حالياً (تُخصم) (${currency.symbol})"
                        )
                    }
                }
            }

            // 4. Gold & Silver Grams
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "الذهب المدّخر (بالجرام)",
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = QuranGold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ZakatNumericField(
                                value = gold24GramsStr,
                                onValueChange = { gold24GramsStr = it },
                                label = "عيار ٢٤ (جم)",
                                modifier = Modifier.weight(1f)
                            )
                            ZakatNumericField(
                                value = gold21GramsStr,
                                onValueChange = { gold21GramsStr = it },
                                label = "عيار ٢١ (جم)",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ZakatNumericField(
                                value = gold18GramsStr,
                                onValueChange = { gold18GramsStr = it },
                                label = "عيار ١٨ (جم)",
                                modifier = Modifier.weight(1f)
                            )
                            ZakatNumericField(
                                value = silverGramsStr,
                                onValueChange = { silverGramsStr = it },
                                label = "الفضة (جم)",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 5. Actions: Share Result & Reset
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val report = "📊 تقرير حساب الزكاة — تطبيق الفرقان بلس\n" +
                                "• صافي المال الخاضع للزكاة: ${nf.format(netWealth)} ${currency.symbol}\n" +
                                "• حد النصاب الحالي: ${nf.format(nisabValue)} ${currency.symbol}\n" +
                                "• مقدار الزكاة الواجبة (${if (isSolarYear) "٢.٥٧٧٪" else "٢.٥٪"}): ${nf.format(zakatDue)} ${currency.symbol}\n\n" +
                                "﴿خُذْ مِنْ أَمْوَالِهِمْ صَدَقَةً تُطَهِّرُهُمْ وَتُزَكِّيهِم بِهَا﴾"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, report)
                            }
                            try {
                                context.startActivity(Intent.createChooser(intent, "مشاركة ملخص الزكاة"))
                            } catch (_: Exception) {}
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مشاركة الحسبة", fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            cashSavingsStr = ""
                            stocksInvestmentsStr = ""
                            gold24GramsStr = ""
                            gold21GramsStr = ""
                            gold18GramsStr = ""
                            silverGramsStr = ""
                            debtsOwedToMeStr = ""
                            myDebtsStr = ""
                            persistQuickValues()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("تصفير الحقول", fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(40.dp)) }
        }
    }
}

@Composable
private fun ZakatNumericField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            val filtered = input.filter { it.isDigit() || it == '.' }
            onValueChange(filtered)
        },
        label = { Text(label, fontFamily = TajawalFontFamily, fontSize = 12.sp) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    )
}
