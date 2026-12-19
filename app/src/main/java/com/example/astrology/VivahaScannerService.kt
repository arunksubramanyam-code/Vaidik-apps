package com.example.astrology

import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.EphemerisEngine
import com.example.ephemeris.EphemerisEngine.Planet
import com.example.ephemeris.GeoLocation
import com.example.ephemeris.angularSeparation
import com.example.ephemeris.formatDegMin
import com.example.ephemeris.formatHoursToHHMM
import com.example.ephemeris.formatTimeMinutes
import com.example.ephemeris.normalize360

/**
 * Core domain service implementing the 3-step Vivaha Muhurtha workflow:
 *  Step 1: Date Range Panchanga & Combustion Scanner
 *  Step 2: Groom & Bride Tarabala (1-9) & Chandrabala (1-12) Evaluator
 *  Step 3: Minute-by-Minute Placidus + Pushkara D9 + KP 7th CSL + BPHS D60 Scanner
 */
object VivahaScannerService {

    const val GURU_COMBUSTION_MIN_DEG = 11.0
    const val SHUKRA_COMBUSTION_MIN_DEG = 10.0

    // --- Step 1 Models ---

    data class AuspiciousDateResult(
        val date: CivilDate,
        val sunriseLocalText: String,
        val representativeTimeText: String,
        val tithi: TithiInfo,
        val nakshatra: Nakshatra,
        val nakshatraPada: Int,
        val moonRashi: Rashi,
        val guruSunSeparationDeg: Double,
        val shukraSunSeparationDeg: Double,
        val isSundayOptional: Boolean,
        val activeAtSunrise: Boolean
    )

    data class DateScanSummary(
        val totalDaysScanned: Int,
        val excludedByVara: Int,
        val excludedByCombustion: Int,
        val excludedByTithiOrNakshatra: Int,
        val passingDates: List<AuspiciousDateResult>
    )

    // --- Step 2 Models ---

    enum class MatchStatus(val label: String) {
        AUSPICIOUS("Shubha"),
        MODERATE("Madhyama"),
        INAUSPICIOUS("Ashubha")
    }

    data class TarabalaResult(
        val index: Int, // 1..9
        val name: String,
        val meaning: String,
        val status: MatchStatus
    )

    data class ChandrabalaResult(
        val houseFromJanma: Int, // 1..12
        val description: String,
        val status: MatchStatus
    )

    data class PartnerBirthDetails(
        val name: String = "",
        val birthDate: CivilDate? = null,
        val birthHour: Int = 6,
        val birthMinute: Int = 0,
        val birthPlace: GeoLocation = GeoLocation.BENGALURU
    ) {
        val hasBirthChartInput: Boolean get() = birthDate != null

        fun formattedBirthTime(): String =
            "${birthHour.toString().padStart(2, '0')}:${birthMinute.toString().padStart(2, '0')}"
    }

    data class NatalChartSummary(
        val janmaLagnaDeg: Double,
        val janmaLagnaRashi: Rashi,
        val janmaNakshatra: Nakshatra,
        val janmaNakshatraPada: Int,
        val janmaRashi: Rashi,
        val moonLongitude: Double
    )

    data class AshtamaShuddhiReport(
        val janmaLagnaRashi: Rashi?,
        val eighthFromLagnaRashi: Rashi?,
        val maleficsInEighthFromLagna: List<Planet>,
        val allPlanetsInEighthFromLagna: List<Planet>,
        val eighthFromRashi: Rashi,
        val maleficsInEighthFromRashi: List<Planet>,
        val allPlanetsInEighthFromRashi: List<Planet>,
        val moonInEighthFromRashi: Boolean,
        val status: MatchStatus,
        val summaryText: String
    ) {
        val isClean: Boolean get() = status == MatchStatus.AUSPICIOUS
    }

    data class PartnerCompatibility(
        val role: String,
        val name: String,
        val birthDetails: PartnerBirthDetails?,
        val natalChart: NatalChartSummary?,
        val janmaNakshatra: Nakshatra,
        val janmaRashi: Rashi,
        val tarabala: TarabalaResult,
        val chandrabala: ChandrabalaResult,
        val ashtamaShuddhi: AshtamaShuddhiReport
    ) {
        val displayLabel: String
            get() = if (name.isNotBlank()) name else role

        val isRecommended: Boolean
            get() = tarabala.status != MatchStatus.INAUSPICIOUS &&
                chandrabala.status != MatchStatus.INAUSPICIOUS &&
                ashtamaShuddhi.status != MatchStatus.INAUSPICIOUS
    }

    data class CoupleCompatibilityReport(
        val date: CivilDate,
        val transitNakshatra: Nakshatra,
        val transitRashi: Rashi,
        val groom: PartnerCompatibility,
        val bride: PartnerCompatibility
    ) {
        val overallStatus: MatchStatus
            get() {
                val allStatuses = listOf(
                    groom.tarabala.status,
                    bride.tarabala.status,
                    groom.chandrabala.status,
                    bride.chandrabala.status,
                    groom.ashtamaShuddhi.status,
                    bride.ashtamaShuddhi.status
                )
                return when {
                    MatchStatus.INAUSPICIOUS in allStatuses -> MatchStatus.INAUSPICIOUS
                    allStatuses.all { it == MatchStatus.AUSPICIOUS } -> MatchStatus.AUSPICIOUS
                    else -> MatchStatus.MODERATE
                }
            }
    }

    // --- Step 3 Models ---

    data class MuhurthaWindow(
        val startMinuteOfDay: Int,
        val endMinuteOfDay: Int,
        val durationMinutes: Int,
        val startLagnaDeg: Double,
        val endLagnaDeg: Double,
        val lagnaRashi: Rashi,
        val lagnaNavamsha: NavamshaInfo,
        val lagnaD60Deities: List<BphsD60Deity>,
        val representativeLagnaD60: BphsD60Deity,
        val seventhCuspDeg: Double,
        val seventhCuspRashi: Rashi,
        val seventhCsl: Planet,
        val seventhCslSignification: KpAstrologyEngine.KpSignification,
        val d60Chain: KpAstrologyEngine.D60ChainEvaluation,
        val house7Planets: List<Planet>,
        val house8Planets: List<Planet>
    ) {
        fun timeRangeText(): String =
            "${formatTimeMinutes(startMinuteOfDay)} – ${formatTimeMinutes(endMinuteOfDay)}"

        fun lagnaSpanText(): String {
            val startInSign = startLagnaDeg % 30.0
            val endInSign = endLagnaDeg % 30.0
            return "${lagnaRashi.shortCode} ${formatDegMin(startInSign)}–${formatDegMin(endInSign)}"
        }
    }

    data class MinuteScanDiagnostics(
        val totalMinutesScanned: Int,
        val passedPushkaraAndD60: Int,
        val passedSeventhCsl: Int,
        val passedD60Chain: Int,
        val passedCleanHouses78: Int,
        val passedAllFour: Int
    )

    data class MuhurthaScanReport(
        val date: CivilDate,
        val location: GeoLocation,
        val ayanamsha: AyanamshaType,
        val startHour: Int,
        val endHour: Int,
        val minDurationMinutes: Int,
        val windows: List<MuhurthaWindow>,
        val diagnostics: MinuteScanDiagnostics
    )

    /**
     * Step 1: Scan a date range for Vivaha-eligible dates based on Vara, Tithi, Nakshatra,
     * and Guru/Shukra combustion exclusion.
     */
    fun scanDateRange(
        startDate: CivilDate,
        endDate: CivilDate,
        location: GeoLocation,
        ayanamsha: AyanamshaType,
        includeSunday: Boolean
    ): DateScanSummary {
        val totalDays = (startDate.daysUntil(endDate) + 1).coerceIn(1, 366)
        val passingDates = mutableListOf<AuspiciousDateResult>()
        var excludedVara = 0
        var excludedCombustion = 0
        var excludedPanchanga = 0

        val allowedVaras = buildSet {
            add(1) // Monday
            add(3) // Wednesday
            add(4) // Thursday
            add(5) // Friday
            if (includeSunday) add(0) // Optional Sunday
        }

        for (dayOffset in 0 until totalDays) {
            val date = startDate.plusDays(dayOffset)
            val dow = date.dayOfWeek()
            if (dow !in allowedVaras) {
                excludedVara++
                continue
            }

            val sunriseLocal = EphemerisEngine.computeSunriseLocalHours(date, location)
            val jdSunriseUt = CivilDate.julianDay(
                date.year, date.month, date.day, sunriseLocal - location.tzOffsetHours
            )
            val sunriseSnap = EphemerisEngine.computePlanetarySnapshot(jdSunriseUt, ayanamsha)
            val sunSid = sunriseSnap.siderealLongitudes.getValue(Planet.SUN)
            val guruSid = sunriseSnap.siderealLongitudes.getValue(Planet.JUPITER)
            val shukraSid = sunriseSnap.siderealLongitudes.getValue(Planet.VENUS)

            val guruSep = angularSeparation(guruSid, sunSid)
            val shukraSep = angularSeparation(shukraSid, sunSid)
            if (guruSep < GURU_COMBUSTION_MIN_DEG || shukraSep < SHUKRA_COMBUSTION_MIN_DEG) {
                excludedCombustion++
                continue
            }

            // Evaluate at Sunrise first; if Tithi or Nakshatra transitions later during daytime, check daytime slots
            val checkpoints = listOf(sunriseLocal, 8.0, 10.0, 12.0, 14.0, 16.0, 18.0)
            var matchedSlot: AuspiciousDateResult? = null

            for ((idx, localHour) in checkpoints.withIndex()) {
                val snap = if (idx == 0) {
                    sunriseSnap
                } else {
                    val jdUt = CivilDate.julianDay(
                        date.year, date.month, date.day, localHour - location.tzOffsetHours
                    )
                    EphemerisEngine.computePlanetarySnapshot(jdUt, ayanamsha)
                }

                val tithi = TithiInfo.fromLongitudes(snap.tropicalSunLon, snap.tropicalMoonLon)
                val moonSid = snap.siderealLongitudes.getValue(Planet.MOON)
                val nak = Nakshatra.fromLongitude(moonSid)

                if (tithi.isVivahaTithi && nak.isVivahaNakshatra) {
                    val moonRashi = Rashi.fromLongitude(moonSid)
                    val pada = Nakshatra.padaFromLongitude(moonSid)
                    matchedSlot = AuspiciousDateResult(
                        date = date,
                        sunriseLocalText = formatHoursToHHMM(sunriseLocal),
                        representativeTimeText = formatHoursToHHMM(localHour),
                        tithi = tithi,
                        nakshatra = nak,
                        nakshatraPada = pada,
                        moonRashi = moonRashi,
                        guruSunSeparationDeg = guruSep,
                        shukraSunSeparationDeg = shukraSep,
                        isSundayOptional = (dow == 0),
                        activeAtSunrise = (idx == 0)
                    )
                    break
                }
            }

            if (matchedSlot != null) {
                passingDates += matchedSlot
            } else {
                excludedPanchanga++
            }
        }

        return DateScanSummary(
            totalDaysScanned = totalDays,
            excludedByVara = excludedVara,
            excludedByCombustion = excludedCombustion,
            excludedByTithiOrNakshatra = excludedPanchanga,
            passingDates = passingDates
        )
    }

    /**
     * Compute natal Janma Lagna, Janma Rashi, and Janma Nakshatra from birth date, time, and place.
     */
    fun computeNatalChart(
        birthDetails: PartnerBirthDetails,
        ayanamsha: AyanamshaType
    ): NatalChartSummary? {
        val birthDate = birthDetails.birthDate ?: return null
        val localHours = birthDetails.birthHour.coerceIn(0, 23) +
            birthDetails.birthMinute.coerceIn(0, 59) / 60.0
        val jdUt = CivilDate.julianDay(
            birthDate.year,
            birthDate.month,
            birthDate.day,
            localHours - birthDetails.birthPlace.tzOffsetHours
        )
        val snapshot = EphemerisEngine.computePlanetarySnapshot(jdUt, ayanamsha)
        val chart = EphemerisEngine.computePlacidusChart(
            snapshot = snapshot,
            latitudeDeg = birthDetails.birthPlace.latitude,
            longitudeDeg = birthDetails.birthPlace.longitude
        )
        val moonLon = snapshot.siderealLongitudes.getValue(Planet.MOON)
        val lagnaLon = chart.ascendantSidereal
        return NatalChartSummary(
            janmaLagnaDeg = lagnaLon,
            janmaLagnaRashi = Rashi.fromLongitude(lagnaLon),
            janmaNakshatra = Nakshatra.fromLongitude(moonLon),
            janmaNakshatraPada = Nakshatra.padaFromLongitude(moonLon),
            janmaRashi = Rashi.fromLongitude(moonLon),
            moonLongitude = moonLon
        )
    }

    /**
     * Evaluate Ashtama Shuddhi (8th house purity) from Janma Lagna (when birth details are known)
     * and Janma Rashi using transiting planets on the selected wedding date.
     */
    fun evaluateAshtamaShuddhi(
        date: CivilDate,
        location: GeoLocation,
        ayanamsha: AyanamshaType,
        janmaRashi: Rashi,
        natalChart: NatalChartSummary?
    ): AshtamaShuddhiReport {
        val sunriseLocal = EphemerisEngine.computeSunriseLocalHours(date, location)
        val jdSunriseUt = CivilDate.julianDay(
            date.year, date.month, date.day, sunriseLocal - location.tzOffsetHours
        )
        val snapshot = EphemerisEngine.computePlanetarySnapshot(jdSunriseUt, ayanamsha)

        fun eighthRashiFrom(rashi: Rashi): Rashi {
            val idx0 = (rashi.number - 1 + 7) % 12
            return Rashi.entries[idx0]
        }

        val transitRashiMap = snapshot.siderealLongitudes.mapValues { (_, lon) ->
            Rashi.fromLongitude(lon)
        }

        val eighthFromRashi = eighthRashiFrom(janmaRashi)
        val planetsInEighthFromRashi = transitRashiMap.filterValues { it == eighthFromRashi }.keys.toList()
        val maleficsInEighthFromRashi = planetsInEighthFromRashi.filter { it.isNaturalMalefic }
        val moonInEighth = transitRashiMap[Planet.MOON] == eighthFromRashi

        val lagnaRashi = natalChart?.janmaLagnaRashi
        val eighthFromLagna = lagnaRashi?.let { eighthRashiFrom(it) }
        val planetsInEighthFromLagna = if (eighthFromLagna != null) {
            transitRashiMap.filterValues { it == eighthFromLagna }.keys.toList()
        } else {
            emptyList()
        }
        val maleficsInEighthFromLagna = planetsInEighthFromLagna.filter { it.isNaturalMalefic }

        val severeLagnaMalefics = maleficsInEighthFromLagna.filter {
            it == Planet.SATURN || it == Planet.MARS || it == Planet.RAHU
        }

        val status = when {
            moonInEighth -> MatchStatus.INAUSPICIOUS
            severeLagnaMalefics.isNotEmpty() || maleficsInEighthFromLagna.size >= 2 -> MatchStatus.INAUSPICIOUS
            maleficsInEighthFromLagna.isNotEmpty() || maleficsInEighthFromRashi.isNotEmpty() -> MatchStatus.MODERATE
            else -> MatchStatus.AUSPICIOUS
        }

        val summaryText = buildString {
            when {
                moonInEighth ->
                    append("Chandrashtama (Moon in 8th from ${janmaRashi.sanskritName}). ")
                maleficsInEighthFromLagna.isNotEmpty() ->
                    append("8th from Janma Lagna (${eighthFromLagna?.sanskritName}) has ${maleficsInEighthFromLagna.joinToString { it.displayName }}. ")
                maleficsInEighthFromRashi.isNotEmpty() ->
                    append("8th from Janma Rashi (${eighthFromRashi.sanskritName}) has ${maleficsInEighthFromRashi.joinToString { it.displayName }}. ")
                lagnaRashi != null ->
                    append("8th from both Lagna (${eighthFromLagna?.sanskritName}) and Rashi (${eighthFromRashi.sanskritName}) are free of natural malefics.")
                else ->
                    append("8th from Rashi (${eighthFromRashi.sanskritName}) is free of natural malefics. Add birth date/time/place for Lagna Ashtama check.")
            }
        }.trim()

        return AshtamaShuddhiReport(
            janmaLagnaRashi = lagnaRashi,
            eighthFromLagnaRashi = eighthFromLagna,
            maleficsInEighthFromLagna = maleficsInEighthFromLagna,
            allPlanetsInEighthFromLagna = planetsInEighthFromLagna,
            eighthFromRashi = eighthFromRashi,
            maleficsInEighthFromRashi = maleficsInEighthFromRashi,
            allPlanetsInEighthFromRashi = planetsInEighthFromRashi,
            moonInEighthFromRashi = moonInEighth,
            status = status,
            summaryText = summaryText
        )
    }

    /**
     * Check whether a Step 3 Muhurtha window's Lagna falls in the 8th house from either partner's
     * Janma Lagna or Janma Rashi (Ashtama Lagna check).
     */
    fun checkWindowAshtamaLagnaConflicts(
        muhurthaLagnaRashi: Rashi,
        coupleReport: CoupleCompatibilityReport?
    ): List<String> {
        if (coupleReport == null) return emptyList()
        val warnings = mutableListOf<String>()
        listOf(coupleReport.groom, coupleReport.bride).forEach { partner ->
            val label = partner.displayLabel
            val lagnaEighth = partner.ashtamaShuddhi.eighthFromLagnaRashi
            if (lagnaEighth != null && muhurthaLagnaRashi == lagnaEighth) {
                warnings += "$label's 8th from Janma Lagna (${lagnaEighth.sanskritName})"
            }
            if (muhurthaLagnaRashi == partner.ashtamaShuddhi.eighthFromRashi) {
                warnings += "$label's 8th from Janma Rashi (${partner.ashtamaShuddhi.eighthFromRashi.sanskritName})"
            }
        }
        return warnings
    }

    /**
     * Step 2: Calculate Tarabala (1-9), Chandrabala (1-12), and Ashtama Shuddhi for Groom & Bride.
     */
    fun evaluateCoupleCompatibility(
        date: CivilDate,
        location: GeoLocation = GeoLocation.BENGALURU,
        ayanamsha: AyanamshaType = AyanamshaType.LAHIRI,
        transitNakshatra: Nakshatra,
        transitRashi: Rashi,
        groomNakshatra: Nakshatra,
        groomRashi: Rashi,
        brideNakshatra: Nakshatra,
        brideRashi: Rashi,
        groomBirthDetails: PartnerBirthDetails? = null,
        brideBirthDetails: PartnerBirthDetails? = null
    ): CoupleCompatibilityReport {
        val groomNatal = groomBirthDetails?.let { computeNatalChart(it, ayanamsha) }
        val brideNatal = brideBirthDetails?.let { computeNatalChart(it, ayanamsha) }

        val effGroomNak = groomNatal?.janmaNakshatra ?: groomNakshatra
        val effGroomRashi = groomNatal?.janmaRashi ?: groomRashi
        val effBrideNak = brideNatal?.janmaNakshatra ?: brideNakshatra
        val effBrideRashi = brideNatal?.janmaRashi ?: brideRashi

        val groom = PartnerCompatibility(
            role = "Groom",
            name = groomBirthDetails?.name?.trim().orEmpty(),
            birthDetails = groomBirthDetails,
            natalChart = groomNatal,
            janmaNakshatra = effGroomNak,
            janmaRashi = effGroomRashi,
            tarabala = computeTarabala(effGroomNak, transitNakshatra),
            chandrabala = computeChandrabala(effGroomRashi, transitRashi),
            ashtamaShuddhi = evaluateAshtamaShuddhi(date, location, ayanamsha, effGroomRashi, groomNatal)
        )
        val bride = PartnerCompatibility(
            role = "Bride",
            name = brideBirthDetails?.name?.trim().orEmpty(),
            birthDetails = brideBirthDetails,
            natalChart = brideNatal,
            janmaNakshatra = effBrideNak,
            janmaRashi = effBrideRashi,
            tarabala = computeTarabala(effBrideNak, transitNakshatra),
            chandrabala = computeChandrabala(effBrideRashi, transitRashi),
            ashtamaShuddhi = evaluateAshtamaShuddhi(date, location, ayanamsha, effBrideRashi, brideNatal)
        )
        return CoupleCompatibilityReport(
            date = date,
            transitNakshatra = transitNakshatra,
            transitRashi = transitRashi,
            groom = groom,
            bride = bride
        )
    }

    fun computeTarabala(janmaNakshatra: Nakshatra, transitNakshatra: Nakshatra): TarabalaResult {
        val count = ((transitNakshatra.number - janmaNakshatra.number + 27) % 27) + 1
        val tara = ((count - 1) % 9) + 1
        return when (tara) {
            1 -> TarabalaResult(1, "Janma", "Birth Star · Moderate", MatchStatus.MODERATE)
            2 -> TarabalaResult(2, "Sampat", "Prosperity & Wealth", MatchStatus.AUSPICIOUS)
            3 -> TarabalaResult(3, "Vipat", "Danger & Obstacles", MatchStatus.INAUSPICIOUS)
            4 -> TarabalaResult(4, "Kshema", "Well-being & Safety", MatchStatus.AUSPICIOUS)
            5 -> TarabalaResult(5, "Pratyak", "Friction & Delays", MatchStatus.INAUSPICIOUS)
            6 -> TarabalaResult(6, "Sadhaka", "Fulfillment & Success", MatchStatus.AUSPICIOUS)
            7 -> TarabalaResult(7, "Naidhana", "Vadha · Avoid", MatchStatus.INAUSPICIOUS)
            8 -> TarabalaResult(8, "Mitra", "Harmony & Friendship", MatchStatus.AUSPICIOUS)
            else -> TarabalaResult(9, "Parama Mitra", "Supreme Alliance", MatchStatus.AUSPICIOUS)
        }
    }

    fun computeChandrabala(janmaRashi: Rashi, transitRashi: Rashi): ChandrabalaResult {
        val house = ((transitRashi.number - janmaRashi.number + 12) % 12) + 1
        return when (house) {
            1 -> ChandrabalaResult(1, "Janma Rashi · Auspicious", MatchStatus.AUSPICIOUS)
            3 -> ChandrabalaResult(3, "3rd House · Auspicious", MatchStatus.AUSPICIOUS)
            6 -> ChandrabalaResult(6, "6th House · Auspicious", MatchStatus.AUSPICIOUS)
            7 -> ChandrabalaResult(7, "7th House · Marriage Harmony", MatchStatus.AUSPICIOUS)
            10 -> ChandrabalaResult(10, "10th House · Auspicious", MatchStatus.AUSPICIOUS)
            11 -> ChandrabalaResult(11, "11th House · Gains & Fulfillment", MatchStatus.AUSPICIOUS)
            2 -> ChandrabalaResult(2, "2nd House · Neutral / Shuddhi", MatchStatus.MODERATE)
            5 -> ChandrabalaResult(5, "5th House · Neutral / Shuddhi", MatchStatus.MODERATE)
            9 -> ChandrabalaResult(9, "9th House · Neutral / Shuddhi", MatchStatus.MODERATE)
            4 -> ChandrabalaResult(4, "4th House · Chaturtha Dosha", MatchStatus.INAUSPICIOUS)
            8 -> ChandrabalaResult(8, "8th House · Chandrashtama (Avoid)", MatchStatus.INAUSPICIOUS)
            else -> ChandrabalaResult(12, "12th House · Vyaya Dosha", MatchStatus.INAUSPICIOUS)
        }
    }

    private data class PassingMinuteSample(
        val minuteOfDay: Int,
        val lagnaDeg: Double,
        val lagnaRashi: Rashi,
        val lagnaNavamsha: NavamshaInfo,
        val lagnaD60: BphsD60Deity,
        val seventhCuspDeg: Double,
        val seventhCuspRashi: Rashi,
        val seventhCsl: Planet,
        val seventhCslSignification: KpAstrologyEngine.KpSignification,
        val d60Chain: KpAstrologyEngine.D60ChainEvaluation,
        val house7Planets: List<Planet>,
        val house8Planets: List<Planet>
    )

    /**
     * Step 3: Minute-by-minute Placidus scanner merging contiguous passing minutes (>= minDurationMinutes).
     */
    fun scanMuhurthaWindows(
        date: CivilDate,
        location: GeoLocation,
        ayanamsha: AyanamshaType,
        startHour: Int,
        endHour: Int,
        minDurationMinutes: Int = 4
    ): MuhurthaScanReport {
        val safeStart = startHour.coerceIn(0, 23)
        val safeEnd = endHour.coerceIn(safeStart + 1, 24)
        val startMin = safeStart * 60
        val endMin = (safeEnd * 60 - 1).coerceAtMost(1439)

        var totalScanned = 0
        var countPushkaraD60 = 0
        var countCsl = 0
        var countD60Chain = 0
        var countClean78 = 0
        var countAllFour = 0

        val passingSamples = mutableListOf<PassingMinuteSample>()

        for (minute in startMin..endMin) {
            totalScanned++
            val localHours = minute / 60.0
            val jdUt = CivilDate.julianDay(
                date.year, date.month, date.day, localHours - location.tzOffsetHours
            )

            val snapshot = EphemerisEngine.computePlanetarySnapshot(jdUt, ayanamsha)
            val chart = EphemerisEngine.computePlacidusChart(
                snapshot = snapshot,
                latitudeDeg = location.latitude,
                longitudeDeg = location.longitude
            )

            // Criterion 1: Lagna in Pushkara Navamsha AND Saumya BPHS D60 deity
            val lagnaLon = chart.ascendantSidereal
            val lagnaNavamsha = NavamshaInfo.fromLongitude(lagnaLon)
            val lagnaD60 = BphsD60Deity.fromLongitude(lagnaLon)
            val passCriterion1 = lagnaNavamsha.isPushkaraNavamsha && lagnaD60.isSaumya
            if (passCriterion1) countPushkaraD60++

            // Criterion 2: 7th Cusp Sub-Lord (KP) signifies houses 2, 7, or 11
            val seventhCuspLon = chart.cusp(7)
            val seventhCuspKp = KpAstrologyEngine.getKpPosition(seventhCuspLon)
            val seventhCsl = seventhCuspKp.subLord
            val cslSignification = KpAstrologyEngine.computeSignifications(chart, seventhCsl)
            val passCriterion2 = cslSignification.signifiesVivahaHouses
            if (passCriterion2) countCsl++

            // Criterion 3: 7th CSL has a non-negative 3-layer D60 Chain Score (Planet + Star Lord + D9 Lord)
            val d60Chain = KpAstrologyEngine.evaluateThreeLayerD60Chain(snapshot, seventhCsl)
            val passCriterion3 = d60Chain.isNonNegative
            if (passCriterion3) countD60Chain++

            // Criterion 4: Placidus 7th and 8th houses free of natural malefics (Sun, Mars, Saturn, Rahu, Ketu)
            val h7Planets = chart.planetHouses.filterValues { it == 7 }.keys.toList()
            val h8Planets = chart.planetHouses.filterValues { it == 8 }.keys.toList()
            val hasMaleficIn7Or8 = (h7Planets + h8Planets).any { it.isNaturalMalefic }
            val passCriterion4 = !hasMaleficIn7Or8
            if (passCriterion4) countClean78++

            if (passCriterion1 && passCriterion2 && passCriterion3 && passCriterion4) {
                countAllFour++
                passingSamples += PassingMinuteSample(
                    minuteOfDay = minute,
                    lagnaDeg = lagnaLon,
                    lagnaRashi = lagnaNavamsha.rashi,
                    lagnaNavamsha = lagnaNavamsha,
                    lagnaD60 = lagnaD60,
                    seventhCuspDeg = seventhCuspLon,
                    seventhCuspRashi = seventhCuspKp.rashi,
                    seventhCsl = seventhCsl,
                    seventhCslSignification = cslSignification,
                    d60Chain = d60Chain,
                    house7Planets = h7Planets,
                    house8Planets = h8Planets
                )
            }
        }

        // Merge contiguous passing minutes
        val mergedWindows = mutableListOf<MuhurthaWindow>()
        if (passingSamples.isNotEmpty()) {
            var block = mutableListOf(passingSamples.first())

            fun finalizeBlock(items: List<PassingMinuteSample>) {
                val duration = items.size
                if (duration >= minDurationMinutes) {
                    val first = items.first()
                    val last = items.last()
                    val mid = items[items.size / 2]
                    val distinctDeities = items.map { it.lagnaD60 }.distinctBy { it.number }
                    mergedWindows += MuhurthaWindow(
                        startMinuteOfDay = first.minuteOfDay,
                        endMinuteOfDay = last.minuteOfDay,
                        durationMinutes = duration,
                        startLagnaDeg = first.lagnaDeg,
                        endLagnaDeg = last.lagnaDeg,
                        lagnaRashi = mid.lagnaRashi,
                        lagnaNavamsha = mid.lagnaNavamsha,
                        lagnaD60Deities = distinctDeities,
                        representativeLagnaD60 = mid.lagnaD60,
                        seventhCuspDeg = mid.seventhCuspDeg,
                        seventhCuspRashi = mid.seventhCuspRashi,
                        seventhCsl = mid.seventhCsl,
                        seventhCslSignification = mid.seventhCslSignification,
                        d60Chain = mid.d60Chain,
                        house7Planets = mid.house7Planets,
                        house8Planets = mid.house8Planets
                    )
                }
            }

            for (i in 1 until passingSamples.size) {
                val curr = passingSamples[i]
                val prev = passingSamples[i - 1]
                // Merge strictly contiguous minutes (also split if Lagna Rashi changes, though Pushkara Navamshas are inside signs)
                if (curr.minuteOfDay == prev.minuteOfDay + 1 && curr.lagnaRashi == prev.lagnaRashi) {
                    block += curr
                } else {
                    finalizeBlock(block)
                    block = mutableListOf(curr)
                }
            }
            finalizeBlock(block)
        }

        return MuhurthaScanReport(
            date = date,
            location = location,
            ayanamsha = ayanamsha,
            startHour = safeStart,
            endHour = safeEnd,
            minDurationMinutes = minDurationMinutes,
            windows = mergedWindows,
            diagnostics = MinuteScanDiagnostics(
                totalMinutesScanned = totalScanned,
                passedPushkaraAndD60 = countPushkaraD60,
                passedSeventhCsl = countCsl,
                passedD60Chain = countD60Chain,
                passedCleanHouses78 = countClean78,
                passedAllFour = countAllFour
            )
        )
    }
}
