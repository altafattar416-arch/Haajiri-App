package com.example.data.qaida

import kotlin.random.Random

enum class QaidaFocusMode(val labelEn: String, val labelUr: String) {
    ZABAR("Zabar", "زبر"),
    ZER("Zer", "زیر"),
    PESH("Pesh", "پیش"),
    TANWEEN("Tanween", "تنوین"),
    MADDAH("Maddah", "مدّہ"),
    LEEN("Leen", "لین"),
    JAZM("Jazm", "جزم"),
    TASHDEED("Tashdeed", "تشدید"),
    MIXED("Mixed", "مکس مشق")
}

/**
 * Generates 50 fresh, unique, authentic Mau (UP) Indo-Pak pronunciation drill cards
 * for ANY Takhti (1..28 + Azaan) OR for any single teacher-selected focus letter.
 *
 * Keeps generated practice drills strictly separated from the authentic book examples
 * so kids get huge variety while teachers always know what is "Kitab" vs "Nayi Mashq (50)".
 */
object QaidaDrillGenerator {

    private const val ZABAR = "\u064E"
    private const val ZER = "\u0650"
    private const val PESH = "\u064F"
    private const val DO_ZABAR = "\u064B"
    private const val DO_ZER = "\u064D"
    private const val DO_PESH = "\u064C"
    private const val KHADA_ZABAR = "\u0670"
    private const val KHADI_ZER = "\u0656"
    private const val ULTA_PESH = "\u0657"
    private const val JAZM = "\u06E1" // Authentic Indian / Mau UP Jazm hook
    private const val SHADDAH = "\u0651"
    private const val MADDAH = "\u0653"

    // Exact 29 Mau (UP) letters (Indo-Pak forms: ک, ی, ہ, ء)
    val letters29: List<String> = listOf(
        "ا", "ب", "ت", "ث", "ج", "ح", "خ", "د", "ذ", "ر",
        "ز", "س", "ش", "ص", "ض", "ط", "ظ", "ع", "غ", "ف",
        "ق", "ک", "ل", "م", "ن", "و", "ہ", "ء", "ی"
    )

    // Consonant letters ideal for combining into natural 2- and 3-letter words
    private val consonants: List<String> = listOf(
        "ب", "ت", "ث", "ج", "ح", "خ", "د", "ذ", "ر", "ز",
        "س", "ش", "ص", "ض", "ط", "ظ", "ع", "غ", "ف", "ق",
        "ک", "ل", "م", "ن", "و", "ہ", "ی"
    )

    // Letters that connect smoothly forward to the next letter (easier Murakkabat shapes)
    private val connectors: List<String> = listOf(
        "ب", "ت", "ث", "ج", "ح", "خ", "س", "ش", "ص", "ض",
        "ط", "ظ", "ع", "غ", "ف", "ق", "ک", "ل", "م", "ن", "ہ", "ی"
    )

    private val nonConnectors = setOf("ا", "د", "ذ", "ر", "ز", "و", "ء")
    private val qalqalah = listOf("ق", "ط", "ب", "ج", "د")
    private val halqi = listOf("ء", "ہ", "ع", "ح", "غ", "خ")
    private val ikhfa = listOf("ت", "ث", "ج", "د", "ذ", "ز", "س", "ش", "ص", "ض", "ط", "ظ", "ف", "ق", "ک")
    private val qamari = listOf("ا", "ب", "ج", "ح", "خ", "ع", "غ", "ف", "ق", "ک", "م", "و", "ہ", "ی")
    private val shamsi = listOf("ت", "ث", "د", "ذ", "ر", "ز", "س", "ش", "ص", "ض", "ط", "ظ", "ل", "ن")
    private val yarmaloonGhunnah = listOf("ی", "م", "ن", "و")
    private val yarmaloonBila = listOf("ل", "ر")

    private val letterUrduName: Map<String, String> = mapOf(
        "ا" to "الف", "ب" to "با", "ت" to "تا", "ث" to "ثا", "ج" to "جیم",
        "ح" to "حا", "خ" to "خا", "د" to "دال", "ذ" to "ذال", "ر" to "را",
        "ز" to "زا", "س" to "سین", "ش" to "شین", "ص" to "صاد", "ض" to "ضاد",
        "ط" to "طا", "ظ" to "ظا", "ع" to "عین", "غ" to "غین", "ف" to "فا",
        "ق" to "قاف", "ک" to "کاف", "ك" to "کاف", "ل" to "لام", "م" to "میم",
        "ن" to "نون", "و" to "واؤ", "ہ" to "ہا", "ه" to "ہا", "ة" to "تا",
        "ء" to "ہمزہ", "أ" to "ہمزہ", "إ" to "ہمزہ", "ؤ" to "ہمزہ", "ئ" to "ہمزہ",
        "ی" to "یا", "ى" to "یا"
    )

    private val letterSound: Map<String, String> = mapOf(
        "ا" to "A", "ب" to "B", "ت" to "T", "ث" to "S", "ج" to "J",
        "ح" to "H", "خ" to "Kh", "د" to "D", "ذ" to "Z", "ر" to "R",
        "ز" to "Z", "س" to "S", "ش" to "Sh", "ص" to "S", "ض" to "Z",
        "ط" to "T", "ظ" to "Z", "ع" to "A", "غ" to "Gh", "ف" to "F",
        "ق" to "Q", "ک" to "K", "ك" to "K", "ل" to "L", "م" to "M",
        "ن" to "N", "و" to "W", "ہ" to "H", "ه" to "H", "ة" to "T",
        "ء" to "A", "أ" to "A", "إ" to "A", "ؤ" to "A", "ئ" to "A",
        "ی" to "Y", "ى" to "Y"
    )

    private val combiningMarks = setOf(
        '\u064B', '\u064C', '\u064D', '\u064E', '\u064F', '\u0650',
        '\u0651', '\u0652', '\u0653', '\u0654', '\u0655', '\u0656',
        '\u0657', '\u0670', '\u06E1', '\u06E2', '\u06DC', '\u06DF'
    )

    /**
     * Splits an Arabic word typed on the keyboard into crisp letter+harakat units
     * for the slide-together animation on the Class Board.
     */
    fun splitArabicUnits(raw: String): List<String> {
        val units = mutableListOf<String>()
        val clean = raw.trim()
        var i = 0
        while (i < clean.length) {
            val ch = clean[i]
            if (ch.isWhitespace() || ch == '۝' || ch == '○' || ch == '•') {
                i++
                continue
            }
            val sb = StringBuilder()
            sb.append(ch)
            i++
            while (i < clean.length && clean[i] in combiningMarks) {
                sb.append(clean[i])
                i++
            }
            units.add(sb.toString())
        }
        return units
    }

    /** Builds a clean Urdu Hijje line for any typed or generated Arabic string. */
    fun buildBasicHijje(raw: String): String {
        val units = splitArabicUnits(raw)
        if (units.isEmpty()) return ""
        val steps = units.take(6).map { u ->
            val base = u.first().toString()
            val name = letterUrduName[base] ?: base
            val mark = when {
                SHADDAH in u && DO_ZABAR in u -> "تشدید دو زبر"
                SHADDAH in u && DO_ZER in u -> "تشدید دو زیر"
                SHADDAH in u && DO_PESH in u -> "تشدید دو پیش"
                SHADDAH in u && ZABAR in u -> "تشدید زبر"
                SHADDAH in u && ZER in u -> "تشدید زیر"
                SHADDAH in u && PESH in u -> "تشدید پیش"
                SHADDAH in u -> "تشدید"
                JAZM in u || '\u0652' in u -> "جزم"
                DO_ZABAR in u -> "دو زبر"
                DO_ZER in u -> "دو زیر"
                DO_PESH in u -> "دو پیش"
                KHADA_ZABAR in u -> "کھڑا زبر"
                KHADI_ZER in u -> "کھڑی زیر"
                ULTA_PESH in u -> "الٹا پیش"
                ZABAR in u -> "زبر"
                ZER in u -> "زیر"
                PESH in u -> "پیش"
                MADDAH in u -> "مدّ"
                else -> ""
            }
            if (mark.isNotEmpty()) "$name $mark $u" else name
        }
        return steps.joinToString("، ") + " = ${raw.trim()}"
    }

    /** Generates a clean phonetic sound guide for a unit or word. */
    private fun syllableSound(letter: String, mark: String): String {
        val c = letterSound[letter] ?: letter
        return when (mark) {
            ZABAR -> "${c}a"
            ZER -> "${c}i"
            PESH -> "${c}u"
            DO_ZABAR -> "${c}an"
            DO_ZER -> "${c}in"
            DO_PESH -> "${c}un"
            KHADA_ZABAR -> "${c}aa"
            KHADI_ZER -> "${c}ee"
            ULTA_PESH -> "${c}oo"
            JAZM -> "$c"
            else -> c
        }
    }

    private fun harakatNameUr(mark: String): String = when (mark) {
        ZABAR -> "زبر"
        ZER -> "زیر"
        PESH -> "پیش"
        DO_ZABAR -> "دو زبر"
        DO_ZER -> "دو زیر"
        DO_PESH -> "دو پیش"
        KHADA_ZABAR -> "کھڑا زبر"
        KHADI_ZER -> "کھڑی زیر"
        ULTA_PESH -> "الٹا پیش"
        else -> ""
    }

    private fun harakatWord(l1: String, m1: String, l2: String, m2: String, l3: String? = null, m3: String? = null): QaidaCardItem {
        val ar = buildString {
            append(l1); append(m1)
            append(l2); append(m2)
            if (l3 != null && m3 != null) { append(l3); append(m3) }
        }
        val parts = mutableListOf("$l1$m1", "$l2$m2")
        val sounds = mutableListOf(syllableSound(l1, m1), syllableSound(l2, m2))
        val h = mutableListOf(
            "${letterUrduName[l1]} ${harakatNameUr(m1)} $l1$m1",
            "${letterUrduName[l2]} ${harakatNameUr(m2)} $l2$m2"
        )
        if (l3 != null && m3 != null) {
            parts += "$l3$m3"
            sounds += syllableSound(l3, m3)
            h += "${letterUrduName[l3]} ${harakatNameUr(m3)} $l3$m3"
        }
        return QaidaCardItem(
            id = "",
            arabic = ar,
            soundRoman = sounds.joinToString("-"),
            groupTag = "Practice Drill",
            ruleLabel = "Nayi Mashq",
            parts = parts,
            hijje = h.joinToString("، ") + " = $ar",
            ijra = "حرکت کو جلدی پڑھیں، ذرا بھی نہ کھینچیں — معروف آواز کے ساتھ مشق کریں۔"
        )
    }

    /**
     * Generates EXACTLY 100 (or max unique possible) varied, progressive pronunciation drills
     * for a given Takhti and active sub-filter.
     *
     * Strict step-by-step progression:
     * - Takhti 3 Zabar / Zabar Mashq -> ONLY Zabar on every letter!
     * - Takhti 3 Zer / Zer Mashq     -> Zabar + Zer combined (NO Pesh yet!)
     * - Takhti 3 Pesh / Pesh Mashq   -> Zabar + Zer + Pesh all three mixed!
     * - Takhti 4 Alif/Yaa/Waw Maddah & Khada/Khadi/Ulta -> Cumulative stage order!
     * - Takhti 5 Waw Leen -> ONLY Waw Leen; Yaa Leen -> Waw + Yaa Leen!
     * - Takhti 7 Do Zabar -> ONLY Do Zabar; Do Zer -> +Do Zer; Do Pesh -> All 3!
     */
    fun generateDrillsForTakhti(
        takhti: QaidaTakhti,
        subFilter: String = "All",
        seed: Long = 1L,
        target: Int = 100
    ): List<QaidaCardItem> {
        val rng = Random(takhti.number * 7919L + seed * 313L + subFilter.hashCode())
        val existing = takhti.cards.map { it.arabic }.toHashSet()
        val out = LinkedHashMap<String, QaidaCardItem>(target + 16)

        fun push(card: QaidaCardItem) {
            val ar = card.arabic.trim()
            if (ar.isEmpty() || ar in existing || ar in out || out.size >= target) return
            val idx = out.size
            out[ar] = card.copy(
                id = "drill_t${takhti.number}_s${seed}_$idx",
                groupTag = "Nayi Mashq",
                colorTone = idx % 6
            )
        }

        var guard = 0
        while (out.size < target && guard < 4200) {
            guard++
            when (takhti.number) {
                1 -> {
                    val a = letters29[rng.nextInt(letters29.size)]
                    val b = letters29[rng.nextInt(letters29.size)]
                    if (a == b) continue
                    val c = letters29[rng.nextInt(letters29.size)]
                    val pattern = out.size % 3
                    val pair = when {
                        pattern == 0 -> "$a  $b"
                        pattern == 1 && c != a && c != b -> "$a  $b  $c"
                        else -> "$b  $a"
                    }
                    val listParts = pair.split("  ")
                    push(
                        QaidaCardItem(
                            id = "",
                            arabic = pair,
                            soundRoman = listParts.joinToString(" • ") { letterSound[it] ?: it },
                            groupTag = "Nayi Mashq",
                            parts = listParts,
                            hijje = listParts.joinToString("، ") { letterUrduName[it] ?: it },
                            ijra = "الگ الگ پہچان کریں اور صحیح مخرج سے صاف ادا کریں۔"
                        )
                    )
                }

                2 -> {
                    // Fresh 2-letter and 3-letter Murakkabat shapes
                    val twoLetter = rng.nextBoolean()
                    val c1 = connectors[rng.nextInt(connectors.size)]
                    val c2 = consonants[rng.nextInt(consonants.size)]
                    if (twoLetter) {
                        push(
                            QaidaCardItem(
                                id = "",
                                arabic = "$c1$c2",
                                soundRoman = "${letterUrduName[c1]} + ${letterUrduName[c2]}",
                                groupTag = "Nayi Mashq",
                                parts = listOf(c1, c2),
                                hijje = "${letterUrduName[c1]}، ${letterUrduName[c2]} = $c1$c2",
                                ijra = "ملے ہوئے حروف کی شکل اور نقطے غور سے پہچانیں۔"
                            )
                        )
                    } else {
                        val c2Conn = connectors[rng.nextInt(connectors.size)]
                        val c3 = consonants[rng.nextInt(consonants.size)]
                        push(
                            QaidaCardItem(
                                id = "",
                                arabic = "$c1$c2Conn$c3",
                                soundRoman = "${letterSound[c1]} + ${letterSound[c2Conn]} + ${letterSound[c3]}",
                                groupTag = "Nayi Mashq",
                                parts = listOf(c1, c2Conn, c3),
                                hijje = "${letterUrduName[c1]}، ${letterUrduName[c2Conn]}، ${letterUrduName[c3]} = $c1$c2Conn$c3",
                                ijra = "تینوں حرفوں کو الگ الگ پہچان کر ملا ہوا پڑھیں۔"
                            )
                        )
                    }
                }

                3 -> {
                    // STRICT PROGRESSIVE HARAKAT:
                    // Zabar / Zabar Mashq -> ONLY Zabar on every letter!
                    // Zer / Zer Mashq     -> Zabar + Zer combined (NO Pesh yet!)
                    // Pesh / Pesh Mashq   -> Zabar + Zer + Pesh all three mixed!
                    // All                 -> Graded: 0..33 Zabar, 34..66 Zabar+Zer, 67..99 all 3!
                    val isZabarOnly = subFilter.contains("Zabar", ignoreCase = true)
                    val isZerStage = subFilter.contains("Zer", ignoreCase = true)
                    val isPeshStage = subFilter.contains("Pesh", ignoreCase = true)
                    val stage = when {
                        isZabarOnly -> 0
                        isZerStage -> 1
                        isPeshStage -> 2
                        out.size < target / 3 -> 0
                        out.size < (target * 2) / 3 -> 1
                        else -> 2
                    }
                    val l1 = consonants[rng.nextInt(consonants.size)]
                    val l2 = consonants[rng.nextInt(consonants.size)]
                    val l3 = consonants[rng.nextInt(consonants.size)]
                    val isTwoLetterDrill = (subFilter == "Zabar" || subFilter == "Zer" || subFilter == "Pesh") && rng.nextBoolean()
                    val card = when (stage) {
                        0 -> {
                            // ONLY ZABAR
                            if (isTwoLetterDrill) harakatWord(l1, ZABAR, l2, ZABAR)
                            else harakatWord(l1, ZABAR, l2, ZABAR, l3, ZABAR)
                        }
                        1 -> {
                            // ZABAR + ZER MIXED (zero Pesh!)
                            if (isTwoLetterDrill) {
                                if (rng.nextBoolean()) harakatWord(l1, ZER, l2, ZABAR)
                                else harakatWord(l1, ZABAR, l2, ZER)
                            } else {
                                val pick = rng.nextInt(4)
                                when (pick) {
                                    0 -> harakatWord(l1, ZABAR, l2, ZER, l3, ZABAR)
                                    1 -> harakatWord(l1, ZER, l2, ZABAR, l3, ZABAR)
                                    2 -> harakatWord(l1, ZER, l2, ZER, l3, ZABAR)
                                    else -> harakatWord(l1, ZABAR, l2, ZER, l3, ZER)
                                }
                            }
                        }
                        else -> {
                            // ZABAR + ZER + PESH ALL THREE COMBINED
                            if (isTwoLetterDrill) {
                                val pick = rng.nextInt(3)
                                when (pick) {
                                    0 -> harakatWord(l1, PESH, l2, ZER)
                                    1 -> harakatWord(l1, PESH, l2, ZABAR)
                                    else -> harakatWord(l1, ZABAR, l2, PESH)
                                }
                            } else {
                                val pick = rng.nextInt(5)
                                when (pick) {
                                    0 -> harakatWord(l1, PESH, l2, ZER, l3, ZABAR)
                                    1 -> harakatWord(l1, PESH, l2, ZABAR, l3, ZER)
                                    2 -> harakatWord(l1, ZABAR, l2, PESH, l3, ZER)
                                    3 -> harakatWord(l1, PESH, l2, PESH, l3, ZABAR)
                                    else -> harakatWord(l1, ZABAR, l2, ZER, l3, PESH)
                                }
                            }
                        }
                    }
                    push(card)
                }

                4 -> {
                    // PROGRESSIVE MADDAH & STANDING HARAKAT:
                    // Alif Maddah -> Alif Maddah + Zabar only
                    // Yaa Maddah  -> Yaa Maddah (+ Alif Maddah mix)
                    // Waw Maddah  -> Waw Maddah (+ Alif/Yaa Maddah mix)
                    // Khada Zabar -> Khada Zabar + simple harakat
                    // Khadi Zer   -> Khadi Zer (+ Khada Zabar mix)
                    // Ulta Pesh   -> Ulta Pesh (+ Khada Zabar + Khadi Zer mix)
                    val c1 = consonants[rng.nextInt(consonants.size)]
                    val c2 = consonants[rng.nextInt(consonants.size)]
                    val c3 = consonants[rng.nextInt(consonants.size)]
                    val kind = when {
                        subFilter.contains("Alif", ignoreCase = true) -> 0
                        subFilter.contains("Yaa", ignoreCase = true) -> if (rng.nextInt(10) < 7) 1 else 0
                        subFilter.contains("Waw", ignoreCase = true) -> when {
                            rng.nextInt(10) < 6 -> 2
                            rng.nextBoolean() -> 1
                            else -> 0
                        }
                        subFilter.contains("Khada", ignoreCase = true) -> 3
                        subFilter.contains("Khadi", ignoreCase = true) -> if (rng.nextInt(10) < 7) 4 else 3
                        subFilter.contains("Ulta", ignoreCase = true) -> when {
                            rng.nextInt(10) < 6 -> 5
                            rng.nextBoolean() -> 4
                            else -> 3
                        }
                        else -> (out.size * 6) / target
                    }
                    val card = when (kind) {
                        0 -> {
                            // Alif Maddah + Zabar only
                            val ar = if (rng.nextBoolean()) "$c1${ZABAR}ا$c2$ZABAR" else "$c1${ZABAR}ا$c2$ZABAR$c3$ZABAR"
                            QaidaCardItem(
                                id = "",
                                arabic = ar,
                                soundRoman = "${syllableSound(c1, KHADA_ZABAR)}-${syllableSound(c2, ZABAR)}",
                                groupTag = "Nayi Mashq",
                                parts = splitArabicUnits(ar),
                                hijje = buildBasicHijje(ar),
                                ijra = "الف مدّہ کو ایک الف کے برابر کھینچیں اور زبر کو جلدی پڑھیں۔"
                            )
                        }
                        1 -> {
                            // Yaa Maddah + simple harakat
                            val ar = if (rng.nextBoolean()) "$c1${ZER}ی$JAZM$c2$ZABAR" else "$c1$ZABAR$c2${ZER}ی$JAZM$c3$ZABAR"
                            QaidaCardItem(
                                id = "",
                                arabic = ar,
                                soundRoman = "${syllableSound(c1, KHADI_ZER)}-${syllableSound(c2, ZABAR)}",
                                groupTag = "Nayi Mashq",
                                parts = splitArabicUnits(ar),
                                hijje = buildBasicHijje(ar),
                                ijra = "یا مدّہ کو ایک الف کے برابر معروف کھینچ کر پڑھیں (مجہول نہ ہو)۔"
                            )
                        }
                        2 -> {
                            // Waw Maddah + harakat
                            val ar = if (rng.nextBoolean()) "$c1${PESH}و$JAZM$c2$ZABAR" else "$c1$ZABAR$c2${PESH}و$JAZM$c3$ZABAR"
                            QaidaCardItem(
                                id = "",
                                arabic = ar,
                                soundRoman = "${syllableSound(c1, ULTA_PESH)}-${syllableSound(c2, ZABAR)}",
                                groupTag = "Nayi Mashq",
                                parts = splitArabicUnits(ar),
                                hijje = buildBasicHijje(ar),
                                ijra = "واؤ مدّہ کو ہونٹ گول کرکے ایک الف کھینچ کر پڑھیں۔"
                            )
                        }
                        3 -> {
                            val ar = if (rng.nextBoolean()) "$c1$KHADA_ZABAR$c2$ZABAR" else "$c1$KHADA_ZABAR$c2$ZABAR$c3$ZABAR"
                            QaidaCardItem(
                                id = "",
                                arabic = ar,
                                soundRoman = "${syllableSound(c1, KHADA_ZABAR)}-${syllableSound(c2, ZABAR)}",
                                groupTag = "Nayi Mashq",
                                parts = splitArabicUnits(ar),
                                hijje = buildBasicHijje(ar),
                                ijra = "کھڑا زبر الف مدّہ کے برابر ہے — ایک الف کھینچیں۔"
                            )
                        }
                        4 -> {
                            val ar = "$c1$ZER$c2$KHADI_ZER"
                            QaidaCardItem(
                                id = "",
                                arabic = ar,
                                soundRoman = "${syllableSound(c1, ZER)}-${syllableSound(c2, KHADI_ZER)}",
                                groupTag = "Nayi Mashq",
                                parts = listOf("$c1$ZER", "$c2$KHADI_ZER"),
                                hijje = buildBasicHijje(ar),
                                ijra = "کھڑی زیر یا مدّہ کے برابر ہے — ایک الف کھینچیں۔"
                            )
                        }
                        else -> {
                            val ar = "$c1$ZABAR$c2$ULTA_PESH"
                            QaidaCardItem(
                                id = "",
                                arabic = ar,
                                soundRoman = "${syllableSound(c1, ZABAR)}-${syllableSound(c2, ULTA_PESH)}",
                                groupTag = "Nayi Mashq",
                                parts = listOf("$c1$ZABAR", "$c2$ULTA_PESH"),
                                hijje = buildBasicHijje(ar),
                                ijra = "الٹا پیش واؤ مدّہ کے برابر ہے — ایک الف کھینچیں۔"
                            )
                        }
                    }
                    push(card)
                }

                5 -> {
                    // PROGRESSIVE LEEN:
                    // Waw Leen -> ONLY Waw Leen
                    // Yaa Leen -> Yaa Leen (+ 25% Waw Leen cumulative)
                    val c1 = consonants[rng.nextInt(consonants.size)]
                    val c2 = consonants[rng.nextInt(consonants.size)]
                    val isWaw = when {
                        subFilter.contains("Waw", ignoreCase = true) -> true
                        subFilter.contains("Yaa", ignoreCase = true) -> rng.nextInt(10) < 2
                        else -> out.size < target / 2
                    }
                    val glide = if (isWaw) "و$JAZM" else "ی$JAZM"
                    val name = if (isWaw) "واؤ لین" else "یا لین"
                    val endM = listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    val ar = "$c1$ZABAR$glide$c2$endM"
                    push(
                        QaidaCardItem(
                            id = "",
                            arabic = ar,
                            soundRoman = "${letterSound[c1]}${if (isWaw) "aw" else "ay"}-${syllableSound(c2, endM)}",
                            groupTag = "Nayi Mashq",
                            parts = listOf("$c1$ZABAR$glide", "$c2$endM"),
                            hijje = "${letterUrduName[c1]} ${if (isWaw) "واؤ" else "یا"} زبر $c1$ZABAR$glide، ${letterUrduName[c2]} ${harakatNameUr(endM)} $c2$endM",
                            ijra = "$name ہے — نرم آواز کے ساتھ جلدی اور معروف پڑھیں۔"
                        )
                    )
                }

                7 -> {
                    // PROGRESSIVE TANWEEN:
                    // Do Zabar -> ONLY Do Zabar (with Zabar stems)
                    // Do Zer   -> Do Zer (+ 30% Do Zabar) with Zabar+Zer stems
                    // Do Pesh  -> Do Pesh + Do Zer + Do Zabar all three!
                    val c1 = consonants[rng.nextInt(consonants.size)]
                    val c2 = consonants[rng.nextInt(consonants.size)]
                    val (tan, m1) = when {
                        subFilter.contains("Do Zabar", ignoreCase = true) -> DO_ZABAR to ZABAR
                        subFilter.contains("Do Zer", ignoreCase = true) -> {
                            val t = if (rng.nextInt(10) < 7) DO_ZER else DO_ZABAR
                            t to (if (rng.nextBoolean()) ZABAR else ZER)
                        }
                        subFilter.contains("Do Pesh", ignoreCase = true) -> {
                            val t = when {
                                rng.nextInt(10) < 6 -> DO_PESH
                                rng.nextBoolean() -> DO_ZER
                                else -> DO_ZABAR
                            }
                            t to listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                        }
                        out.size < target / 3 -> DO_ZABAR to ZABAR
                        out.size < (target * 2) / 3 -> DO_ZER to (if (rng.nextBoolean()) ZABAR else ZER)
                        else -> DO_PESH to listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    }
                    val ar = if (tan == DO_ZABAR && c2 != "ء") "$c1$m1$c2$tan" + "ا" else "$c1$m1$c2$tan"
                    push(
                        QaidaCardItem(
                            id = "",
                            arabic = ar,
                            soundRoman = "${syllableSound(c1, m1)}-${syllableSound(c2, tan)}",
                            groupTag = "Nayi Mashq",
                            parts = listOf("$c1$m1", if (tan == DO_ZABAR && c2 != "ء") "$c2${tan}ا" else "$c2$tan"),
                            hijje = "${letterUrduName[c1]} ${harakatNameUr(m1)} $c1$m1، ${letterUrduName[c2]} ${harakatNameUr(tan)} $c2$tan = $ar",
                            ijra = "تنوین میں نون ساکن کی آواز صاف نکلے (دو زبر کے الف کا ہجّے نہیں ہوتا)۔"
                        )
                    )
                }

                8 -> {
                    // Tanween vs Noon Sakin comparison pairs
                    val c = consonants[rng.nextInt(consonants.size)]
                    val idx = rng.nextInt(3)
                    val tan = listOf(DO_ZABAR, DO_ZER, DO_PESH)[idx]
                    val shortM = listOf(ZABAR, ZER, PESH)[idx]
                    val left = if (tan == DO_ZABAR && c != "ء") "$c${tan}ا" else "$c$tan"
                    val right = "$c$shortM" + "ن$JAZM"
                    push(
                        QaidaCardItem(
                            id = "",
                            arabic = "$left  |  $right",
                            soundRoman = "${syllableSound(c, tan)} = ${syllableSound(c, tan)}",
                            groupTag = "Nayi Mashq",
                            parts = listOf(left, right),
                            hijje = "${letterUrduName[c]} ${harakatNameUr(tan)} $left برابر ${letterUrduName[c]} نون ${harakatNameUr(shortM)} $right",
                            ijra = "تنوین اور نون ساکن کی آواز ایک جیسی ہوتی ہے۔"
                        )
                    )
                }

                9 -> {
                    // Izhar-e-Halqi (6 throat letters: ء ہ ع ح غ خ)
                    val c1 = consonants[rng.nextInt(consonants.size)]
                    val m1 = listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    val h = halqi[rng.nextInt(halqi.size)]
                    val mh = listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    val c2 = consonants[rng.nextInt(consonants.size)]
                    val isTanween = rng.nextBoolean()
                    val first = if (isTanween) "$c1$m1$c2$DO_ZER" else "$c1$m1" + "ن$JAZM"
                    val second = "$h$mh$c2$ZABAR"
                    push(
                        QaidaCardItem(
                            id = "",
                            arabic = "$first $second",
                            soundRoman = "Izhar before ${letterSound[h]} (${letterUrduName[h]})",
                            groupTag = "Nayi Mashq",
                            parts = listOf(first, second),
                            hijje = buildBasicHijje("$first $second"),
                            ijra = "حروفِ حلقی (${letterUrduName[h]}) آگیا — نون/تنوین کو بلا غنّہ صاف ظاہر کرکے پڑھیں!"
                        )
                    )
                }

                10 -> {
                    // Ikhfa-e-Haqiqi (15 Ikhfa letters)
                    val c1 = consonants[rng.nextInt(consonants.size)]
                    val m1 = listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    val ik = ikhfa[rng.nextInt(ikhfa.size)]
                    val mik = listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    val endC = consonants[rng.nextInt(consonants.size)]
                    val isTanween = rng.nextBoolean()
                    val first = if (isTanween) "$c1$m1$endC$DO_PESH" else "$c1$m1" + "ن$JAZM"
                    val second = "$ik$mik$c1$ZABAR"
                    push(
                        QaidaCardItem(
                            id = "",
                            arabic = "$first $second",
                            soundRoman = "Ikhfa before ${letterSound[ik]} (1 Alif Ghunnah)",
                            groupTag = "Nayi Mashq",
                            parts = listOf(first, second),
                            hijje = buildBasicHijje("$first $second"),
                            ijra = "حروفِ اخفاء (${letterUrduName[ik]}) آگیا — نون کی آواز ناک میں چھپا کر ایک الف غنّہ کریں۔"
                        )
                    )
                }

                11 -> {
                    // Jazm / Sukoon (Non-Qalqalah preferred)
                    val nonQ = consonants.filter { it !in qalqalah }
                    val c1 = consonants[rng.nextInt(consonants.size)]
                    val c2 = nonQ[rng.nextInt(nonQ.size)]
                    val c3 = consonants[rng.nextInt(consonants.size)]
                    val m1 = listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    val m3 = listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    val ar = "$c1$m1$c2$JAZM$c3$m3"
                    push(
                        QaidaCardItem(
                            id = "",
                            arabic = ar,
                            soundRoman = "${syllableSound(c1, m1)}${letterSound[c2]}-${syllableSound(c3, m3)}",
                            groupTag = "Nayi Mashq",
                            parts = listOf("$c1$m1$c2$JAZM", "$c3$m3"),
                            hijje = "${letterUrduName[c1]} ${letterUrduName[c2]} ${harakatNameUr(m1)} $c1$m1$c2$JAZM، ${letterUrduName[c3]} ${harakatNameUr(m3)} $c3$m3 = $ar",
                            ijra = "جزم والے ساکن حرف کو پچھلے حرف سے ملا کر پڑھیں (بغیر جھٹکے/قلقلہ کے)۔"
                        )
                    )
                }

                12 -> {
                    // Qalqalah (ONLY ق ط ب ج د!)
                    val q = qalqalah[rng.nextInt(qalqalah.size)]
                    val c1 = consonants[rng.nextInt(consonants.size)]
                    val m1 = listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    val shortWord = rng.nextBoolean()
                    val ar = if (shortWord) {
                        "$c1$m1$q$JAZM"
                    } else {
                        val c3 = consonants[rng.nextInt(consonants.size)]
                        "$c1$m1$q$JAZM$c3$ZABAR"
                    }
                    push(
                        QaidaCardItem(
                            id = "",
                            arabic = ar,
                            soundRoman = "Qalqalah on ${letterUrduName[q]} (${letterSound[q]})",
                            groupTag = "Nayi Mashq",
                            parts = splitArabicUnits(ar),
                            hijje = buildBasicHijje(ar),
                            ijra = "${letterUrduName[q]} حروفِ قلقلہ (قُطۡبُ جَدٍّ) میں سے ہے — مخرج ٹکرا کر ہلکی گونج کے ساتھ الگ کریں!"
                        )
                    )
                }

                13 -> {
                    // Tashdeed + Ghunnah (نّ / مّ)
                    val c1 = consonants[rng.nextInt(consonants.size)]
                    val isGhunnah = rng.nextInt(3) == 0
                    val c2 = if (isGhunnah) (if (rng.nextBoolean()) "ن" else "م") else consonants[rng.nextInt(consonants.size)]
                    val m1 = listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    val m2 = listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    val ar = "$c1$m1$c2$SHADDAH$m2"
                    push(
                        QaidaCardItem(
                            id = "",
                            arabic = ar,
                            soundRoman = if (isGhunnah) "Ghunnah (${letterSound[c2]}ّ)" else "Tashdeed (${letterSound[c2]}ّ)",
                            groupTag = "Nayi Mashq",
                            parts = listOf("$c1$m1$c2$JAZM", "$c2$m2"),
                            hijje = "${letterUrduName[c1]} ${letterUrduName[c2]} ${harakatNameUr(m1)}، ${letterUrduName[c2]} ${harakatNameUr(m2)} = $ar",
                            ijra = if (isGhunnah) {
                                "${letterUrduName[c2]} پر تشدید ہے — ایک الف کے برابر ناک میں غنّہ کریں!"
                            } else {
                                "تشدید والے حرف کو دو مرتبہ سختی سے پڑھیں۔"
                            }
                        )
                    )
                }

                14 -> {
                    // Raa Pur vs Barik — respects filter chip!
                    val isPur = when {
                        subFilter.contains("Pur", ignoreCase = true) -> true
                        subFilter.contains("Barik", ignoreCase = true) -> false
                        else -> out.size < target / 2
                    }
                    val c = consonants[rng.nextInt(consonants.size)]
                    val ar: String
                    val rule: String
                    if (isPur) {
                        val kind = rng.nextInt(3)
                        when (kind) {
                            0 -> {
                                val m = if (rng.nextBoolean()) ZABAR else PESH
                                ar = "ر$m$c$ZABAR"
                                rule = "را پر زبر/پیش ہے — پُر (موٹی) پڑھیں۔"
                            }
                            1 -> {
                                val m = if (rng.nextBoolean()) ZABAR else PESH
                                ar = "$c$m" + "ر$JAZM$c$ZABAR"
                                rule = "را ساکن سے پہلے زبر/پیش ہے — را پُر ہوگی۔"
                            }
                            else -> {
                                ar = "م$ZER" + "ر$JAZM" + "ص$ZABAR$c$ZABAR"
                                rule = "را ساکن سے پہلے زیر مگر بعد میں حروفِ مستعلیہ — را پُر!"
                            }
                        }
                    } else {
                        val kind = rng.nextInt(2)
                        if (kind == 0) {
                            ar = "ر$ZER$c$ZABAR"
                            rule = "را کے نیچے زیر ہے — باریک پڑھیں۔"
                        } else {
                            ar = "$c$ZER" + "ر$JAZM$c$ZABAR"
                            rule = "را ساکن سے پہلے اصلی زیر ہے — را باریک ہوگی۔"
                        }
                    }
                    push(
                        QaidaCardItem(
                            id = "",
                            arabic = ar,
                            soundRoman = if (isPur) "Raa Pur (Heavy)" else "Raa Barik (Light)",
                            groupTag = "Nayi Mashq",
                            parts = splitArabicUnits(ar),
                            hijje = buildBasicHijje(ar),
                            ijra = rule
                        )
                    )
                }

                15 -> {
                    // Laam-e-Ta'reef: Qamari vs Shamsi — respects filter chip!
                    val isQamari = when {
                        subFilter.contains("Qamari", ignoreCase = true) -> true
                        subFilter.contains("Shamsi", ignoreCase = true) -> false
                        else -> out.size < target / 2
                    }
                    val l = if (isQamari) qamari[rng.nextInt(qamari.size)] else shamsi[rng.nextInt(shamsi.size)]
                    val c2 = consonants[rng.nextInt(consonants.size)]
                    val m = listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    val ar = if (isQamari) "اَلۡ$l$m$c2$PESH" else "اَل$l$SHADDAH$m$c2$PESH"
                    push(
                        QaidaCardItem(
                            id = "",
                            arabic = ar,
                            soundRoman = if (isQamari) "Qamari (Clear Laam)" else "Shamsi (Idgham)",
                            groupTag = "Nayi Mashq",
                            parts = splitArabicUnits(ar),
                            hijje = buildBasicHijje(ar),
                            ijra = if (isQamari) {
                                "${letterUrduName[l]} حروفِ قمری میں سے ہے — لام تعریف صاف ظاہر کریں۔"
                            } else {
                                "${letterUrduName[l]} حروفِ شمسی میں سے ہے — لام کا ${letterUrduName[l]} میں ادغام ہوگا۔"
                            }
                        )
                    )
                }

                16 -> {
                    // Lafz-e-Allah (Pur after Zabar/Pesh, Barik after Zer) — respects filter chip!
                    val c1 = consonants[rng.nextInt(consonants.size)]
                    val c2 = consonants[rng.nextInt(consonants.size)]
                    val m = when {
                        subFilter.contains("Pur", ignoreCase = true) -> if (rng.nextBoolean()) ZABAR else PESH
                        subFilter.contains("Barik", ignoreCase = true) -> ZER
                        else -> listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    }
                    val isPur = m != ZER
                    val ar = "$c1$ZABAR$c2$m اللّٰہُ"
                    push(
                        QaidaCardItem(
                            id = "",
                            arabic = ar,
                            soundRoman = if (isPur) "Allah Pur (Heavy)" else "Allah Barik (Light)",
                            groupTag = "Nayi Mashq",
                            parts = listOf("$c1$ZABAR$c2$m", "اللّٰہُ"),
                            hijje = buildBasicHijje("$c1$ZABAR$c2$m") + "، لفظِ اللّٰہ",
                            ijra = if (isPur) {
                                "لفظِ اللّٰہ کے لام سے پہلے زبر/پیش ہے — لام پُر (موٹا) پڑھیں۔"
                            } else {
                                "لفظِ اللّٰہ کے لام سے پہلے زیر ہے — لام باریک پڑھیں۔"
                            }
                        )
                    )
                }

                18 -> {
                    // Tashdeed Ma'at-Tashdeed
                    val c1 = consonants[rng.nextInt(consonants.size)]
                    val c2 = connectors[rng.nextInt(connectors.size)]
                    val c3 = consonants[rng.nextInt(consonants.size)]
                    val ar = "$c1$ZABAR$c2$SHADDAH$ZER$c3$SHADDAH$ZABAR"
                    push(
                        QaidaCardItem(
                            id = "",
                            arabic = ar,
                            soundRoman = "Double Tashdeed",
                            groupTag = "Nayi Mashq",
                            parts = splitArabicUnits(ar),
                            hijje = buildBasicHijje(ar),
                            ijra = "دونوں مشدّد حرفوں کو مضبوطی سے دو دو بار ادا کریں۔"
                        )
                    )
                }

                22 -> {
                    // Meem Sakin (Izhar / Ikhfa / Idgham Shafawi) — respects filter chip!
                    val c1 = consonants[rng.nextInt(consonants.size)]
                    val kind = when {
                        subFilter.contains("Izhar", ignoreCase = true) -> 0
                        subFilter.contains("Ikhfa", ignoreCase = true) -> 1
                        subFilter.contains("Idgham", ignoreCase = true) -> 2
                        else -> rng.nextInt(3)
                    }
                    val c2 = when (kind) {
                        1 -> "ب"
                        2 -> "م"
                        else -> consonants.filter { it != "ب" && it != "م" }[rng.nextInt(consonants.size - 2)]
                    }
                    val ar = "$c1$PESH" + "م$JAZM $c2${if (kind == 2) SHADDAH else ""}$ZABAR$c1$ZABAR"
                    val label = when (kind) {
                        1 -> "Ikhfa Shafawi"
                        2 -> "Idgham Shafawi"
                        else -> "Izhar Shafawi"
                    }
                    push(
                        QaidaCardItem(
                            id = "",
                            arabic = ar,
                            soundRoman = label,
                            groupTag = "Nayi Mashq",
                            parts = listOf("$c1$PESH" + "م$JAZM", "$c2$ZABAR$c1$ZABAR"),
                            hijje = buildBasicHijje(ar),
                            ijra = when (kind) {
                                1 -> "میم ساکن کے بعد با ہے — ہونٹ ملا کر غنّہ کے ساتھ اخفائے شفوی کریں۔"
                                2 -> "میم ساکن کے بعد میم ہے — غنّہ کے ساتھ ادغامِ شفوی کریں۔"
                                else -> "میم ساکن کو صاف ظاہر کرکے جلدی پڑھیں (اظہارِ شفوی)۔"
                            }
                        )
                    )
                }

                23 -> {
                    // Iqlab (Noon Sakin / Tanween + Baa)
                    val c1 = consonants[rng.nextInt(consonants.size)]
                    val c2 = consonants[rng.nextInt(consonants.size)]
                    val m1 = listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    val isTanween = rng.nextBoolean()
                    val first = if (isTanween) "$c1$m1$c2$DO_PESH" else "$c1$m1" + "ن$JAZM"
                    val second = "ب$ZABAR$c2$ZABAR"
                    push(
                        QaidaCardItem(
                            id = "",
                            arabic = "$first $second",
                            soundRoman = "Iqlab (Turn N into M)",
                            groupTag = "Nayi Mashq",
                            parts = listOf(first, second),
                            hijje = buildBasicHijje("$first $second"),
                            ijra = "نون ساکن/تنوین کے بعد با ہے — نون کو میم سے بدل کر غنّہ کے ساتھ پڑھیں۔"
                        )
                    )
                }

                24 -> {
                    // Idgham Yarmaloon (Bila-Ghunnah ل ر, Ma'al-Ghunnah ی م ن و) — respects filter chip!
                    val c1 = consonants[rng.nextInt(consonants.size)]
                    val c2 = consonants[rng.nextInt(consonants.size)]
                    val m1 = listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    val isBila = when {
                        subFilter.contains("Bila", ignoreCase = true) -> true
                        subFilter.contains("Ghunnah", ignoreCase = true) -> false
                        else -> out.size < target / 2
                    }
                    val nextL = if (isBila) yarmaloonBila[rng.nextInt(yarmaloonBila.size)] else yarmaloonGhunnah[rng.nextInt(yarmaloonGhunnah.size)]
                    val first = if (rng.nextBoolean()) "$c1$m1" + "ن$JAZM" else "$c1$m1$c2$DO_ZABAR"
                    val second = "$nextL$SHADDAH$ZABAR$c2$ZABAR"
                    push(
                        QaidaCardItem(
                            id = "",
                            arabic = "$first $second",
                            soundRoman = if (isBila) "Idgham Bila-Ghunnah ($nextL)" else "Idgham Ma'al-Ghunnah ($nextL)",
                            groupTag = "Nayi Mashq",
                            parts = listOf(first, second),
                            hijje = buildBasicHijje("$first $second"),
                            ijra = if (isBila) {
                                "نون/تنوین کے بعد ${letterUrduName[nextL]} ہے — بلا غنّہ ادغام کریں!"
                            } else {
                                "نون/تنوین کے بعد ${letterUrduName[nextL]} ہے — ناک میں غنّہ کے ساتھ ادغام کریں!"
                            }
                        )
                    )
                }

                else -> {
                    // Fallback mixed fluency drills + cycled authentic review items
                    // so Takhtis 6, 17, 19, 20, 21, 25, 26, 27, 28, Azaan always give 50 rich cards!
                    val c1 = consonants[rng.nextInt(consonants.size)]
                    val c2 = consonants[rng.nextInt(consonants.size)]
                    val c3 = consonants[rng.nextInt(consonants.size)]
                    val marks = listOf(ZABAR, ZER, PESH, KHADA_ZABAR, KHADI_ZER, ULTA_PESH)
                    val m1 = marks[rng.nextInt(marks.size)]
                    val m2 = listOf(ZABAR, ZER, PESH, JAZM)[rng.nextInt(4)]
                    val m3 = listOf(ZABAR, ZER, PESH, DO_PESH)[rng.nextInt(4)]
                    val ar = if (m2 == JAZM) "$c1$ZABAR$c2$JAZM$c3$m3" else "$c1$m1$c2$m2$c3$m3"
                    push(
                        QaidaCardItem(
                            id = "",
                            arabic = ar,
                            soundRoman = "Mix Mashq • ${takhti.titleEn}",
                            groupTag = "Nayi Mashq",
                            parts = splitArabicUnits(ar),
                            hijje = buildBasicHijje(ar),
                            ijra = "حرکات، مدّہ، جزم اور تنوین کی تیز مشق — صاف مخرج کے ساتھ پڑھیں۔"
                        )
                    )
                }
            }
        }

        return out.values.toList()
    }

    /**
     * Shortcut: "1 Letter -> 100 Examples" for Ustad's classroom drill.
     * Strict progression:
     * - ZABAR -> ONLY Zabar on every letter!
     * - ZER   -> Zabar + Zer combined (no Pesh!)
     * - PESH  -> Zabar + Zer + Pesh all three mixed!
     */
    fun generateForFocusLetter(
        focusLetter: String,
        mode: QaidaFocusMode,
        seed: Long = 1L,
        count: Int = 100
    ): List<QaidaCardItem> {
        val f = focusLetter.ifBlank { "ب" }
        val rng = Random(f.hashCode() * 997L + mode.ordinal * 4099L + seed * 131L)
        val out = LinkedHashMap<String, QaidaCardItem>(count + 16)
        var guard = 0
        while (out.size < count && guard < 4200) {
            guard++
            val a = consonants[rng.nextInt(consonants.size)]
            val b = consonants[rng.nextInt(consonants.size)]
            if (a == f && b == f && guard < 500) continue
            val pos = out.size % 3
            val card = when (mode) {
                QaidaFocusMode.ZABAR -> when (pos) {
                    0 -> harakatWord(f, ZABAR, a, ZABAR, b, ZABAR)
                    1 -> harakatWord(a, ZABAR, f, ZABAR, b, ZABAR)
                    else -> harakatWord(a, ZABAR, b, ZABAR, f, ZABAR)
                }
                QaidaFocusMode.ZER -> when (pos) {
                    0 -> harakatWord(f, ZER, a, ZABAR, b, ZABAR)
                    1 -> harakatWord(a, ZABAR, f, ZER, b, ZABAR)
                    else -> harakatWord(a, ZER, b, ZABAR, f, ZER)
                }
                QaidaFocusMode.PESH -> when (pos) {
                    0 -> harakatWord(f, PESH, a, ZER, b, ZABAR)
                    1 -> harakatWord(a, PESH, f, ZER, b, ZABAR)
                    else -> harakatWord(a, ZABAR, b, ZER, f, PESH)
                }
                QaidaFocusMode.TANWEEN -> {
                    val tan = listOf(DO_ZABAR, DO_ZER, DO_PESH)[out.size % 3]
                    val ar = if (tan == DO_ZABAR && f != "ء") "$a$ZABAR$b$ZABAR$f${tan}ا" else "$a$ZABAR$b$ZER$f$tan"
                    QaidaCardItem(
                        id = "",
                        arabic = ar,
                        soundRoman = "${syllableSound(a, ZABAR)}-${syllableSound(b, ZABAR)}-${syllableSound(f, tan)}",
                        groupTag = "Focus: $f",
                        parts = splitArabicUnits(ar),
                        hijje = buildBasicHijje(ar),
                        ijra = "${letterUrduName[f]} پر تنوین (${harakatNameUr(tan)}) ہے — نون ساکن کی آواز صاف نکلے۔"
                    )
                }
                QaidaFocusMode.MADDAH -> {
                    val mKind = out.size % 3
                    val ar = when (mKind) {
                        0 -> "$f${ZABAR}ا$a$ZABAR"
                        1 -> "$f${ZER}ی$JAZM$a$ZABAR"
                        else -> "$f${PESH}و$JAZM$a$ZABAR"
                    }
                    QaidaCardItem(
                        id = "",
                        arabic = ar,
                        soundRoman = "${letterUrduName[f]} Maddah",
                        groupTag = "Focus: $f",
                        parts = splitArabicUnits(ar),
                        hijje = buildBasicHijje(ar),
                        ijra = "حرفِ مدّہ کو ایک الف کے برابر کھینچ کر پڑھیں۔"
                    )
                }
                QaidaFocusMode.LEEN -> {
                    val isWaw = rng.nextBoolean()
                    val ar = "$f$ZABAR${if (isWaw) "و" else "ی"}$JAZM$a$ZABAR"
                    QaidaCardItem(
                        id = "",
                        arabic = ar,
                        soundRoman = "${letterUrduName[f]} ${if (isWaw) "Waw" else "Yaa"} Leen",
                        groupTag = "Focus: $f",
                        parts = splitArabicUnits(ar),
                        hijje = buildBasicHijje(ar),
                        ijra = "حروفِ لین کو نرمی اور جلدی کے ساتھ ادا کریں۔"
                    )
                }
                QaidaFocusMode.JAZM -> {
                    val ar = "$a${listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]}$f$JAZM$b$ZABAR"
                    QaidaCardItem(
                        id = "",
                        arabic = ar,
                        soundRoman = "Jazm on ${letterUrduName[f]}",
                        groupTag = "Focus: $f",
                        parts = splitArabicUnits(ar),
                        hijje = buildBasicHijje(ar),
                        ijra = "${letterUrduName[f]} ساکن ہے — پچھلے حرف سے ملا کر پڑھیں${if (f in qalqalah) " (قلقلہ کریں!)" else ""}۔"
                    )
                }
                QaidaFocusMode.TASHDEED -> {
                    val m2 = listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    val ar = "$a${listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]}$f$SHADDAH$m2$b$ZABAR"
                    QaidaCardItem(
                        id = "",
                        arabic = ar,
                        soundRoman = "Tashdeed on ${letterUrduName[f]}",
                        groupTag = "Focus: $f",
                        parts = splitArabicUnits(ar),
                        hijje = buildBasicHijje(ar),
                        ijra = "${letterUrduName[f]} مشدّد ہے — دو مرتبہ مضبوطی سے پڑھیں${if (f == "ن" || f == "م") " (غنّہ کریں!)" else ""}۔"
                    )
                }
                QaidaFocusMode.MIXED -> {
                    val sub = listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    val m2 = listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    val m3 = listOf(ZABAR, ZER, PESH)[rng.nextInt(3)]
                    when (pos) {
                        0 -> harakatWord(f, sub, a, m2, b, m3)
                        1 -> harakatWord(a, m2, f, sub, b, m3)
                        else -> harakatWord(a, m2, b, m3, f, sub)
                    }
                }
            }
            if (card.arabic !in out) {
                val idx = out.size
                out[card.arabic] = card.copy(
                    id = "focus_${f}_${mode.name}_$idx",
                    colorTone = idx % 6
                )
            }
        }
        return out.values.toList()
    }
}
