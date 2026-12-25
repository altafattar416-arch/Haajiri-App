package com.example.data.qaida

/**
 * Takhtis 1 to 10 from the exact Mau (UP) edition:
 * "Noorani Qaida — Ba-Tasheel-e-Hijje wa Ijra" (pages 6–27).
 */
internal object NooraniQaidaPart1 {

    private data class LetterSpec(val ar: String, val name: String, val group: String = "Letters")

    // Exact 29 Arabic letters (Mau UP edition removes majhool 'ے' per Arz-e-Nashir note 1!)
    private val letters29 = listOf(
        LetterSpec("ا", "Alif"),
        LetterSpec("ب", "Baa"),
        LetterSpec("ت", "Taa"),
        LetterSpec("ث", "Saa"),
        LetterSpec("ج", "Jeem"),
        LetterSpec("ح", "Haa"),
        LetterSpec("خ", "Khaa"),
        LetterSpec("د", "Daal"),
        LetterSpec("ذ", "Zaal"),
        LetterSpec("ر", "Raa"),
        LetterSpec("ز", "Zaa"),
        LetterSpec("س", "Seen"),
        LetterSpec("ش", "Sheen"),
        LetterSpec("ص", "Saad"),
        LetterSpec("ض", "Zaad"),
        LetterSpec("ط", "Taa (Heavy)"),
        LetterSpec("ظ", "Zaa (Heavy)"),
        LetterSpec("ع", "Ain"),
        LetterSpec("غ", "Ghain"),
        LetterSpec("ف", "Faa"),
        LetterSpec("ق", "Qaaf"),
        LetterSpec("ك", "Kaaf"),
        LetterSpec("ل", "Laam"),
        LetterSpec("م", "Meem"),
        LetterSpec("ن", "Noon"),
        LetterSpec("و", "Waw"),
        LetterSpec("ہ", "Haa (Soft)"),
        LetterSpec("ء", "Hamzah"),
        LetterSpec("ی", "Yaa")
    )

    // Harakat base letters (Hamzah replaces empty Alif — "Jo Alif khali na ho woh Hamzah hai")
    private val harakatBase = listOf(
        "ا" to "A", "ب" to "B", "ت" to "T", "ث" to "S", "ج" to "J",
        "ح" to "H", "خ" to "Kh", "د" to "D", "ذ" to "Z", "ر" to "R",
        "ز" to "Z", "س" to "S", "ش" to "Sh", "ص" to "S", "ض" to "Z",
        "ط" to "T", "ظ" to "Z", "ع" to "A", "غ" to "Gh", "ف" to "F",
        "ق" to "Q", "ك" to "K", "ل" to "L", "م" to "M", "ن" to "N",
        "و" to "W", "ہ" to "H", "ء" to "A", "ی" to "Y"
    )

    private val letterUrduName = mapOf(
        "ا" to "الف/ہمزہ", "ب" to "با", "ت" to "تا", "ث" to "ثا", "ج" to "جیم",
        "ح" to "حا", "خ" to "خا", "د" to "دال", "ذ" to "ذال", "ر" to "را",
        "ز" to "زا", "س" to "سین", "ش" to "شین", "ص" to "صاد", "ض" to "ضاد",
        "ط" to "طا", "ظ" to "ظا", "ع" to "عین", "غ" to "غین", "ف" to "فا",
        "ق" to "قاف", "ك" to "کاف", "ل" to "لام", "م" to "میم", "ن" to "نون",
        "و" to "واؤ", "ہ" to "ہا", "ء" to "ہمزہ", "ی" to "یا"
    )

    private val mustaAliya = setOf("خ", "ص", "ض", "ط", "ظ", "غ", "ق")

    val takhtis: List<QaidaTakhti> = listOf(
        buildTakhti1(),
        buildTakhti2(),
        buildTakhti3(),
        buildTakhti4(),
        buildTakhti5(),
        buildTakhti6(),
        buildTakhti7(),
        buildTakhti8(),
        buildTakhti9(),
        buildTakhti10()
    )

    private fun buildTakhti1(): QaidaTakhti {
        val cards = mutableListOf<QaidaCardItem>()
        letters29.forEachIndexed { idx, l ->
            val heavyNote = if (l.ar in mustaAliya) "Pur (Heavy) Letter • " else ""
            cards += QaidaCardItem(
                id = "t1_m_$idx",
                arabic = l.ar,
                soundRoman = l.name,
                groupTag = "29 Letters",
                ruleLabel = if (l.ar in mustaAliya) "Musta'liya (Heavy)" else "Mufrad Letter",
                hijje = "${letterUrduName[l.ar] ?: l.name}",
                ijra = "${heavyNote}Separate letter #${idx + 1} of 29. Read cleanly from its Makhraj without stretching Alif.",
                colorTone = idx % 6
            )
        }
        // Nuqton ki pehchan (p.7)
        val dots = listOf(
            Triple("ب", "1 Dot Below", "Baa — Aik nuqta neeche"),
            Triple("ت", "2 Dots Above", "Taa — Do nuqte upar"),
            Triple("ث", "3 Dots Above", "Saa — Teen nuqte upar"),
            Triple("ن", "1 Dot Above", "Noon — Aik nuqta upar"),
            Triple("ی", "2 Dots Below", "Yaa — Do nuqte neeche")
        )
        dots.forEachIndexed { idx, (ar, label, desc) ->
            cards += QaidaCardItem(
                id = "t1_d_$idx",
                arabic = ar,
                soundRoman = label,
                groupTag = "Dots",
                ruleLabel = "Nuqton ki Pehchan",
                hijje = ar,
                ijra = desc,
                colorTone = (idx + 2) % 6
            )
        }
        // Imtihan (p.7 mixed order rows)
        val imtihan = listOf(
            "ت", "ط", "ث", "س", "ش", "ص", "ح", "ہ", "خ",
            "ك", "ق", "ذ", "ز", "ض", "ظ", "ا", "ع", "ء",
            "ف", "غ", "ی", "ج", "م", "ل", "د", "ب", "ن"
        )
        imtihan.forEachIndexed { idx, ar ->
            val nm = letters29.firstOrNull { it.ar == ar }?.name ?: ar
            cards += QaidaCardItem(
                id = "t1_i_$idx",
                arabic = ar,
                soundRoman = nm,
                groupTag = "Imtihan",
                ruleLabel = "Random Test",
                hijje = letterUrduName[ar] ?: nm,
                ijra = "Mixed test letter — recognize instantly without order!",
                colorTone = (idx + 4) % 6
            )
        }
        // Murakkabat mein mile hue huroof ki shaklein (p.7 bottom table)
        val shapes = listOf(
            Triple("ـا", "Alif", "End form of Alif"),
            Triple("بـ ـبـ", "Baa", "Start & middle Baa shape"),
            Triple("تـ ة", "Taa / Gol Taa", "Joined Taa & round Taa"),
            Triple("جـ ـجـ", "Jeem", "Start & middle Jeem shape"),
            Triple("ـد", "Daal", "Joined end Daal shape"),
            Triple("عـ ـعـ ـع", "Ain", "Start, middle & end Ain"),
            Triple("فـ ـفـ", "Faa", "Start & middle Faa shape"),
            Triple("كـ ـكـ", "Kaaf", "Start & middle Kaaf shape"),
            Triple("لـ ـلـ", "Laam", "Start & middle Laam shape"),
            Triple("مـ ـمـ", "Meem", "Start & middle Meem shape"),
            Triple("نـ ـنـ", "Noon", "Start & middle Noon shape"),
            Triple("ہـ ـہـ ـہ", "Haa", "Start, middle & end Haa"),
            Triple("أ ؤ ئ", "Hamzah", "Hamzah on Alif, Waw & Yaa"),
            Triple("یـ ـیـ", "Yaa", "Start & middle Yaa shape")
        )
        shapes.forEachIndexed { idx, (ar, nm, info) ->
            cards += QaidaCardItem(
                id = "t1_s_$idx",
                arabic = ar,
                soundRoman = nm,
                groupTag = "Joined Shapes",
                ruleLabel = "Preview for Takhti 2",
                parts = ar.split(" "),
                ijra = info,
                colorTone = idx % 6
            )
        }
        return QaidaTakhti(
            number = 1,
            badge = "1",
            stage = QaidaStage.LETTERS,
            titleEn = "Mufradat (Single Letters)",
            titleUr = "مُفْرَدَات",
            subtitleEn = "29 Arabic letters, dots, Imtihan & joined shapes",
            ruleSummaryEn = "Total 29 Arabic letters (majhool 'ے' excluded). Recognize each letter by its sound and dots, and master the 7 heavy letters: خ ص ض ط ظ غ ق.",
            ruleSummaryUr = "عربی کے کل ۲۹ حروف ہیں۔ ہر حرف کو صحیح مخرج اور نقطوں کے ساتھ پہچانیں۔ سات حروفِ مستعلیہ ہمیشہ پُر پڑھے جائیں گے۔",
            pdfPageHint = "Pages 6–7",
            filterTags = listOf("All", "29 Letters", "Dots", "Imtihan", "Joined Shapes"),
            cards = cards
        )
    }

    private fun buildTakhti2(): QaidaTakhti {
        val raw = listOf(
            // Alif & Laam
            Triple("لا", "Laam + Alif", listOf("ل", "ا")) to "Alif-Laam",
            Triple("جا", "Jeem + Alif", listOf("ج", "ا")) to "Alif-Laam",
            Triple("ما", "Meem + Alif", listOf("م", "ا")) to "Alif-Laam",
            Triple("با", "Baa + Alif", listOf("ب", "ا")) to "Alif-Laam",
            Triple("لج", "Laam + Jeem", listOf("ل", "ج")) to "Alif-Laam",
            Triple("لب", "Laam + Baa", listOf("ل", "ب")) to "Alif-Laam",
            Triple("بلب", "Baa + Laam + Baa", listOf("ب", "ل", "ب")) to "Alif-Laam",
            // Kaaf
            Triple("كب", "Kaaf + Baa", listOf("ك", "ب")) to "Kaaf",
            Triple("كت", "Kaaf + Taa", listOf("ك", "ت")) to "Kaaf",
            Triple("كا", "Kaaf + Alif", listOf("ك", "ا")) to "Kaaf",
            Triple("بكت", "Baa + Kaaf + Taa", listOf("ب", "ك", "ت")) to "Kaaf",
            Triple("تكث", "Taa + Kaaf + Saa", listOf("ت", "ك", "ث")) to "Kaaf",
            // Baa, Taa, Saa, Noon, Yaa
            Triple("با", "Baa + Alif", listOf("ب", "ا")) to "Baa-Taa-Noon",
            Triple("تا", "Taa + Alif", listOf("ت", "ا")) to "Baa-Taa-Noon",
            Triple("ثا", "Saa + Alif", listOf("ث", "ا")) to "Baa-Taa-Noon",
            Triple("نا", "Noon + Alif", listOf("ن", "ا")) to "Baa-Taa-Noon",
            Triple("یا", "Yaa + Alif", listOf("ی", "ا")) to "Baa-Taa-Noon",
            Triple("بس", "Baa + Seen", listOf("ب", "س")) to "Baa-Taa-Noon",
            Triple("یس", "Yaa + Seen", listOf("ی", "س")) to "Baa-Taa-Noon",
            Triple("نس", "Noon + Seen", listOf("ن", "س")) to "Baa-Taa-Noon",
            Triple("تس", "Taa + Seen", listOf("ت", "س")) to "Baa-Taa-Noon",
            Triple("ثس", "Saa + Seen", listOf("ث", "س")) to "Baa-Taa-Noon",
            Triple("ثج", "Saa + Jeem", listOf("ث", "ج")) to "Baa-Taa-Noon",
            Triple("تح", "Taa + Haa", listOf("ت", "ح")) to "Baa-Taa-Noon",
            Triple("نخ", "Noon + Khaa", listOf("ن", "خ")) to "Baa-Taa-Noon",
            Triple("یح", "Yaa + Haa", listOf("ی", "ح")) to "Baa-Taa-Noon",
            Triple("بج", "Baa + Jeem", listOf("ب", "ج")) to "Baa-Taa-Noon",
            Triple("بم", "Baa + Meem", listOf("ب", "م")) to "Baa-Taa-Noon",
            Triple("یم", "Yaa + Meem", listOf("ی", "م")) to "Baa-Taa-Noon",
            Triple("نم", "Noon + Meem", listOf("ن", "م")) to "Baa-Taa-Noon",
            Triple("تم", "Taa + Meem", listOf("ت", "م")) to "Baa-Taa-Noon",
            Triple("ثم", "Saa + Meem", listOf("ث", "م")) to "Baa-Taa-Noon",
            Triple("بی", "Baa + Yaa", listOf("ب", "ی")) to "Baa-Taa-Noon",
            Triple("یی", "Yaa + Yaa", listOf("ی", "ی")) to "Baa-Taa-Noon",
            Triple("نی", "Noon + Yaa", listOf("ن", "ی")) to "Baa-Taa-Noon",
            Triple("تی", "Taa + Yaa", listOf("ت", "ی")) to "Baa-Taa-Noon",
            Triple("ثی", "Saa + Yaa", listOf("ث", "ی")) to "Baa-Taa-Noon",
            Triple("نبل", "Noon + Baa + Laam", listOf("ن", "ب", "ل")) to "Baa-Taa-Noon",
            Triple("تنل", "Taa + Noon + Laam", listOf("ت", "ن", "ل")) to "Baa-Taa-Noon",
            Triple("بیل", "Baa + Yaa + Laam", listOf("ب", "ی", "ل")) to "Baa-Taa-Noon",
            Triple("یتل", "Yaa + Taa + Laam", listOf("ی", "ت", "ل")) to "Baa-Taa-Noon",
            Triple("ثثل", "Saa + Saa + Laam", listOf("ث", "ث", "ل")) to "Baa-Taa-Noon",
            Triple("نبـن", "Noon + Baa + Noon", listOf("ن", "ب", "ن")) to "Baa-Taa-Noon",
            Triple("بنن", "Baa + Noon + Noon", listOf("ب", "ن", "ن")) to "Baa-Taa-Noon",
            Triple("تین", "Taa + Yaa + Noon", listOf("ت", "ی", "ن")) to "Baa-Taa-Noon",
            Triple("یتن", "Yaa + Taa + Noon", listOf("ی", "ت", "ن")) to "Baa-Taa-Noon",
            Triple("ثثن", "Saa + Saa + Noon", listOf("ث", "ث", "ن")) to "Baa-Taa-Noon",
            Triple("نین", "Noon + Yaa + Noon", listOf("ن", "ی", "ن")) to "Baa-Taa-Noon",
            // Jeem, Haa, Khaa
            Triple("حث", "Haa + Saa", listOf("ح", "ث")) to "Jeem-Haa-Khaa",
            Triple("خب", "Khaa + Baa", listOf("خ", "ب")) to "Jeem-Haa-Khaa",
            Triple("جت", "Jeem + Taa", listOf("ج", "ت")) to "Jeem-Haa-Khaa",
            Triple("تحت", "Taa + Haa + Taa", listOf("ت", "ح", "ت")) to "Jeem-Haa-Khaa",
            Triple("یجب", "Yaa + Jeem + Baa", listOf("ی", "ج", "ب")) to "Jeem-Haa-Khaa",
            Triple("صحب", "Saad + Haa + Baa", listOf("ص", "ح", "ب")) to "Jeem-Haa-Khaa",
            Triple("بخت", "Baa + Khaa + Taa", listOf("ب", "خ", "ت")) to "Jeem-Haa-Khaa",
            // Haa & Gol Taa
            Triple("بة", "Baa + Gol Taa", listOf("ب", "ة")) to "Haa & Gol Taa",
            Triple("یہ", "Yaa + Haa", listOf("ی", "ہ")) to "Haa & Gol Taa",
            Triple("تہ", "Taa + Haa", listOf("ت", "ہ")) to "Haa & Gol Taa",
            Triple("یہب", "Yaa + Haa + Baa", listOf("ی", "ہ", "ب")) to "Haa & Gol Taa",
            Triple("بہا", "Baa + Haa + Alif", listOf("ب", "ہ", "ا")) to "Haa & Gol Taa",
            Triple("بہم", "Baa + Haa + Meem", listOf("ب", "ہ", "م")) to "Haa & Gol Taa",
            // Daal, Zaal, Raa, Zaa
            Triple("جد", "Jeem + Daal", listOf("ج", "د")) to "Daal-Raa-Seen",
            Triple("خذ", "Khaa + Zaal", listOf("خ", "ذ")) to "Daal-Raa-Seen",
            Triple("جر", "Jeem + Raa", listOf("ج", "ر")) to "Daal-Raa-Seen",
            Triple("خز", "Khaa + Zaa", listOf("خ", "ز")) to "Daal-Raa-Seen",
            Triple("یر", "Yaa + Raa", listOf("ی", "ر")) to "Daal-Raa-Seen",
            Triple("تز", "Taa + Zaa", listOf("ت", "ز")) to "Daal-Raa-Seen",
            Triple("مد", "Meem + Daal", listOf("م", "د")) to "Daal-Raa-Seen",
            Triple("كذ", "Kaaf + Zaal", listOf("ك", "ذ")) to "Daal-Raa-Seen",
            Triple("فر", "Faa + Raa", listOf("ف", "ر")) to "Daal-Raa-Seen",
            Triple("مز", "Meem + Zaa", listOf("م", "ز")) to "Daal-Raa-Seen",
            // Seen, Sheen, Saad, Zaad, Taa, Zaa
            Triple("سل", "Seen + Laam", listOf("س", "ل")) to "Daal-Raa-Seen",
            Triple("شل", "Sheen + Laam", listOf("ش", "ل")) to "Daal-Raa-Seen",
            Triple("صب", "Saad + Baa", listOf("ص", "ب")) to "Daal-Raa-Seen",
            Triple("طب", "Taa + Baa", listOf("ط", "ب")) to "Daal-Raa-Seen",
            Triple("ضا", "Zaad + Alif", listOf("ض", "ا")) to "Daal-Raa-Seen",
            Triple("سر", "Seen + Raa", listOf("س", "ر")) to "Daal-Raa-Seen",
            Triple("شق", "Sheen + Qaaf", listOf("ش", "ق")) to "Daal-Raa-Seen",
            Triple("ضی", "Zaad + Yaa", listOf("ض", "ی")) to "Daal-Raa-Seen",
            Triple("ظا", "Zaa + Alif", listOf("ظ", "ا")) to "Daal-Raa-Seen",
            // Ain, Ghain, Hamzah
            Triple("عز", "Ain + Zaa", listOf("ع", "ز")) to "Ain-Faa-Meem",
            Triple("غر", "Ghain + Raa", listOf("غ", "ر")) to "Ain-Faa-Meem",
            Triple("صح", "Saad + Haa", listOf("ص", "ح")) to "Ain-Faa-Meem",
            Triple("ضغ", "Zaad + Ghain", listOf("ض", "غ")) to "Ain-Faa-Meem",
            Triple("بعد", "Baa + Ain + Daal", listOf("ب", "ع", "د")) to "Ain-Faa-Meem",
            Triple("تغد", "Taa + Ghain + Daal", listOf("ت", "غ", "د")) to "Ain-Faa-Meem",
            Triple("ء أ ؤ ئ", "4 Forms of Hamzah", listOf("ء", "أ", "ؤ", "ئ")) to "Ain-Faa-Meem",
            // Faa, Qaaf, Waw, Meem
            Triple("قو", "Qaaf + Waw", listOf("ق", "و")) to "Ain-Faa-Meem",
            Triple("فو", "Faa + Waw", listOf("ف", "و")) to "Ain-Faa-Meem",
            Triple("فقل", "Faa + Qaaf + Laam", listOf("ف", "ق", "ل")) to "Ain-Faa-Meem",
            Triple("قفل", "Qaaf + Faa + Laam", listOf("ق", "ف", "ل")) to "Ain-Faa-Meem",
            Triple("یف", "Yaa + Faa", listOf("ی", "ف")) to "Ain-Faa-Meem",
            Triple("حم", "Haa + Meem", listOf("ح", "م")) to "Ain-Faa-Meem",
            Triple("كم", "Kaaf + Meem", listOf("ك", "م")) to "Ain-Faa-Meem",
            Triple("لم", "Laam + Meem", listOf("ل", "م")) to "Ain-Faa-Meem",
            Triple("تم", "Taa + Meem", listOf("ت", "م")) to "Ain-Faa-Meem",
            Triple("تمت", "Taa + Meem + Taa", listOf("ت", "م", "ت")) to "Ain-Faa-Meem",
            // Imtihan (p.11 Quranic joined lines)
            Triple("ایاك", "Alif Yaa Alif Kaaf", listOf("ا", "ی", "ا", "ك")) to "Imtihan",
            Triple("نستعین", "Noon Seen Taa Ain Yaa Noon", listOf("ن", "س", "ت", "ع", "ی", "ن")) to "Imtihan",
            Triple("یدریك", "Yaa Daal Raa Yaa Kaaf", listOf("ی", "د", "ر", "ی", "ك")) to "Imtihan",
            Triple("لعله", "Laam Ain Laam Haa", listOf("ل", "ع", "ل", "ہ")) to "Imtihan",
            Triple("یزكی", "Yaa Zaa Kaaf Yaa", listOf("ی", "ز", "ك", "ی")) to "Imtihan",
            Triple("فتنفعه", "Faa Taa Noon Faa Ain Haa", listOf("ف", "ت", "ن", "ف", "ع", "ہ")) to "Imtihan",
            Triple("الذكری", "Alif Laam Zaal Kaaf Raa Yaa", listOf("ا", "ل", "ذ", "ك", "ر", "ی")) to "Imtihan",
            Triple("قبلتهم", "Qaaf Baa Laam Taa Haa Meem", listOf("ق", "ب", "ل", "ت", "ہ", "م")) to "Imtihan",
            Triple("مستقیم", "Meem Seen Taa Qaaf Yaa Meem", listOf("م", "س", "ت", "ق", "ی", "م")) to "Imtihan",
            Triple("بحجارة", "Baa Haa Jeem Alif Raa Gol Taa", listOf("ب", "ح", "ج", "ا", "ر", "ة")) to "Imtihan",
            Triple("سجیل", "Seen Jeem Yaa Laam", listOf("س", "ج", "ی", "ل")) to "Imtihan",
            Triple("فجعلہم", "Faa Jeem Ain Laam Haa Meem", listOf("ف", "ج", "ع", "ل", "ہ", "م")) to "Imtihan",
            Triple("كعصف", "Kaaf Ain Saad Faa", listOf("ك", "ع", "ص", "ف")) to "Imtihan",
            Triple("مأكول", "Meem Hamzah Kaaf Waw Laam", listOf("م", "أ", "ك", "و", "ل")) to "Imtihan",
            Triple("لتنبئن", "Laam Taa Noon Baa Hamzah Noon", listOf("ل", "ت", "ن", "ب", "ئ", "ن")) to "Imtihan"
        )
        val cards = raw.mapIndexed { idx, (spec, tag) ->
            QaidaCardItem(
                id = "t2_$idx",
                arabic = spec.first,
                soundRoman = spec.second,
                groupTag = tag,
                ruleLabel = if (tag == "Imtihan") "Imtihan Word" else "Compound Letters",
                parts = spec.third,
                hijje = spec.third.joinToString(" + ") { letterUrduName[it] ?: it },
                ijra = "Recognize each joined letter separately from right to left (${spec.third.size} letters).",
                colorTone = idx % 6
            )
        }
        return QaidaTakhti(
            number = 2,
            badge = "2",
            stage = QaidaStage.LETTERS,
            titleEn = "Murakkabat (Joined Letters)",
            titleUr = "مُرَكَّبَات",
            subtitleEn = "How letters change shape when joined + Imtihan",
            ruleSummaryEn = "Read every letter in a joined group separately from right to left. Watch how dots move above or below to identify ب، ت، ث، ن، ی.",
            ruleSummaryUr = "ملے ہوئے حروف کو مرکبات کہتے ہیں۔ ہر حرف کی الگ شکل اور نقطے پہچان کر دائیں سے بائیں پڑھیں۔",
            pdfPageHint = "Pages 8–11",
            filterTags = listOf("All", "Alif-Laam", "Kaaf", "Baa-Taa-Noon", "Jeem-Haa-Khaa", "Haa & Gol Taa", "Daal-Raa-Seen", "Ain-Faa-Meem", "Imtihan"),
            cards = cards
        )
    }

    private fun buildTakhti3(): QaidaTakhti {
        val cards = mutableListOf<QaidaCardItem>()
        // Zabar grid (29)
        harakatBase.forEachIndexed { idx, (ar, snd) ->
            val markAr = "$ar\u064E"
            val name = letterUrduName[ar] ?: ar
            cards += QaidaCardItem(
                id = "t3_z_$idx",
                arabic = markAr,
                soundRoman = "${snd}a",
                groupTag = "Zabar",
                ruleLabel = "Fatha (Short UP)",
                parts = listOf(ar, "َ"),
                hijje = "$name زبر '${snd}a'",
                ijra = "$name کے اوپر زبر ہے، زبر کو جلدی پڑھیں، تھوڑا بھی نہ کھینچیں۔",
                colorTone = 0
            )
        }
        // Zabar Mashq (p.12)
        val zabarMashq = listOf(
            Triple("دَرَسَ", "Da-ra-sa", listOf("دَ", "رَ", "سَ")),
            Triple("وَدَعَ", "Wa-da-a", listOf("وَ", "دَ", "عَ")),
            Triple("عَبَدَ", "A-ba-da", listOf("عَ", "بَ", "دَ")),
            Triple("كَسَبَ", "Ka-sa-ba", listOf("كَ", "سَ", "بَ")),
            Triple("دَخَلَ", "Da-kha-la", listOf("دَ", "خَ", "لَ")),
            Triple("بَلَغَ", "Ba-la-gha", listOf("بَ", "لَ", "غَ")),
            Triple("وَجَدَ", "Wa-ja-da", listOf("وَ", "جَ", "دَ")),
            Triple("سَجَدَ", "Sa-ja-da", listOf("سَ", "جَ", "دَ"))
        )
        zabarMashq.forEachIndexed { idx, (ar, snd, pts) ->
            val hij = if (ar == "دَرَسَ") "دال زبر دَ، را زبر رَ، دَرَ، سین زبر سَ = دَرَسَ" else "${pts.joinToString(" ، ")} = $ar"
            cards += QaidaCardItem(
                id = "t3_zm_$idx",
                arabic = ar,
                soundRoman = snd,
                groupTag = "Zabar Mashq",
                ruleLabel = "Read Crisp & Fast",
                parts = pts,
                hijje = hij,
                ijra = "Har harf par zabar hai — jaldi padhein, thoda bhi na kheenchein!",
                colorTone = 2
            )
        }
        // Zer grid (29)
        harakatBase.forEachIndexed { idx, (ar, snd) ->
            val markAr = "$ar\u0650"
            val name = letterUrduName[ar] ?: ar
            cards += QaidaCardItem(
                id = "t3_i_$idx",
                arabic = markAr,
                soundRoman = "${snd}i",
                groupTag = "Zer",
                ruleLabel = "Kasra (Short DOWN)",
                parts = listOf(ar, "ِ"),
                hijje = "$name زیر '${snd}i'",
                ijra = "$name کے نیچے زیر ہے، زیر کو جلدی اور معروف پڑھیں، مجہول آواز سے بچیں۔",
                colorTone = 1
            )
        }
        // Zer Mashq (p.13)
        val zerMashq = listOf(
            Triple("اِبِلِ", "I-bi-li", listOf("اِ", "بِ", "لِ")),
            Triple("رَدِفَ", "Ra-di-fa", listOf("رَ", "دِ", "فَ")),
            Triple("حَمِدَ", "Ha-mi-da", listOf("حَ", "مِ", "دَ")),
            Triple("شَہِدَ", "Sha-hi-da", listOf("شَ", "ہِ", "دَ")),
            Triple("بَخِلَ", "Ba-khi-la", listOf("بَ", "خِ", "لَ")),
            Triple("سَخِرَ", "Sa-khi-ra", listOf("سَ", "خِ", "رَ")),
            Triple("رَحِمَ", "Ra-hi-ma", listOf("رَ", "حِ", "مَ")),
            Triple("لَعِبَ", "La-i-ba", listOf("لَ", "عِ", "بَ")),
            Triple("شَرِبَ", "Sha-ri-ba", listOf("شَ", "رِ", "بَ")),
            Triple("عَمِلَ", "A-mi-la", listOf("عَ", "مِ", "لَ")),
            Triple("بَرِقَ", "Ba-ri-qa", listOf("بَ", "رِ", "قَ")),
            Triple("خَطِفَ", "Kha-ti-fa", listOf("خَ", "طِ", "فَ"))
        )
        zerMashq.forEachIndexed { idx, (ar, snd, pts) ->
            val hij = if (ar == "رَدِفَ") "را زبر رَ، دال زیر دِ، رَدِ، فا زبر فَ = رَدِفَ" else "${pts.joinToString(" ، ")} = $ar"
            cards += QaidaCardItem(
                id = "t3_im_$idx",
                arabic = ar,
                soundRoman = snd,
                groupTag = "Zer Mashq",
                ruleLabel = "Keep Zer Crisp (i, not e)",
                parts = pts,
                hijje = hij,
                ijra = "Zabar aur Zer ko jaldi aur ma'roof padhein; majhool ('e') awaaz se bachein!",
                colorTone = 1
            )
        }
        // Pesh grid (29)
        harakatBase.forEachIndexed { idx, (ar, snd) ->
            val markAr = "$ar\u064F"
            val name = letterUrduName[ar] ?: ar
            cards += QaidaCardItem(
                id = "t3_u_$idx",
                arabic = markAr,
                soundRoman = "${snd}u",
                groupTag = "Pesh",
                ruleLabel = "Damma (Round Lips)",
                parts = listOf(ar, "ُ"),
                hijje = "$name پیش '${snd}u'",
                ijra = "$name کے اوپر پیش ہے، ہونٹ گول کرکے جلدی اور معروف پڑھیں۔",
                colorTone = 3
            )
        }
        // Pesh Mashq (p.14)
        val peshMashq = listOf(
            Triple("رُسُلُ", "Ru-su-lu", listOf("رُ", "سُ", "لُ")),
            Triple("سُدُسُ", "Su-du-su", listOf("سُ", "دُ", "سُ")),
            Triple("فُقِدَ", "Fu-qi-da", listOf("فُ", "قِ", "دَ")),
            Triple("قُتِلَ", "Qu-ti-la", listOf("قُ", "تِ", "لَ")),
            Triple("نُكِسَ", "Nu-ki-sa", listOf("نُ", "كِ", "سَ")),
            Triple("كَرُمَ", "Ka-ru-ma", listOf("كَ", "رُ", "مَ")),
            Triple("عُلِمَ", "U-li-ma", listOf("عُ", "لِ", "مَ")),
            Triple("ہُدِیَ", "Hu-di-ya", listOf("ہُ", "دِ", "یَ")),
            Triple("صُحُفُ", "Su-hu-fu", listOf("صُ", "حُ", "فُ")),
            Triple("وُسِعَ", "Wu-si-a", listOf("وُ", "سِ", "عَ")),
            Triple("قُدِرَ", "Qu-di-ra", listOf("قُ", "دِ", "رَ")),
            Triple("نُصِرَ", "Nu-si-ra", listOf("نُ", "صِ", "رَ"))
        )
        peshMashq.forEachIndexed { idx, (ar, snd, pts) ->
            val hij = if (ar == "فُقِدَ") "فا پیش فُ، قاف زیر قِ، فُقِ، دال زبر دَ = فُقِدَ" else "${pts.joinToString(" ، ")} = $ar"
            cards += QaidaCardItem(
                id = "t3_um_$idx",
                arabic = ar,
                soundRoman = snd,
                groupTag = "Pesh Mashq",
                ruleLabel = "Round Lips, Short & Crisp",
                parts = pts,
                hijje = hij,
                ijra = "Pesh mein hont gol karein aur 'u' (not 'o') ki ma'roof awaaz jaldi nikaalein.",
                colorTone = 3
            )
        }
        return QaidaTakhti(
            number = 3,
            badge = "3",
            stage = QaidaStage.HARAKAT,
            titleEn = "Harakat (Zabar, Zer, Pesh)",
            titleUr = "حَرَكَات",
            subtitleEn = "All 29 letters + Mashq + Hijje & Ijra footnotes",
            ruleSummaryEn = "Read Zabar, Zer, and Pesh quickly — never stretch them! Avoid majhool sounds ('e' or 'o'). An Alif with any harakat is called Hamzah.",
            ruleSummaryUr = "زبر، زیر، پیش کو حرکات کہتے ہیں۔ انہیں جلدی اور معروف پڑھیں، تھوڑا بھی نہ کھینچیں۔ جو الف خالی نہ ہو وہ ہمزہ ہے۔",
            pdfPageHint = "Pages 12–14",
            filterTags = listOf("All", "Zabar", "Zabar Mashq", "Zer", "Zer Mashq", "Pesh", "Pesh Mashq"),
            cards = cards
        )
    }

    private fun buildTakhti4(): QaidaTakhti {
        val cards = mutableListOf<QaidaCardItem>()
        // Alif Maddah (p.15)
        harakatBase.forEachIndexed { idx, (ar, snd) ->
            val base = if (ar == "ا" || ar == "ء") "ءَا" else "$ar\u064Eا"
            cards += QaidaCardItem(
                id = "t4_a_$idx",
                arabic = base,
                soundRoman = "${snd}aa",
                groupTag = "Alif Maddah",
                ruleLabel = "Stretch 1 Alif (2 counts)",
                parts = listOf("$ar\u064E", "ا"),
                hijje = "${letterUrduName[ar] ?: ar} الف زبر '${snd}aa'",
                ijra = "الف سے پہلے زبر ہے اس لیے الف مدّہ ہوگا — ایک الف کے برابر کھینچ کر پڑھیں۔",
                colorTone = 0
            )
        }
        val alifMashq = listOf("زَادَ", "خَافَ", "تَابَ", "جَاہَدَ", "حَاسَبَ", "جُنَاحَ", "شَارَبَ", "فَرَاغَ", "خَادَعَ", "قَاتَلَ", "صَابَرَ", "تَعَالَ")
        alifMashq.forEachIndexed { idx, w ->
            cards += QaidaCardItem(
                id = "t4_am_$idx",
                arabic = w,
                soundRoman = listOf("Zaa-da", "Khaa-fa", "Taa-ba", "Jaa-ha-da", "Haa-sa-ba", "Ju-naa-ha", "Shaa-ra-ba", "Fa-raa-gha", "Khaa-da-a", "Qaa-ta-la", "Saa-ba-ra", "Ta-aa-la")[idx],
                groupTag = "Alif Maddah",
                ruleLabel = "Mashq (p.15)",
                hijje = if (w == "زَادَ") "زا الف زبر 'زَا'، دال زبر 'دَ' = زَادَ" else w,
                ijra = "Alif Maddah ko 1 Alif kheenchein; baqi harakat jaldi padhein.",
                colorTone = 2
            )
        }
        // Yaa Maddah (p.16)
        harakatBase.forEachIndexed { idx, (ar, snd) ->
            cards += QaidaCardItem(
                id = "t4_y_$idx",
                arabic = "$ar\u0650یْ",
                soundRoman = "${snd}ee",
                groupTag = "Yaa Maddah",
                ruleLabel = "Stretch 1 Alif (2 counts)",
                parts = listOf("$ar\u0650", "یْ"),
                hijje = "${letterUrduName[ar] ?: ar} یا زیر '${snd}ee'",
                ijra = "یا ساکن سے پہلے زیر ہے اس لیے یا مدّہ ہوگی — معروف آواز سے ایک الف کھینچ کر پڑھیں۔",
                colorTone = 1
            )
        }
        val yaaMashq = listOf("دِیْنِیْ", "فِیْہِ", "اَرِنِیْ", "كِتَابِیْ", "اُجِیْبُ", "یُوَارِیْ", "مَفَاتِیْحُ", "رَازِقِیْنَ", "عِبَادِیْ", "عَذَابِیْ", "تَمَاثِیْلُ", "مَقَادِیْرُ")
        yaaMashq.forEachIndexed { idx, w ->
            cards += QaidaCardItem(
                id = "t4_ym_$idx",
                arabic = w,
                soundRoman = listOf("Dee-nee", "Fee-hi", "A-ri-nee", "Ki-taa-bee", "U-jee-bu", "Yu-waa-ree", "Ma-faa-tee-hu", "Raa-zi-qee-na", "I-baa-dee", "A-zaa-bee", "Ta-maa-see-lu", "Ma-qaa-dee-ru")[idx],
                groupTag = "Yaa Maddah",
                ruleLabel = "Mashq (p.16)",
                hijje = if (w == "فِیْہِ") "فا یا زیر 'فِیْ'، ہا زیر 'ہِ' = فِیْہِ" else w,
                ijra = "Yaa Maddah ko ma'roof ('ee') awaaz mein 1 Alif kheenchein.",
                colorTone = 1
            )
        }
        // Waw Maddah (p.17)
        harakatBase.forEachIndexed { idx, (ar, snd) ->
            cards += QaidaCardItem(
                id = "t4_w_$idx",
                arabic = "$ar\u064Fوْ",
                soundRoman = "${snd}oo",
                groupTag = "Waw Maddah",
                ruleLabel = "Stretch 1 Alif (Round Lips)",
                parts = listOf("$ar\u064F", "وْ"),
                hijje = "${letterUrduName[ar] ?: ar} واؤ پیش '${snd}oo'",
                ijra = "واؤ ساکن سے پہلے پیش ہے اس لیے واؤ مدّہ ہوگا — ہونٹ گول کرکے ایک الف کھینچیں۔",
                colorTone = 3
            )
        }
        val wawMashq = listOf("نُوْحُ", "طُوْرُ", "تُوْبُوْا", "نُوْرُ", "قَالُوْا", "یُوْحِیْ", "یَقُوْمُ", "تَكُوْنُ", "ہَارُوْنُ", "قَارُوْنُ", "دَاخِرُوْنَ", "نُوْحِیْہَا")
        wawMashq.forEachIndexed { idx, w ->
            cards += QaidaCardItem(
                id = "t4_wm_$idx",
                arabic = w,
                soundRoman = listOf("Noo-hu", "Too-ru", "Too-boo", "Noo-ru", "Qaa-loo", "Yoo-hee", "Ya-qoo-mu", "Ta-koo-nu", "Haa-roo-nu", "Qaa-roo-nu", "Daa-khi-roo-na", "Noo-hee-haa")[idx],
                groupTag = "Waw Maddah",
                ruleLabel = "Mashq (p.17)",
                hijje = if (w == "نُوْحُ") "نون واؤ پیش 'نُوْ'، حا پیش 'حُ' = نُوْحُ" else w,
                ijra = "Waw Maddah ko ma'roof ('oo', not 'o') awaaz mein 1 Alif kheenchein.",
                colorTone = 3
            )
        }
        // Khada Zabar (p.18), Khadi Zer (p.19), Ulta Pesh (p.20)
        val khadaZabarWords = listOf(
            "اٰدَمَ" to "Aa-da-ma", "اٰمَنَ" to "Aa-ma-na", "مٰلِكِ" to "Maa-li-ki", "اَبٰوٰہُ" to "A-baa-waa-hu",
            "اٰتِنِیْ" to "Aa-ti-nee", "غٰوِیْنَ" to "Ghaa-wee-na", "یُصْلِحُ" to "Yus-li-hu", "اِلٰہُنَا" to "I-laa-hu-naa",
            "ہٰذَا" to "Haa-zaa", "كِتٰبُ" to "Ki-taa-bu", "رِسٰلٰتِ" to "Ri-saa-laa-ti", "ذٰلِكَ" to "Zaa-li-ka"
        )
        khadaZabarWords.forEachIndexed { idx, (ar, snd) ->
            cards += QaidaCardItem(
                id = "t4_kz_$idx", arabic = ar, soundRoman = snd, groupTag = "Khada Zabar",
                ruleLabel = "Equals Alif Maddah (1 Alif)",
                hijje = if (ar == "اٰدَمَ") "ہمزہ کھڑا زبر 'اٰ'، دال زبر 'دَ'، میم زبر 'مَ' = اٰدَمَ" else ar,
                ijra = "کھڑا زبر برابر ہوتا ہے الف مدّہ کے — ایک الف کے برابر کھینچ کر پڑھیں۔", colorTone = 4
            )
        }
        val khadiZerWords = listOf(
            "اِیلٰفِ" to "Ee-laa-fi", "بِہٖ" to "Bi-hee", "عِبَادِہٖ" to "I-baa-di-hee", "رُسُلِہٖ" to "Ru-su-li-hee",
            "نُوْرِہٖ" to "Noo-ri-hee", "وَقِیْلِہٖ" to "Wa-qee-li-hee", "ہٰذِہٖ" to "Haa-zi-hee", "بِكَلِمَتِہٖ" to "Bi-ka-li-ma-ti-hee",
            "بِاٰیٰتِہٖ" to "Bi-aa-yaa-ti-hee", "بِكِتَابِہٖ" to "Bi-ki-taa-bi-hee", "بِیَمِیْنِہٖ" to "Bi-ya-mee-ni-hee", "فِیْہِ" to "Fee-hi"
        )
        khadiZerWords.forEachIndexed { idx, (ar, snd) ->
            cards += QaidaCardItem(
                id = "t4_ki_$idx", arabic = ar, soundRoman = snd, groupTag = "Khadi Zer",
                ruleLabel = "Equals Yaa Maddah (1 Alif)",
                hijje = if (ar == "بِہٖ") "با زیر 'بِ'، ہا کھڑی زیر 'ہٖ' = بِہٖ" else ar,
                ijra = "کھڑی زیر برابر ہوتی ہے یا مدّہ کے — ایک الف کے برابر کھینچ کر پڑھیں۔", colorTone = 5
            )
        }
        val ultaPeshWords = listOf(
            "لَہٗ" to "La-hoo", "دَاوٗدَ" to "Daa-woo-da", "رَسُوْلُہٗ" to "Ra-soo-lu-hoo", "اٰیٰتُہٗ" to "Aa-yaa-tu-hoo",
            "جُنُوْدُہٗ" to "Ju-noo-du-hoo", "تِلَاوَتُہٗ" to "Ti-laa-wa-tu-hoo", "وَرِثَہٗ" to "Wa-ri-sa-hoo", "مَوَازِیْنُہٗ" to "Ma-waa-zee-nu-hoo",
            "جَعَلَہٗ" to "Ja-a-la-hoo", "مَاْوٰرِیَ" to "Maa-waa-ri-ya", "غَاوُوْنَ" to "Ghaa-woo-na", "قَرِیْنُہٗ" to "Qa-ree-nu-hoo"
        )
        ultaPeshWords.forEachIndexed { idx, (ar, snd) ->
            cards += QaidaCardItem(
                id = "t4_up_$idx", arabic = ar, soundRoman = snd, groupTag = "Ulta Pesh",
                ruleLabel = "Equals Waw Maddah (1 Alif)",
                hijje = if (ar == "لَہٗ") "لام زبر 'لَ'، ہا الٹا پیش 'ہٗ' = لَہٗ" else ar,
                ijra = "الٹا پیش برابر ہوتا ہے واؤ مدّہ کے — ایک الف کے برابر کھینچ کر پڑھیں۔", colorTone = 2
            )
        }
        return QaidaTakhti(
            number = 4,
            badge = "4",
            stage = QaidaStage.HARAKAT,
            titleEn = "Huroof-e-Maddah & Standing Marks",
            titleUr = "حُرُوْفِ مَدَّہ و کھڑی حرکات",
            subtitleEn = "Alif Maddah, Yaa Maddah, Waw Maddah, Khada Zabar/Zer, Ulta Pesh",
            ruleSummaryEn = "Huroof-e-Maddah are 3: Alif (after Zabar), Yaa Sakin (after Zer), Waw Sakin (after Pesh). Khada Zabar, Khadi Zer & Ulta Pesh equal them. Stretch all by 1 Alif!",
            ruleSummaryUr = "حروفِ مدّہ تین ہیں: الف مدّہ، یا مدّہ، واؤ مدّہ۔ کھڑا زبر، کھڑی زیر اور الٹا پیش بھی انہی کے برابر ہیں — ایک الف کے برابر کھینچ کر پڑھیں۔",
            pdfPageHint = "Pages 15–20",
            filterTags = listOf("All", "Alif Maddah", "Yaa Maddah", "Waw Maddah", "Khada Zabar", "Khadi Zer", "Ulta Pesh"),
            cards = cards
        )
    }

    private fun buildTakhti5(): QaidaTakhti {
        val cards = mutableListOf<QaidaCardItem>()
        // Waw Leen (p.21)
        harakatBase.forEachIndexed { idx, (ar, snd) ->
            cards += QaidaCardItem(
                id = "t5_w_$idx",
                arabic = "$ar\u064Eوْ",
                soundRoman = "${snd}aw",
                groupTag = "Waw Leen",
                ruleLabel = "Soft & Quick (No Stretch)",
                parts = listOf("$ar\u064E", "وْ"),
                hijje = "${letterUrduName[ar] ?: ar} واؤ زبر '${snd}aw'",
                ijra = "واؤ ساکن سے پہلے زبر ہے اس لیے واؤ لین ہوگا — نرم آواز سے جلدی اور معروف پڑھیں۔",
                colorTone = 0
            )
        }
        val wawLeenMashq = listOf("اَوْفِ" to "Aw-fi", "حَوْلَ" to "Haw-la", "صَوْمُ" to "Saw-mu", "سَوْفَ" to "Saw-fa", "كَوْثَرَ" to "Kaw-sa-ra", "شَرَوْہُ" to "Sha-raw-hu", "یَقَوْمِ" to "Ya-qaw-mi", "مَوْءُدَةُ" to "Maw-oo-da-tu")
        wawLeenMashq.forEachIndexed { idx, (ar, snd) ->
            cards += QaidaCardItem(
                id = "t5_wm_$idx", arabic = ar, soundRoman = snd, groupTag = "Waw Leen",
                ruleLabel = "Mashq (p.21)",
                hijje = if (ar == "اَوْفِ") "ہمزہ واؤ زبر 'اَوْ'، فا زیر 'فِ' = اَوْفِ" else ar,
                ijra = "Read Waw Leen softly & briskly (never like 'o').", colorTone = 2
            )
        }
        // Yaa Leen (p.22)
        harakatBase.forEachIndexed { idx, (ar, snd) ->
            cards += QaidaCardItem(
                id = "t5_y_$idx",
                arabic = "$ar\u064Eیْ",
                soundRoman = "${snd}ay",
                groupTag = "Yaa Leen",
                ruleLabel = "Soft & Quick (No Stretch)",
                parts = listOf("$ar\u064E", "یْ"),
                hijje = "${letterUrduName[ar] ?: ar} یا زبر '${snd}ay'",
                ijra = "یا ساکن سے پہلے زبر ہے اس لیے یا لین ہوگی — نرم آواز سے جلدی اور معروف پڑھیں۔",
                colorTone = 1
            )
        }
        val yaaLeenMashq = listOf(
            "اَیْنَ" to "Ay-na", "صَیْفُ" to "Say-fu", "اَبَوَیْہِ" to "A-ba-way-hi", "یَلَیْتَنِیْ" to "Ya-lay-ta-nee",
            "اَوْحَیْتُ" to "Aw-hay-tu", "عَیْنَیْنِ" to "Ay-nay-ni", "لَارَیْبَ" to "Laa-ray-ba", "غَیْرِیْ" to "Ghay-ree",
            "بَیْنَ یَدَیْہِ" to "Bay-na ya-day-hi", "ہَیْہَاتَ" to "Hay-haa-ta", "سُلَیْمٰنُ" to "Su-lay-maa-nu", "فَتَعَالَیْنَ" to "Fa-ta-aa-lay-na"
        )
        yaaLeenMashq.forEachIndexed { idx, (ar, snd) ->
            cards += QaidaCardItem(
                id = "t5_ym_$idx", arabic = ar, soundRoman = snd, groupTag = "Yaa Leen",
                ruleLabel = "Mashq (p.22)",
                hijje = if (ar == "اَیْنَ") "ہمزہ یا زبر 'اَیْ'، نون زبر 'نَ' = اَیْنَ" else ar,
                ijra = "Read Yaa Leen softly & briskly (never like 'e').", colorTone = 4
            )
        }
        return QaidaTakhti(
            number = 5,
            badge = "5",
            stage = QaidaStage.HARAKAT,
            titleEn = "Huroof-e-Leen (Soft Letters)",
            titleUr = "حُرُوْفِ لِیْن",
            subtitleEn = "Waw Leen & Yaa Leen — all 29 letters + Mashq",
            ruleSummaryEn = "Huroof-e-Leen are 2: Waw Sakin after Zabar, and Yaa Sakin after Zabar. Read both softly and quickly without stretching or majhool sound.",
            ruleSummaryUr = "حروفِ لین دو ہیں: واؤ لین اور یا لین۔ ان دونوں کو نرم آواز کے ساتھ جلدی اور معروف پڑھیں۔",
            pdfPageHint = "Pages 21–22",
            filterTags = listOf("All", "Waw Leen", "Yaa Leen"),
            cards = cards
        )
    }

    private fun buildTakhti6(): QaidaTakhti {
        val list = listOf(
            Triple("بَ بٰ بَا", "Ba • Baa • Baa", "Compare Short vs Maddah"),
            Triple("بِ بِٖ بِیْ", "Bi • Bee • Bee", "Compare Short vs Yaa Maddah"),
            Triple("بُ بٗ بُوْ", "Bu • Boo • Boo", "Compare Short vs Waw Maddah"),
            Triple("جُوْ جَوْ جِیْ جَیْ", "Joo • Jaw • Jee • Jay", "Maddah vs Leen"),
            Triple("خَلَقَ", "Kha-la-qa", "All short Zabar"),
            Triple("اِذَا وَقَبَ", "I-zaa wa-qa-ba", "Alif Maddah + Zabar"),
            Triple("وَاِذَا قُرِئَ", "Wa-i-zaa qu-ri-a", "Mixed Harakat"),
            Triple("وَکَوَاعِبَ", "Wa-ka-waa-i-ba", "Alif Maddah"),
            Triple("فِیْ جِیْدِہَا", "Fee jee-di-haa", "Yaa Maddah + Alif Maddah"),
            Triple("یَقُوْلُ", "Ya-qoo-lu", "Waw Maddah"),
            Triple("فَعَقَرُوْہَا", "Fa-a-qa-roo-haa", "Waw + Alif Maddah"),
            Triple("لَایَمُوْتُ فِیْہَا", "Laa ya-moo-tu fee-haa", "All 3 Maddah!"),
            Triple("مَاٰرِبُ", "Ma-aa-ri-bu", "Khada Zabar"),
            Triple("یَوْمَ یَرَوْنَہَا", "Yaw-ma ya-raw-na-haa", "Waw Leen + Alif Maddah"),
            Triple("وَصَاحِبَتِہٖ", "Wa-saa-hi-ba-ti-hee", "Alif Maddah + Khadi Zer"),
            Triple("ذٰلِكَ", "Zaa-li-ka", "Khada Zabar"),
            Triple("فَقَالَ", "Fa-qaa-la", "Alif Maddah"),
            Triple("حٰفِظِیْنَ", "Haa-fi-zee-na", "Khada Zabar + Yaa Maddah"),
            Triple("وَاُوْتِیَ كِتٰبَہٗ", "Wa-oo-ti-ya ki-taa-ba-hoo", "Waw Maddah + Khada Zabar + Ulta Pesh"),
            Triple("كَیْفَ فَعَلَ", "Kay-fa fa-a-la", "Yaa Leen"),
            Triple("وَلِیَ دِیْنِ", "Wa-li-ya dee-ni", "Yaa Maddah"),
            Triple("اَوْحٰی لَہَا", "Aw-haa la-haa", "Waw Leen + Khada Zabar"),
            Triple("بِمَا یُوْعُوْنَ", "Bi-maa yoo-oo-na", "Alif & Waw Maddah"),
            Triple("وَطُوْرِ سِیْنِیْنَ", "Wa-too-ri see-nee-na", "Waw & Yaa Maddah")
        )
        val cards = list.mapIndexed { idx, (ar, snd, rule) ->
            QaidaCardItem(
                id = "t6_$idx", arabic = ar, soundRoman = snd,
                groupTag = if (idx < 4) "Compare" else "Quranic Mashq",
                ruleLabel = rule, ijra = "Read short harakat briskly, Maddah 1 Alif, Leen softly & briskly.", colorTone = idx % 6
            )
        }
        return QaidaTakhti(
            number = 6,
            badge = "6",
            stage = QaidaStage.HARAKAT,
            titleEn = "Mashq: Harakat, Maddah & Leen",
            titleUr = "مَشْق حَرَكَات و مَدَّہ و لِیْن",
            subtitleEn = "Combined reading drill (Takhtis 3, 4 & 5)",
            ruleSummaryEn = "Contrast short Harakat against 1-Alif Maddah and soft Leen side by side using real Quranic phrases.",
            ruleSummaryUr = "تختی ۳، ۴ اور ۵ کی ایک ساتھ مشق: حرکات کو جلدی، مدّہ کو ایک الف کھینچ کر اور لین کو نرم و جلدی پڑھیں۔",
            pdfPageHint = "Page 23",
            filterTags = listOf("All", "Compare", "Quranic Mashq"),
            cards = cards
        )
    }

    private fun buildTakhti7(): QaidaTakhti {
        val cards = mutableListOf<QaidaCardItem>()
        harakatBase.forEachIndexed { idx, (ar, snd) ->
            val dz = if (ar == "ا" || ar == "ء") "ا\u064B" else "$ar\u064Bا"
            cards += QaidaCardItem(
                id = "t7_dz_$idx", arabic = dz, soundRoman = "${snd}an",
                groupTag = "Do Zabar", ruleLabel = "Tanween (Double Fatha)",
                hijje = "${letterUrduName[ar] ?: ar} دو زبر '${snd}an'",
                ijra = "Note (p.48): Do Zabar ke saath jo Alif likha hota hai uska hijje nahi karte.", colorTone = 0
            )
        }
        harakatBase.forEachIndexed { idx, (ar, snd) ->
            cards += QaidaCardItem(
                id = "t7_di_$idx", arabic = "$ar\u064D", soundRoman = "${snd}in",
                groupTag = "Do Zer", ruleLabel = "Tanween (Double Kasra)",
                hijje = "${letterUrduName[ar] ?: ar} دو زیر '${snd}in'",
                ijra = "Do Zer ki awaaz mein chhupa hua Noon Sakin hota hai.", colorTone = 1
            )
        }
        harakatBase.forEachIndexed { idx, (ar, snd) ->
            cards += QaidaCardItem(
                id = "t7_dp_$idx", arabic = "$ar\u064C", soundRoman = "${snd}un",
                groupTag = "Do Pesh", ruleLabel = "Tanween (Double Damma)",
                hijje = "${letterUrduName[ar] ?: ar} دو پیش '${snd}un'",
                ijra = "Do Pesh ko hont gol karke ma'roof 'un' awaaz mein padhein.", colorTone = 3
            )
        }
        return QaidaTakhti(
            number = 7,
            badge = "7",
            stage = QaidaStage.TANWEEN_NOON,
            titleEn = "Tanween (Do Zabar, Zer, Pesh)",
            titleUr = "تَنْوِیْن",
            subtitleEn = "All 29 letters with Do Zabar, Do Zer & Do Pesh",
            ruleSummaryEn = "Double Zabar, Double Zer, and Double Pesh are called Tanween. Per Hidayat (p.48), the silent Alif after Do Zabar is written for waqf, not spelled in hijje.",
            ruleSummaryUr = "دو زبر، دو زیر، دو پیش کو تنوین کہتے ہیں۔ دو زبر کے ساتھ لکھے الف کا ہجّے نہیں کیا جاتا۔",
            pdfPageHint = "Page 24",
            filterTags = listOf("All", "Do Zabar", "Do Zer", "Do Pesh"),
            cards = cards
        )
    }

    private fun buildTakhti8(): QaidaTakhti {
        val pairs = listOf(
            "تًا | تَنْ" to "Tan = Tan", "تٍ | تِنْ" to "Tin = Tin", "تٌ | تُنْ" to "Tun = Tun",
            "ثًا | ثَنْ" to "San = San", "ثٍ | ثِنْ" to "Sin = Sin", "ثٌ | ثُنْ" to "Sun = Sun",
            "جًا | جَنْ" to "Jan = Jan", "جٍ | جِنْ" to "Jin = Jin", "جٌ | جُنْ" to "Jun = Jun",
            "دًا | دَنْ" to "Dan = Dan", "دٍ | دِنْ" to "Din = Din", "دٌ | دُنْ" to "Dun = Dun"
        )
        val cards = mutableListOf<QaidaCardItem>()
        pairs.forEachIndexed { idx, (ar, snd) ->
            cards += QaidaCardItem(
                id = "t8_p_$idx", arabic = ar, soundRoman = snd, groupTag = "Pairs",
                ruleLabel = "Same Sound Rule", ijra = "تنوین اور نون ساکن کی آواز بالکل یکساں ہوتی ہے۔", colorTone = 0
            )
        }
        val mashq = listOf(
            "عَادًا" to "Aa-dan", "سَوْءٍ" to "Saw-in", "قَرِیْبٌ" to "Qa-ree-bun", "فَمَنْ" to "Fa-man",
            "عَظِیْمٌ" to "A-zee-mun", "كُنْ" to "Kun", "مَرَضٌ" to "Ma-ra-zun", "رَسُوْلٌ" to "Ra-soo-lun",
            "شَیْئًا" to "Shay-an", "غِشَاوَةٌ" to "Ghi-shaa-wa-tun", "غَاسِقٍ" to "Ghaa-si-qin", "ہُدًی" to "Hu-dan"
        )
        mashq.forEachIndexed { idx, (ar, snd) ->
            val hij = when (ar) {
                "عَادًا" -> "عین الف زبر 'عَا'، دال دو زبر 'دًا' = عَادًا"
                "فَمَنْ" -> "فا زبر 'فَ'، میم نون زبر 'مَنْ' = فَمَنْ"
                else -> ar
            }
            cards += QaidaCardItem(
                id = "t8_m_$idx", arabic = ar, soundRoman = snd, groupTag = "Mashq",
                ruleLabel = "Tanween / Noon Sakin", hijje = hij,
                ijra = "Noon Sakin (نْ) aur Tanween ki awaaz bilkul barabar nikalti hai.", colorTone = (idx + 2) % 6
            )
        }
        return QaidaTakhti(
            number = 8,
            badge = "8",
            stage = QaidaStage.TANWEEN_NOON,
            titleEn = "Tanween & Noon Sakin",
            titleUr = "تَنْوِیْن و نُوْن سَاکِن",
            subtitleEn = "Why Tanween sounds identical to Noon Sakin",
            ruleSummaryEn = "A Noon with Jazm (نْ) is called Noon Sakin. Tanween and Noon Sakin produce the exact same sound — e.g., بًا equals بَنْ.",
            ruleSummaryUr = "جس نون پر جزم ہو اسے نون ساکن کہتے ہیں۔ تنوین اور نون ساکن کی آواز یکساں ہوتی ہے۔",
            pdfPageHint = "Page 25",
            filterTags = listOf("All", "Pairs", "Mashq"),
            cards = cards
        )
    }

    private fun buildTakhti9(): QaidaTakhti {
        val list = listOf(
            Triple("طَیْرًا اَبَابِیْلَ", "Tay-ran a-baa-bee-la", "طا یا زبر طَیْ، را دو زبر رًا، ہمزہ زبر اَ = طَیْرًا اَبَابِیْلَ"),
            Triple("نَارٌ حَامِیَةٌ", "Naa-run haa-mi-ya-tun", "Do Pesh followed by ح (Halqi)"),
            Triple("لِمَنْ خَشِیَ", "Li-man kha-shi-ya", "لام زیر لِ، میم نون زبر مَنْ، خا زبر خَ = لِمَنْ خَشِیَ"),
            Triple("مِنْ غَیْرِہٖ", "Min ghay-ri-hee", "Noon Sakin followed by غ (Halqi)"),
            Triple("یَوْمَئِذٍ عَلَیْہَا", "Yaw-ma-i-zin a-lay-haa", "Do Zer followed by ع (Halqi)"),
            Triple("مِنْہُ خِطَابًا", "Min-hu khi-taa-ban", "Noon Sakin followed by ہ (Halqi)"),
            Triple("مِنْ عَیْنٍ اٰنِیَةٍ", "Min ay-nin aa-ni-ya-tin", "Double Izhar: ع and ء"),
            Triple("كُفُوًا اَحَدٌ", "Ku-fu-wan a-ha-dun", "Do Zabar followed by ء (Halqi)"),
            Triple("فَمَنْ عُفِیَ", "Fa-man u-fi-ya", "Noon Sakin followed by ع (Halqi)"),
            Triple("مِنْ اَخِیْہِ", "Min a-khee-hi", "Noon Sakin followed by ء (Halqi)"),
            Triple("مَنْ اَذِنَ", "Man a-zi-na", "Noon Sakin followed by ء (Halqi)"),
            Triple("كِتَابٌ حَكِیْمٌ", "Ki-taa-bun ha-kee-mun", "Do Pesh followed by ح (Halqi)"),
            Triple("عَذَابٌ غَلِیْظٌ", "A-zaa-bun gha-lee-zun", "Do Pesh followed by غ (Halqi)"),
            Triple("حَاسِدٍ اِذَا حَسَدَ", "Haa-si-din i-zaa ha-sa-da", "Do Zer followed by ء (Halqi)")
        )
        val cards = list.mapIndexed { idx, (ar, snd, hij) ->
            QaidaCardItem(
                id = "t9_$idx", arabic = ar, soundRoman = snd, groupTag = "Izhar-e-Halqi",
                ruleLabel = "Clear • NO Ghunnah",
                hijje = hij,
                ijra = "حروفِ حلقی (ء ہ ع ح غ خ) کے بعد نون کو ظاہر کرکے بلا غنّہ جلدی پڑھیں۔",
                colorTone = idx % 6
            )
        }
        return QaidaTakhti(
            number = 9,
            badge = "9",
            stage = QaidaStage.TANWEEN_NOON,
            titleEn = "Izhar (Clear Reading)",
            titleUr = "اِظْہَار (قاعدہ نمبر ۱)",
            subtitleEn = "6 throat letters: ء ہ ع ح غ خ — NO Ghunnah",
            ruleSummaryEn = "Tanween/Noon Sakin Rule #1: When any of the 6 Huroof-e-Halqi (ء ہ ع ح غ خ) follows, pronounce the Noon clearly and briskly with NO nasal sound (no Ghunnah).",
            ruleSummaryUr = "تنوین یا نون ساکن کے بعد حروفِ حلقی (ء ہ ع ح غ خ) آئیں تو نون کو ظاہر کرکے بلا غنّہ جلدی پڑھیں۔",
            pdfPageHint = "Page 26",
            filterTags = listOf("All", "Izhar-e-Halqi"),
            cards = cards
        )
    }

    private fun buildTakhti10(): QaidaTakhti {
        val list = listOf(
            Triple("اَنْتَ", "An-ta", "Noon Sakin + ت (Ikhfa)"),
            Triple("مُنْذِرٌ", "Mun-zi-run", "Noon Sakin + ذ (Ikhfa)"),
            Triple("كِرَامًا كَاتِبِیْنَ", "Ki-raa-man kaa-ti-bee-na", "Do Zabar + ك (Ikhfa)"),
            Triple("فَتْحٌ قَرِیْبٌ", "Fat-hun qa-ree-bun", "فا تا زبر فَتْ، حا دو پیش حٌ، قاف زبر قَ = فَتْحٌ قَرِیْبٌ"),
            Triple("یَتِیْمًا فَاٰوٰی", "Ya-tee-man fa-aa-waa", "Do Zabar + ف (Ikhfa)"),
            Triple("مَنْ دَخَلَہٗ", "Man da-kha-la-hoo", "میم نون زبر مَنْ، دال زبر دَ... = مَنْ دَخَلَہٗ"),
            Triple("رَسُوْلٍ كَرِیْمٍ", "Ra-soo-lin ka-ree-min", "Do Zer + ك (Ikhfa)"),
            Triple("اُنْثٰی", "Un-saa", "Noon Sakin + ث (Ikhfa)"),
            Triple("مِنْ شَیْءٍ", "Min shay-in", "Noon Sakin + ش (Ikhfa)"),
            Triple("وَلٰكِنْ جَعَلْنٰہُ", "Wa-laa-kin ja-al-naa-hu", "Noon Sakin + ج (Ikhfa)"),
            Triple("مَنْ سَفِہَ", "Man sa-fi-ha", "Noon Sakin + س (Ikhfa)"),
            Triple("مَنْ طَغٰی", "Man ta-ghaa", "Noon Sakin + ط (Ikhfa)"),
            Triple("اَنْزَلْنَا", "An-zal-naa", "Noon Sakin + ز (Ikhfa)"),
            Triple("وَلَمَنْ صَبَرَ", "Wa-la-man sa-ba-ra", "Noon Sakin + ص (Ikhfa)"),
            Triple("عَنْ ضَیْفٍ", "An zay-fin", "Noon Sakin + ض (Ikhfa)"),
            Triple("یَنْظُرُوْنَ", "Yan-zu-roo-na", "Noon Sakin + ظ (Ikhfa)")
        )
        val cards = list.mapIndexed { idx, (ar, snd, hij) ->
            QaidaCardItem(
                id = "t10_$idx", arabic = ar, soundRoman = snd, groupTag = "Ikhfa-e-Haqiqi",
                ruleLabel = "Hide in Nose (1 Alif)",
                hijje = hij,
                ijra = "حروفِ اخفاء (۱۵) آنے پر نون کی آواز کو ناک میں چھپا کر ایک الف کے برابر غنّہ کریں۔",
                colorTone = idx % 6
            )
        }
        return QaidaTakhti(
            number = 10,
            badge = "10",
            stage = QaidaStage.TANWEEN_NOON,
            titleEn = "Ikhfa (Nasal Hiding)",
            titleUr = "اِخْفَاء (قاعدہ نمبر ۲)",
            subtitleEn = "15 letters — hide Noon softly in nose for 1 Alif",
            ruleSummaryEn = "Tanween/Noon Sakin Rule #2: 15 letters (ت ث ج د ذ ز س ش ص ض ط ظ ف ق ك). Softly hide the Noon sound in the nose for 1 Alif count.",
            ruleSummaryUr = "تنوین یا نون ساکن کے بعد ۱۵ حروفِ اخفاء آئیں تو نون کی آواز ناک میں چھپا کر ایک الف کے برابر غنّہ کریں۔",
            pdfPageHint = "Page 27",
            filterTags = listOf("All", "Ikhfa-e-Haqiqi"),
            cards = cards
        )
    }
}
