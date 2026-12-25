package com.example.astrology

import com.example.ephemeris.CivilDate
import com.example.ephemeris.EphemerisEngine.Planet
import com.example.ephemeris.normalize360
import kotlin.math.floor

/**
 * Extended Vedic Panchanga metadata: Yoga, Karana (incl. Vishti/Bhadra),
 * Shalivahana Shaka, 60-year Samvatsara, Ayana, Ritu, Masa (Amanta/Purnimanta),
 * Panchaka Rahita test, Vimshottari Dasha, and Swastishree Sankalpa formatting
 * in English (IAST/Standard), Kannada (ಕನ್ನಡ), and Sanskrit (संस्कृतम्).
 */
enum class PatrikaLanguage(val code: String, val label: String, val nativeLabel: String, val shortCode: String) {
    EN("en", "English", "English", "EN"),
    KN("kn", "Kannada", "ಕನ್ನಡ", "ಕ"),
    HI("hi", "Hindi", "हिन्दी", "हि"),
    TE("te", "Telugu", "తెలుగు", "తె"),
    TA("ta", "Tamil", "தமிழ்", "த"),
    SA("sa", "Sanskrit", "संस्कृतम्", "सं");

    companion object {
        fun fromCode(code: String?): PatrikaLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
    }
}

data class YogaInfo(val number: Int, val en: String, val kn: String, val sa: String) {
    fun localized(lang: PatrikaLanguage): String = when (lang) {
        PatrikaLanguage.EN -> en
        PatrikaLanguage.KN -> kn
        PatrikaLanguage.HI -> JyotishaLocalizer.yoga((number - 1).coerceIn(0, 26), PatrikaLanguage.HI)
        PatrikaLanguage.TE -> JyotishaLocalizer.yoga((number - 1).coerceIn(0, 26), PatrikaLanguage.TE)
        PatrikaLanguage.TA -> JyotishaLocalizer.yoga((number - 1).coerceIn(0, 26), PatrikaLanguage.TA)
        PatrikaLanguage.SA -> sa
    }
}

data class KaranaInfo(val number: Int, val en: String, val kn: String, val sa: String, val isVishtiBhadra: Boolean) {
    fun localized(lang: PatrikaLanguage): String = when (lang) {
        PatrikaLanguage.EN -> en
        PatrikaLanguage.KN -> kn
        PatrikaLanguage.HI -> JyotishaLocalizer.karanaByEn(en, PatrikaLanguage.HI)
        PatrikaLanguage.TE -> JyotishaLocalizer.karanaByEn(en, PatrikaLanguage.TE)
        PatrikaLanguage.TA -> JyotishaLocalizer.karanaByEn(en, PatrikaLanguage.TA)
        PatrikaLanguage.SA -> sa
    }
}

data class PanchakaResult(
    val sum: Int,
    val remainder: Int, // 0..8 (0 represents 9)
    val type: PanchakaType
) {
    val remainderDisplay: Int get() = if (remainder == 0) 9 else remainder
    val isShubha: Boolean get() = type.isShubha
}

data class VimshottariDashaInfo(
    val mahadashaLord: Planet,
    val antardashaLord: Planet,
    val mahadashaEndsYear: Int,
    val antardashaEndsYear: Int,
    val summary: String
)

data class FullPanchangaContext(
    val shakaYear: Int,
    val samvatsaraEn: String,
    val samvatsaraKn: String,
    val samvatsaraSa: String,
    val ayanaEn: String,
    val ayanaKn: String,
    val ayanaSa: String,
    val isUttarayana: Boolean,
    val rituEn: String,
    val rituKn: String,
    val rituSa: String,
    val masaEn: String,
    val masaKn: String,
    val masaSa: String,
    val masaSystem: MasaSystem,
    val yoga: YogaInfo,
    val karana: KaranaInfo
)

object VedicPanchangaExtras {

    private val YOGAS = listOf(
        Triple("Vishkambha", "ವಿಷ್ಕಂಭ", "विष्कम्भ"),
        Triple("Priti", "ಪ್ರೀತಿ", "प्रीति"),
        Triple("Ayushman", "ಆಯುಷ್ಮಾನ್", "आयुष्मान्"),
        Triple("Saubhagya", "ಸೌಭಾಗ್ಯ", "सौभाग्य"),
        Triple("Shobhana", "ಶೋಭನ", "शोभन"),
        Triple("Atiganda", "ಅತಿಗಂಡ", "अतिगण्ड"),
        Triple("Sukarma", "ಸುಕರ್ಮ", "सुकर्म"),
        Triple("Dhriti", "ಧೃತಿ", "धृति"),
        Triple("Shula", "ಶೂಲ", "शूल"),
        Triple("Ganda", "ಗಂಡ", "गण्ड"),
        Triple("Vriddhi", "ವೃದ್ಧಿ", "वृद्धि"),
        Triple("Dhruva", "ಧ್ರುವ", "ध्रुव"),
        Triple("Vyaghata", "ವ್ಯಾಘಾತ", "व्याघात"),
        Triple("Harshana", "ಹರ್ಷಣ", "हर्षण"),
        Triple("Vajra", "ವಜ್ರ", "वज्र"),
        Triple("Siddhi", "ಸಿದ್ಧಿ", "सिद्धि"),
        Triple("Vyatipata", "ವ್ಯತೀಪಾತ", "व्यतीपात"),
        Triple("Variyana", "ವರೀಯಾನ್", "वरीयान्"),
        Triple("Parigha", "ಪರಿಘ", "परिघ"),
        Triple("Shiva", "ಶಿವ", "शिव"),
        Triple("Siddha", "ಸಿದ್ಧ", "सिद्ध"),
        Triple("Sadhya", "ಸಾಧ್ಯ", "साध्य"),
        Triple("Shubha", "ಶುಭ", "शुभ"),
        Triple("Shukla", "ಶುಕ್ಲ", "शुक्ल"),
        Triple("Brahma", "ಬ್ರಹ್ಮ", "ब्रह्म"),
        Triple("Indra", "ಇಂದ್ರ", "इन्द्र"),
        Triple("Vaidhriti", "ವೈಧೃತಿ", "वैधृति")
    )

    private val MOVABLE_KARANAS = listOf(
        Triple("Bava", "ಬವ", "बव"),
        Triple("Balava", "ಬಾಲವ", "बालव"),
        Triple("Kaulava", "ಕೌಲವ", "कौलव"),
        Triple("Taitila", "ತೈತಿಲ", "तैतिल"),
        Triple("Garaja", "ಗರಜ", "गरज"),
        Triple("Vanija", "ವಣಿಜ", "वणिज"),
        Triple("Vishti (Bhadra)", "ವಿಷ್ಟಿ (ಭದ್ರಾ)", "विष्टि (भद्रा)")
    )

    private val SAMVATSARAS = listOf(
        Triple("Prabhava", "ಪ್ರಭವ", "प्रभव"), Triple("Vibhava", "ವಿಭವ", "विभव"),
        Triple("Shukla", "ಶುಕ್ಲ", "शुक्ल"), Triple("Pramodoota", "ಪ್ರಮೋದೂತ", "प्रमोदूत"),
        Triple("Prajotpatti", "ಪ್ರಜೋತ್ಪತ್ತಿ", "प्रजोत्पत्ति"), Triple("Angirasa", "ಆಂಗೀರಸ", "आङ्गिरस"),
        Triple("Shrimukha", "ಶ್ರೀಮುಖ", "श्रीमुख"), Triple("Bhava", "ಭಾವ", "भाव"),
        Triple("Yuva", "ಯುವ", "युव"), Triple("Dhatu", "ಧಾತು", "धातु"),
        Triple("Ishvara", "ಈಶ್ವರ", "ईश्वर"), Triple("Bahudhanya", "ಬಹುಧಾನ್ಯ", "बहुधान्य"),
        Triple("Pramathi", "ಪ್ರಮಾಥಿ", "प्रमाथी"), Triple("Vikrama", "ವಿಕ್ರಮ", "विक्रम"),
        Triple("Vrisha", "ವೃಷ", "वृष"), Triple("Chitrabhanu", "ಚಿತ್ರಭಾನು", "चित्रभानु"),
        Triple("Svabhanu", "ಸ್ವಭಾನು", "स्वभानु"), Triple("Tarana", "ತಾರಣ", "तारण"),
        Triple("Parthiva", "ಪಾರ್ಥಿವ", "पार्थिव"), Triple("Vyaya", "ವ್ಯಯ", "व्यय"),
        Triple("Sarvajit", "ಸರ್ವಜಿತ್", "सर्वजित्"), Triple("Sarvadhari", "ಸರ್ವಧಾರಿ", "सर्वधारी"),
        Triple("Virodhi", "ವಿರೋಧಿ", "विरोधी"), Triple("Vikriti", "ವಿಕೃತಿ", "विकृति"),
        Triple("Khara", "ಖರ", "खर"), Triple("Nandana", "ನಂದನ", "नन्दन"),
        Triple("Vijaya", "ವಿಜಯ", "विजय"), Triple("Jaya", "ಜಯ", "जय"),
        Triple("Manmatha", "ಮನ್ಮಥ", "मन्मथ"), Triple("Durmukhi", "ದುರ್ಮುಖಿ", "दुर्मुखि"),
        Triple("Hevilambi", "ಹೇವಿಳಂಬಿ", "हेविलम्बि"), Triple("Vilambi", "ವಿಳಂಬಿ", "विलम्बि"),
        Triple("Vikari", "ವಿಕಾರಿ", "विकारि"), Triple("Sharvari", "ಶಾರ್ವರಿ", "शार्वरि"),
        Triple("Plava", "ಪ್ಲವ", "प्लव"), Triple("Shubhakrit", "ಶುಭಕೃತ್", "शुभकृत्"),
        Triple("Shobhakrit", "ಶೋಭಕೃತ್", "शोभकृत्"), Triple("Krodhi", "ಕ್ರೋಧಿ", "क्रोधि"),
        Triple("Vishvavasu", "ವಿಶ್ವಾವಸು", "विश्वावसु"), Triple("Parabhava", "ಪರಾಭವ", "पराभव"),
        Triple("Plavanga", "ಪ್ಲವಂಗ", "प्लवङ्ग"), Triple("Kilaka", "ಕೀಲಕ", "कीलक"),
        Triple("Saumya", "ಸೌಮ್ಯ", "सौम्य"), Triple("Sadharana", "ಸಾಧಾರಣ", "साधारण"),
        Triple("Virodhikrit", "ವಿರೋಧಿಕೃತ್", "विरोधिकृत्"), Triple("Paridhavi", "ಪರಿಧಾವಿ", "परिधावि"),
        Triple("Pramadicha", "ಪ್ರಮಾದೀಚ", "प्रमादीच"), Triple("Ananda", "ಆನಂದ", "आनन्द"),
        Triple("Rakshasa", "ರಾಕ್ಷಸ", "राक्षस"), Triple("Nala", "ನಳ", "नल"),
        Triple("Pingala", "ಪಿಂಗಳ", "पिङ्गल"), Triple("Kalayukta", "ಕಾಳಯುಕ್ತ", "कालयुक्त"),
        Triple("Siddharthi", "ಸಿದ್ಧಾರ್ಥಿ", "सिद्धार्थि"), Triple("Raudra", "ರೌದ್ರ", "रौद्र"),
        Triple("Durmati", "ದುರ್ಮತಿ", "दुर्मति"), Triple("Dundubhi", "ದುಂದುಭಿ", "दुन्दुभि"),
        Triple("Rudhirodgari", "ರುಧಿರೋದ್ಗಾರಿ", "रुधिरोद्गारि"), Triple("Raktakshi", "ರಕ್ತಾಕ್ಷಿ", "रक्ताक्षि"),
        Triple("Krodhana", "ಕ್ರೋಧನ", "क्रोधन"), Triple("Akshaya", "ಅಕ್ಷಯ", "अक्षय")
    )

    private val MASAS = listOf(
        Triple("Chaitra", "ಚೈತ್ರ", "चैत्र"),
        Triple("Vaishakha", "ವೈಶಾಖ", "वैशाख"),
        Triple("Jyeshtha", "ಜ್ಯೇಷ್ಠ", "ज्येष्ठ"),
        Triple("Ashadha", "ಆಷಾಢ", "आषाढ"),
        Triple("Shravana", "ಶ್ರಾವಣ", "श्रावण"),
        Triple("Bhadrapada", "ಭಾದ್ರಪದ", "भाद्रपद"),
        Triple("Ashwina", "ಆಶ್ವಯುಜ", "आश्विन"),
        Triple("Kartika", "ಕಾರ್ತಿಕ", "कार्तिक"),
        Triple("Margashirsha", "ಮಾರ್ಗಶಿರ", "मार्गशीर्ष"),
        Triple("Pausha", "ಪುಷ್ಯ", "पौष"),
        Triple("Magha", "ಮಾಘ", "माघ"),
        Triple("Phalguna", "ಫಾಲ್ಗುಣ", "फाल्गुन")
    )

    private val RITUS = listOf(
        Triple("Vasanta", "ವಸಂತ", "वसन्त"),
        Triple("Grishma", "ಗ್ರೀಷ್ಮ", "ग्रीष्म"),
        Triple("Varsha", "ವರ್ಷಾ", "वर्षा"),
        Triple("Sharad", "ಶರದ್", "शरद्"),
        Triple("Hemanta", "ಹೇಮಂತ", "हेमन्त"),
        Triple("Shishira", "ಶಿಶಿರ", "शिशिर")
    )

    private val VARAS_KN = mapOf(
        0 to "ಭಾನುವಾರ", 1 to "ಸೋಮವಾರ", 2 to "ಮಂಗಳವಾರ", 3 to "ಬುಧವಾರ",
        4 to "ಗುರುವಾರ", 5 to "ಶುಕ್ರವಾರ", 6 to "ಶನಿವಾರ"
    )
    private val VARAS_SA = mapOf(
        0 to "भानुवासरः", 1 to "सोमवासरः", 2 to "मङ्गलवासरः", 3 to "बुधवासरः",
        4 to "गुरुवासरः", 5 to "शुक्रवासरः", 6 to "शनिवासरः"
    )
    private val VARAS_EN = mapOf(
        0 to "Bhanu", 1 to "Soma", 2 to "Mangala", 3 to "Budha",
        4 to "Guru", 5 to "Shukra", 6 to "Shani"
    )

    private val RASHI_KN = listOf("ಮೇಷ", "ವೃಷಭ", "ಮಿಥುನ", "ಕರ್ಕಾಟಕ", "ಸಿಂಹ", "ಕನ್ಯಾ", "ತುಲಾ", "ವೃಶ್ಚಿಕ", "ಧನು", "ಮಕರ", "ಕುಂಭ", "ಮೀನ")
    private val RASHI_SA = listOf("मेष", "वृषभ", "मिथुन", "कर्क", "सिंह", "कन्या", "तुला", "वृश्चिक", "धनु", "मकर", "कुम्भ", "मीन")

    fun computeYoga(siderealSun: Double, siderealMoon: Double): YogaInfo {
        val sum = normalize360(siderealSun + siderealMoon)
        val idx = floor(sum / (360.0 / 27.0)).toInt().coerceIn(0, 26)
        val (en, kn, sa) = YOGAS[idx]
        return YogaInfo(idx + 1, en, kn, sa)
    }

    fun computeKarana(tropicalSun: Double, tropicalMoon: Double): KaranaInfo {
        val diff = normalize360(tropicalMoon - tropicalSun)
        val halfTithi = floor(diff / 6.0).toInt().coerceIn(0, 59) + 1 // 1..60
        return when (halfTithi) {
            1 -> KaranaInfo(1, "Kimstughna", "ಕಿಂಸ್ತುಘ್ನ", "किंस्तुघ्न", false)
            58 -> KaranaInfo(58, "Shakuni", "ಶಕುನಿ", "शकुनि", false)
            59 -> KaranaInfo(59, "Chatushpada", "ಚತುಷ್ಪಾದ", "चतुष्पाद", false)
            60 -> KaranaInfo(60, "Naga", "ನಾಗ", "नाग", false)
            else -> {
                val movIdx = (halfTithi - 2) % 7
                val (en, kn, sa) = MOVABLE_KARANAS[movIdx]
                KaranaInfo(halfTithi, en, kn, sa, isVishtiBhadra = (movIdx == 6))
            }
        }
    }

    /**
     * Panchaka Rahita formula: (Tithi_No + Vara_No + Nakshatra_No + Lagna_No) % 9
     * 1=Mrityu, 2=Agni, 4=Raja, 6=Chora, 8=Roga (Avoid); 0/9, 3, 5, 7 = Shubha.
     */
    fun computePanchaka(
        tithiNumber: Int, // 1..15 (or 1..30)
        varaSundayOne: Int, // 1=Sun..7=Sat
        nakshatraNumber: Int, // 1..27
        lagnaSignNumber: Int // 1..12
    ): PanchakaResult {
        val sum = tithiNumber + varaSundayOne + nakshatraNumber + lagnaSignNumber
        val rem = ((sum % 9) + 9) % 9
        return PanchakaResult(sum = sum, remainder = rem, type = PanchakaType.fromRemainder(rem))
    }

    fun buildFullPanchangaContext(
        date: CivilDate,
        tithi: TithiInfo,
        tropicalSun: Double,
        tropicalMoon: Double,
        siderealSun: Double,
        siderealMoon: Double,
        masaSystem: MasaSystem
    ): FullPanchangaContext {
        // Approximate Shalivahana Shaka year transition near Chaitra Shukla Pratipada (~late March)
        val isBeforeUgadi = (date.month < 3) || (date.month == 3 && date.day < 22)
        val shakaYear = date.year - 78 - if (isBeforeUgadi) 1 else 0
        // Shaka 1948 (2026-27) = Parabhava (index 39: 1948 + 11 = 1959 % 60 = 39)
        val samvIdx = ((shakaYear + 11) % 60 + 60) % 60
        val (sEn, sKn, sSa) = SAMVATSARAS[samvIdx]

        // Ayana based on sidereal Sun (Makara..Mithuna = Uttarayana; Karka..Dhanu = Dakshinayana)
        val sunSignIdx = floor(normalize360(siderealSun) / 30.0).toInt().coerceIn(0, 11)
        val isUttarayana = sunSignIdx >= 9 || sunSignIdx <= 2
        val (ayEn, ayKn, aySa) = if (isUttarayana) {
            Triple("Uttarayana", "ಉತ್ತರಾಯಣ", "उत्तरायण")
        } else {
            Triple("Dakshinayana", "ದಕ್ಷಿಣಾಯನ", "दक्षिणायन")
        }

        // Masa based on sidereal Sun sign (Amanta: Meena->Chaitra, Mesha->Vaishakha, etc.)
        var masaIdx = (sunSignIdx + 1) % 12
        // In Purnimanta system, Krishna Paksha advances to the next month name
        if (masaSystem == MasaSystem.PURNIMANTA && tithi.paksha == Paksha.KRISHNA) {
            masaIdx = (masaIdx + 1) % 12
        }
        val (mEn, mKn, mSa) = MASAS[masaIdx]

        val rituIdx = (masaIdx / 2).coerceIn(0, 5)
        val (rEn, rKn, rSa) = RITUS[rituIdx]

        return FullPanchangaContext(
            shakaYear = shakaYear,
            samvatsaraEn = sEn,
            samvatsaraKn = sKn,
            samvatsaraSa = sSa,
            ayanaEn = ayEn,
            ayanaKn = ayKn,
            ayanaSa = aySa,
            isUttarayana = isUttarayana,
            rituEn = rEn,
            rituKn = rKn,
            rituSa = rSa,
            masaEn = mEn,
            masaKn = mKn,
            masaSa = mSa,
            masaSystem = masaSystem,
            yoga = computeYoga(siderealSun, siderealMoon),
            karana = computeKarana(tropicalSun, tropicalMoon)
        )
    }

    /**
     * Compute active Vimshottari Mahadasha and Antardasha at a target date from natal Moon longitude.
     */
    fun computeVimshottariDasha(
        birthDate: CivilDate,
        birthMoonSidereal: Double,
        targetDate: CivilDate
    ): VimshottariDashaInfo {
        val order = listOf(
            Planet.KETU, Planet.VENUS, Planet.SUN, Planet.MOON, Planet.MARS,
            Planet.RAHU, Planet.JUPITER, Planet.SATURN, Planet.MERCURY
        )
        val yearsMap = mapOf(
            Planet.KETU to 7.0, Planet.VENUS to 20.0, Planet.SUN to 6.0, Planet.MOON to 10.0,
            Planet.MARS to 7.0, Planet.RAHU to 18.0, Planet.JUPITER to 16.0,
            Planet.SATURN to 19.0, Planet.MERCURY to 17.0
        )
        val normMoon = normalize360(birthMoonSidereal)
        val nakSpan = 360.0 / 27.0
        val nakIdx = floor(normMoon / nakSpan).toInt().coerceIn(0, 26)
        val fracElapsed = (normMoon % nakSpan) / nakSpan
        val startLordIdx = nakIdx % 9

        val ageYears = (birthDate.daysUntil(targetDate) / 365.2425).coerceAtLeast(0.0)
        var cursor = 0.0

        for (step in 0..18) {
            val mdLord = order[(startLordIdx + step) % 9]
            val mdTotal = yearsMap.getValue(mdLord)
            val mdDuration = if (step == 0) mdTotal * (1.0 - fracElapsed) else mdTotal
            if (ageYears < cursor + mdDuration) {
                val mdStartOffset = if (step == 0) mdTotal * fracElapsed else 0.0
                val elapsedInMd = (ageYears - cursor) + mdStartOffset
                var adCursor = 0.0
                var chosenAd = mdLord
                var adEndYearsFromBirth = ageYears
                val adStartIdx = order.indexOf(mdLord)
                for (adStep in 0 until 9) {
                    val adLord = order[(adStartIdx + adStep) % 9]
                    val adSpan = mdTotal * (yearsMap.getValue(adLord) / 120.0)
                    if (elapsedInMd < adCursor + adSpan || adStep == 8) {
                        chosenAd = adLord
                        adEndYearsFromBirth = cursor + (adCursor + adSpan - mdStartOffset)
                        break
                    }
                    adCursor += adSpan
                }
                val mdEndYear = birthDate.year + (cursor + mdDuration).toInt()
                val adEndYear = birthDate.year + adEndYearsFromBirth.toInt()
                return VimshottariDashaInfo(
                    mahadashaLord = mdLord,
                    antardashaLord = chosenAd,
                    mahadashaEndsYear = mdEndYear,
                    antardashaEndsYear = adEndYear,
                    summary = "${mdLord.displayName} MD / ${chosenAd.displayName} AD (till ~$adEndYear)"
                )
            }
            cursor += mdDuration
        }
        val fallback = order[startLordIdx]
        return VimshottariDashaInfo(fallback, fallback, birthDate.year + 10, birthDate.year + 2, "${fallback.displayName} MD")
    }

    /**
     * Format the traditional Swastishree Sankalpa text for the shortlisted Muhurtha window.
     */
    fun formatSwastishreeSankalpa(
        lang: PatrikaLanguage,
        profile: MuhurthaProfile,
        date: CivilDate,
        tithi: TithiInfo,
        nakshatra: Nakshatra,
        fullPanchanga: FullPanchangaContext,
        lagnaRashi: Rashi,
        d60Deity: BphsD60Deity,
        panchaka: PanchakaResult,
        windowTimeRange: String,
        tzLabel: String
    ): String {
        val dow = date.dayOfWeek()
        val rIdx = (lagnaRashi.number - 1).coerceIn(0, 11)
        return when (lang) {
            PatrikaLanguage.EN -> {
                "Swasti Shri Vijayabhyudaya Shalivahana Shaka ${fullPanchanga.shakaYear}, " +
                    "${fullPanchanga.samvatsaraEn} Nama Samvatsare, ${fullPanchanga.ayanaEn}, " +
                    "${fullPanchanga.rituEn} Ritu, ${fullPanchanga.masaEn} Mase, " +
                    "${tithi.paksha.displayName} Pakshe, ${tithi.name} (${tithi.pakshaNumber}) Tithau, " +
                    "${VARAS_EN[dow]} Vasare, ${nakshatra.displayName} Nakshatre, " +
                    "${fullPanchanga.yoga.en} Yoge, ${fullPanchanga.karana.en} Karane, " +
                    "Shubha ${lagnaRashi.sanskritName} Lagne ($windowTimeRange $tzLabel) — " +
                    "${profile.englishTitle} (${d60Deity.name} D60, ${panchaka.type.englishName})."
            }
            PatrikaLanguage.KN -> {
                "ಸ್ವಸ್ತಿ ಶ್ರೀ ವಿಜಯಾಭ್ಯುದಯ ಶಾಲಿವಾಹನ ಶಕ ${fullPanchanga.shakaYear}, " +
                    "${fullPanchanga.samvatsaraKn} ನಾಮ ಸಂವತ್ಸರೇ, ${fullPanchanga.ayanaKn}, " +
                    "${fullPanchanga.rituKn} ಋತೌ, ${fullPanchanga.masaKn} ಮಾಸೇ, " +
                    "${if (tithi.paksha == Paksha.SHUKLA) "ಶುಕ್ಲ" else "ಕೃಷ್ಣ"} ಪಕ್ಷೇ, " +
                    "${tithi.name} (${tithi.pakshaNumber}) ತಿಥೌ, ${VARAS_KN[dow]}, " +
                    "${nakshatra.displayName} ನಕ್ಷತ್ರೇ, ${fullPanchanga.yoga.kn} ಯೋಗೇ, " +
                    "${fullPanchanga.karana.kn} ಕರಣೇ, ಶುಭ ${RASHI_KN[rIdx]} ಲಗ್ನೇ " +
                    "($windowTimeRange $tzLabel) — ${profile.kannadaTitle} (${panchaka.type.kannadaName})."
            }
            PatrikaLanguage.HI -> {
                val masa = JyotishaLocalizer.masaByEn(fullPanchanga.masaEn, PatrikaLanguage.HI)
                val ritu = JyotishaLocalizer.rituByEn(fullPanchanga.rituEn, PatrikaLanguage.HI)
                val ayana = JyotishaLocalizer.ayana(fullPanchanga.isUttarayana, false, PatrikaLanguage.HI)
                val paksha = JyotishaLocalizer.paksha(tithi.paksha == Paksha.SHUKLA, PatrikaLanguage.HI)
                val nak = JyotishaLocalizer.nakshatra((nakshatra.number - 1).coerceIn(0, 26), PatrikaLanguage.HI).first
                val vara = JyotishaLocalizer.vara(dow, PatrikaLanguage.HI)
                val rashi = JyotishaLocalizer.rashi(rIdx, PatrikaLanguage.HI)
                val prof = JyotishaLocalizer.profileTitle(profile, PatrikaLanguage.HI)
                val pan = JyotishaLocalizer.panchakaName(panchaka.type, PatrikaLanguage.HI)
                "स्वस्ति श्री विजयाभ्युदय शालिवाहन शक ${fullPanchanga.shakaYear}, " +
                    "${fullPanchanga.samvatsaraSa} नाम संवत्सर, $ayana, $ritu ऋतु, $masa मास, " +
                    "$paksha पक्ष, ${tithi.name} (${tithi.pakshaNumber}) तिथि, $vara वार, " +
                    "$nak नक्षत्र, ${fullPanchanga.yoga.localized(PatrikaLanguage.HI)} योग, " +
                    "${fullPanchanga.karana.localized(PatrikaLanguage.HI)} करण, शुभ $rashi लग्न " +
                    "($windowTimeRange $tzLabel) — $prof ($pan)।"
            }
            PatrikaLanguage.TE -> {
                val masa = JyotishaLocalizer.masaByEn(fullPanchanga.masaEn, PatrikaLanguage.TE)
                val ritu = JyotishaLocalizer.rituByEn(fullPanchanga.rituEn, PatrikaLanguage.TE)
                val ayana = JyotishaLocalizer.ayana(fullPanchanga.isUttarayana, false, PatrikaLanguage.TE)
                val paksha = JyotishaLocalizer.paksha(tithi.paksha == Paksha.SHUKLA, PatrikaLanguage.TE)
                val nak = JyotishaLocalizer.nakshatra((nakshatra.number - 1).coerceIn(0, 26), PatrikaLanguage.TE).first
                val vara = JyotishaLocalizer.vara(dow, PatrikaLanguage.TE)
                val rashi = JyotishaLocalizer.rashi(rIdx, PatrikaLanguage.TE)
                val prof = JyotishaLocalizer.profileTitle(profile, PatrikaLanguage.TE)
                val pan = JyotishaLocalizer.panchakaName(panchaka.type, PatrikaLanguage.TE)
                "స్వస్తి శ్రీ విజయాభ్యుదయ శాలివాహన శక ${fullPanchanga.shakaYear}, " +
                    "${fullPanchanga.samvatsaraEn} నామ సంవత్సర, $ayana, $ritu ఋతు, $masa మాసం, " +
                    "$paksha పక్షం, ${tithi.name} (${tithi.pakshaNumber}) తిథి, $vara వారం, " +
                    "$nak నక్షత్రం, ${fullPanchanga.yoga.localized(PatrikaLanguage.TE)} యోగం, " +
                    "${fullPanchanga.karana.localized(PatrikaLanguage.TE)} కరణం, శుభ $rashi లగ్నం " +
                    "($windowTimeRange $tzLabel) — $prof ($pan)."
            }
            PatrikaLanguage.TA -> {
                val masa = JyotishaLocalizer.masaByEn(fullPanchanga.masaEn, PatrikaLanguage.TA)
                val ritu = JyotishaLocalizer.rituByEn(fullPanchanga.rituEn, PatrikaLanguage.TA)
                val ayana = JyotishaLocalizer.ayana(fullPanchanga.isUttarayana, false, PatrikaLanguage.TA)
                val paksha = JyotishaLocalizer.paksha(tithi.paksha == Paksha.SHUKLA, PatrikaLanguage.TA)
                val nak = JyotishaLocalizer.nakshatra((nakshatra.number - 1).coerceIn(0, 26), PatrikaLanguage.TA).first
                val vara = JyotishaLocalizer.vara(dow, PatrikaLanguage.TA)
                val rashi = JyotishaLocalizer.rashi(rIdx, PatrikaLanguage.TA)
                val prof = JyotishaLocalizer.profileTitle(profile, PatrikaLanguage.TA)
                val pan = JyotishaLocalizer.panchakaName(panchaka.type, PatrikaLanguage.TA)
                "ஸ்வஸ்தி ஸ்ரீ விஜயாப்யுதய சாலிவாஹன சகாப்தம் ${fullPanchanga.shakaYear}, " +
                    "${fullPanchanga.samvatsaraEn} நாம சம்வத்ஸரம், $ayana, $ritu ருது, $masa மாதம், " +
                    "$paksha பக்ஷம், ${tithi.name} (${tithi.pakshaNumber}) திதி, $vara கிழமை, " +
                    "$nak நட்சத்திரம், ${fullPanchanga.yoga.localized(PatrikaLanguage.TA)} யோகம், " +
                    "${fullPanchanga.karana.localized(PatrikaLanguage.TA)} கரணம், சுப $rashi லக்னம் " +
                    "($windowTimeRange $tzLabel) — $prof ($pan)."
            }
            PatrikaLanguage.SA -> {
                "स्वस्ति श्री विजयाभ्युदय शालिवाहन शक ${fullPanchanga.shakaYear}, " +
                    "${fullPanchanga.samvatsaraSa} नाम संवत्सरे, ${fullPanchanga.ayanaSa}, " +
                    "${fullPanchanga.rituSa} ऋतौ, ${fullPanchanga.masaSa} मासे, " +
                    "${if (tithi.paksha == Paksha.SHUKLA) "शुक्ल" else "कृष्ण"} पक्षे, " +
                    "${tithi.name} (${tithi.pakshaNumber}) तिथौ, ${VARAS_SA[dow]}, " +
                    "${nakshatra.displayName} नक्षत्रे, ${fullPanchanga.yoga.sa} योगे, " +
                    "${fullPanchanga.karana.sa} करणे, शुभ ${RASHI_SA[rIdx]} लग्ने " +
                    "($windowTimeRange $tzLabel) — ${profile.sanskritTitle} (${panchaka.type.sanskritName})।"
            }
        }
    }
}
