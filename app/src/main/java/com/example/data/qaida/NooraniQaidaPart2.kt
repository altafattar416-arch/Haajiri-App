package com.example.data.qaida

/**
 * Takhtis 11 to 28 + Makharij (p.4-5) + Azaan & Iqamat (p.57)
 * from the exact Mau (UP) edition: "Noorani Qaida — Ba-Tasheel-e-Hijje wa Ijra".
 */
internal object NooraniQaidaPart2 {

    val takhtis: List<QaidaTakhti> = listOf(
        buildTakhti11(),
        buildTakhti12(),
        buildTakhti13(),
        buildTakhti14(),
        buildTakhti15(),
        buildTakhti16(),
        buildTakhti17(),
        buildTakhti18(),
        buildTakhti19(),
        buildTakhti20(),
        buildTakhti21(),
        buildTakhti22(),
        buildTakhti23(),
        buildTakhti24(),
        buildTakhti25(),
        buildTakhti26(),
        buildTakhti27(),
        buildTakhti28(),
        buildAzaanTakhti()
    )

    val makharijList: List<QaidaMakhraj> = listOf(
        QaidaMakhraj("ء ہ", "اَءْ ، اَہْ", "Bottom of Throat", "حلق کا سینہ والا حصہ", "Deepest throat part"),
        QaidaMakhraj("ع ح", "اَعْ ، اَحْ", "Middle of Throat", "حلق کا درمیانی حصہ", "Crisp, clear throat sound"),
        QaidaMakhraj("غ خ", "اَغْ ، اَخْ", "Top of Throat", "حلق کا منہ والا حصہ", "Upper throat, heavy letters"),
        QaidaMakhraj("ق", "اَقْ", "Back Tongue + Soft Palate", "زبان کی جڑ اور اوپر کا تالو", "Deep heavy Q sound"),
        QaidaMakhraj("ك", "اَكْ", "Slightly Forward from ق", "ق کے مخرج سے ذرا آگے", "Soft crisp K sound"),
        QaidaMakhraj("ج ش ی", "اَجْ ، اَشْ ، اَیْ", "Middle Tongue + Hard Palate", "زبان کا بیچ اور اوپر کا تالو", "Central palate"),
        QaidaMakhraj("ض", "اَضْ", "Side of Tongue + Upper Molars", "زبان کی کروٹ اور اوپر کی داڑھیں", "Heavy lateral sound"),
        QaidaMakhraj("ل", "اَلْ", "Tongue Edge + Upper Gums (8 teeth)", "زبان کا کنارہ اور ۸ دانتوں کے مسوڑھے", "Clear Laam"),
        QaidaMakhraj("ن", "اَنْ", "Tongue Tip + Upper Gums (6 teeth)", "زبان کا کنارہ اور سامنے کے مسوڑھے", "Subtle nasal edge"),
        QaidaMakhraj("ر", "اَرْ", "Tongue Tip + Back Edge + 4 Gums", "زبان کی پشت و کنارہ اور ۴ مسوڑھے", "Smooth R, no extra trill"),
        QaidaMakhraj("ت د ط", "اَتْ ، اَدْ ، اَطْ", "Tip + Roots of Top 2 Teeth", "زبان کی نوک اور اوپر کے ۲ دانتوں کی جڑ", "ط is heavy"),
        QaidaMakhraj("ث ذ ظ", "اَثْ ، اَذْ ، اَظْ", "Tip + Edge of Top 2 Teeth", "زبان کی نوک اور اوپر کے ۲ دانتوں کا کنارہ", "Soft interdental; ظ heavy"),
        QaidaMakhraj("ز س ص", "اَزْ ، اَسْ ، اَصْ", "Tip + Inner Lower/Upper Teeth", "زبان کی نوک اور ۴ دانتوں کا اندرونی کنارہ", "Whistle letters; ص heavy"),
        QaidaMakhraj("ف", "اَفْ", "Top Teeth + Wet Lower Lip", "اوپر کے ۲ دانت اور نچلے ہونٹ کا تر حصہ", "Gentle F sound"),
        QaidaMakhraj("ب", "اَبْ", "Wet Part of Both Lips", "دونوں ہونٹوں کا تر حصہ", "Crisp lip closure"),
        QaidaMakhraj("م", "اَمْ", "Dry Part of Both Lips", "دونوں ہونٹوں کا خشک حصہ", "Firm lip closure"),
        QaidaMakhraj("و", "اَوْ", "Rounding Both Lips", "دونوں ہونٹوں کو گول کرکے", "Rounded lips"),
        QaidaMakhraj("ا ی و مدّہ", "بَا ، بُوْ ، بِیْ", "Empty Space of Mouth & Throat", "منہ اور حلق کی خالی جگہ (جوف)", "Sustained 1 Alif airflow")
    )

    private fun buildTakhti11(): QaidaTakhti {
        val list = listOf(
            "نُشِرَتْ" to "Nu-shi-rat", "رُفِعَتْ" to "Ru-fi-at", "حُشِرَتْ" to "Hu-shi-rat", "سُطِحَتْ" to "Su-ti-hat",
            "تَرْضٰی" to "Tar-zaa", "تَنْسٰی" to "Tan-saa", "یَخْشٰی" to "Yakh-shaa", "یَسْعٰی" to "Yas-aa",
            "اَخْرَجَ" to "Akh-ra-ja", "اَفْلَحَ" to "Af-la-ha", "اَكْرَمَ" to "Ak-ra-ma", "اَنْشَرَ" to "An-sha-ra",
            "یَعْلَمُ" to "Ya-la-mu", "یَحْسَبُ" to "Yah-sa-bu", "یَشْہَدُ" to "Yash-ha-du", "یَشْرَبُ" to "Yash-ra-bu",
            "اَنْعَمْتَ" to "An-am-ta", "فَاَلْہَمَہَا" to "Fa-al-ha-ma-haa", "ہَلْ اَتٰكَ" to "Hal a-taa-ka",
            "اَلَمْ نَشْرَحْ لَكَ" to "A-lam nash-rah la-ka", "وَوَضَعْنَا عَنْكَ" to "Wa-wa-za-naa an-ka",
            "وِزْرَكَ" to "Wiz-ra-ka", "اَنْقَضَ ظَہْرَكَ" to "An-qa-za zah-ra-ka",
            "جِئْنَا" to "Ji'-naa (Jhatka!)", "بِئْسَ" to "Bi'-sa (Jhatka!)", "یُؤْتُوْنَ" to "Yu'-too-na (Jhatka!)", "یَاْمُرُوْنَ" to "Ya'-mu-roo-na (Jhatka!)"
        )
        val cards = list.mapIndexed { idx, (ar, snd) ->
            val isHamzah = idx >= 23
            val hij = when (ar) {
                "نُشِرَتْ" -> "نون پیش نُ، شین زیر شِ، نُشِ، را تا زبر رَتْ = نُشِرَتْ"
                "جِئْنَا" -> "جیم ہمزہ زیر جِئْ، نون الف زبر نَا = جِئْنَا"
                else -> ar
            }
            QaidaCardItem(
                id = "t11_$idx", arabic = ar, soundRoman = snd,
                groupTag = if (isHamzah) "Hamzah Sakin" else "Jazm Mashq",
                ruleLabel = if (isHamzah) "Slight Jerk (Jhatka)" else "Join to Previous Letter",
                hijje = hij,
                ijra = if (isHamzah) "ہمزہ ساکنہ کے پڑھنے میں جھٹکا ہوتا ہے۔" else "جزم والے حرف کو پیچھے والے حرف سے ملا کر پڑھیں۔",
                colorTone = if (isHamzah) 4 else idx % 4
            )
        }
        return QaidaTakhti(
            number = 11, badge = "11", stage = QaidaStage.SUKOON_TASHDEED,
            titleEn = "Jazm / Sukoon", titleUr = "جَزْم / سُکُوْن",
            subtitleEn = "Joining sakin letters + Hamzah Sakin jerk",
            ruleSummaryEn = "A letter with Jazm (ْ) is called Sakin. Connect it smoothly to the letter before it. Hamzah Sakin (ءْ) has a slight sharp stop (jhatka).",
            ruleSummaryUr = "جس حرف پر جزم ہو اسے پچھلے حرف سے ملا کر پڑھیں۔ ہمزہ ساکنہ کے پڑھنے میں جھٹکا ہوتا ہے۔",
            pdfPageHint = "Page 28",
            filterTags = listOf("All", "Jazm Mashq", "Hamzah Sakin"),
            cards = cards
        )
    }

    private fun buildTakhti12(): QaidaTakhti {
        val drill = listOf(
            "اَبْ", "اِبْ", "اُبْ", "جَبْ", "جِبْ", "جُبْ",
            "بَجْ", "بِجْ", "بُجْ", "سَدْ", "سِدْ", "سُدْ",
            "قَطْ", "قِطْ", "قُطْ", "جَقْ", "جِقْ", "جُقْ"
        )
        val cards = mutableListOf<QaidaCardItem>()
        drill.forEachIndexed { idx, ar ->
            cards += QaidaCardItem(
                id = "t12_d_$idx", arabic = ar, soundRoman = "Echo Bounce!",
                groupTag = "5 Letters Drill", ruleLabel = "Qutbu Jaddin (ق ط ب ج د)",
                ijra = "حروفِ قلقلہ پر جزم ہو تو ان کے مخرج ٹکرا کر فوراً الگ ہو جاتے ہیں (لوٹتی ہوئی آواز)۔",
                colorTone = idx % 5
            )
        }
        val words = listOf(
            "یَجْعَلُ" to "Yaj-a-lu", "لَقَدْ" to "La-qad", "خَلَقْنَا" to "Kha-laq-naa", "اَطْعَمَنَا" to "At-a-ma-naa",
            "ضَبْحًا" to "Zab-han", "بُرُوْجٌ" to "Bu-rooj (at waqf)", "مُحِیْطٌ" to "Mu-heet (at waqf)", "اِہْدِنَا" to "Ih-di-naa (Test: NO Qalqalah!)"
        )
        words.forEachIndexed { idx, (ar, snd) ->
            cards += QaidaCardItem(
                id = "t12_w_$idx", arabic = ar, soundRoman = snd, groupTag = "Imtihan Words",
                ruleLabel = if (ar == "اِہْدِنَا") "No Qalqalah on ہ" else "Qalqalah Bounce",
                hijje = if (ar == "یَجْعَلُ") "یا جیم زبر یَجْ، عین لام زبر عَلْ = یَجْعَلُ" else ar,
                ijra = if (ar == "اِہْدِنَا") "ق ط ب ج د کے علاوہ کسی حرف میں قلقلہ نہیں ہوتا!" else "Echo the Qalqalah letter cleanly!",
                colorTone = (idx + 2) % 6
            )
        }
        return QaidaTakhti(
            number = 12, badge = "12", stage = QaidaStage.SUKOON_TASHDEED,
            titleEn = "Qalqalah (Echo Letters)", titleUr = "قَلْقَلَہ",
            subtitleEn = "5 letters: ق ط ب ج د — قُطْبُ جَدٍّ (Mau UP separate Takhti!)",
            ruleSummaryEn = "Per Mau (UP) Arz-e-Nashir note 4, Qalqalah has its own dedicated Takhti right after Jazm. When ق ط ب ج د carry Jazm, bounce the sound off their Makhraj!",
            ruleSummaryUr = "حروفِ قلقلہ پانچ ہیں: ق ط ب ج د (قُطْبُ جَدٍّ)۔ ان پر جزم ہو تو مخرج ٹکرا کر الگ ہوں۔ باقی حروف میں قلقلہ نہ ہو۔",
            pdfPageHint = "Page 29",
            filterTags = listOf("All", "5 Letters Drill", "Imtihan Words"),
            cards = cards
        )
    }

    private fun buildTakhti13(): QaidaTakhti {
        val list = listOf(
            "اَبَّ" to "Ab-ba", "اِبَّ" to "Ib-ba", "اُبَّ" to "Ub-ba", "اَبِّ" to "Ab-bi", "اِبِّ" to "Ib-bi", "اُبِّ" to "Ub-bi",
            "اَتَّ" to "At-ta", "اِتَّ" to "It-ta", "اُتَّ" to "Ut-ta", "اَجَّ" to "Aj-ja", "اِجِّ" to "Ij-ji", "اُجُّ" to "Uj-ju",
            "بَبٌّ" to "Bab-bun", "تَبًّا" to "Tab-ban", "تِبٍّ" to "Tib-bin", "تُبٌّ" to "Tub-bun",
            "ثَمَّ" to "Sam-ma (Ghunnah!)", "ثِمَّ" to "Sim-ma (Ghunnah!)", "ثُمَّ" to "Sum-ma (Ghunnah!)",
            "جَنِّ" to "Jan-ni (Ghunnah!)", "جِنِّ" to "Jin-ni (Ghunnah!)", "جُنِّ" to "Jun-ni (Ghunnah!)",
            "فَعَّ" to "Fa-a", "كُوِّ" to "Kuw-wi", "تَوًّا" to "Taw-wan", "عَدَّ" to "Ad-da",
            "عَلَیَّ" to "A-lay-ya", "اِیَّاكَ" to "Iy-yaa-ka", "یَظُنُّ" to "Ya-zun-nu (Ghunnah!)", "عَمَّ" to "Am-ma (Ghunnah!)",
            "سُیِّرَتْ" to "Suy-yi-rat", "سُعِّرَتْ" to "Su-i-rat", "عُطِّلَتْ" to "Ut-ti-lat"
        )
        val cards = list.mapIndexed { idx, (ar, snd) ->
            val ghunnah = snd.contains("Ghunnah")
            val hij = when (ar) {
                "عَلَیَّ" -> "عین زبر عَ، لام یا زبر لَیْ، عَلَیْ، یا زبر یَ = عَلَیَّ"
                "یَظُنُّ" -> "یا زبر یَ، ظا نون پیش ظُنْ، یَظُنْ، نون پیش نُ = یَظُنُّ"
                else -> ar
            }
            QaidaCardItem(
                id = "t13_$idx", arabic = ar, soundRoman = snd,
                groupTag = if (ghunnah) "Noon/Meem Ghunnah" else "Tashdeed Drill",
                ruleLabel = if (ghunnah) "Hold 1 Alif in Nose" else "Read Twice with Firmness",
                hijje = hij,
                ijra = if (ghunnah) "نون یا میم مشدّد پر ایک الف کے برابر غنّہ ہوگا۔" else "تشدید والے حرف کو دو بار پڑھیں: پہلے پچھلے سے ملا کر پھر خود۔",
                colorTone = if (ghunnah) 5 else idx % 4
            )
        }
        return QaidaTakhti(
            number = 13, badge = "13", stage = QaidaStage.SUKOON_TASHDEED,
            titleEn = "Tashdeed & Ghunnah", titleUr = "تَشْدِیْد",
            subtitleEn = "Read doubled letter firmly twice; Ghunnah on نّ & مّ",
            ruleSummaryEn = "A letter with Tashdeed (ّ) is read twice with crisp firmness. Always hold Noon Mushaddad (نّ) and Meem Mushaddad (مّ) in the nose for 1 Alif (Ghunnah).",
            ruleSummaryUr = "مشدّد حرف کو دو بار پڑھیں، ایک بار پچھلے حرف سے ملا کر اور ایک بار خود۔ نون اور میم مشدّد پر ایک الف کے برابر غنّہ کریں۔",
            pdfPageHint = "Page 30",
            filterTags = listOf("All", "Tashdeed Drill", "Noon/Meem Ghunnah"),
            cards = cards
        )
    }

    private fun buildTakhti14(): QaidaTakhti {
        val pur = listOf(
            Triple("رَبَّنَا", "Rab-ba-naa", "Case 1: Zabar on Raa → Pur"),
            Triple("رَءُوْفٌ", "Ra-oo-fun", "Case 1: Zabar on Raa → Pur"),
            Triple("رُبَمَا", "Ru-ba-maa", "Case 1: Pesh on Raa → Pur"),
            Triple("رُدُّوْہَا", "Rud-doo-haa", "Case 1: Pesh on Raa → Pur"),
            Triple("اَرْسَلْنَا", "Ar-sal-naa", "Case 2: Zabar before Raa Sakin → Pur"),
            Triple("قُرْاٰنٌ", "Qur-aa-nun", "Case 2: Pesh before Raa Sakin → Pur"),
            Triple("یَغْرُرْكَ", "Yagh-rur-ka", "Case 2: Pesh before Raa Sakin → Pur"),
            Triple("مِرْصَادًا", "Mir-saa-dan", "Case 3: Heavy letter ص after Raa Sakin → Pur"),
            Triple("قِرْطَاسٍ", "Qir-taa-sin", "Case 3: Heavy letter ط after Raa Sakin → Pur"),
            Triple("فِرْقَةٌ", "Fir-qa-tun", "Case 3: Heavy letter ق after Raa Sakin → Pur"),
            Triple("اِرْجِعِیْ", "Ir-ji-ee", "Case 4: Temporary Zer (Hamzatul Wasl) → Pur"),
            Triple("اَمِ ارْتَابُوْا", "A-mir-taa-boo", "Case 4: Zer in previous word → Pur"),
            Triple("رَبِّ ارْجِعُوْنِ", "Rab-bir-ji-oo-ni", "Case 4: Zer in previous word → Pur"),
            Triple("فَفِرُّوْا", "Fa-fir-roo", "Case 5: Pesh on Raa Mushaddad → Pur"),
            Triple("مَرَّةً", "Mar-ra-tan", "Case 5: Zabar on Raa Mushaddad → Pur")
        )
        val barik = listOf(
            Triple("رِجَالٌ", "Ri-jaa-lun", "Case 1: Zer under Raa → Barik"),
            Triple("رِمَاحُكُمْ", "Ri-maa-hu-kum", "Case 1: Zer under Raa → Barik"),
            Triple("اُمِرْتُ", "U-mir-tu", "Case 2: Original Zer before Raa Sakin → Barik"),
            Triple("مُنْہَمِرٍ", "Mun-ha-mi-rin", "Case 1: Zer under Raa → Barik"),
            Triple("مِنْ شَرِّ", "Min shar-ri", "Case 3: Zer under Raa Mushaddad → Barik"),
            Triple("ذُرِّیَّةً", "Zur-riy-ya-tan", "Case 3: Zer under Raa Mushaddad → Barik"),
            Triple("دُرِّیٌّ", "Dur-riy-yun", "Case 3: Zer under Raa Mushaddad → Barik"),
            Triple("خَیْرٌ", "Khayr (waqf)", "Case 4: Yaa Sakin before Raa Sakin → Barik"),
            Triple("خَبِیْرٌ", "Kha-beer (waqf)", "Case 4: Yaa Sakin before Raa Sakin → Barik"),
            Triple("قَدِیْرٌ", "Qa-deer (waqf)", "Case 4: Yaa Sakin before Raa Sakin → Barik")
        )
        val cards = pur.mapIndexed { idx, (ar, snd, rule) ->
            QaidaCardItem(id = "t14_p_$idx", arabic = ar, soundRoman = snd, groupTag = "Raa Pur (5)", ruleLabel = "Full / Heavy", ijra = rule, colorTone = 0)
        } + barik.mapIndexed { idx, (ar, snd, rule) ->
            QaidaCardItem(id = "t14_b_$idx", arabic = ar, soundRoman = snd, groupTag = "Raa Barik (4)", ruleLabel = "Thin / Light", ijra = rule, colorTone = 1)
        }
        return QaidaTakhti(
            number = 14, badge = "14", stage = QaidaStage.TAJWEED_RULES,
            titleEn = "Raa ke Qaide (Pur & Barik)", titleUr = "رَا کے قَاعِدے",
            subtitleEn = "5 Pur (heavy) cases & 4 Barik (light) cases (p.31, 49–51)",
            ruleSummaryEn = "Per Mau (UP) Hidayat (p.49–51): Raa is read Pur (full/heavy) in 5 cases and Barik (thin/light) in 4 cases.",
            ruleSummaryUr = "را پانچ صورتوں میں پُر (موٹی) اور چار صورتوں میں باریک پڑھی جاتی ہے۔",
            pdfPageHint = "Pages 31, 49–51",
            filterTags = listOf("All", "Raa Pur (5)", "Raa Barik (4)"),
            cards = cards
        )
    }

    private fun buildTakhti15(): QaidaTakhti {
        val qamari = listOf(
            "وَالْقَمَرِ" to "Wal-qa-ma-ri", "وَالْیَتٰمٰی" to "Wal-ya-taa-maa", "وَالْاَقْرَبِیْنَ" to "Wal-aq-ra-bee-na",
            "مَا الْقَارِعَةُ" to "Mal-qaa-ri-a-tu", "ہُمُ الْمُفْلِحُوْنَ" to "Hu-mul-muf-li-hoo-na"
        )
        val shamsi = listOf(
            "اِذَا الشَّمْسُ" to "I-zash-sham-su", "كَانَ النَّاسُ" to "Kaa-nan-naa-su",
            "یَقُوْلُ الرَّسُوْلُ" to "Ya-qoo-lur-ra-soo-lu", "اَقِیْمُوا الصَّلٰوةَ" to "A-qee-mus-sa-laa-ta"
        )
        val cards = qamari.mapIndexed { idx, (ar, snd) ->
            QaidaCardItem(id = "t15_q_$idx", arabic = ar, soundRoman = snd, groupTag = "Qamari (Clear L)", ruleLabel = "Izhar of Laam", ijra = "حروفِ قمری (۱۴) میں لامِ تعریف کو صاف ظاہر پڑھیں۔", colorTone = 1)
        } + shamsi.mapIndexed { idx, (ar, snd) ->
            QaidaCardItem(id = "t15_s_$idx", arabic = ar, soundRoman = snd, groupTag = "Shamsi (Merge L)", ruleLabel = "Idgham of Laam", ijra = "حروفِ شمسی (۱۴) میں لام کو اگلے حرف میں مدغم کریں۔", colorTone = 2)
        }
        return QaidaTakhti(
            number = 15, badge = "15", stage = QaidaStage.TAJWEED_RULES,
            titleEn = "Laam-e-Ta'reef (Qamari & Shamsi)", titleUr = "لَامِ تَعْرِیْف کے قَاعِدے",
            subtitleEn = "14 Moon (Qamari) & 14 Sun (Shamsi) letters",
            ruleSummaryEn = "Before the 14 Qamari letters, pronounce the 'L' clearly (والقمر). Before the 14 Shamsi letters, skip/merge the 'L' into the doubled next letter (الشمس).",
            ruleSummaryUr = "۱۴ حروفِ قمری سے پہلے لام کا اظہار اور ۱۴ حروفِ شمسی سے پہلے لام کا ادغام ہوگا۔",
            pdfPageHint = "Page 32",
            filterTags = listOf("All", "Qamari (Clear L)", "Shamsi (Merge L)"),
            cards = cards
        )
    }

    private fun buildTakhti16(): QaidaTakhti {
        val pur = listOf("اِنَّ اللّٰہَ" to "In-nal-laa-ha", "قَالَ اللّٰہُ" to "Qaa-lal-laa-hu", "سَمِعَ اللّٰہُ" to "Sa-mi-al-laa-hu", "حُدُوْدُ اللّٰہِ" to "Hu-doo-dul-laa-hi", "یُرِیْدُ اللّٰہُ" to "Yu-ree-dul-laa-hu", "خَلْقُ اللّٰہِ" to "Khal-qul-laa-hi")
        val barik = listOf("بَلِ اللّٰہُ" to "Ba-lil-laa-hu", "دِیْنِ اللّٰہِ" to "Dee-nil-laa-hi", "اَمْرِ اللّٰہِ" to "Am-ril-laa-hi")
        val cards = pur.mapIndexed { idx, (ar, snd) ->
            QaidaCardItem(id = "t16_p_$idx", arabic = ar, soundRoman = snd, groupTag = "Allah Pur", ruleLabel = "Zabar/Pesh before Allah", ijra = "لفظِ اللہ کے لام سے پہلے زبر یا پیش ہو تو لام کو پُر (موٹا) پڑھیں۔", colorTone = 0)
        } + barik.mapIndexed { idx, (ar, snd) ->
            QaidaCardItem(id = "t16_b_$idx", arabic = ar, soundRoman = snd, groupTag = "Allah Barik", ruleLabel = "Zer before Allah", ijra = "لفظِ اللہ کے لام سے پہلے زیر ہو تو لام کو باریک پڑھیں۔", colorTone = 1)
        }
        return QaidaTakhti(
            number = 16, badge = "16", stage = QaidaStage.TAJWEED_RULES,
            titleEn = "Lafz-e-Allah ke Qaide", titleUr = "لَفْظِ اللّٰہ کے قَاعِدے",
            subtitleEn = "Heavy (Pur) after Zabar/Pesh, Light (Barik) after Zer",
            ruleSummaryEn = "In the name 'Allah', read the Laam Pur (full/heavy) if preceded by Zabar or Pesh, and Barik (light) if preceded by Zer. All other Laams in Arabic are light.",
            ruleSummaryUr = "لفظِ اللہ کے لام سے پہلے زبر یا پیش ہو تو پُر اور زیر ہو تو باریک پڑھیں۔ باقی ہر لام باریک ہے۔",
            pdfPageHint = "Page 32",
            filterTags = listOf("All", "Allah Pur", "Allah Barik"),
            cards = cards
        )
    }

    private fun buildTakhti17(): QaidaTakhti {
        val list = listOf(
            Triple("اَعُوْذُ بِاللّٰہِ مِنَ الشَّیْطٰنِ الرَّجِیْمِ○", "A-oo-zu bil-laa-hi minash-shay-taa-nir-rajeem", "Stop: Meem becomes Sakin"),
            Triple("بِسْمِ اللّٰہِ الرَّحْمٰنِ الرَّحِیْمِ○", "Bis-mil-laa-hir-rah-maa-nir-raheem", "Stop: Meem becomes Sakin"),
            Triple("اَلْحَمْدُ لِلّٰہِ رَبِّ الْعٰلَمِیْنَ○", "Al-ham-du lil-laa-hi rab-bil aa-la-meen", "Stop: Noon becomes Sakin"),
            Triple("اِیَّاكَ نَعْبُدُ وَاِیَّاكَ نَسْتَعِیْنُ○", "Iy-yaa-ka na-bu-du wa-iy-yaa-ka nas-ta-een", "Stop: نُ → نْ"),
            Triple("وَتَصْلِیَةُ جَحِیْمٍ○", "Wa-tas-li-ya-tu ja-heem", "Stop: Do Zer → Sakin"),
            Triple("قُلْ ہُوَ اللّٰہُ اَحَدٌ○", "Qul hu-wal-laa-hu a-had", "Stop: Qalqalah on دْ!"),
            Triple("اِنَّ مَعَ الْعُسْرِ یُسْرًا○", "In-na ma-al us-ri yus-raa", "Rule 2: Do Zabar → Alif (یُسْرًا → یُسْرَا)"),
            Triple("فِیْہَا عَیْنٌ جَارِیَةٌ○", "Fee-haa ay-nun jaa-ri-yah", "Rule 3: Gol Taa ة → Haa Sakin ہْ"),
            Triple("تُسْقٰی مِنْ عَیْنٍ اٰنِیَةٍ○", "Tus-qaa min ay-nin aa-ni-yah", "Rule 3: Gol Taa ة → Haa Sakin ہْ"),
            Triple("لَا تَسْمَعُ فِیْہَا لَاغِیَةً○", "Laa tas-ma-u fee-haa laa-ghi-yah", "Rule 3: Gol Taa ة → Haa Sakin ہْ")
        )
        val cards = list.mapIndexed { idx, (ar, snd, rule) ->
            QaidaCardItem(id = "t17_$idx", arabic = ar, soundRoman = snd, groupTag = "Waqf Rules", ruleLabel = rule, ijra = rule, colorTone = idx % 6)
        }
        return QaidaTakhti(
            number = 17, badge = "17", stage = QaidaStage.TAJWEED_RULES,
            titleEn = "Waqf (Stopping Rules)", titleUr = "وَقْف کرنے کے قَاعِدے",
            subtitleEn = "How to pause on Ayat ○, Do Zabar & Gol Taa ة",
            ruleSummaryEn = "1) Zabar/Zer/Pesh/Do Zer/Do Pesh → make last letter Sakin. 2) Do Zabar → read with 1 Alif. 3) Gol Taa (ة) → turn into soft Haa Sakin (ہْ).",
            ruleSummaryUr = "۱) حرکات و دو زیر/پیش پر جزم۔ ۲) دو زبر پر ایک زبر و الف۔ ۳) گول ت (ة) پر ہائے ساکنہ (ہْ) سے وقف کریں۔",
            pdfPageHint = "Page 33",
            filterTags = listOf("All", "Waqf Rules"),
            cards = cards
        )
    }

    private fun buildTakhti18(): QaidaTakhti {
        val list = listOf(
            "عِلِّیُّوْنَ" to "Il-liy-yoo-na", "یَزَّكّٰی" to "Yaz-zak-kaa", "یَذَّكَّرُ" to "Yaz-zak-ka-ru",
            "مُزَّمِّلُ" to "Muz-zam-mi-lu", "مُدَّثِّرُ" to "Mud-das-si-ru", "عِلِّیِّیْنَ" to "Il-liy-yee-na"
        )
        val cards = list.mapIndexed { idx, (ar, snd) ->
            QaidaCardItem(id = "t18_$idx", arabic = ar, soundRoman = snd, groupTag = "Double Tashdeed", ruleLabel = "Two consecutive Tashdeeds", ijra = "Read both doubled letters clearly; apply Ghunnah on مّ.", colorTone = idx % 6)
        }
        return QaidaTakhti(
            number = 18, badge = "18", stage = QaidaStage.TAJWEED_RULES,
            titleEn = "Tashdeed Ma'at-Tashdeed", titleUr = "تَشْدِیْد مَعَ التَّشْدِیْد",
            subtitleEn = "Words with back-to-back doubled letters",
            ruleSummaryEn = "Practice pausing crisply on two consecutive Mushaddad letters without losing smoothness or Ghunnah.",
            ruleSummaryUr = "ایک کے بعد ایک آنے والے مشدّد حروف کی صاف مشق۔",
            pdfPageHint = "Page 34",
            filterTags = listOf("All", "Double Tashdeed"),
            cards = cards
        )
    }

    private fun buildTakhti19(): QaidaTakhti {
        val list = listOf(
            Triple("جَآءَ", "Jaa-a (4–5 counts)", "Muttasil"),
            Triple("سِیْٓئَتْ", "See-at (4–5 counts)", "Muttasil"),
            Triple("سُوْٓءُ", "Soo-u (4–5 counts)", "Muttasil"),
            Triple("لَآ اِلٰہَ", "Laa i-laa-ha (3–4 counts)", "Munfasil"),
            Triple("فِیْٓ اَمْرِنَا", "Fee am-ri-naa (3–4 counts)", "Munfasil"),
            Triple("قَالُوْٓا اِنَّا", "Qaa-loo in-naa (3–4 counts)", "Munfasil"),
            Triple("آلْـٰٔنَ", "Aal-aa-na (6 counts)", "Lazim"),
            Triple("حَآجُّوْكَ", "Haaj-joo-ka (6 counts)", "Lazim"),
            Triple("وَالصّٰٓفّٰتِ", "Was-saaf-faa-ti (6 counts)", "Lazim"),
            Triple("نَسْتَعِیْنُ○", "Nas-ta-een (Aariz Waqfi)", "Aariz & Leen"),
            Triple("عٓسٓقٓ", "Ain Seen Qaaf (Madd-e-Leen Lazim)", "Aariz & Leen"),
            Triple("صَیْفٌ○", "Sayf (Madd-e-Leen Aariz)", "Aariz & Leen")
        )
        val cards = list.mapIndexed { idx, (ar, snd, tag) ->
            QaidaCardItem(id = "t19_$idx", arabic = ar, soundRoman = snd, groupTag = tag, ruleLabel = "Madd ($tag)", ijra = "Stretch longer than 1 Alif per Madd type (Muttasil, Munfasil, Lazim, Aariz).", colorTone = idx % 6)
        }
        return QaidaTakhti(
            number = 19, badge = "19", stage = QaidaStage.TAJWEED_RULES,
            titleEn = "Madd ke Qaide", titleUr = "مَدّ کے قَاعِدے",
            subtitleEn = "Muttasil, Munfasil, Lazim, Aariz & Leen (p.34, 53–54)",
            ruleSummaryEn = "Stretching more than 1 Alif is Madd. 1) Muttasil (same word + ء). 2) Munfasil (next word + ء). 3) Lazim (Jazm or Tashdeed). 4) Aariz Waqfi (temporary stop).",
            ruleSummaryUr = "۱) مدّ متصل (واجب) ۲) مدّ منفصل (جائز) ۳) مدّ لازم (۶ حرکات) ۴) مدّ عارض وقفی اور مدّ لین۔",
            pdfPageHint = "Pages 34, 53–54",
            filterTags = listOf("All", "Muttasil", "Munfasil", "Lazim", "Aariz & Leen"),
            cards = cards
        )
    }

    private fun buildTakhti20(): QaidaTakhti {
        val list = listOf(
            "غَیْرِ الْمَغْضُوْبِ عَلَیْہِمْ وَلَا الضَّآلِّیْنَ○" to "Walaz-zaal-leen (Madd Lazim Kalmi Musaqqal!)",
            "وَوَجَدَكَ ضَآلًّا فَہَدٰی○" to "Zaal-lan (Madd Lazim + Ikhfa)",
            "فَاِذَا جَآءَتِ الطَّآمَّةُ الْكُبْرٰی○" to "Jaa-at (Muttasil) + Taam-ma (Lazim)",
            "فَاِذَا جَآءَتِ الصَّآخَّةُ○" to "Jaa-at (Muttasil) + Saakh-kha (Lazim)",
            "وَلَا تَحٰٓضُّوْنَ عَلٰی طَعَامِ الْمِسْكِیْنِ○" to "Ta-haaz-zoo-na (Madd Lazim)",
            "وَاِذَا رَاَوْہُمْ قَالُوْٓا اِنَّ ہٰٓؤُلَآءِ لَضَآلُّوْنَ○" to "Munfasil + Muttasil + Lazim together!"
        )
        val cards = list.mapIndexed { idx, (ar, snd) ->
            QaidaCardItem(id = "t20_$idx", arabic = ar, soundRoman = snd, groupTag = "Mashq-e-Maddat", ruleLabel = "Full Ayat Drill", ijra = "Hold every Madd cleanly without rushing.", colorTone = idx % 6)
        }
        return QaidaTakhti(
            number = 20, badge = "20", stage = QaidaStage.TAJWEED_RULES,
            titleEn = "Mashq-e-Maddat", titleUr = "مَشْقِ مَدَّات",
            subtitleEn = "Quranic Ayat combining Muttasil, Munfasil & Lazim",
            ruleSummaryEn = "Practice smooth, accurate stretching across famous Quranic verses including Surah Al-Fatiha's ending.",
            ruleSummaryUr = "قرآنی آیات میں مدّ متصل، منفصل اور لازم کی عملی مشق۔",
            pdfPageHint = "Page 35",
            filterTags = listOf("All", "Mashq-e-Maddat"),
            cards = cards
        )
    }

    private fun buildTakhti21(): QaidaTakhti {
        val list = listOf(
            "الٓمٓ" to "Alif Laaam Meeem", "الٓمٓصٓ" to "Alif Laaam Meeem Saaad", "الٓرٰ" to "Alif Laaam Raa",
            "الٓمٓرٰ" to "Alif Laaam Meeem Raa", "كٓہٰیٰعٓصٓ" to "Kaaaf Haa Yaa Ayn Saaad",
            "طٰہٰ" to "Taa Haa", "طٰسٓمٓ" to "Taa Seeen Meeem", "طٰسٓ" to "Taa Seeen",
            "یٰسٓ" to "Yaa Seeen", "صٓ" to "Saaad", "حٰمٓ" to "Haa Meeem",
            "عٓسٓقٓ" to "Ayn Seeen Qaaaf", "قٓ" to "Qaaaf", "نٓ" to "Nooon"
        )
        val cards = list.mapIndexed { idx, (ar, snd) ->
            QaidaCardItem(id = "t21_$idx", arabic = ar, soundRoman = snd, groupTag = "Muqatta'at", ruleLabel = "Read Letter Names", ijra = "Stretch letters with (~) Madd Harfi; keep Khada Zabar letters to 1 Alif.", colorTone = idx % 6)
        }
        return QaidaTakhti(
            number = 21, badge = "21", stage = QaidaStage.TAJWEED_RULES,
            titleEn = "Huroof-e-Muqatta'at", titleUr = "حُرُوْفِ مُقَطَّعَات",
            subtitleEn = "All 14 abbreviated Quranic opening letters",
            ruleSummaryEn = "Read each letter by its full name. Letters with (~) receive Madd Harfi (6 counts), and letters with Khada Zabar (ط ہ ی ح ر) get 1 Alif.",
            ruleSummaryUr = "ان حروف کو الگ الگ نام لے کر پڑھیں؛ مدّ والے حروف پر مدّ لازم حرفی ہوگا۔",
            pdfPageHint = "Page 35",
            filterTags = listOf("All", "Muqatta'at"),
            cards = cards
        )
    }

    private fun buildTakhti22(): QaidaTakhti {
        val list = listOf(
            Triple("ہُمْ فِیْہَا", "Hum fee-haa", "Izhar-e-Shafawi"),
            Triple("لَكُمْ دِیْنُكُمْ", "La-kum dee-nu-kum", "Izhar-e-Shafawi"),
            Triple("لَمْ یَلْبَسُوْا", "Lam yal-ba-soo", "Izhar-e-Shafawi"),
            Triple("اَمْ لَمْ تُنْذِرْہُمْ", "Am lam tun-zir-hum", "Izhar-e-Shafawi"),
            Triple("لَہُمْ اَجْرٌ", "La-hum aj-run", "Izhar-e-Shafawi"),
            Triple("اِنَّ رَبَّہُمْ بِہِمْ", "In-na rab-ba-hum bi-him", "Ikhfa-e-Shafawi"),
            Triple("تَرْمِیْہِمْ بِحِجَارَةٍ", "Tar-mee-him bi-hi-jaa-ra-tin", "Ikhfa-e-Shafawi"),
            Triple("وَمَا ہُمْ بِمُؤْمِنِیْنَ", "Wa-maa hum bi-mu'-mi-nee-na", "Ikhfa-e-Shafawi"),
            Triple("فَبَشِّرْہُمْ بِعَذَابٍ", "Fa-bash-shir-hum bi-a-zaa-bin", "Ikhfa-e-Shafawi"),
            Triple("اِلَیْكُمْ مُّرْسَلُوْنَ○", "I-lay-kum mur-sa-loo-na", "Idgham-e-Shafawi"),
            Triple("لَہُمْ مَّا یَشَآءُوْنَ○", "La-hum maa ya-shaa-oo-na", "Idgham-e-Shafawi"),
            Triple("فِیْ قُلُوْبِہِمْ مَّرَضٌ○", "Fee qu-loo-bi-him ma-ra-zun", "Idgham-e-Shafawi"),
            Triple("فَہُمْ مُّعْرِضُوْنَ○", "Fa-hum mu-ri-zoo-na", "Idgham-e-Shafawi")
        )
        val cards = list.mapIndexed { idx, (ar, snd, tag) ->
            val rule = when (tag) {
                "Izhar-e-Shafawi" -> "NO Ghunnah — clear Meem (after any letter except ب & م)"
                "Ikhfa-e-Shafawi" -> "1 Alif Ghunnah — Meem Sakin before ب"
                else -> "1 Alif Ghunnah — merge Meem Sakin into م"
            }
            QaidaCardItem(id = "t22_$idx", arabic = ar, soundRoman = snd, groupTag = tag, ruleLabel = tag, ijra = rule, colorTone = idx % 6)
        }
        return QaidaTakhti(
            number = 22, badge = "22", stage = QaidaStage.TAJWEED_RULES,
            titleEn = "Meem Sakin ke Qaide", titleUr = "مِیْم سَاکِن کے قَاعِدے",
            subtitleEn = "Izhar-e-Shafawi, Ikhfa-e-Shafawi & Idgham-e-Shafawi",
            ruleSummaryEn = "1) Before any letter except ب & م → Izhar-e-Shafawi (clear). 2) Before ب → Ikhfa-e-Shafawi (Ghunnah). 3) Before م → Idgham-e-Shafawi (merge + Ghunnah).",
            ruleSummaryUr = "ب اور م کے علاوہ اظہارِ شفوی، ب کے بعد اخفائے شفوی (غنّہ) اور م کے بعد ادغامِ شفوی (غنّہ) ہوگا۔",
            pdfPageHint = "Page 36",
            filterTags = listOf("All", "Izhar-e-Shafawi", "Ikhfa-e-Shafawi", "Idgham-e-Shafawi"),
            cards = cards
        )
    }

    private fun buildTakhti23(): QaidaTakhti {
        val list = listOf(
            "مَنْۢ بَخِلَ" to "Mam ba-khi-la", "لَنَسْفَعًاۢ بِالنَّاصِیَةِ○" to "La-nas-fa-am bin-naa-si-yah",
            "مِنْۢ بَیْنِ الصُّلْبِ" to "Mim bay-nis-sul-bi", "كِرَامٍۢ بَرَرَةٍ○" to "Ki-raa-mim ba-ra-rah",
            "مِنْۢ بَعْدِ" to "Mim ba-di", "مُطَہَّرَةٍۢ بِاَیْدِیْ سَفَرَةٍ○" to "Mu-tah-ha-ra-tim bi-ay-dee sa-fa-rah",
            "بِذَنْۢبِہِمْ" to "Bi-zam-bi-him", "خَبِیْرٌۢ بِمَا تَعْمَلُوْنَ○" to "Kha-bee-rum bi-maa ta-ma-loo-na",
            "سَمِیْعٌۢ بَصِیْرٌ" to "Sa-mee-um ba-see-run", "كَلَّا لَیُنْۢبَذَنَّ" to "Kal-laa la-yum-ba-zan-na",
            "عَلِیْمٌۢ بِذَاتِ الصُّدُوْرِ" to "A-lee-mum bi-zaa-tis-su-doo-ri", "رَجْعٌۢ بَعِیْدٌ" to "Raj-um ba-ee-dun",
            "رَسُوْلٌۢ بِمَا لَا تَہْوٰی" to "Ra-soo-lum bi-maa laa tah-waa"
        )
        val cards = list.mapIndexed { idx, (ar, snd) ->
            QaidaCardItem(
                id = "t23_$idx", arabic = ar, soundRoman = snd, groupTag = "Iqlab",
                ruleLabel = "Turn نْ into Meem (1 Alif Ghunnah)",
                ijra = "تنوین یا نون ساکن کے بعد ب آئے تو نون کو میم سے بدل کر غنّہ و اخفاء کے ساتھ پڑھیں۔",
                colorTone = idx % 6
            )
        }
        return QaidaTakhti(
            number = 23, badge = "23", stage = QaidaStage.TANWEEN_NOON,
            titleEn = "Iqlab (Rule #3)", titleUr = "اِقْلَاب (قاعدہ نمبر ۳)",
            subtitleEn = "Noon Sakin/Tanween before ب turns into soft Meem",
            ruleSummaryEn = "Tanween/Noon Sakin Rule #3: Whenever ب follows, turn the Noon sound into a soft Meem with 1 Alif nasal sound (Ghunnah). Per p.55, do not spell the silent Noon in hijje!",
            ruleSummaryUr = "تنوین یا نون ساکن کے بعد ب آئے تو نون کو میم سے بدل کر غنّہ اور اخفاء کے ساتھ پڑھیں۔",
            pdfPageHint = "Pages 37, 54–55",
            filterTags = listOf("All", "Iqlab"),
            cards = cards
        )
    }

    private fun buildTakhti24(): QaidaTakhti {
        val bilaGhunnah = listOf(
            "مُحَمَّدٌ رَّسُوْلُ اللّٰہِ" to "Mu-ham-ma-dur ra-soo-lul-laa-hi",
            "مِنْ رَّبِّكَ" to "Mir rab-bi-ka", "غَفُوْرًا رَّحِیْمًا" to "Gha-foo-rar ra-hee-maa",
            "عِیْشَةٍ رَّاضِیَةٍ" to "Ee-sha-tir raa-zi-yah",
            "مِنْ لَّدُنْہُ" to "Mil la-dun-hu", "كُلٌّ لَّہٗ" to "Kul-lul la-hoo",
            "یَكُنْ لَّہٗ" to "Ya-kul la-hoo", "رِزْقًا لَّكُمْ" to "Riz-qal la-kum",
            "اُفٍّ لَّكُمْ" to "Uf-fil la-kum", "مِنْ لَّبَنٍ" to "Mil la-ba-nin"
        )
        val maalGhunnah = listOf(
            "رَسُوْلٌ مِّنَ اللّٰہِ" to "Ra-soo-lum mi-nal-laa-hi", "صِرَاطًا مُّسْتَقِیْمًا" to "Si-raa-tam mus-ta-qee-maa",
            "رَحِیْقٍ مَّخْتُوْمٍ" to "Ra-hee-qim makh-too-min", "مِنْ مِّثْلِہٖ" to "Mim mis-li-hee",
            "مِنْ نَّبِیٍّ" to "Min na-biy-yin", "نُوْرًا نَّہْدِیْ" to "Noo-ran nah-dee",
            "عَامِلَةٌ نَّاصِبَةٌ" to "Aa-mi-la-tun naa-si-bah", "فَمَنْ نَّكَثَ" to "Fa-man na-ka-sa",
            "خَیْرًا یَّرَہٗ" to "Khay-ray ya-ra-hoo", "لِقَوْمٍ یُّوْقِنُوْنَ" to "Li-qaw-miy yoo-qi-noo-na",
            "مِنْ یَّوْمٍ" to "Miy yaw-min", "مَنْ یَّقُوْلُ" to "May ya-qoo-lu",
            "اِلٰہًا وَّاحِدًا" to "I-laa-haw waa-hi-daa", "رَحِیْمٌ وَّدُوْدٌ" to "Ra-hee-muw wa-doo-dun",
            "جَنّٰتٍ وَّعُیُوْنٍ" to "Jan-naa-tiw wa-u-yoo-nin", "مَنْ وُّعِدَ" to "Maw wu-i-da"
        )
        val mutlaq = listOf("دُنْیَا" to "Dun-yaa", "قِنْوَانٌ" to "Qin-waa-nun", "صِنْوَانٌ" to "Sin-waa-nun", "بُنْیَانٌ" to "Bun-yaa-nun")
        val cards = bilaGhunnah.mapIndexed { idx, (ar, snd) ->
            QaidaCardItem(id = "t24_bg_$idx", arabic = ar, soundRoman = snd, groupTag = "Bila-Ghunnah (ل ر)", ruleLabel = "Merge • NO Ghunnah", ijra = "ل یا ر آنے پر نون کا ادغام بلا غنّہ ہوگا۔", colorTone = 1)
        } + maalGhunnah.mapIndexed { idx, (ar, snd) ->
            QaidaCardItem(id = "t24_mg_$idx", arabic = ar, soundRoman = snd, groupTag = "Ma'al-Ghunnah (م ن ی و)", ruleLabel = "Merge + 1 Alif Ghunnah", ijra = "یومِن (ی و م ن) آنے پر ادغام مع الغنّہ ہوگا۔", colorTone = 3)
        } + mutlaq.mapIndexed { idx, (ar, snd) ->
            QaidaCardItem(id = "t24_mt_$idx", arabic = ar, soundRoman = snd, groupTag = "Izhar-e-Mutlaq", ruleLabel = "Exception (Same Word)", ijra = "ایک ہی کلمہ میں نون ساکن کے بعد ی یا و ہو تو اظہارِ مطلق ہوگا (قرآن کے صرف یہ ۴ الفاظ ہیں)۔", colorTone = 4)
        }
        return QaidaTakhti(
            number = 24, badge = "24", stage = QaidaStage.TANWEEN_NOON,
            titleEn = "Idgham Yarmaloon (Rule #4)", titleUr = "اِدْغَام یَرْمَلُوْن (قاعدہ نمبر ۴)",
            subtitleEn = "ل ر without Ghunnah, ی و م ن with Ghunnah + 4 exceptions",
            ruleSummaryEn = "6 letters: ی ر م ل و ن (یَرْمَلُوْن). Merge without Ghunnah for ل، ر; merge WITH 1 Alif Ghunnah for ی، و، م، ن. Same-word exceptions: دُنْیَا، قِنْوَانٌ، صِنْوَانٌ، بُنْیَانٌ.",
            ruleSummaryUr = "ل اور ر میں ادغام بلا غنّہ، ی و م ن میں ادغام مع الغنّہ ہوگا۔ دنیا، قنوان، صنوان، بنیان میں اظہارِ مطلق ہے۔",
            pdfPageHint = "Pages 38–39, 55–56",
            filterTags = listOf("All", "Bila-Ghunnah (ل ر)", "Ma'al-Ghunnah (م ن ی و)", "Izhar-e-Mutlaq"),
            cards = cards
        )
    }

    private fun buildTakhti25(): QaidaTakhti {
        val list = listOf(
            Triple("اَفَائِنْ مَّاتَ", "اَفَئِنْ مَّاتَ", "Silent Alif skipped"),
            Triple("لَا اِلٰہَ → لَاِالَی اللّٰہِ", "لَاِلَی اللّٰہِ", "Written Alif skipped"),
            Triple("اَنْ تَبُوْٓءَاْ", "اَنْ تَبُوْٓءَ", "Silent round-zero Alif"),
            Triple("مِنْ نَّبَائِیْ", "مِنْ نَّبَئِ", "Extra Yaa skipped"),
            Triple("مَلَائِہٖ", "مَلَئِہٖ", "Silent Alif skipped"),
            Triple("وَلَا اَوْضَعُوْا", "وَلَااَوْضَعُوْ", "Silent final Alif"),
            Triple("ثَمُوْدَاْ", "ثَمُوْدَ", "Silent Alif on Daal"),
            Triple("لِتَتْلُوَاْ", "لِتَتْلُوَ", "Silent Alif after Waw"),
            Triple("لَنْ نَّدْعُوَاْ", "لَنْ نَّدْعُوَ", "Silent Alif after Waw"),
            Triple("لِشَائْءٍ", "لِشَیْءٍ", "Extra Alif skipped"),
            Triple("لٰكِنَّاْ", "لٰكِنَّ", "Silent Alif when continuing"),
            Triple("وَلَا اَنَاْ عَابِدٌ", "وَلَااَنَ عَابِدٌ", "Word 'Anaa' Alif silent when continuing"),
            Triple("بِئْسَ الِاسْمُ", "بِئْسَ لِسْمُ", "Two Alifs dropped — jump to Laam!"),
            Triple("سَلَاسِلَاْ", "سَلَاسِلَ", "Read without Alif when continuing"),
            Triple("قَوَارِیْرَاْ", "قَوَارِیْرَ", "First Qawareera silent Alif"),
            Triple("مُوْسٰی / عِیْسٰی", "مُوْسَا / عِیْسَا", "Khada Zabar → Alif sound"),
            Triple("زَكٰوةَ / صَلٰوةَ / حَیٰوةَ", "زَکَاتَ / صَلَاتَ / حَیَاتِ", "Silent Waw carries Khada Zabar")
        )
        val cards = list.mapIndexed { idx, (written, readAs, note) ->
            QaidaCardItem(
                id = "t25_$idx", arabic = written, soundRoman = note,
                groupTag = "Written vs Read", ruleLabel = "Rasm-ul-Khat",
                readAsArabic = readAs, ijra = "قرآن میں لکھا ہوا اور پڑھا جانے والا طریقہ دیکھ کر مشق کریں۔", colorTone = idx % 6
            )
        }
        return QaidaTakhti(
            number = 25, badge = "25", stage = QaidaStage.ADVANCED_QURAN,
            titleEn = "Rasm-ul-Khat (Script vs Sound)", titleUr = "رَسْمُ الْخَطّ",
            subtitleEn = "How special Quranic spellings are read aloud",
            ruleSummaryEn = "In many Quranic words, an Alif, Waw or Yaa with a tiny zero sign (ْ/o) is written but NOT read. Tap each card to compare Written vs Read!",
            ruleSummaryUr = "بہت سی جگہ ا، و، ی لکھے جاتے ہیں مگر پڑھے نہیں جاتے۔ ہر کارڈ پر لکھنے اور پڑھنے کا طریقہ الگ دکھایا گیا ہے۔",
            pdfPageHint = "Pages 40–41",
            filterTags = listOf("All", "Written vs Read"),
            cards = cards
        )
    }

    private fun buildTakhti26(): QaidaTakhti {
        val list = listOf(
            Triple("○", "Ayat End", "Stop at the end of the verse"),
            Triple("۝", "Ayat Symbol", "Same rule as ○"),
            Triple("م", "Waqf-e-Lazim", "MUST stop (important for meaning!)"),
            Triple("ط", "Waqf-e-Mutlaq", "Better to stop here"),
            Triple("ج", "Waqf-e-Jaiz", "Stopping is allowed & better"),
            Triple("ز", "Mujawwaz", "Allowed to stop, continuing preferred"),
            Triple("ص", "Murakhkhas", "Stop only if out of breath"),
            Triple("ق", "Qila Alayhil Waqf", "No harm in stopping"),
            Triple("ك", "Kazalik", "Same rule as previous Ayat mark"),
            Triple("مع / ∴ ∴", "Mu'anaqah", "Stop at ONLY ONE of the two three-dot pairs"),
            Triple("قف", "Qif", "Better to stop here"),
            Triple("صل", "Qad Yusl", "Better to continue (stopping allowed)"),
            Triple("صلے", "Al-Waslu Awla", "Continue reading without stopping"),
            Triple("لا", "Laa Taqf", "Do NOT stop in middle of Ayat!"),
            Triple("سکتہ", "Sakta", "Tiny pause in sound WITHOUT breaking breath"),
            Triple("وقفہ", "Waqfa", "Slightly longer pause WITHOUT breaking breath")
        )
        val cards = list.mapIndexed { idx, (sym, name, desc) ->
            QaidaCardItem(id = "t26_$idx", arabic = sym, soundRoman = name, groupTag = "Stop Signs", ruleLabel = "Quranic Waqf Mark", meaning = desc, ijra = desc, colorTone = idx % 6)
        }
        return QaidaTakhti(
            number = 26, badge = "26", stage = QaidaStage.ADVANCED_QURAN,
            titleEn = "Alamat-e-Waqf (Stop Signs)", titleUr = "عَلَامَاتِ وَقْف",
            subtitleEn = "All 16 Quranic pause & stop symbols explained",
            ruleSummaryEn = "Know exactly where you must stop (م), where stopping is better (ط، ج، قف), where not to stop (لا), and how to do Sakta without breaking breath.",
            ruleSummaryUr = "قرآن مجید میں کہاں ٹھہرنا ضروری ہے اور کہاں ملا کر پڑھنا ہے، اس کی تمام ۱۶ علامات۔",
            pdfPageHint = "Page 42",
            filterTags = listOf("All", "Stop Signs"),
            cards = cards
        )
    }

    private fun buildTakhti27(): QaidaTakhti {
        val list = listOf(
            "جَزَآءً • حَدَآئِقَ • مَلٰٓئِكَةُ • اُولٰٓئِكَ" to "Madd-e-Muttasil Practice",
            "اِنَّآ اَعْطَیْنٰكَ الْكَوْثَرَ○" to "Ghunnah + Munfasil + Khada Zabar + Leen",
            "وَكُلُّ اَمْرٍ مُّسْتَقِرٌّ○" to "Idgham Ma'al-Ghunnah + Raa Pur",
            "الَّذِیْنَ ہُمْ یُرَآءُوْنَ○" to "Izhar Shafawi + Muttasil",
            "تَنَزَّلُ الْمَلٰٓئِكَةُ وَالرُّوْحُ فِیْہَا" to "Qamari + Shamsi + Muttasil",
            "سَلٰمٌ ۛ ہِیَ حَتّٰی مَطْلَعِ الْفَجْرِ○" to "Izhar + Qalqalah + Raa",
            "ہُمَزَةٍ لُّمَزَةِ ۨالَّذِیْ" to "Noon Qutni (p.56!) + Bila-Ghunnah",
            "اِہْدِنَا الصِّرَاطَ الْمُسْتَقِیْمَ○" to "Shamsi + Heavy ص ط + Qamari",
            "وَلَمْ یَجْعَلْ لَّہٗ عِوَجَا ۜ قَیِّمًا" to "Sakta pause (Surah Al-Kahf!)",
            "كَلَّا بَلْ ۜ رَانَ • وَقِیْلَ مَنْ ۜ رَاقٍ○" to "Sakta without breaking breath!",
            "اَلَسْتُ بِرَبِّكُمْ ؕ قَالُوْا بَلٰی○" to "Izhar-e-Shafawi + Khada Zabar",
            "اَللّٰہُ لَآ اِلٰہَ اِلَّا ہُوَ الْحَیُّ الْقَیُّوْمُ○" to "Lafz-e-Allah Pur + Munfasil",
            "اِرْجِعِیْٓ اِلٰی رَبِّكِ رَاضِیَةً مَّرْضِیَّةً○" to "Raa Pur + Munfasil + Idgham",
            "فَادْخُلِیْ فِیْ عِبٰدِیْ • وَادْخُلِیْ جَنَّتِیْ○" to "Qalqalah + Maddah + Ghunnah"
        )
        val cards = list.mapIndexed { idx, (ar, snd) ->
            QaidaCardItem(id = "t27_$idx", arabic = ar, soundRoman = snd, groupTag = "Ijra-e-Qawaid", ruleLabel = "Apply All Rules", ijra = snd, colorTone = idx % 6)
        }
        return QaidaTakhti(
            number = 27, badge = "27", stage = QaidaStage.ADVANCED_QURAN,
            titleEn = "Ijra-e-Qawaid (Full Practice)", titleUr = "اِجْرَائے قَوَاعِد",
            subtitleEn = "Complete Quranic Ayat applying every Tajweed rule",
            ruleSummaryEn = "Final fluency test combining Harakat, Madd, Ghunnah, Iqlab, Idgham, Qalqalah, Sakta, and Noon Qutni (p.56) on real Quranic lines.",
            ruleSummaryUr = "تمام قواعد کا ایک ساتھ اجرا اور قرآنی آیات پر عملی مشق (بشمول سکتہ و نونِ قطنی)۔",
            pdfPageHint = "Pages 43–44, 56",
            filterTags = listOf("All", "Ijra-e-Qawaid"),
            cards = cards
        )
    }

    private fun buildTakhti28(): QaidaTakhti {
        val list = listOf(
            Triple("لَآ اِلٰہَ اِلَّا اللّٰہُ مُحَمَّدٌ رَّسُوْلُ اللّٰہِ", "1. Kalima Tayyibah", "There is none worthy of worship except Allah; Muhammad (SAW) is His Messenger."),
            Triple("اَشْہَدُ اَنْ لَّآ اِلٰہَ اِلَّا اللّٰہُ وَحْدَہٗ لَاشَرِیْكَ لَہٗ وَاَشْہَدُ اَنَّ مُحَمَّدًا عَبْدُہٗ وَرَسُوْلُہٗ", "2. Kalima Shahadat", "I bear witness that none is worthy of worship except Allah and Muhammad (SAW) is His servant and Messenger."),
            Triple("سُبْحَانَ اللّٰہِ وَالْحَمْدُ لِلّٰہِ وَلَآ اِلٰہَ اِلَّا اللّٰہُ وَاللّٰہُ اَكْبَرُ وَلَا حَوْلَ وَلَا قُوَّةَ اِلَّا بِاللّٰہِ الْعَلِیِّ الْعَظِیْمِ", "3. Kalima Tamjeed", "Glory be to Allah, all praise to Allah; there is no power or strength except through Allah."),
            Triple("لَآ اِلٰہَ اِلَّا اللّٰہُ وَحْدَہٗ لَاشَرِیْكَ لَہٗ لَہُ الْمُلْكُ وَلَہُ الْحَمْدُ یُحْیٖ وَیُمِیْتُ وَہُوَ حَیٌّ لَّا یَمُوْتُ اَبَدًا اَبَدًا ذُوْالْجَلَالِ وَالْاِكْرَامِ بِیَدِہِ الْخَیْرُ وَہُوَ عَلٰی كُلِّ شَیْءٍ قَدِیْرٌ", "4. Kalima Tawheed", "Allah alone has no partner; all sovereignty and praise belong to Him, and He has power over all things."),
            Triple("اَسْتَغْفِرُ اللّٰہَ الَّذِیْ لَآ اِلٰہَ اِلَّا ہُوَ الْحَیُّ الْقَیُّوْمُ وَاَتُوْبُ اِلَیْہِ", "5. Kalima Istighfar", "I seek forgiveness from Allah, besides whom none is worthy of worship, the Ever-Living, and I turn to Him in repentance."),
            Triple("اَللّٰہُمَّ اَنْتَ رَبِّیْ لَآ اِلٰہَ اِلَّآ اَنْتَ خَلَقْتَنِیْ وَاَنَا عَبْدُكَ وَاَنَا عَلٰی عَہْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ اَعُوْذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ اَبُوْءُ لَكَ بِنِعْمَتِكَ عَلَیَّ وَاَبُوْءُ بِذَنْۢبِیْ فَاغْفِرْ لِیْ فَاِنَّہٗ لَا یَغْفِرُ الذُّنُوْبَ اِلَّآ اَنْتَ", "6. Sayyid-ul-Istighfar", "O Allah, You are my Lord; forgive me for none forgives sins except You."),
            Triple("اٰمَنْتُ بِاللّٰہِ كَمَا ہُوَ بِاَسْمَآئِہٖ وَصِفَاتِہٖ وَقَبِلْتُ جَمِیْعَ اَحْكَامِہٖ", "Imaan-e-Mujmal", "I believe in Allah with all His names and attributes and accept all His commands."),
            Triple("اٰمَنْتُ بِاللّٰہِ وَمَلٰٓئِكَتِہٖ وَكُتُبِہٖ وَرُسُلِہٖ وَالْیَوْمِ الْاٰخِرِ وَالْقَدْرِ خَیْرِہٖ وَشَرِّہٖ مِنَ اللّٰہِ تَعَالٰی وَالْبَعْثِ بَعْدَ الْمَوْتِ", "Imaan-e-Mufassal", "I believe in Allah, His angels, His books, His messengers, the Last Day, Divine Decree, and life after death.")
        )
        val cards = list.mapIndexed { idx, (ar, title, meaning) ->
            QaidaCardItem(id = "t28_$idx", arabic = ar, soundRoman = title, groupTag = if (idx < 6) "Kalimas" else "Imaan", ruleLabel = "Memorize with Meaning", meaning = meaning, ijra = meaning, colorTone = idx % 6)
        }
        return QaidaTakhti(
            number = 28, badge = "28", stage = QaidaStage.ADVANCED_QURAN,
            titleEn = "Kalimat-e-Islam & Imaan", titleUr = "کَلِمَاتِ اِسْلَام و اِیْمَان",
            subtitleEn = "Kalimas, Sayyid-ul-Istighfar, Imaan Mujmal & Mufassal",
            ruleSummaryEn = "Teach children these essential Kalimas orally with meaning, plus Tilawat aadab (sit with wudu facing Qiblah, recite calmly with Tajweed).",
            ruleSummaryUr = "بچوں کو اچھی طرح زبانی مع ترجمہ یاد کروائیں۔ تلاوت کے آداب: باوضو قبلہ رخ بیٹھ کر ترتیل و تجوید سے پڑھیں۔",
            pdfPageHint = "Pages 45–47",
            filterTags = listOf("All", "Kalimas", "Imaan"),
            cards = cards
        )
    }

    private fun buildAzaanTakhti(): QaidaTakhti {
        val list = listOf(
            Triple("اَللّٰہُ اَكْبَرُ ، اَللّٰہُ اَكْبَرُ (x2)", "Allahu Akbar", "Allah is the Greatest"),
            Triple("اَشْہَدُ اَنْ لَّآ اِلٰہَ اِلَّا اللّٰہُ (x2)", "Ashhadu alla ilaha illallah", "I bear witness none is worthy of worship except Allah"),
            Triple("اَشْہَدُ اَنَّ مُحَمَّدًا رَّسُوْلُ اللّٰہِ (x2)", "Ashhadu anna Muhammadar Rasulullah", "I bear witness Muhammad (SAW) is His Messenger"),
            Triple("حَیَّ عَلَی الصَّلٰوةِ (x2)", "Hayya alas-Salah", "Come to prayer (turn face right)"),
            Triple("حَیَّ عَلَی الْفَلَاحِ (x2)", "Hayya alal-Falah", "Come to success (turn face left)"),
            Triple("اَلصَّلٰوةُ خَیْرٌ مِّنَ النَّوْمِ (Fajr x2)", "As-salatu khayrum minan-nawm", "Prayer is better than sleep (Fajr only)"),
            Triple("قَدْ قَامَتِ الصَّلٰوةُ (Iqamat x2)", "Qad qamatis-Salah", "Prayer has indeed begun (Iqamat only)"),
            Triple("اَللّٰہُ اَكْبَرُ اَللّٰہُ اَكْبَرُ • لَآ اِلٰہَ اِلَّا اللّٰہُ", "Allahu Akbar, La ilaha illallah", "Closing lines (in one breath during Iqamat)")
        )
        val cards = list.mapIndexed { idx, (ar, snd, meaning) ->
            QaidaCardItem(id = "azaan_$idx", arabic = ar, soundRoman = snd, groupTag = "Azaan & Iqamat", ruleLabel = "Watch Common Mistakes", meaning = meaning, ijra = "Avoid stretching حَیَّ zabar, dropping ع in عَلَی, or over-stretching the Laam of اللہ.", colorTone = idx % 6)
        }
        return QaidaTakhti(
            number = 29, badge = "A", stage = QaidaStage.ADVANCED_QURAN,
            titleEn = "Azaan & Iqamat", titleUr = "اَذَان و اِقَامَت",
            subtitleEn = "Words of Azaan, Iqamat & Tajweed reminders (p.57)",
            ruleSummaryEn = "Instill love and accuracy of Azaan & Iqamat early. Do not rush or break Tajweed on Allahu Akbar, Hayya alas-Salah, or La ilaha illallah.",
            ruleSummaryUr = "بچوں کو اذان و اقامت کے صحیح کلمات تجوید کے ساتھ سکھائیں اور عام غلطیوں سے بچائیں۔",
            pdfPageHint = "Page 57",
            filterTags = listOf("All", "Azaan & Iqamat"),
            cards = cards
        )
    }
}
