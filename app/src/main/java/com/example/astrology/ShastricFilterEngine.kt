package com.example.astrology

import com.example.ephemeris.EphemerisEngine.PlacidusChart
import com.example.ephemeris.EphemerisEngine.Planet
import com.example.ephemeris.EphemerisEngine.PlanetarySnapshot
import com.example.ephemeris.angularSeparation
import com.example.ephemeris.normalize360
import kotlin.math.abs
import kotlin.math.floor

/**
 * 2-Tier Shastric Filter + Dosha Nullification Shield (Parihara)
 * aligned with assets/muhurtha_rules_21.json.
 *
 * Tier 1 (Hard Blocks — Never Override):
 *  - Shoonya Masa (both Solar Rashi & Lunar Masa; Meena/Chaitra allowed for Upanayana)
 *  - Upanayana pre-noon (Purvahna, < 12:00 PM)
 *  - Strictly excluded Tithis: 1, 4, 6, 8, 12, 14, 15 (and Amavasya)
 *  - Strictly excluded Weekdays: Tuesday (2), Saturday (6); Sunday (0) conditional
 *  - Critical Mahadoshas: Guru/Shukra Asta, Eclipse (Grahanotpata), Surya Sankramana (±16 Ghatis),
 *    Vishkambha/Vyatipata/Parigha/Vaidhriti Yogas, Bhadra (Vishti), Durmuhurtha, Gandanta,
 *    Moon in 6/8/12, Ashtama Lagna (8th from Janma Lagna), Karthari (H2 & H12 malefics),
 *    Bhrigu Shatka (Venus in H6 for Vivaha), Kujashtama (Mars in H8 for Vivaha/Gruha Pravesha).
 *
 * Tier 2 (Soft Penalties — Cancellable by Shield):
 *  - Papashadvarga, Kunavamsa, Sagraha Chandra (non-Vivaha), Rashi Visha Ghatika,
 *    Ekargala, Sunday Vara (minor).
 *
 * Dosha Nullification Shield (when Tier 1 passes):
 *  - Unafflicted, non-combust Jupiter in 1, 4, 5, 9, or 10 (NOT 7th) -> Laksha Dosha Hara
 *  - Sun in 11th house from Muhurtha Lagna -> Surya in 11th
 *  - Bonus score for Venus or Mercury in 1, 4, 5, 9, or 10.
 */
object ShastricFilterEngine {

    val STRICTLY_EXCLUDED_TITHIS: Set<Int> = setOf(1, 4, 6, 8, 12, 14, 15)
    val STRICTLY_EXCLUDED_VARAS: Set<Int> = setOf(2, 6) // Tue, Sat
    val BLOCKED_YOGAS: Set<Int> = setOf(1, 17, 19, 27) // Vishkambha, Vyatipata, Parigha, Vaidhriti
    val SHIELD_GURU_HOUSES: Set<Int> = setOf(1, 4, 5, 9, 10) // Excludes 7th
    val BONUS_BENEFIC_HOUSES: Set<Int> = setOf(1, 4, 5, 9, 10)

    // Shoonya Solar Rashis (0-based): Mithuna(2), Kanya(5), Dhanu(8), Meena(11)
    private val SHOONYA_SOLAR_RASHIS = setOf(2, 5, 8, 11)
    // Shoonya Lunar Masas (canonical lowercase names)
    private val SHOONYA_LUNAR_MASAS = setOf("ashadha", "bhadrapada", "pausha", "pushya", "chaitra")

    // Classical Durmuhurtha daytime muhurtha indices (1..15) per weekday (0=Sun..6=Sat)
    private val DURMUHURTHA_SLOTS: Map<Int, Set<Int>> = mapOf(
        0 to setOf(14),
        1 to setOf(9, 12),
        2 to setOf(4),
        3 to setOf(8),
        4 to setOf(6, 12),
        5 to setOf(4, 9),
        6 to setOf(1, 2)
    )

    // Classical Visha Ghati start (in Ghatis of a 60-Ghati Nakshatra; span = 4 Ghatis)
    private val NAKSHATRA_VISHA_GHATI_START: IntArray = intArrayOf(
        50, 24, 30, 40, 14, 21, 30, 20, 32,
        30, 20, 18, 21, 20, 14, 14, 10, 14,
        56, 24, 20, 10, 10, 18, 16, 24, 30
    )

    private val EKARAGALA_YOGAS: Set<Int> = setOf(6, 9, 10, 13, 15) // Atiganda, Shula, Ganda, Vyaghata, Vajra

    private val GURU_AFFLICTION_MALEFICS: Set<Planet> = setOf(
        Planet.RAHU, Planet.KETU, Planet.SATURN, Planet.MARS
    )

    const val BADGE_GURU_SHIELD = "Protected: Guru in Kendra/Kona (Laksha Dosha Hara)"
    const val BADGE_SURYA_SHIELD = "Protected: Surya in 11th"

    data class ShastricEvaluation(
        val tier1Passed: Boolean,
        val tier1Blocks: List<String>,
        val rawTier2Penalties: List<String>,
        val activePenalties: List<String>,
        val clearedPenalties: List<String>,
        val shields: List<String>,
        val bonusBadges: List<String>,
        val bonusScore: Int
    ) {
        val isShielded: Boolean get() = shields.isNotEmpty() && clearedPenalties.isNotEmpty()
    }

    /** Check whether a date/snapshot falls in Shoonya Masa (both Solar Rashi & Lunar Masa). */
    fun checkShoonyaMasa(
        profile: MuhurthaProfile,
        siderealSunLon: Double,
        masaEn: String
    ): String? {
        val sunSignIdx = floor(normalize360(siderealSunLon) / 30.0).toInt().coerceIn(0, 11)
        val allowUpanayanaException = profile.id == MuhurthaProfileId.UPANAYANA
        val masaNorm = masaEn.trim().lowercase()

        if (sunSignIdx in SHOONYA_SOLAR_RASHIS) {
            val isMeena = (sunSignIdx == 11)
            if (!(allowUpanayanaException && isMeena)) {
                val rashiName = Rashi.entries[sunSignIdx].sanskritName
                return "Shoonya Masa (Solar $rashiName)"
            }
        }
        if (masaNorm in SHOONYA_LUNAR_MASAS) {
            val isChaitra = (masaNorm == "chaitra")
            if (!(allowUpanayanaException && isChaitra)) {
                return "Shoonya Masa (Lunar $masaEn)"
            }
        }
        return null
    }

    fun checkSunMoonCombustion(
        snap: PlanetarySnapshot,
        isVenusRetrograde: Boolean = false
    ): List<String> {
        val sun = snap.siderealLongitudes.getValue(Planet.SUN)
        val guru = snap.siderealLongitudes.getValue(Planet.JUPITER)
        val shukra = snap.siderealLongitudes.getValue(Planet.VENUS)
        val blocks = mutableListOf<String>()
        if (angularSeparation(guru, sun) < MuhurthaSuiteEngine.GURU_COMBUSTION_MIN_DEG) {
            blocks += "Guru Asta"
        }
        val shukraLimit = if (isVenusRetrograde) 8.0 else MuhurthaSuiteEngine.SHUKRA_COMBUSTION_MIN_DEG
        if (angularSeparation(shukra, sun) < shukraLimit) {
            blocks += "Shukra Asta"
        }
        return blocks
    }

    /** True when Sun/Moon are near syzygy AND within 18° of Rahu/Ketu axis. */
    fun isEclipseProximity(snap: PlanetarySnapshot): Boolean {
        val sun = snap.siderealLongitudes.getValue(Planet.SUN)
        val moon = snap.siderealLongitudes.getValue(Planet.MOON)
        val rahu = snap.siderealLongitudes.getValue(Planet.RAHU)
        val ketu = snap.siderealLongitudes.getValue(Planet.KETU)
        val elongation = angularSeparation(sun, moon)
        val nearNewMoon = elongation <= 15.0
        val nearFullMoon = elongation >= 165.0
        if (!nearNewMoon && !nearFullMoon) return false
        val nodeDist = minOf(
            angularSeparation(sun, rahu),
            angularSeparation(sun, ketu),
            angularSeparation(moon, rahu),
            angularSeparation(moon, ketu)
        )
        return nodeDist <= 18.0
    }

    /** Surya Sankramana ±16 Ghatis (±6.4 hours ≈ ±0.27° of solar sign boundary). */
    fun isSuryaSankramana(siderealSunLon: Double): Boolean {
        val degInSign = normalize360(siderealSunLon) % 30.0
        return degInSign <= 0.27 || degInSign >= 29.73
    }

    /** Water–Fire sign junction Gandanta (last or first 3°20' of Pisces/Aries, Cancer/Leo, Scorpio/Sag). */
    fun isGandanta(siderealLon: Double): Boolean {
        val lon = normalize360(siderealLon)
        val span = 30.0 / 9.0 // 3°20' = 3.3333°
        val junctions = doubleArrayOf(0.0, 120.0, 240.0)
        return junctions.any { j ->
            val d = abs(((lon - j + 180.0) % 360.0 + 360.0) % 360.0 - 180.0)
            d < span
        }
    }

    fun isDurmuhurtha(
        dayOfWeek: Int,
        localHour: Double,
        sunriseLocal: Double,
        sunsetLocal: Double
    ): Boolean {
        if (localHour < sunriseLocal || localHour >= sunsetLocal) return false
        val slots = DURMUHURTHA_SLOTS[dayOfWeek] ?: return false
        val dayLen = (sunsetLocal - sunriseLocal).coerceAtLeast(8.0)
        val slotDur = dayLen / 15.0
        val slotIdx = floor((localHour - sunriseLocal) / slotDur).toInt() + 1
        return slotIdx in slots
    }

    /** Day-level Tier 1 hard-block check (reused in Step 2 date scanning). */
    fun evaluateDayTier1Blocks(
        profile: MuhurthaProfile,
        dayOfWeek: Int,
        siderealSunLon: Double,
        masaEn: String,
        snap: PlanetarySnapshot,
        tithi: TithiInfo,
        yogaNumber: Int,
        isVishtiBhadra: Boolean,
        isVenusRetrograde: Boolean = false
    ): List<String> {
        val blocks = mutableListOf<String>()
        if (dayOfWeek in STRICTLY_EXCLUDED_VARAS) blocks += "Excluded Vara"
        checkShoonyaMasa(profile, siderealSunLon, masaEn)?.let { blocks += it }
        if (tithi.pakshaNumber in STRICTLY_EXCLUDED_TITHIS || tithi.absoluteNumber == 30) {
            blocks += "Excluded Tithi (${tithi.name})"
        }
        blocks += checkSunMoonCombustion(snap, isVenusRetrograde)
        if (isEclipseProximity(snap)) blocks += "Grahanotpata (Eclipse)"
        if (isSuryaSankramana(siderealSunLon)) blocks += "Surya Sankramana (±16 Ghatis)"
        if (yogaNumber in BLOCKED_YOGAS) blocks += "Blocked Yoga (#$yogaNumber)"
        if (isVishtiBhadra) blocks += "Bhadra (Vishti Karana)"
        return blocks
    }

    /** Full minute-level 2-Tier Shastric Evaluation + Dosha Nullification Shield + Benefic Bonus. */
    fun evaluateWindow(
        profile: MuhurthaProfile,
        dayOfWeek: Int,
        minuteOfDay: Int,
        sunriseLocal: Double,
        sunsetLocal: Double,
        snap: PlanetarySnapshot,
        chart: PlacidusChart,
        tithi: TithiInfo,
        nakshatra: Nakshatra,
        fullPanchanga: FullPanchangaContext,
        participantJanmaLagnas: List<Pair<String, Rashi>>,
        isVenusRetrograde: Boolean = false
    ): ShastricEvaluation {
        val localHour = minuteOfDay / 60.0
        val sunSid = snap.siderealLongitudes.getValue(Planet.SUN)
        val moonSid = snap.siderealLongitudes.getValue(Planet.MOON)
        val lagnaLon = chart.ascendantSidereal
        val lagnaRashi = Rashi.fromLongitude(lagnaLon)

        // --- TIER 1: HARD BLOCKS (Never Override) ---
        val tier1 = mutableListOf<String>()
        if (dayOfWeek in STRICTLY_EXCLUDED_VARAS) tier1 += "Excluded Vara"
        if (profile.preNoonOnly && minuteOfDay >= 720) tier1 += "Upanayana After Noon"
        checkShoonyaMasa(profile, sunSid, fullPanchanga.masaEn)?.let { tier1 += it }
        if (tithi.pakshaNumber in STRICTLY_EXCLUDED_TITHIS || tithi.absoluteNumber == 30) {
            tier1 += "Excluded Tithi (${tithi.name})"
        }
        tier1 += checkSunMoonCombustion(snap, isVenusRetrograde)
        if (isEclipseProximity(snap)) tier1 += "Grahanotpata (Eclipse)"
        if (isSuryaSankramana(sunSid)) tier1 += "Surya Sankramana (±16 Ghatis)"
        if (fullPanchanga.yoga.number in BLOCKED_YOGAS) {
            tier1 += "${fullPanchanga.yoga.en} Yoga"
        }
        if (fullPanchanga.karana.isVishtiBhadra) tier1 += "Bhadra (Vishti Karana)"
        if (isDurmuhurtha(dayOfWeek, localHour, sunriseLocal, sunsetLocal)) tier1 += "Durmuhurtha"
        if (isGandanta(moonSid) || isGandanta(lagnaLon)) tier1 += "Gandanta"

        val moonHouse = chart.planetHouses[Planet.MOON] ?: wholeSignHouse(lagnaRashi, Rashi.fromLongitude(moonSid))
        if (moonHouse in setOf(6, 8, 12)) tier1 += "Moon in H$moonHouse"

        participantJanmaLagnas.forEach { (label, janmaLagna) ->
            val eighthFromLagna = Rashi.entries[(janmaLagna.number - 1 + 7) % 12]
            if (lagnaRashi == eighthFromLagna) {
                tier1 += "Ashtama Lagna ($label)"
            }
        }

        val h2Planets = chart.planetHouses.filterValues { it == 2 }.keys
        val h12Planets = chart.planetHouses.filterValues { it == 12 }.keys
        if (h2Planets.any { it.isNaturalMalefic } && h12Planets.any { it.isNaturalMalefic }) {
            tier1 += "Karthari Dosha (H2 & H12)"
        }

        val venusHouse = chart.planetHouses[Planet.VENUS] ?: 0
        if (profile.id == MuhurthaProfileId.VIVAHA && venusHouse == 6) {
            tier1 += "Bhrigu Shatka (Venus in 6th)"
        }

        val marsHouse = chart.planetHouses[Planet.MARS] ?: 0
        if (profile.id in setOf(MuhurthaProfileId.VIVAHA, MuhurthaProfileId.GRUHA_PRAVESHA) && marsHouse == 8) {
            tier1 += "Kujashtama (Mars in 8th)"
        }

        // --- TIER 2: SOFT PENALTIES (Cancellable by Shield) ---
        val tier2 = mutableListOf<String>()
        if (isPapashadvarga(lagnaLon)) tier2 += "Papashadvarga"
        if (isKunavamsa(lagnaLon)) tier2 += "Kunavamsa"
        if (profile.id != MuhurthaProfileId.VIVAHA) {
            val moonRashi = Rashi.fromLongitude(moonSid)
            val moonCoOccupants = Planet.entries.filter { p ->
                p != Planet.MOON && (chart.planetHouses[p] == moonHouse || Rashi.fromLongitude(snap.siderealLongitudes.getValue(p)) == moonRashi)
            }
            if (moonCoOccupants.isNotEmpty()) tier2 += "Sagraha Chandra"
        }
        if (isVishaGhatika(moonSid)) tier2 += "Rashi Visha Ghatika"
        if (isEkargala(sunSid, moonSid, fullPanchanga.yoga.number)) tier2 += "Ekargala"
        if (dayOfWeek == 0) tier2 += "Sunday Vara (minor)"

        // --- DOSHA NULLIFICATION SHIELD (Parihara) ---
        val shields = mutableListOf<String>()
        val guruHouse = chart.planetHouses[Planet.JUPITER] ?: 0
        val guruSep = angularSeparation(snap.siderealLongitudes.getValue(Planet.JUPITER), sunSid)
        val guruCoPlanets = chart.planetHouses.filterValues { it == guruHouse }.keys
        val guruUnafflicted = guruSep >= MuhurthaSuiteEngine.GURU_COMBUSTION_MIN_DEG &&
            guruCoPlanets.none { it in GURU_AFFLICTION_MALEFICS }

        if (tier1.isEmpty() && guruHouse in SHIELD_GURU_HOUSES && guruUnafflicted) {
            shields += BADGE_GURU_SHIELD
        }
        val sunHouse = chart.planetHouses[Planet.SUN] ?: 0
        if (tier1.isEmpty() && sunHouse == 11) {
            shields += BADGE_SURYA_SHIELD
        }

        val activePenalties: List<String>
        val clearedPenalties: List<String>
        if (shields.isNotEmpty()) {
            activePenalties = emptyList()
            clearedPenalties = tier2
        } else {
            activePenalties = tier2
            clearedPenalties = emptyList()
        }

        // --- BENEFIC SCORE BONUS (Venus or Mercury in 1, 4, 5, 9, 10) ---
        val bonusBadges = mutableListOf<String>()
        var bonusScore = 0
        if (venusHouse in BONUS_BENEFIC_HOUSES) {
            bonusScore += 2
            bonusBadges += "Shukra H$venusHouse (+2)"
        }
        val mercuryHouse = chart.planetHouses[Planet.MERCURY] ?: 0
        if (mercuryHouse in BONUS_BENEFIC_HOUSES) {
            bonusScore += 2
            bonusBadges += "Budha H$mercuryHouse (+2)"
        }

        return ShastricEvaluation(
            tier1Passed = tier1.isEmpty(),
            tier1Blocks = tier1,
            rawTier2Penalties = tier2,
            activePenalties = activePenalties,
            clearedPenalties = clearedPenalties,
            shields = shields,
            bonusBadges = bonusBadges,
            bonusScore = bonusScore
        )
    }

    /** Majority (>=4 of 6) of Lagna's Shadvargas (D1, D2, D3, D9, D12, D30) ruled by natural malefics. */
    fun isPapashadvarga(lagnaLon: Double): Boolean {
        val norm = normalize360(lagnaLon)
        val rashiIdx = floor(norm / 30.0).toInt().coerceIn(0, 11)
        val deg = norm % 30.0
        val isOdd = (rashiIdx % 2 == 0) // 0=Mesha (odd)

        val d1Lord = Rashi.entries[rashiIdx].lord
        val d2Lord = if (isOdd) {
            if (deg < 15.0) Planet.SUN else Planet.MOON
        } else {
            if (deg < 15.0) Planet.MOON else Planet.SUN
        }
        val d3Offset = when {
            deg < 10.0 -> 0
            deg < 20.0 -> 4
            else -> 8
        }
        val d3Lord = Rashi.entries[(rashiIdx + d3Offset) % 12].lord
        val d9Lord = NavamshaInfo.fromLongitude(norm).navamshaLord
        val d12Offset = floor(deg / 2.5).toInt().coerceIn(0, 11)
        val d12Lord = Rashi.entries[(rashiIdx + d12Offset) % 12].lord
        val d30Lord = trimshamshaLord(deg, isOdd)

        val maleficCount = listOf(d1Lord, d2Lord, d3Lord, d9Lord, d12Lord, d30Lord).count { it.isNaturalMalefic }
        return maleficCount >= 4
    }

    private fun trimshamshaLord(degInSign: Double, isOdd: Boolean): Planet =
        if (isOdd) {
            when {
                degInSign < 5.0 -> Planet.MARS
                degInSign < 10.0 -> Planet.SATURN
                degInSign < 18.0 -> Planet.JUPITER
                degInSign < 25.0 -> Planet.MERCURY
                else -> Planet.VENUS
            }
        } else {
            when {
                degInSign < 5.0 -> Planet.VENUS
                degInSign < 12.0 -> Planet.MERCURY
                degInSign < 20.0 -> Planet.JUPITER
                degInSign < 25.0 -> Planet.SATURN
                else -> Planet.MARS
            }
        }

    /** Lagna's Navamsha falling in 6, 8, or 12 from Lagna Rashi. */
    fun isKunavamsa(lagnaLon: Double): Boolean {
        val nav = NavamshaInfo.fromLongitude(lagnaLon)
        val houseFromRashi = ((nav.navamshaRashi.number - nav.rashi.number + 12) % 12) + 1
        return houseFromRashi in setOf(6, 8, 12)
    }

    /** Classical Visha Ghati window (4 Ghatis span inside the 60-Ghati Nakshatra). */
    fun isVishaGhatika(moonSidLon: Double): Boolean {
        val norm = normalize360(moonSidLon)
        val span = 360.0 / 27.0
        val idx = floor(norm / span).toInt().coerceIn(0, 26)
        val elapsedGhatis = ((norm % span) / span) * 60.0
        val start = NAKSHATRA_VISHA_GHATI_START[idx].toDouble()
        return elapsedGhatis >= start && elapsedGhatis <= start + 4.0
    }

    /** Ekargala yoga check (classical malefic yoga paired with odd solar-lunar nakshatra span). */
    fun isEkargala(sunSidLon: Double, moonSidLon: Double, yogaNumber: Int): Boolean {
        if (yogaNumber !in EKARAGALA_YOGAS) return false
        val sunNak = floor(normalize360(sunSidLon) / (360.0 / 27.0)).toInt()
        val moonNak = floor(normalize360(moonSidLon) / (360.0 / 27.0)).toInt()
        val dist = ((moonNak - sunNak + 27) % 27) + 1
        return dist % 2 == 1
    }

    private fun wholeSignHouse(lagnaRashi: Rashi, targetRashi: Rashi): Int =
        ((targetRashi.number - lagnaRashi.number + 12) % 12) + 1
}
