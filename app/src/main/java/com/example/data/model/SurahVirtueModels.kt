package com.example.data.model

data class ShortAyahVirtue(
    val ayahNumber: Int,
    val ayahText: String,
    val virtueTitle: String,
    val virtueBenefit: String,
    val proofHadithOrAthar: String
)

data class SurahVirtueInfo(
    val surahNumber: Int,
    val surahName: String,
    val primaryVirtueTitle: String,
    val detailedVirtue: String,
    val authenticHadiths: List<String>,
    val companionAndSalafSayings: List<String>,
    val specialShortAyahs: List<ShortAyahVirtue> = emptyList(),
    val practicalDailyAction: String
)
