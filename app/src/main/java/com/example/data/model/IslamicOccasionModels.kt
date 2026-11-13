package com.example.data.model

/**
 * Settings configuration for Islamic Sunnah fasts and holy seasons reminders.
 */
data class IslamicOccasionSettings(
    val remindMondayThursdayFasting: Boolean = true,
    val remindWhiteDaysFasting: Boolean = true,
    val remindSeasonsRamadanEid: Boolean = true,
    val autoPlayEidTakbeerat: Boolean = true,
    val remindDuaaLivingDeceased: Boolean = true
)

/**
 * Islamic Occasion types for reminders, celebrations, and Takbeerat.
 */
enum class IslamicOccasionType(
    val titleArabic: String,
    val subtitleArabic: String,
    val hadithOrProof: String,
    val iconEmoji: String
) {
    MONDAY_FASTING(
        titleArabic = "سنة صيام يوم الاثنين",
        subtitleArabic = "تنبيه المساء بالسحور وتبييت النية",
        hadithOrProof = "قال رسول الله ﷺ: «تُعْرَضُ الأَعْمَالُ يَوْمَ الاِثْنَيْنِ وَالْخَمِيسِ فَأُحِبُّ أَنْ يُعْرَضَ عَمَلِي وَأَنَا صَائِمٌ»",
        iconEmoji = "🌙"
    ),
    THURSDAY_FASTING(
        titleArabic = "سنة صيام يوم الخميس",
        subtitleArabic = "تنبيه المساء بالسحور وتبييت النية",
        hadithOrProof = "قال رسول الله ﷺ: «تُعْرَضُ الأَعْمَالُ يَوْمَ الاِثْنَيْنِ وَالْخَمِيسِ فَأُحِبُّ أَنْ يُعْرَضَ عَمَلِي وَأَنَا صَائِمٌ»",
        iconEmoji = "✨"
    ),
    WHITE_DAYS_FASTING(
        titleArabic = "صيام الأيام البيض (١٣، ١٤، ١٥)",
        subtitleArabic = "صيام ثلاثة أيام من كل شهر كصيام الدهر كله",
        hadithOrProof = "قال رسول الله ﷺ: «صِيَامُ ثَلاَثَةِ أَيَّامٍ مِنْ كُلِّ شَهْرٍ صِيَامُ الدَّهْرِ، وَأَيَّامُ الْبِيضِ: صَبِيحَةَ ثَلاَثَ عَشْرَةَ، وَأَرْبَعَ عَشْرَةَ، وَخَمْسَ عَشْرَةَ»",
        iconEmoji = "🌕"
    ),
    RAMADAN_EVE(
        titleArabic = "استقبال شهر رمضان المبارك",
        subtitleArabic = "تهنئة بقدوم شهر القرآن وتجديد النية",
        hadithOrProof = "قال رسول الله ﷺ: «إِذَا دَخَلَ رَمَضَانُ فُتِّحَتْ أَبْوَابُ الْجَنَّةِ، وَغُلِّقَتْ أَبْوَابُ جَهَنَّمَ، وَسُلْسِلَتِ الشَّيَاطِينُ»",
        iconEmoji = "🏮"
    ),
    DAY_OF_ARAFAH(
        titleArabic = "صيام يوم عرفة المبارك (٩ ذو الحجة)",
        subtitleArabic = "يكفر ذنوب سنتين: سنة ماضية وسنة قادمة",
        hadithOrProof = "قال رسول الله ﷺ: «صِيَامُ يَوْمِ عَرَفَةَ أَحْتَسِبُ عَلَى اللَّهِ أَنْ يُكَفِّرَ السَّنَةَ الَّتِي قَبْلَهُ وَالسَّنَةَ الَّتِي بَعْدَهُ»",
        iconEmoji = "🕋"
    ),
    EID_AL_FITR(
        titleArabic = "عيد الفطر المبارك وتكبيرات العيد",
        subtitleArabic = "جائزة الصائمين وفرحة إتمام شهر رمضان",
        hadithOrProof = "«لِلصَّائِمِ فَرْحَتَانِ يَفْرَحُهُمَا: إِذَا أَفْطَرَ فَرِحَ بِفِطْرِهِ، وَإِذَا لَقِيَ رَبَّهُ فَرِحَ بِصَوْمِهِ»",
        iconEmoji = "🎉"
    ),
    EID_AL_ADHA(
        titleArabic = "عيد الأضحى المبارك وأيام التشريق",
        subtitleArabic = "أيام أكل وشرب وذكر لله تعالى وتكبير",
        hadithOrProof = "قال رسول الله ﷺ: «أَيَّامُ التَّشْرِيقِ أَيَّامُ أَكْلٍ وَشُرْبٍ وَذِكْرٍ لِلَّهِ»",
        iconEmoji = "🐑"
    )
}
