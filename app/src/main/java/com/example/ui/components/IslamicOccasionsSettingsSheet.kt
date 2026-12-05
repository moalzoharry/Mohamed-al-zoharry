package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.IslamicOccasionSettings
import com.example.data.model.IslamicOccasionType
import com.example.prayer.AdhanSettingsStore
import com.example.prayer.ImsakReminderMode
import com.example.prayer.PrayerAlarmReceiver
import com.example.prayer.PrayerAlarmScheduler
import com.example.reminder.IslamicOccasionsScheduler
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.QuranGold
import com.example.ui.theme.TajawalFontFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IslamicOccasionsSettingsSheet(
    sheetState: SheetState,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(IslamicOccasionsScheduler.getSettings(context)) }
    var adhanSettings by remember { mutableStateOf(AdhanSettingsStore.load(context)) }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("islamic_occasions_settings_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(QuranGold.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = QuranGold,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "تنبيهات سنن الصيام والمواسم المباركة",
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "تحكم كامل مع أزرار المشاركة الملكية للأهل والأصدقاء",
                        fontFamily = TajawalFontFamily,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 0. DAILY YEAR-ROUND IMSAK REMINDER (الإمساك اليومي للصائمين طوال العام)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = QuranGold.copy(alpha = 0.12f)),
                border = androidx.compose.foundation.BorderStroke(1.dp, QuranGold.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("occasions_daily_imsak_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🍽️", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "تنبيه الإمساك اليومي (طوال العام)",
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "يعمل يومياً أو في رمضان والسنن لتعرف وقت التوقف عن الطعام قبل الفجر",
                                fontFamily = TajawalFontFamily,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ImsakReminderMode.values().forEach { mode ->
                            val selected = adhanSettings.imsakMode == mode
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) IslamicGreen else MaterialTheme.colorScheme.surface,
                                border = if (selected) null else CardDefaults.outlinedCardBorder(),
                                modifier = Modifier.clickable {
                                    adhanSettings = AdhanSettingsStore.update(context) { it.copy(imsakMode = mode) }
                                    PrayerAlarmScheduler.rescheduleAll(context)
                                }
                            ) {
                                Text(
                                    text = mode.titleArabic,
                                    fontFamily = TajawalFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    if (adhanSettings.imsakMode != ImsakReminderMode.OFF) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "التنبيه قبل الفجر بـ:",
                            fontFamily = TajawalFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(5, 10, 15, 20, 30).forEach { mins ->
                                val selected = adhanSettings.imsakOffsetMinutes == mins
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) QuranGold else MaterialTheme.colorScheme.surface,
                                    border = if (selected) null else CardDefaults.outlinedCardBorder(),
                                    modifier = Modifier.clickable {
                                        adhanSettings = AdhanSettingsStore.update(context) { it.copy(imsakOffsetMinutes = mins) }
                                        PrayerAlarmScheduler.rescheduleAll(context)
                                    }
                                ) {
                                    Text(
                                        text = "$mins د",
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = CardDefaults.outlinedCardBorder(),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                PrayerAlarmReceiver.showImsakNotificationNow(
                                    context = context,
                                    cityName = context.getSharedPreferences("prayer_prefs", Context.MODE_PRIVATE)
                                        .getString("city_name", "مدينتك") ?: "مدينتك",
                                    offsetMinutes = adhanSettings.imsakOffsetMinutes,
                                    isTest = true
                                )
                            }
                    ) {
                        Text(
                            text = "🔔 تجربة تنبيه الإمساك الآن",
                            fontFamily = TajawalFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 1. MONDAY & THURSDAY FASTING
            OccasionControlCard(
                context = context,
                iconEmoji = "🌙",
                title = "تنبيهات صيام الاثنين والخميس",
                subtitle = "تذكير بالسحور وتبييت النية مساء الأحد والأربعاء",
                hadith = "قال رسول الله ﷺ: «تُعْرَضُ الأَعْمَالُ يَوْمَ الاِثْنَيْنِ وَالْخَمِيسِ فَأُحِبُّ أَنْ يُعْرَضَ عَمَلِي وَأَنَا صَائِمٌ»",
                isChecked = settings.remindMondayThursdayFasting,
                onCheckedChange = {
                    settings = settings.copy(remindMondayThursdayFasting = it)
                    IslamicOccasionsScheduler.saveSettings(context, settings)
                },
                onTest = {
                    IslamicOccasionsScheduler.showNotification(context, IslamicOccasionType.MONDAY_FASTING, isTest = true)
                },
                shareText = "🌙 تذكير مبارك بسنة صيام الاثنين والخميس:\nقال رسول الله ﷺ: «تُعْرَضُ الأَعْمَالُ يَوْمَ الاِثْنَيْنِ وَالْخَمِيسِ فَأُحِبُّ أَنْ يُعْرَضَ عَمَلِي وَأَنَا صَائِمٌ».\nانشرها وذكّر غيرك، فالدال على الخير كفاعله 🌿",
                testTag = "switch_mon_thu"
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2. WHITE DAYS FASTING (13, 14, 15)
            OccasionControlCard(
                context = context,
                iconEmoji = "🌕",
                title = "تنبيهات الأيام البيض (١٣، ١٤، ١٥)",
                subtitle = "صيام ثلاثة أيام من كل شهر هجري كصيام الدهر",
                hadith = "قال رسول الله ﷺ: «صِيَامُ ثَلاَثَةِ أَيَّامٍ مِنْ كُلِّ شَهْرٍ صِيَامُ الدَّهْرِ»",
                isChecked = settings.remindWhiteDaysFasting,
                onCheckedChange = {
                    settings = settings.copy(remindWhiteDaysFasting = it)
                    IslamicOccasionsScheduler.saveSettings(context, settings)
                },
                onTest = {
                    IslamicOccasionsScheduler.showNotification(context, IslamicOccasionType.WHITE_DAYS_FASTING, isTest = true)
                },
                shareText = "🌕 تذكير بصيام الأيام البيض (١٣، ١٤، ١٥ من الشهر الهجري):\nقال رسول الله ﷺ: «صِيَامُ ثَلاَثَةِ أَيَّامٍ مِنْ كُلِّ شَهْرٍ صِيَامُ الدَّهْرِ».\nتقبل الله منا ومنكم صالح الأعمال 🤲",
                testTag = "switch_white_days"
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 3. HOLY SEASONS (RAMADAN, ARAFAH, EID)
            OccasionControlCard(
                context = context,
                iconEmoji = "🏮",
                title = "تنبيهات مواسم رمضان وعرفة والعيدين",
                subtitle = "تهنئة وتذكير بالصيام قبل اليوم الأول من رمضان وعرفة والعيدين",
                hadith = "قال رسول الله ﷺ: «صِيَامُ يَوْمِ عَرَفَةَ أَحْتَسِبُ عَلَى اللَّهِ أَنْ يُكَفِّرَ السَّنَةَ الَّتِي قَبْلَهُ وَالسَّنَةَ الَّتِي بَعْدَهُ»",
                isChecked = settings.remindSeasonsRamadanEid,
                onCheckedChange = {
                    settings = settings.copy(remindSeasonsRamadanEid = it)
                    IslamicOccasionsScheduler.saveSettings(context, settings)
                },
                onTest = {
                    IslamicOccasionsScheduler.showNotification(context, IslamicOccasionType.DAY_OF_ARAFAH, isTest = true)
                },
                shareText = "🕋 نفحات مواسم الخير والبركات:\nاللهم بارك لنا في شعبان وبلغنا رمضان، وتقبل منا صيام يوم عرفة وأسعدنا بأيام العيد المبارك.\nكل عام وأنتم بخير وصحة ورضا من الرحمن ✨",
                testTag = "switch_seasons"
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 4. EID TAKBEERAT AUTO-REMINDERS
            OccasionControlCard(
                context = context,
                iconEmoji = "🎉",
                title = "تكبيرات العيد في أوقاتها الشرعية",
                subtitle = "تفعيل التكبير التلقائي وإظهار محراب التكبير ليلة وأيام العيدين",
                hadith = "«اللهُ أَكْبَرُ، اللهُ أَكْبَرُ، لاَ إِلَهَ إِلاَّ اللهُ، اللهُ أَكْبَرُ، اللهُ أَكْبَرُ، وَللهِ الْحَمْدُ»",
                isChecked = settings.autoPlayEidTakbeerat,
                onCheckedChange = {
                    settings = settings.copy(autoPlayEidTakbeerat = it)
                    IslamicOccasionsScheduler.saveSettings(context, settings)
                },
                onTest = {
                    IslamicOccasionsScheduler.showNotification(context, IslamicOccasionType.EID_AL_FITR, isTest = true)
                },
                shareText = "🎉 كبّروا وهلّلوا واحمدوا الله:\n«اللهُ أَكْبَرُ، اللهُ أَكْبَرُ، لاَ إِلَهَ إِلاَّ اللهُ، اللهُ أَكْبَرُ، اللهُ أَكْبَرُ، وَللهِ الْحَمْدُ»\nأعاده الله عليكم وعلينا باليمن والبركات 🌸",
                testTag = "switch_eid_takbeerat"
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 5. DUAA FOR LIVING AND DECEASED MUSLIMS & AL-FATIHAH
            OccasionControlCard(
                context = context,
                iconEmoji = "🤲",
                title = "تذكير الدعاء لأموات وأحياء المسلمين والفاتحة",
                subtitle = "إضافة دعاء موتى وأحياء المسلمين وقراءة الفاتحة في كل تنبيه وبطاقة",
                hadith = "قال رسول الله ﷺ: «مَنِ اسْتَغْفَرَ لِلْمُؤْمِنِينَ وَالْمُؤْمِنَاتِ، كَتَبَ اللهُ لَهُ بِكُلِّ مُؤْمِنٍ وَمُؤْمِنَةٍ حَسَنَةً»",
                isChecked = settings.remindDuaaLivingDeceased,
                onCheckedChange = {
                    settings = settings.copy(remindDuaaLivingDeceased = it)
                    IslamicOccasionsScheduler.saveSettings(context, settings)
                },
                onTest = {
                    IslamicOccasionsScheduler.showNotification(context, IslamicOccasionType.RAMADAN_EVE, isTest = true)
                },
                shareText = "🤲 صدقة جارية ودعاء مستجاب:\n«اللَّهُمَّ اغْفِرْ لِأَحْيَائِنَا وَأَمْوَاتِنَا وَاجْعَلْ قُبُورَهُمْ رَوْضَةً مِنْ رِيَاضِ الْجَنَّةِ»\nلا تنسوا قراءة الفاتحة لأرواح موتى المسلمين أجمعين 📖",
                testTag = "switch_duaa_living_dead"
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onDismissRequest,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = "تم وحفظ كافة الإعدادات ✨",
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun OccasionControlCard(
    context: Context,
    iconEmoji: String,
    title: String,
    subtitle: String,
    hadith: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onTest: () -> Unit,
    shareText: String,
    testTag: String
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        border = CardDefaults.outlinedCardBorder(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = iconEmoji, fontSize = 20.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = title,
                            fontFamily = TajawalFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subtitle,
                            fontFamily = TajawalFontFamily,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Switch(
                    checked = isChecked,
                    onCheckedChange = onCheckedChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = QuranGold,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag(testTag)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Hadith
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = QuranGold.copy(alpha = 0.1f),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, QuranGold.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = hadith,
                    fontFamily = AmiriFontFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(8.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Action row: Test Notification button & Royal Share Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = CardDefaults.outlinedCardBorder(),
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                ) {
                    Text(
                        text = "🔔 تجربة التنبيه",
                        fontFamily = TajawalFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable(onClick = onTest)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Royal Share Row
            RoyalShareActionRow(
                context = context,
                shareContent = shareText,
                title = title,
                testTagPrefix = testTag
            )
        }
    }
}
