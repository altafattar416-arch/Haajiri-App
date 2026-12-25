package com.example.data.qaida

/**
 * Data models for the authentic Mau (UP) edition:
 * "Noorani Qaida — Ba-Tasheel-e-Hijje wa Ijra"
 * (Markaz Bara-e-Tas'heeh-e-Adaigi-e-Huroof wa Qira'at-e-Quran Kareem, Maunath Bhanjan, Mau, UP, India)
 */
enum class QaidaStage(val titleEn: String, val titleUr: String, val accentHex: Long) {
    LETTERS("Letters & Shapes", "حروف اور شکلیں", 0xFF059669L),
    HARAKAT("Harakat & Maddah", "حرکات، مدّہ و لین", 0xFF2563EBL),
    TANWEEN_NOON("Tanween & Noon Sakin", "تنوین و نون ساکن", 0xFFD97706L),
    SUKOON_TASHDEED("Jazm, Qalqalah & Tashdeed", "جزم، قلقلہ و تشدید", 0xFFDC2626L),
    TAJWEED_RULES("Raa, Laam, Madd & Waqf", "را، لام، مدّ و وقف", 0xFF7C3AEDL),
    ADVANCED_QURAN("Rasm, Kalimas & Azaan", "رسم الخط، کلمات و اذان", 0xFF0D9488L)
}

data class QaidaCardItem(
    val id: String,
    val arabic: String,
    val soundRoman: String,
    val groupTag: String,
    val ruleLabel: String = "",
    /** Split pieces shown sliding together in the Cartoon Animator Player (e.g. ["دَ", "رَ", "سَ"]). */
    val parts: List<String> = emptyList(),
    /** Optional authentic Hijje (step-by-step spelling) from the Mau (UP) Qaida. */
    val hijje: String = "",
    /** Optional authentic Ijra (Tajweed rule explanation) from the Mau (UP) Qaida. */
    val ijra: String = "",
    /** Optional alternate read-form for Takhti 25 Rasm-ul-Khat (written vs read). */
    val readAsArabic: String = "",
    /** Optional English/Urdu short meaning (used for Kalimas, Alamat-e-Waqf, Makharij). */
    val meaning: String = "",
    /** Color tone index for cheerful kid-friendly card themes. */
    val colorTone: Int = 0
)

data class QaidaTakhti(
    val number: Int,
    /** Short badge shown on cards (e.g., "1", "2", ..., "28", "M", "A"). */
    val badge: String,
    val stage: QaidaStage,
    val titleEn: String,
    val titleUr: String,
    val subtitleEn: String,
    val ruleSummaryEn: String,
    val ruleSummaryUr: String,
    val pdfPageHint: String,
    val filterTags: List<String>,
    val cards: List<QaidaCardItem>
) {
    val totalCards: Int get() = cards.size
}

data class QaidaMakhraj(
    val lettersArabic: String,
    val exampleArabic: String,
    val placeEn: String,
    val placeUr: String,
    val noteEn: String = ""
)
