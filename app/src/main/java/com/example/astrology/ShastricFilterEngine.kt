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
 * All Rashi / Lagna comparisons are normalized to numeric indices:
 *   0 = Aries/Mesha .. 11 = Pisces/Meena
 * so English/Sanskrit string mismatches (e.g. "Taurus" vs "Vrishabha") never silently reject valid Lagnas.
 *
 * Tier 1 (Core Hard Blocks — Never Override):
 *  - Shoonya Masa (Solar 2/5/8/11 & Lunar Ashadha/Bhadrapada/Pausha/Chaitra; Meena/Chaitra allowed for Upanayana)
 *  - Excluded Tithis: 1, 4, 6, 8, 12, 14, 15 (and Amavasya)
 *  - Excluded Weekdays: Tuesday (2), Saturday (6)
 *  - Guru Asta (<11°) / Shukra Asta (<10° direct, <8° retro)
 *  - Eclipses (Grahanotpata)
 *  - Vyatipata (17) / Vaidhriti (27) Yogas
 *  - Bhadra (Vishti Karana)
 *  - Moon in 6/8/12 from Lagna
 *  - Ashtama Lagna (8th from Janma Lagna, numeric index)
 *  - Bhrigu Shatka (Venus in 6th — Vivaha only)
 *  - Kujashtama (Mars in 8th — Vivaha / Gruha Pravesha only)
 *  - Lagna not in event's allowed list (numeric index 0..11)
 *  - Upanayana after noon (>= 12:00 PM)
 *
 * Slice-Trimmed (do NOT reject entire Lagna window — trim only the overlapping slice):
 *  - Gandanta (water–fire junction)
 *  - Durmuhurtha
 *
 * Tier 2 (Soft Penalties — Never Hard Block; clearable by Shield):
 *  - Karthari Dosha (H2 & H12 malefics)
 *  - Papashadvarga, Kunavamsa, Sagraha Chandra, Rashi Visha Ghatika, Ekargala
 *  - Minor Sthana Shuddhi notes, Sunday Vara (minor), Vishkambha/Parigha Yoga, Surya Sankramana
 *
 * Dosha Nullification Shield (when Tier 1 passes):
 *  - Unafflicted, non-combust Jupiter in 1, 4, 5, 9, or 10 (NOT 7th) -> Laksha Dosha Hara
 *  - Sun in 11th house from Muhurtha Lagna -> Surya in 11th
 */
object ShastricFilterEngine {

    val STRICTLY_EXCLUDED_TITHIS: Set<Int> = setOf(1, 4, 6, 8, 12, 14, 15)
    val STRICTLY_EXCLUDED_VARAS: Set<Int> = setOf(2, 6) // Tue, Sat
    val BLOCKED_YOGAS: Set<Int> = setOf(17, 27) // Vyatipata, Vaidhriti (Core Tier 1)
    val SOFT_PENALTY_YOGAS: Set<Int> = setOf(1, 19) // Vishkambha, Parigha (Tier 2 minor)
    val SHIELD_GURU_HOUSES: Set<Int> = setOf(1, 4, 5, 9, 10) // Excludes 7th
    val BONUS_BENEFIC_HOUSES: Set<Int> = setOf(1, 4, 5, 9, 10)

    // Shoonya Solar Rashis (0-based): Mithuna(2), Kanya(5), Dhanu(8), Meena(11)
    val SHOONYA_SOLAR_RASHIS: Set<Int> = setOf(2, 5, 8, 11)
    // Shoonya Lunar Masas (canonical lowercase names)
    private val SHOONYA_LUNAR_MASAS = setOf("ashadha", "bhadrapada", "pausha", "pushya", "chaitra")

    // Normalized 0..11 allowed Lagna indices per core Muhurtha profile (mirrors muhurtha_rules_21.json)
    val ALLOWED_LAGNA_INDICES_BY_PROFILE: Map<MuhurthaProfileId, Set<Int>> = mapOf(
        MuhurthaProfileId.VIVAHA to setOf(1, 2, 3, 5, 6, 8, 11),           // Tau, Gem, Can, Vir, Lib, Sag, Pis
        MuhurthaProfileId.NAMAKARANA to setOf(1, 4, 7, 10),                // Tau, Leo, Sco, Aqu
        MuhurthaProfileId.GRUHA_PRAVESHA to setOf(1, 4, 10),               // Tau, Leo, Aqu
        MuhurthaProfileId.ANNA_PRASHANA to setOf(1, 2, 3, 8, 11),          // Tau, Gem, Can, Sag, Pis
        MuhurthaProfileId.UPANAYANA to setOf(0, 1, 2, 3, 4, 10, 11),       // Ari, Tau, Gem, Can, Leo, Aqu, Pis
        MuhurthaProfileId.GRUHARAMBHA to setOf(0, 1, 3, 4, 6, 10),         // Tau, Leo, Aqu, Ari, Can, Lib
        MuhurthaProfileId.SHOP_OPENING to setOf(1, 2, 4, 5, 6, 8, 10, 11), // Sthira + benefic commercial signs
        MuhurthaProfileId.BUSINESS_OPENING to setOf(1, 2, 4, 5, 8, 10, 11), // Fixed (Tau, Leo, Aqu) & Dual (Gem, Vir, Sag, Pis)
        MuhurthaProfileId.NEW_JOB to setOf(0, 1, 2, 3, 4, 5, 6, 8, 9, 10, 11),
        MuhurthaProfileId.SEEMANTA to setOf(0, 8, 11)                      // Ari, Sag, Pis
    )

    private val RASHI_NAME_TO_INDEX: Map<String, Int> = mapOf(
        "0" to 0, "aries" to 0, "mesha" to 0, "ari" to 0, "mesh" to 0,
        "1" to 1, "taurus" to 1, "vrishabha" to 1, "vrishaba" to 1, "vrsabha" to 1, "tau" to 1,
        "2" to 2, "gemini" to 2, "mithuna" to 2, "mithun" to 2, "gem" to 2,
        "3" to 3, "cancer" to 3, "karka" to 3, "karkataka" to 3, "kark" to 3, "can" to 3,
        "4" to 4, "leo" to 4, "simha" to 4, "singha" to 4, "sinha" to 4,
        "5" to 5, "virgo" to 5, "kanya" to 5, "vir" to 5,
        "6" to 6, "libra" to 6, "tula" to 6, "thula" to 6, "lib" to 6,
        "7" to 7, "scorpio" to 7, "vrishchika" to 7, "vrischika" to 7, "vruschika" to 7, "sco" to 7,
        "8" to 8, "sagittarius" to 8, "dhanu" to 8, "dhanus" to 8, "dhanur" to 8, "sag" to 8,
        "9" to 9, "capricorn" to 9, "makara" to 9, "makar" to 9, "cap" to 9,
        "10" to 10, "aquarius" to 10, "kumbha" to 10, "kumbh" to 10, "aqu" to 10,
        "11" to 11, "pisces" to 11, "meena" to 11, "mina" to 11, "meen" to 11, "pis" to 11
    )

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
        val bonusScore: Int,
        val hasGandantaSlice: Boolean = false,
        val hasDurmuhurthaSlice: Boolean = false,
        val blockCodes: List<String> = emptyList()
    ) {
        val isShielded: Boolean get() = shields.isNotEmpty() && clearedPenalties.isNotEmpty()
        val isSliceTrimmed: Boolean get() = hasGandantaSlice || hasDurmuhurthaSlice
    }

    /** Maps any English/Sanskrit Rashi string or 0-based numeric token to 0..11 (or null). */
    fun normalizeRashiIndex(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val key = raw.trim().lowercase().replace(Regex("[^a-z0-9]"), "")
        RASHI_NAME_TO_INDEX[key]?.let { return it }
        if (key.length >= 3) {
            val prefix = key.substring(0, 3)
            RASHI_NAME_TO_INDEX[prefix]?.let { return it }
        }
        return null
    }

    /** Returns 0-based Rashi index (0=Aries/Mesha .. 11=Pisces/Meena) from sidereal longitude. */
    fun rashiIndexFromLongitude(siderealLon: Double): Int =
        floor(normalize360(siderealLon) / 30.0).toInt().coerceIn(0, 11)

    /** Returns 0-based Rashi index (0..11) from a Rashi enum. */
    fun rashiIndex(rashi: Rashi): Int = (rashi.number - 1).coerceIn(0, 11)

    /** Normalized 0..11 allowed Lagna indices for a given Muhurtha profile. */
    fun allowedLagnaIndicesFor(
        profile: MuhurthaProfile,
        rulesConfig: MuhurthaRulesConfig? = null
    ): Set<Int> {
        val fromJson = rulesConfig?.eventForProfile(profile.id)?.allowedLagnaIndices.orEmpty()
        if (fromJson.isNotEmpty()) return fromJson
        return ALLOWED_LAGNA_INDICES_BY_PROFILE[profile.id] ?: (0..11).toSet()
    }

    /** Check whether a date/snapshot falls in Shoonya Masa (numeric Solar Rashi 0..11 & Lunar Masa). */
    fun checkShoonyaMasa(
        profile: MuhurthaProfile,
        siderealSunLon: Double,
        masaEn: String
    ): String? {
        val sunSignIdx = rashiIndexFromLongitude(siderealSunLon)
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

    /** Day-level Tier 1 core hard-block check (reused in Step 2 date scanning). */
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
        if (yogaNumber in BLOCKED_YOGAS) blocks += "Blocked Yoga (#$yogaNumber)"
        if (isVishtiBhadra) blocks += "Bhadra (Vishti Karana)"
        return blocks
    }

    /**
     * Full slice-level 2-Tier Shastric Evaluation + Dosha Nullification Shield + Benefic Bonus.
     *
     * Note: Gandanta and Durmuhurtha are returned as slice-trimming flags (`hasGandantaSlice`,
     * `hasDurmuhurthaSlice`) rather than full-Lagna Tier 1 blocks, so the scanner trims only
     * the overlapping slice instead of rejecting the entire Lagna.
     */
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
        isVenusRetrograde: Boolean = false,
        rulesConfig: MuhurthaRulesConfig? = null,
        enforceAllowedLagna: Boolean = true
    ): ShastricEvaluation {
        val localHour = minuteOfDay / 60.0
        val sunSid = snap.siderealLongitudes.getValue(Planet.SUN)
        val moonSid = snap.siderealLongitudes.getValue(Planet.MOON)
        val lagnaLon = chart.ascendantSidereal
        val lagnaIdx = rashiIndexFromLongitude(lagnaLon)
        val moonIdx = rashiIndexFromLongitude(moonSid)
        val allowedLagnas = allowedLagnaIndicesFor(profile, rulesConfig)

        // --- TIER 1: CORE HARD BLOCKS ONLY (Never Override) ---
        val tier1 = mutableListOf<String>()
        val blockCodes = mutableListOf<String>()
        fun addBlock(code: String, label: String) {
            blockCodes += code
            tier1 += label
        }

        if (dayOfWeek in STRICTLY_EXCLUDED_VARAS) addBlock("vara", "Excluded Vara")
        if (profile.preNoonOnly && minuteOfDay >= 720) addBlock("pre_noon", "Upanayana After Noon")
        checkShoonyaMasa(profile, sunSid, fullPanchanga.masaEn)?.let { addBlock("shoonya", it) }
        if (tithi.pakshaNumber in STRICTLY_EXCLUDED_TITHIS || tithi.absoluteNumber == 30) {
            addBlock("tithi", "Excluded Tithi (${tithi.name})")
        }
        val combustBlocks = checkSunMoonCombustion(snap, isVenusRetrograde)
        combustBlocks.forEach { addBlock("combustion", it) }
        if (isEclipseProximity(snap)) addBlock("eclipse", "Grahanotpata (Eclipse)")
        if (fullPanchanga.yoga.number in BLOCKED_YOGAS) {
            addBlock("yoga", "${fullPanchanga.yoga.en} Yoga")
        }
        if (fullPanchanga.karana.isVishtiBhadra) addBlock("bhadra", "Bhadra (Vishti Karana)")
        if (enforceAllowedLagna && lagnaIdx !in allowedLagnas) {
            addBlock("lagna_not_allowed", "Lagna not allowed (${Rashi.entries[lagnaIdx].sanskritName})")
        }

        val moonHouse = ((moonIdx - lagnaIdx + 12) % 12) + 1
        if (moonHouse in setOf(6, 8, 12)) addBlock("moon_6_8_12", "Moon in H$moonHouse")

        participantJanmaLagnas.forEach { (label, janmaLagna) ->
            val janmaIdx = rashiIndex(janmaLagna)
            val eighthIdx = (janmaIdx + 7) % 12
            if (lagnaIdx == eighthIdx) {
                addBlock("ashtama_lagna", "Ashtama Lagna ($label)")
            }
        }

        val venusHouse = chart.planetHouses[Planet.VENUS] ?: (((rashiIndexFromLongitude(snap.siderealLongitudes.getValue(Planet.VENUS)) - lagnaIdx + 12) % 12) + 1)
        if (profile.id == MuhurthaProfileId.VIVAHA && venusHouse == 6) {
            addBlock("bhrigu_shatka", "Bhrigu Shatka (Venus in 6th)")
        }

        val marsHouse = chart.planetHouses[Planet.MARS] ?: (((rashiIndexFromLongitude(snap.siderealLongitudes.getValue(Planet.MARS)) - lagnaIdx + 12) % 12) + 1)
        if (profile.id in setOf(MuhurthaProfileId.VIVAHA, MuhurthaProfileId.GRUHA_PRAVESHA) && marsHouse == 8) {
            addBlock("kujashtama", "Kujashtama (Mars in 8th)")
        }

        // --- SLICE-TRIMMING FLAGS (Trim only overlapping slice, NOT entire Lagna) ---
        val hasDurmuhurtha = isDurmuhurtha(dayOfWeek, localHour, sunriseLocal, sunsetLocal)
        val hasGandanta = isGandanta(moonSid) || isGandanta(lagnaLon)

        // --- TIER 2: SOFT PENALTIES (Never Hard Block; Cancellable by Shield) ---
        val tier2 = mutableListOf<String>()
        val h2Planets = chart.planetHouses.filterValues { it == 2 }.keys
        val h12Planets = chart.planetHouses.filterValues { it == 12 }.keys
        if (h2Planets.any { it.isNaturalMalefic } && h12Planets.any { it.isNaturalMalefic }) {
            tier2 += "Karthari Dosha (H2 & H12)"
        }
        if (isPapashadvarga(lagnaLon)) tier2 += "Papashadvarga"
        if (isKunavamsa(lagnaLon)) tier2 += "Kunavamsa"
        if (profile.id != MuhurthaProfileId.VIVAHA) {
            val moonCoOccupants = Planet.entries.filter { p ->
                p != Planet.MOON && (chart.planetHouses[p] == moonHouse || rashiIndexFromLongitude(snap.siderealLongitudes.getValue(p)) == moonIdx)
            }
            if (moonCoOccupants.isNotEmpty()) tier2 += "Sagraha Chandra"
        }
        if (isVishaGhatika(moonSid)) tier2 += "Rashi Visha Ghatika"
        if (isEkargala(sunSid, moonSid, fullPanchanga.yoga.number)) tier2 += "Ekargala"
        if (fullPanchanga.yoga.number in SOFT_PENALTY_YOGAS) {
            tier2 += "${fullPanchanga.yoga.en} Yoga (minor)"
        }
        if (isSuryaSankramana(sunSid)) tier2 += "Surya Sankramana (minor)"
        if (dayOfWeek == 0) tier2 += "Sunday Vara (minor)"
        // Minor Sthana Shuddhi notes for non-core pure houses
        profile.pureMaleficFreeHouses.forEach { h ->
            if (chart.planetHouses.filterValues { it == h }.keys.any { it.isNaturalMalefic }) {
                tier2 += "Sthana Shuddhi H$h (minor)"
            }
        }

        // --- DOSHA NULLIFICATION SHIELD (Parihara) ---
        val shields = mutableListOf<String>()
        val guruHouse = chart.planetHouses[Planet.JUPITER] ?: (((rashiIndexFromLongitude(snap.siderealLongitudes.getValue(Planet.JUPITER)) - lagnaIdx + 12) % 12) + 1)
        val guruSep = angularSeparation(snap.siderealLongitudes.getValue(Planet.JUPITER), sunSid)
        val guruCoPlanets = chart.planetHouses.filterValues { it == guruHouse }.keys
        val guruUnafflicted = guruSep >= MuhurthaSuiteEngine.GURU_COMBUSTION_MIN_DEG &&
            guruCoPlanets.none { it in GURU_AFFLICTION_MALEFICS }

        if (tier1.isEmpty() && guruHouse in SHIELD_GURU_HOUSES && guruUnafflicted) {
            shields += BADGE_GURU_SHIELD
        }
        val sunHouse = chart.planetHouses[Planet.SUN] ?: (((rashiIndexFromLongitude(sunSid) - lagnaIdx + 12) % 12) + 1)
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

        // --- BENEFIC SCORE BONUS ---
        val bonusBadges = mutableListOf<String>()
        var bonusScore = 0
        val mercuryHouse = chart.planetHouses[Planet.MERCURY] ?: (((rashiIndexFromLongitude(snap.siderealLongitudes.getValue(Planet.MERCURY)) - lagnaIdx + 12) % 12) + 1)
        if (profile.id == MuhurthaProfileId.BUSINESS_OPENING) {
            val businessBoostHouses = setOf(1, 4, 5, 7, 9, 10, 11) // Kendra, Trikona, 11th
            if (mercuryHouse in businessBoostHouses) {
                bonusScore += 2
                bonusBadges += "Budha H$mercuryHouse (+2)"
            }
            if (guruHouse in businessBoostHouses && guruUnafflicted) {
                bonusScore += 2
                bonusBadges += "Guru H$guruHouse (+2)"
            }
            if (venusHouse in BONUS_BENEFIC_HOUSES) {
                bonusScore += 1
                bonusBadges += "Shukra H$venusHouse (+1)"
            }
        } else {
            if (venusHouse in BONUS_BENEFIC_HOUSES) {
                bonusScore += 2
                bonusBadges += "Shukra H$venusHouse (+2)"
            }
            if (mercuryHouse in BONUS_BENEFIC_HOUSES) {
                bonusScore += 2
                bonusBadges += "Budha H$mercuryHouse (+2)"
            }
        }

        return ShastricEvaluation(
            tier1Passed = tier1.isEmpty(),
            tier1Blocks = tier1,
            rawTier2Penalties = tier2,
            activePenalties = activePenalties,
            clearedPenalties = clearedPenalties,
            shields = shields,
            bonusBadges = bonusBadges,
            bonusScore = bonusScore,
            hasGandantaSlice = hasGandanta,
            hasDurmuhurthaSlice = hasDurmuhurtha,
            blockCodes = blockCodes.distinct()
        )
    }

    /** Majority (>=4 of 6) of Lagna's Shadvargas (D1, D2, D3, D9, D12, D30) ruled by natural malefics. */
    fun isPapashadvarga(lagnaLon: Double): Boolean {
        val norm = normalize360(lagnaLon)
        val rashiIdx = rashiIndexFromLongitude(norm)
        val deg = norm % 30.0
        val isOdd = (rashiIdx % 2 == 0)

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
        val houseFromRashi = ((rashiIndex(nav.navamshaRashi) - rashiIndex(nav.rashi) + 12) % 12) + 1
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
}
