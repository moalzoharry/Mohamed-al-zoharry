package com.example.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

object QuranSacredColorizer {

    // Palettes for Light & Dark reading themes
    fun getColors(isDark: Boolean): SacredColorPalette {
        return if (isDark) {
            SacredColorPalette(
                allahColor = Color(0xFFFF5252),      // Bright Royal Crimson
                allahummaColor = Color(0xFFFFD54F),  // 24K Radiant Gold
                prophetMuhammadColor = Color(0xFF40C4FF), // Celestial Luminous Cyan
                prophetsColor = Color(0xFF69F0AE),   // Sacred Emerald Green
                disjointedLettersColor = Color(0xFFFFB300) // Golden Amber
            )
        } else {
            SacredColorPalette(
                allahColor = Color(0xFFD32F2F),      // Deep Crimson Red
                allahummaColor = Color(0xFFC79100),  // Warm Imperial Gold
                prophetMuhammadColor = Color(0xFF0288D1), // Deep Celestial Cyan
                prophetsColor = Color(0xFF1B5E20),   // Deep Forest Emerald
                disjointedLettersColor = Color(0xFFE65100) // Deep Amber
            )
        }
    }

    data class SacredColorPalette(
        val allahColor: Color,
        val allahummaColor: Color,
        val prophetMuhammadColor: Color,
        val prophetsColor: Color,
        val disjointedLettersColor: Color
    )

    // Normalization helper: strips diacritics and unifies alef/taa marbuta for robust matching
    private fun normalize(text: String): String {
        return text
            .replace(Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]"), "") // Remove harakat & Quran marks
            .replace("[إأآا]".toRegex(), "ا")
            .replace("ى".toRegex(), "ي")
            .replace("ة".toRegex(), "ه")
    }

    private val ALLAHUMMA_WORDS = setOf(
        "اللهم", "فاللهم", "واللهم"
    )

    private val ALLAH_WORDS = setOf(
        "الله", "بالله", "والله", "فلله", "تالله", "ولله", "لله"
    )

    private val PROPHET_MUHAMMAD_WORDS = setOf(
        "محمد", "محمدا", "محمدا", "بمحمد", "لمحمد", "احمد"
    )

    private val OTHER_PROPHETS_WORDS = setOf(
        "ابراهيم", "لابراهيم", "بابراهيم",
        "موسي", "لموسي", "بموسي",
        "عيسي", "لعيسي", "بعيسي",
        "نوح", "نوحا", "لنوح",
        "يوسف", "ليوسف",
        "ادم", "لادم",
        "اسماعيل", "لاسماعيل",
        "اسحاق", "لاسحاق",
        "يعقوب", "ليعقوب",
        "داود", "لداود",
        "سليمان", "لسليمان",
        "هارون", "لهارون",
        "زكريا",
        "يحيي",
        "ايوب",
        "يونس",
        "هود", "هودا",
        "صالح", "صالحا",
        "شعيب", "شعيبا",
        "لوط", "لوطا",
        "ادريس",
        "الياس",
        "اليسع"
    )

    // The 14 Fawatih As-Suwar / Disjointed Letters in Ayah 1 of 29 Surahs
    private val FAWATIH_SUWAR = setOf(
        "الم", "المص", "الر", "المر", "كهيعص", "طه", "طسم", "طس", "يس", "ص", "حم", "عسق", "ق", "ن"
    )

    /**
     * Checks if the verse has a special royal status (Ayah Al-Kursi, Khawatim Al-Baqarah, Ayah An-Nur).
     */
    fun getSpecialAyahBadge(surahNumber: Int, ayahNumber: Int): SpecialAyahInfo? {
        return when {
            surahNumber == 2 && ayahNumber == 255 -> SpecialAyahInfo(
                title = "👑 سَيِّدَةُ آيِ الْقُرْآنِ: آيَةُ الْكُرْسِيِّ",
                subtitle = "أعظم آية في كتاب الله • مانعة للشياطين وحافظة لقارئها",
                badgeEmoji = "👑",
                borderColor = Color(0xFFFFD700), // 24K Gold
                glowColor = Color(0xFFFFF9C4)
            )
            surahNumber == 2 && (ayahNumber == 285 || ayahNumber == 286) -> SpecialAyahInfo(
                title = "🌟 كَنْزٌ مِنْ تَحْتِ الْعَرْشِ: خَوَاتِيمُ سُورَةِ الْبَقَرَةِ",
                subtitle = "«مَنْ قَرَأَ بِالآيَتَيْنِ مِنْ آخِرِ سُورَةِ البَقَرَةِ فِي لَيْلَةٍ كَفَتَاهُ»",
                badgeEmoji = "🌟",
                borderColor = Color(0xFFFFB300), // Rich Amber Gold
                glowColor = Color(0xFFFFE082)
            )
            surahNumber == 24 && ayahNumber == 35 -> SpecialAyahInfo(
                title = "💡 مِشْكَاةُ الْهُدَى وَالْجَلاَلِ: آيَةُ النُّورِ",
                subtitle = "{اللَّهُ نُورُ السَّمَاوَاتِ وَالْأَرْضِ} • من أعظم آيات التوحيد والتجلي الإلهي",
                badgeEmoji = "💡",
                borderColor = Color(0xFF00E5FF), // Luminous Cyan Gold
                glowColor = Color(0xFFE0F7FA)
            )
            else -> null
        }
    }

    data class SpecialAyahInfo(
        val title: String,
        val subtitle: String,
        val badgeEmoji: String,
        val borderColor: Color,
        val glowColor: Color
    )

    /**
     * Builds an AnnotatedString coloring:
     * - Allah: Royal Crimson Red
     * - Allahumma: Imperial Gold
     * - Prophet Muhammad (and Ahmad) ﷺ: Celestial Luminous Cyan
     * - Other Prophets: Sacred Emerald Green
     * - Disjointed Letters (Ayah 1 of 29 Surahs): Golden Amber
     */
    fun colorizeAyahText(
        rawText: String,
        isDark: Boolean,
        isAyah1: Boolean,
        surahNumber: Int,
        enabled: Boolean = true
    ): AnnotatedString {
        if (!enabled) {
            return AnnotatedString(rawText)
        }

        val palette = getColors(isDark)

        return buildAnnotatedString {
            append(rawText)

            // Pattern for splitting words in Arabic text while capturing exact indices
            val wordRegex = Regex("[\\u0600-\\u06FF\\u0750-\\u077F\\u08A0-\\u08FF]+")
            val matches = wordRegex.findAll(rawText)

            for (match in matches) {
                val word = match.value
                val norm = normalize(word)
                val start = match.range.first
                val end = match.range.last + 1

                when {
                    // 1. Allahumma
                    ALLAHUMMA_WORDS.contains(norm) -> {
                        addStyle(
                            style = SpanStyle(
                                color = palette.allahummaColor,
                                fontWeight = FontWeight.Bold
                            ),
                            start = start,
                            end = end
                        )
                    }
                    // 2. Allah
                    ALLAH_WORDS.contains(norm) -> {
                        addStyle(
                            style = SpanStyle(
                                color = palette.allahColor,
                                fontWeight = FontWeight.Bold
                            ),
                            start = start,
                            end = end
                        )
                    }
                    // 3. Prophet Muhammad ﷺ & Ahmad
                    PROPHET_MUHAMMAD_WORDS.contains(norm) -> {
                        addStyle(
                            style = SpanStyle(
                                color = palette.prophetMuhammadColor,
                                fontWeight = FontWeight.Bold
                            ),
                            start = start,
                            end = end
                        )
                    }
                    // 4. Other Prophets
                    OTHER_PROPHETS_WORDS.contains(norm) -> {
                        addStyle(
                            style = SpanStyle(
                                color = palette.prophetsColor,
                                fontWeight = FontWeight.Bold
                            ),
                            start = start,
                            end = end
                        )
                    }
                    // 5. Fawatih As-Suwar (Disjointed letters) in Ayah 1
                    isAyah1 && FAWATIH_SUWAR.contains(norm) -> {
                        addStyle(
                            style = SpanStyle(
                                color = palette.disjointedLettersColor,
                                fontWeight = FontWeight.Bold
                            ),
                            start = start,
                            end = end
                        )
                    }
                }
            }
        }
    }
}
