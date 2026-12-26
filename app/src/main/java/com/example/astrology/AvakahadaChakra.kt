package com.example.astrology

/**
 * 3-mode selector inside the Business Opening (Vyapara / Samstha Prarambha) Muhurtha tile.
 */
enum class BusinessOpeningMode(
    val id: String,
    val labelEn: String,
    val shortLabel: String
) {
    PROPRIETOR("PROPRIETOR", "Proprietor (Single Owner)", "Proprietor"),
    PARTNERSHIP("PARTNERSHIP", "Partnership (2 Key Partners)", "Partnership"),
    COMPANY("COMPANY", "Company (Entity / Brand)", "Company");

    fun localizedLabel(lang: PatrikaLanguage): String = when (lang) {
        PatrikaLanguage.EN -> labelEn
        PatrikaLanguage.KN -> when (this) {
            PROPRIETOR -> "ಮಾಲೀಕರು (ಏಕ ಮಾಲೀಕತ್ವ)"
            PARTNERSHIP -> "ಪಾಲುದಾರಿಕೆ (2 ಪ್ರಮುಖ ಪಾಲುದಾರರು)"
            COMPANY -> "ಕಂಪನಿ / ಸಂಸ್ಥೆ (ಬ್ರಾಂಡ್)"
        }
        PatrikaLanguage.HI -> when (this) {
            PROPRIETOR -> "स्वामी (एकल स्वामित्व)"
            PARTNERSHIP -> "साझेदारी (2 प्रमुख भागीदार)"
            COMPANY -> "कंपनी / संस्था (ब्रांड)"
        }
        PatrikaLanguage.TE -> when (this) {
            PROPRIETOR -> "యజమాని (ఏక యజమాన్యం)"
            PARTNERSHIP -> "భాగస్వామ్యం (2 ప్రధాన భాగస్వాములు)"
            COMPANY -> "కంపెనీ / సంస్థ (బ్రాండ్)"
        }
        PatrikaLanguage.TA -> when (this) {
            PROPRIETOR -> "உரிமையாளர் (தனி உரிமை)"
            PARTNERSHIP -> "கூட்டாண்மை (2 முக்கிய பங்குதாரர்கள்)"
            COMPANY -> "நிறுவனம் (பிராண்ட்)"
        }
        PatrikaLanguage.SA -> when (this) {
            PROPRIETOR -> "स्वामी (एकल स्वामित्वम्)"
            PARTNERSHIP -> "सहभागिता (द्वौ प्रमुखौ)"
            COMPANY -> "संस्था / व्यवसायनाम"
        }
    }
}

/**
 * Snapshot of Business Opening context attached to shortlisted Muhurtha windows
 * so the Muhurtha Patrika PDF prints exact mode, partner roles, and company Nama Nakshatra.
 */
data class BusinessOpeningContext(
    val mode: BusinessOpeningMode,
    val companyName: String = "",
    val detectedSyllable: String = "",
    val isManualOverride: Boolean = false
)

/**
 * Classical 108-syllable Avakahada Chakra mapping table (27 Nakshatras x 4 Padas)
 * used to derive the Nama Nakshatra, Pada & Rashi of a Company / Entity / Brand name
 * from its starting phonetic syllable.
 */
object AvakahadaChakra {

    data class SyllableEntry(
        val key: String,        // Normalized lowercase Roman phonetic prefix
        val displaySyllable: String,
        val nakshatra: Nakshatra,
        val pada: Int,
        val rashi: Rashi
    )

    data class NamaMatch(
        val cleanedPrefix: String,
        val matchedSyllable: String,
        val nakshatra: Nakshatra,
        val pada: Int,
        val rashi: Rashi,
        val isAmbiguous: Boolean,
        val ambiguityNote: String
    )

    // Exact 108 classical Avakahada syllables + common English phonetic digraph variants
    private val RAW_TABLE: List<Triple<Nakshatra, List<Pair<Int, Rashi>>, List<List<String>>>> = listOf(
        Triple(Nakshatra.ASHWINI, listOf(1 to Rashi.MESHA, 2 to Rashi.MESHA, 3 to Rashi.MESHA, 4 to Rashi.MESHA),
            listOf(listOf("chu", "choo"), listOf("che", "chai"), listOf("cho"), listOf("la", "laa"))),
        Triple(Nakshatra.BHARANI, listOf(1 to Rashi.MESHA, 2 to Rashi.MESHA, 3 to Rashi.MESHA, 4 to Rashi.MESHA),
            listOf(listOf("lee", "li"), listOf("lu", "loo"), listOf("le"), listOf("lo"))),
        Triple(Nakshatra.KRITTIKA, listOf(1 to Rashi.MESHA, 2 to Rashi.VRISHABHA, 3 to Rashi.VRISHABHA, 4 to Rashi.VRISHABHA),
            listOf(listOf("a", "aa", "ah"), listOf("ee", "i"), listOf("u", "oo"), listOf("e", "ae"))),
        Triple(Nakshatra.ROHINI, listOf(1 to Rashi.VRISHABHA, 2 to Rashi.VRISHABHA, 3 to Rashi.VRISHABHA, 4 to Rashi.VRISHABHA),
            listOf(listOf("o", "oh"), listOf("va", "wa", "vaa"), listOf("vi", "vee", "wi"), listOf("vu", "voo", "wu"))),
        Triple(Nakshatra.MRIGASHIRA, listOf(1 to Rashi.VRISHABHA, 2 to Rashi.VRISHABHA, 3 to Rashi.MITHUNA, 4 to Rashi.MITHUNA),
            listOf(listOf("ve", "we"), listOf("vo", "wo"), listOf("ka", "kaa", "ca"), listOf("ki", "kee"))),
        Triple(Nakshatra.ARDRA, listOf(1 to Rashi.MITHUNA, 2 to Rashi.MITHUNA, 3 to Rashi.MITHUNA, 4 to Rashi.MITHUNA),
            listOf(listOf("ku", "koo"), listOf("gha", "gh"), listOf("ng", "jn", "n"), listOf("chha", "chh", "jh"))),
        Triple(Nakshatra.PUNARVASU, listOf(1 to Rashi.MITHUNA, 2 to Rashi.MITHUNA, 3 to Rashi.MITHUNA, 4 to Rashi.KARKA),
            listOf(listOf("ke", "kay"), listOf("ko", "co"), listOf("ha", "haa"), listOf("hi", "hee"))),
        Triple(Nakshatra.PUSHYA, listOf(1 to Rashi.KARKA, 2 to Rashi.KARKA, 3 to Rashi.KARKA, 4 to Rashi.KARKA),
            listOf(listOf("hu", "hoo"), listOf("he", "hay"), listOf("ho"), listOf("da", "daa"))),
        Triple(Nakshatra.ASHLESHA, listOf(1 to Rashi.KARKA, 2 to Rashi.KARKA, 3 to Rashi.KARKA, 4 to Rashi.KARKA),
            listOf(listOf("di", "dee"), listOf("du", "doo"), listOf("de"), listOf("do"))),
        Triple(Nakshatra.MAGHA, listOf(1 to Rashi.SIMHA, 2 to Rashi.SIMHA, 3 to Rashi.SIMHA, 4 to Rashi.SIMHA),
            listOf(listOf("ma", "maa"), listOf("mi", "mee"), listOf("mu", "moo"), listOf("me"))),
        Triple(Nakshatra.PURVA_PHALGUNI, listOf(1 to Rashi.SIMHA, 2 to Rashi.SIMHA, 3 to Rashi.SIMHA, 4 to Rashi.SIMHA),
            listOf(listOf("mo"), listOf("ta", "taa"), listOf("ti", "tee"), listOf("tu", "too"))),
        Triple(Nakshatra.UTTARA_PHALGUNI, listOf(1 to Rashi.SIMHA, 2 to Rashi.KANYA, 3 to Rashi.KANYA, 4 to Rashi.KANYA),
            listOf(listOf("te"), listOf("to"), listOf("pa", "paa"), listOf("pi", "pee"))),
        Triple(Nakshatra.HASTA, listOf(1 to Rashi.KANYA, 2 to Rashi.KANYA, 3 to Rashi.KANYA, 4 to Rashi.KANYA),
            listOf(listOf("pu", "poo"), listOf("sha", "sh"), listOf("na", "naa"), listOf("tha", "th"))),
        Triple(Nakshatra.CHITRA, listOf(1 to Rashi.KANYA, 2 to Rashi.KANYA, 3 to Rashi.TULA, 4 to Rashi.TULA),
            listOf(listOf("pe"), listOf("po"), listOf("ra", "raa"), listOf("ri", "ree"))),
        Triple(Nakshatra.SWATI, listOf(1 to Rashi.TULA, 2 to Rashi.TULA, 3 to Rashi.TULA, 4 to Rashi.TULA),
            listOf(listOf("ru", "roo"), listOf("re"), listOf("ro"), listOf("ta", "tha"))),
        Triple(Nakshatra.VISHAKHA, listOf(1 to Rashi.TULA, 2 to Rashi.TULA, 3 to Rashi.TULA, 4 to Rashi.VRISHCHIKA),
            listOf(listOf("ti", "tee"), listOf("tu", "too"), listOf("te"), listOf("to"))),
        Triple(Nakshatra.ANURADHA, listOf(1 to Rashi.VRISHCHIKA, 2 to Rashi.VRISHCHIKA, 3 to Rashi.VRISHCHIKA, 4 to Rashi.VRISHCHIKA),
            listOf(listOf("na", "naa"), listOf("ni", "nee"), listOf("nu", "noo"), listOf("ne"))),
        Triple(Nakshatra.JYESHTHA, listOf(1 to Rashi.VRISHCHIKA, 2 to Rashi.VRISHCHIKA, 3 to Rashi.VRISHCHIKA, 4 to Rashi.VRISHCHIKA),
            listOf(listOf("no"), listOf("ya", "yaa"), listOf("yi", "yee"), listOf("yu", "yoo"))),
        Triple(Nakshatra.MULA, listOf(1 to Rashi.DHANU, 2 to Rashi.DHANU, 3 to Rashi.DHANU, 4 to Rashi.DHANU),
            listOf(listOf("ye"), listOf("yo"), listOf("bha", "bh"), listOf("bhi"))),
        Triple(Nakshatra.PURVA_ASHADHA, listOf(1 to Rashi.DHANU, 2 to Rashi.DHANU, 3 to Rashi.DHANU, 4 to Rashi.DHANU),
            listOf(listOf("bhu", "bhoo"), listOf("dha", "dh"), listOf("pha", "ph", "fa", "f"), listOf("dha"))),
        Triple(Nakshatra.UTTARA_ASHADHA, listOf(1 to Rashi.DHANU, 2 to Rashi.MAKARA, 3 to Rashi.MAKARA, 4 to Rashi.MAKARA),
            listOf(listOf("bhe"), listOf("bho"), listOf("ja", "jaa"), listOf("ji", "jee"))),
        Triple(Nakshatra.SHRAVANA, listOf(1 to Rashi.MAKARA, 2 to Rashi.MAKARA, 3 to Rashi.MAKARA, 4 to Rashi.MAKARA),
            listOf(listOf("khi", "khee", "ju"), listOf("khu", "khoo", "je"), listOf("khe", "jo"), listOf("kho", "gha"))),
        Triple(Nakshatra.DHANISHTA, listOf(1 to Rashi.MAKARA, 2 to Rashi.MAKARA, 3 to Rashi.KUMBHA, 4 to Rashi.KUMBHA),
            listOf(listOf("ga", "gaa"), listOf("gi", "gee"), listOf("gu", "goo"), listOf("ge"))),
        Triple(Nakshatra.SHATABHISHA, listOf(1 to Rashi.KUMBHA, 2 to Rashi.KUMBHA, 3 to Rashi.KUMBHA, 4 to Rashi.KUMBHA),
            listOf(listOf("go"), listOf("sa", "saa"), listOf("si", "see", "shi"), listOf("su", "soo", "shu"))),
        Triple(Nakshatra.PURVA_BHADRAPADA, listOf(1 to Rashi.KUMBHA, 2 to Rashi.KUMBHA, 3 to Rashi.KUMBHA, 4 to Rashi.MEENA),
            listOf(listOf("se", "she"), listOf("so", "sho"), listOf("da", "daa"), listOf("di", "dee"))),
        Triple(Nakshatra.UTTARA_BHADRAPADA, listOf(1 to Rashi.MEENA, 2 to Rashi.MEENA, 3 to Rashi.MEENA, 4 to Rashi.MEENA),
            listOf(listOf("du", "doo"), listOf("tha", "th"), listOf("jha", "jh"), listOf("yna", "dnya"))),
        Triple(Nakshatra.REVATI, listOf(1 to Rashi.MEENA, 2 to Rashi.MEENA, 3 to Rashi.MEENA, 4 to Rashi.MEENA),
            listOf(listOf("de"), listOf("do"), listOf("cha", "ch"), listOf("chi", "chee")))
    )

    // Ordered primary-first map so longest phonetic digraph/trigraph matches cleanly
    val SYLLABLE_ENTRIES: List<SyllableEntry> by lazy {
        val list = mutableListOf<SyllableEntry>()
        RAW_TABLE.forEach { (nak, padaRashis, sylGroups) ->
            sylGroups.forEachIndexed { idx, variants ->
                val (pada, rashi) = padaRashis[idx]
                variants.forEach { v ->
                    list += SyllableEntry(
                        key = v.lowercase(),
                        displaySyllable = v.replaceFirstChar { it.uppercase() },
                        nakshatra = nak,
                        pada = pada,
                        rashi = rashi
                    )
                }
            }
        }
        // Extra common business-name phonetic starting letters
        list += SyllableEntry("ba", "Ba", Nakshatra.ROHINI, 2, Rashi.VRISHABHA)
        list += SyllableEntry("be", "Be", Nakshatra.ROHINI, 2, Rashi.VRISHABHA)
        list += SyllableEntry("bi", "Bi", Nakshatra.ROHINI, 3, Rashi.VRISHABHA)
        list += SyllableEntry("bo", "Bo", Nakshatra.ROHINI, 4, Rashi.VRISHABHA)
        list += SyllableEntry("bu", "Bu", Nakshatra.ROHINI, 4, Rashi.VRISHABHA)
        list += SyllableEntry("ksh", "Ksh", Nakshatra.MRIGASHIRA, 3, Rashi.MITHUNA)
        list += SyllableEntry("shr", "Shr", Nakshatra.SHATABHISHA, 2, Rashi.KUMBHA)
        list += SyllableEntry("sri", "Sri", Nakshatra.SHATABHISHA, 3, Rashi.KUMBHA)
        list += SyllableEntry("shri", "Shri", Nakshatra.SHATABHISHA, 3, Rashi.KUMBHA)
        list += SyllableEntry("sy", "Sy", Nakshatra.SHATABHISHA, 3, Rashi.KUMBHA)
        list += SyllableEntry("za", "Za", Nakshatra.UTTARA_ASHADHA, 3, Rashi.MAKARA)
        list += SyllableEntry("ze", "Ze", Nakshatra.UTTARA_ASHADHA, 4, Rashi.MAKARA)
        list += SyllableEntry("zi", "Zi", Nakshatra.UTTARA_ASHADHA, 4, Rashi.MAKARA)
        list += SyllableEntry("zo", "Zo", Nakshatra.SHRAVANA, 4, Rashi.MAKARA)
        list += SyllableEntry("ce", "Ce", Nakshatra.PURVA_BHADRAPADA, 1, Rashi.KUMBHA)
        list += SyllableEntry("ci", "Ci", Nakshatra.SHATABHISHA, 3, Rashi.KUMBHA)
        list += SyllableEntry("cy", "Cy", Nakshatra.SHATABHISHA, 3, Rashi.KUMBHA)
        list += SyllableEntry("cu", "Cu", Nakshatra.MRIGASHIRA, 3, Rashi.MITHUNA)
        list += SyllableEntry("qu", "Qu", Nakshatra.MRIGASHIRA, 3, Rashi.MITHUNA)
        list += SyllableEntry("xa", "Xa", Nakshatra.SHATABHISHA, 2, Rashi.KUMBHA)
        list += SyllableEntry("z", "Z", Nakshatra.UTTARA_ASHADHA, 3, Rashi.MAKARA)
        list += SyllableEntry("b", "B", Nakshatra.ROHINI, 2, Rashi.VRISHABHA)
        list += SyllableEntry("c", "C", Nakshatra.MRIGASHIRA, 3, Rashi.MITHUNA)
        list += SyllableEntry("d", "D", Nakshatra.PUSHYA, 4, Rashi.KARKA)
        list += SyllableEntry("g", "G", Nakshatra.DHANISHTA, 1, Rashi.MAKARA)
        list += SyllableEntry("h", "H", Nakshatra.PUNARVASU, 3, Rashi.MITHUNA)
        list += SyllableEntry("j", "J", Nakshatra.UTTARA_ASHADHA, 3, Rashi.MAKARA)
        list += SyllableEntry("k", "K", Nakshatra.MRIGASHIRA, 3, Rashi.MITHUNA)
        list += SyllableEntry("l", "L", Nakshatra.ASHWINI, 4, Rashi.MESHA)
        list += SyllableEntry("m", "M", Nakshatra.MAGHA, 1, Rashi.SIMHA)
        list += SyllableEntry("n", "N", Nakshatra.ANURADHA, 1, Rashi.VRISHCHIKA)
        list += SyllableEntry("p", "P", Nakshatra.UTTARA_PHALGUNI, 3, Rashi.KANYA)
        list += SyllableEntry("q", "Q", Nakshatra.MRIGASHIRA, 3, Rashi.MITHUNA)
        list += SyllableEntry("r", "R", Nakshatra.CHITRA, 3, Rashi.TULA)
        list += SyllableEntry("s", "S", Nakshatra.SHATABHISHA, 2, Rashi.KUMBHA)
        list += SyllableEntry("t", "T", Nakshatra.PURVA_PHALGUNI, 2, Rashi.SIMHA)
        list += SyllableEntry("v", "V", Nakshatra.ROHINI, 2, Rashi.VRISHABHA)
        list += SyllableEntry("w", "W", Nakshatra.ROHINI, 2, Rashi.VRISHABHA)
        list += SyllableEntry("x", "X", Nakshatra.SHATABHISHA, 2, Rashi.KUMBHA)
        list += SyllableEntry("y", "Y", Nakshatra.JYESHTHA, 2, Rashi.VRISHCHIKA)
        list
    }

    private val STRIP_PREFIX_REGEX = Regex(
        "^(m/s\\.?|messrs\\.?|dr\\.?|sri\\.?|shri\\.?|the\\s+|new\\s+)\\s*",
        RegexOption.IGNORE_CASE
    )

    private fun cleanBrandName(raw: String): String {
        var s = raw.trim()
        // Strip leading honorific/article once if there is more text after it
        val stripped = s.replaceFirst(STRIP_PREFIX_REGEX, "").trim()
        if (stripped.isNotEmpty()) s = stripped
        return s.lowercase().replace(Regex("[^a-z]"), "")
    }

    private fun detectAmbiguity(rawCleaned: String): String? = when {
        rawCleaned.startsWith("c") && !rawCleaned.startsWith("ch") ->
            "'C' can sound like 'S' (Shatabhisha/Purva Bhadra) or 'K' (Mrigashira/Punarvasu) — verify manually if needed."
        rawCleaned.startsWith("ge") || rawCleaned.startsWith("gi") || rawCleaned.startsWith("gy") ->
            "'G' before E/I/Y can sound like 'J' (Uttara Ashadha/Shravana) or hard 'G' (Dhanishta)."
        rawCleaned.startsWith("kn") || rawCleaned.startsWith("gn") || rawCleaned.startsWith("ps") || rawCleaned.startsWith("wr") ->
            "Silent starting letter detected — confirm spoken first syllable and override below if needed."
        rawCleaned.startsWith("x") || rawCleaned.startsWith("q") ->
            "Foreign starting letter ('${rawCleaned.take(2)}') — confirm phonetic pronunciation or override manually."
        rawCleaned.startsWith("ph") ->
            "'Ph' may sound like 'Pha'/'Fa' (Purva Ashadha) — verify spoken sound."
        rawCleaned.startsWith("a") && (rawCleaned.startsWith("ai") || rawCleaned.startsWith("au")) ->
            "Vowel diphthong starting sound — confirm Krittika vs Rohini pronunciation."
        else -> null
    }

    /**
     * Derives the classical Avakahada Nama Nakshatra, Pada & Rashi from a Company / Brand name.
     * Returns null when no alphabetic characters exist yet.
     */
    fun deriveFromName(companyName: String): NamaMatch? {
        val cleaned = cleanBrandName(companyName)
        if (cleaned.isEmpty()) return null

        // Longest phonetic match first (preserve classical primary order on tie)
        var best: SyllableEntry? = null
        var bestLen = 0
        for (entry in SYLLABLE_ENTRIES) {
            if (cleaned.startsWith(entry.key) && entry.key.length > bestLen) {
                best = entry
                bestLen = entry.key.length
            }
        }
        val matched = best ?: SYLLABLE_ENTRIES.first()
        val ambiguity = detectAmbiguity(cleaned)
        return NamaMatch(
            cleanedPrefix = cleaned.take(4),
            matchedSyllable = matched.displaySyllable,
            nakshatra = matched.nakshatra,
            pada = matched.pada,
            rashi = matched.rashi,
            isAmbiguous = ambiguity != null,
            ambiguityNote = ambiguity.orEmpty()
        )
    }
}
