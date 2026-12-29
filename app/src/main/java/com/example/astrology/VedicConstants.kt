package com.example.astrology

import com.example.ephemeris.EphemerisEngine.Planet
import com.example.ephemeris.normalize360
import kotlin.math.floor

enum class Element { FIRE, EARTH, AIR, WATER }

/**
 * 12 Vedic Rashis (Sidereal Zodiac Signs) with element, lord, polarity, and Pushkara Navamshas.
 */
enum class Rashi(
    val number: Int, // 1..12
    val sanskritName: String,
    val englishName: String,
    val shortCode: String,
    val lord: Planet,
    val element: Element
) {
    MESHA(1, "Mesha", "Aries", "Ari", Planet.MARS, Element.FIRE),
    VRISHABHA(2, "Vrishabha", "Taurus", "Tau", Planet.VENUS, Element.EARTH),
    MITHUNA(3, "Mithuna", "Gemini", "Gem", Planet.MERCURY, Element.AIR),
    KARKA(4, "Karka", "Cancer", "Can", Planet.MOON, Element.WATER),
    SIMHA(5, "Simha", "Leo", "Leo", Planet.SUN, Element.FIRE),
    KANYA(6, "Kanya", "Virgo", "Vir", Planet.MERCURY, Element.EARTH),
    TULA(7, "Tula", "Libra", "Lib", Planet.VENUS, Element.AIR),
    VRISHCHIKA(8, "Vrishchika", "Scorpio", "Sco", Planet.MARS, Element.WATER),
    DHANU(9, "Dhanu", "Sagittarius", "Sag", Planet.JUPITER, Element.FIRE),
    MAKARA(10, "Makara", "Capricorn", "Cap", Planet.SATURN, Element.EARTH),
    KUMBHA(11, "Kumbha", "Aquarius", "Aqu", Planet.SATURN, Element.AIR),
    MEENA(12, "Meena", "Pisces", "Pis", Planet.JUPITER, Element.WATER);

    val isOddSign: Boolean get() = number % 2 == 1

    /** Classical 1-based Navamsha indices (1..9) that are Pushkara Navamshas in this sign. */
    val pushkaraNavamshaNumbers: Set<Int>
        get() = when (element) {
            Element.FIRE -> setOf(7, 9)   // 20°00'-23°20' (Libra), 26°40'-30°00' (Sagittarius)
            Element.EARTH -> setOf(3, 5)  // 06°40'-10°00' (Pisces), 13°20'-16°40' (Taurus)
            Element.AIR -> setOf(6, 8)    // 16°40'-20°00' (Pisces), 23°20'-26°40' (Taurus)
            Element.WATER -> setOf(1, 3)  // 00°00'-03°20' (Cancer), 06°40'-10°00' (Virgo)
        }

    fun displayLabel(): String = "$sanskritName ($englishName)"

    companion object {
        fun fromLongitude(siderealLon: Double): Rashi {
            val idx = floor(normalize360(siderealLon) / 30.0).toInt().coerceIn(0, 11)
            return entries[idx]
        }

        fun fromNumber(num: Int): Rashi = entries[((num - 1) % 12 + 12) % 12]
    }
}

/**
 * 27 Lunar Mansions (Nakshatras) with Vimshottari Star Lord, Vivaha suitability,
 * and exact valid Janma Rashis (1 or 2 Rashis spanned by the Nakshatra's 4 padas).
 */
enum class Nakshatra(
    val number: Int, // 1..27
    val displayName: String,
    val starLord: Planet,
    val isVivahaNakshatra: Boolean,
    val validRashis: List<Rashi>
) {
    ASHWINI(1, "Ashwini", Planet.KETU, false, listOf(Rashi.MESHA)),
    BHARANI(2, "Bharani", Planet.VENUS, false, listOf(Rashi.MESHA)),
    KRITTIKA(3, "Krittika", Planet.SUN, false, listOf(Rashi.MESHA, Rashi.VRISHABHA)),
    ROHINI(4, "Rohini", Planet.MOON, true, listOf(Rashi.VRISHABHA)),
    MRIGASHIRA(5, "Mrigashira", Planet.MARS, true, listOf(Rashi.VRISHABHA, Rashi.MITHUNA)),
    ARDRA(6, "Ardra", Planet.RAHU, false, listOf(Rashi.MITHUNA)),
    PUNARVASU(7, "Punarvasu", Planet.JUPITER, false, listOf(Rashi.MITHUNA, Rashi.KARKA)),
    PUSHYA(8, "Pushya", Planet.SATURN, false, listOf(Rashi.KARKA)),
    ASHLESHA(9, "Ashlesha", Planet.MERCURY, false, listOf(Rashi.KARKA)),
    MAGHA(10, "Magha", Planet.KETU, true, listOf(Rashi.SIMHA)),
    PURVA_PHALGUNI(11, "Purva Phalguni", Planet.VENUS, false, listOf(Rashi.SIMHA)),
    UTTARA_PHALGUNI(12, "Uttara Phalguni", Planet.SUN, true, listOf(Rashi.SIMHA, Rashi.KANYA)),
    HASTA(13, "Hasta", Planet.MOON, true, listOf(Rashi.KANYA)),
    CHITRA(14, "Chitra", Planet.MARS, false, listOf(Rashi.KANYA, Rashi.TULA)),
    SWATI(15, "Swati", Planet.RAHU, true, listOf(Rashi.TULA)),
    VISHAKHA(16, "Vishakha", Planet.JUPITER, false, listOf(Rashi.TULA, Rashi.VRISHCHIKA)),
    ANURADHA(17, "Anuradha", Planet.SATURN, true, listOf(Rashi.VRISHCHIKA)),
    JYESHTHA(18, "Jyeshtha", Planet.MERCURY, false, listOf(Rashi.VRISHCHIKA)),
    MULA(19, "Mula", Planet.KETU, true, listOf(Rashi.DHANU)),
    PURVA_ASHADHA(20, "Purva Ashadha", Planet.VENUS, false, listOf(Rashi.DHANU)),
    UTTARA_ASHADHA(21, "Uttara Ashadha", Planet.SUN, true, listOf(Rashi.DHANU, Rashi.MAKARA)),
    SHRAVANA(22, "Shravana", Planet.MOON, false, listOf(Rashi.MAKARA)),
    DHANISHTA(23, "Dhanishta", Planet.MARS, false, listOf(Rashi.MAKARA, Rashi.KUMBHA)),
    SHATABHISHA(24, "Shatabhisha", Planet.RAHU, false, listOf(Rashi.KUMBHA)),
    PURVA_BHADRAPADA(25, "Purva Bhadrapada", Planet.JUPITER, false, listOf(Rashi.KUMBHA, Rashi.MEENA)),
    UTTARA_BHADRAPADA(26, "Uttara Bhadrapada", Planet.SATURN, true, listOf(Rashi.MEENA)),
    REVATI(27, "Revati", Planet.MERCURY, true, listOf(Rashi.MEENA));

    fun rashiForPada(pada: Int): Rashi = rashiForNakshatraPada(this, pada)

    companion object {
        const val NAKSHATRA_SPAN_DEG = 360.0 / 27.0 // 13°20'

        /**
         * Classical 108-Pada mapping: each Nakshatra spans 4 Padas (0..107 global index)
         * and each Rashi spans exactly 9 Padas (30° / 3°20').
         * Automatically handles all 9 split-Rashi Nakshatras (Krittika, Mrigashira,
         * Punarvasu, Uttara Phalguni, Chitra, Vishakha, Uttara Ashadha, Dhanishta,
         * Purva Bhadrapada).
         */
        fun rashiForNakshatraPada(nakshatra: Nakshatra, pada: Int): Rashi {
            val safePada = pada.coerceIn(1, 4)
            val globalPadaIdx = (nakshatra.number - 1) * 4 + (safePada - 1)
            return Rashi.entries[(globalPadaIdx / 9).coerceIn(0, 11)]
        }

        fun fromLongitude(siderealLon: Double): Nakshatra {
            val idx = floor(normalize360(siderealLon) / NAKSHATRA_SPAN_DEG).toInt().coerceIn(0, 26)
            return entries[idx]
        }

        fun padaFromLongitude(siderealLon: Double): Int {
            val rem = normalize360(siderealLon) % NAKSHATRA_SPAN_DEG
            return (floor(rem / (NAKSHATRA_SPAN_DEG / 4.0)).toInt() + 1).coerceIn(1, 4)
        }
    }
}

enum class Paksha(val displayName: String, val shortCode: String) {
    SHUKLA("Shukla", "S"),
    KRISHNA("Krishna", "K")
}

data class TithiInfo(
    val absoluteNumber: Int, // 1..30
    val paksha: Paksha,
    val pakshaNumber: Int,   // 1..15
    val name: String,
    val isVivahaTithi: Boolean
) {
    fun shortLabel(): String = "${paksha.shortCode}-$pakshaNumber ($name)"
    fun fullLabel(): String = "${paksha.displayName} $name ($pakshaNumber)"

    companion object {
        private val SHUKLA_VIVAHA_NUMS = setOf(2, 3, 5, 7, 10, 11, 12, 13)
        private val KRISHNA_VIVAHA_NUMS = setOf(2, 3, 5, 7, 10)
        private val TITHI_NAMES = arrayOf(
            "Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
            "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami",
            "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Purnima"
        )

        fun fromLongitudes(sunLon: Double, moonLon: Double): TithiInfo {
            val diff = normalize360(moonLon - sunLon)
            val absNum = (floor(diff / 12.0).toInt() + 1).coerceIn(1, 30)
            val paksha = if (absNum <= 15) Paksha.SHUKLA else Paksha.KRISHNA
            val pakshaNum = if (absNum <= 15) absNum else absNum - 15
            val name = when {
                absNum == 15 -> "Purnima"
                absNum == 30 -> "Amavasya"
                else -> TITHI_NAMES[pakshaNum - 1]
            }
            val isVivaha = when (paksha) {
                Paksha.SHUKLA -> pakshaNum in SHUKLA_VIVAHA_NUMS
                Paksha.KRISHNA -> pakshaNum in KRISHNA_VIVAHA_NUMS
            }
            return TithiInfo(absNum, paksha, pakshaNum, name, isVivaha)
        }
    }
}

/**
 * Pushkara Navamsha & D9 evaluation for any sidereal longitude.
 */
data class NavamshaInfo(
    val rashi: Rashi,
    val navamshaInSign: Int, // 1..9
    val navamshaRashi: Rashi,
    val navamshaLord: Planet,
    val isPushkaraNavamsha: Boolean
) {
    companion object {
        const val NAVAMSHA_SPAN_DEG = 30.0 / 9.0 // 3°20'

        fun fromLongitude(siderealLon: Double): NavamshaInfo {
            val norm = normalize360(siderealLon)
            val rashi = Rashi.fromLongitude(norm)
            val degInSign = norm % 30.0
            val navIndex0 = floor(degInSign / NAVAMSHA_SPAN_DEG).toInt().coerceIn(0, 8)
            val navInSign = navIndex0 + 1

            // Parashara D9 starting sign by element: Fire->Aries(0), Earth->Capricorn(9), Air->Libra(6), Water->Cancer(3)
            val startSignIndex = when (rashi.element) {
                Element.FIRE -> 0
                Element.EARTH -> 9
                Element.AIR -> 6
                Element.WATER -> 3
            }
            val navRashi = Rashi.entries[(startSignIndex + navIndex0) % 12]
            val isPushkara = navInSign in rashi.pushkaraNavamshaNumbers

            return NavamshaInfo(
                rashi = rashi,
                navamshaInSign = navInSign,
                navamshaRashi = navRashi,
                navamshaLord = navRashi.lord,
                isPushkaraNavamsha = isPushkara
            )
        }
    }
}

/**
 * Brihat Parashara Hora Shastra (BPHS Ch. 6) Shashtiamsha (D60) 60-Deity Table.
 * Odd signs count forward 1..60; Even signs count reverse 60..1.
 */
data class BphsD60Deity(
    val number: Int, // 1..60
    val name: String,
    val isSaumya: Boolean
) {
    val polarityLabel: String get() = if (isSaumya) "Saumya" else "Krura"
    val score: Int get() = if (isSaumya) 1 else -1

    companion object {
        val ALL_DEITIES: List<BphsD60Deity> = listOf(
            BphsD60Deity(1, "Ghora", false),
            BphsD60Deity(2, "Rakshasa", false),
            BphsD60Deity(3, "Deva", true),
            BphsD60Deity(4, "Kubera", true),
            BphsD60Deity(5, "Yaksha", true),
            BphsD60Deity(6, "Kinnara", true),
            BphsD60Deity(7, "Bhrashta", false),
            BphsD60Deity(8, "Kulaghna", false),
            BphsD60Deity(9, "Garala", false),
            BphsD60Deity(10, "Vahni", false),
            BphsD60Deity(11, "Maya", false),
            BphsD60Deity(12, "Purishaka", false),
            BphsD60Deity(13, "Apampati", true),
            BphsD60Deity(14, "Marutwan", true),
            BphsD60Deity(15, "Kaala", false),
            BphsD60Deity(16, "Sarpa", false),
            BphsD60Deity(17, "Amrita", true),
            BphsD60Deity(18, "Indu", true),
            BphsD60Deity(19, "Mridu", true),
            BphsD60Deity(20, "Komala", true),
            BphsD60Deity(21, "Heramba", true),
            BphsD60Deity(22, "Brahma", true),
            BphsD60Deity(23, "Vishnu", true),
            BphsD60Deity(24, "Maheshwara", true),
            BphsD60Deity(25, "Deva", true),
            BphsD60Deity(26, "Ardra", true),
            BphsD60Deity(27, "Kalinasha", true),
            BphsD60Deity(28, "Kshitiswara", true),
            BphsD60Deity(29, "Kamalakara", true),
            BphsD60Deity(30, "Gulika", false),
            BphsD60Deity(31, "Mrityu", false),
            BphsD60Deity(32, "Kaala", false),
            BphsD60Deity(33, "Davagni", false),
            BphsD60Deity(34, "Ghora", false),
            BphsD60Deity(35, "Yama", false),
            BphsD60Deity(36, "Kantaka", false),
            BphsD60Deity(37, "Sudha", true),
            BphsD60Deity(38, "Amrita", true),
            BphsD60Deity(39, "Purnachandra", true),
            BphsD60Deity(40, "Vishadagdha", false),
            BphsD60Deity(41, "Kulanasha", false),
            BphsD60Deity(42, "Vamshakshaya", false),
            BphsD60Deity(43, "Utpata", false),
            BphsD60Deity(44, "Kaala", false),
            BphsD60Deity(45, "Saumya", true),
            BphsD60Deity(46, "Komala", true),
            BphsD60Deity(47, "Shitala", true),
            BphsD60Deity(48, "Karaladamshtra", false),
            BphsD60Deity(49, "Chandramukhi", true),
            BphsD60Deity(50, "Praveena", true),
            BphsD60Deity(51, "Kalapavaka", false),
            BphsD60Deity(52, "Dandayudha", false),
            BphsD60Deity(53, "Nirmala", true),
            BphsD60Deity(54, "Saumya", true),
            BphsD60Deity(55, "Krura", false),
            BphsD60Deity(56, "Atishitala", true),
            BphsD60Deity(57, "Amrita", true),
            BphsD60Deity(58, "Payodhi", true),
            BphsD60Deity(59, "Bhramana", false),
            BphsD60Deity(60, "Indurekha", true)
        )

        fun fromLongitude(siderealLon: Double): BphsD60Deity {
            val norm = normalize360(siderealLon)
            val rashi = Rashi.fromLongitude(norm)
            val degInSign = norm % 30.0
            val part0 = floor(degInSign / 0.5).toInt().coerceIn(0, 59) // 0..59
            val deityNumber = if (rashi.isOddSign) {
                part0 + 1         // Odd signs: forward 1..60
            } else {
                60 - part0        // Even signs: reverse 60..1
            }
            return ALL_DEITIES[deityNumber - 1]
        }
    }
}
