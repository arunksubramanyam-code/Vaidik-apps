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
 * Arunodaya Studio — Complete 9-Profile, 4-Step Vedic/KP/D60 Muhurtha Suite Engine.
 */
object MuhurthaSuiteEngine {

    const val GURU_COMBUSTION_MIN_DEG = 11.0
    const val SHUKRA_COMBUSTION_MIN_DEG = 10.0

    data class ParticipantInput(
        val id: String,
        val role: String,
        val name: String = "",
        val fatherName: String = "",
        val motherName: String = "",
        val gender: ChildGender = ChildGender.UNSPECIFIED,
        val useBirthDetails: Boolean = false,
        val birthDate: CivilDate? = null,
        val birthHour: Int = 6,
        val birthMinute: Int = 0,
        val birthPlace: GeoLocation = GeoLocation.BENGALURU,
        val manualNakshatra: Nakshatra = Nakshatra.ROHINI,
        val manualRashi: Rashi = Rashi.VRISHABHA
    ) {
        fun toPartnerBirthDetails(): VivahaScannerService.PartnerBirthDetails =
            VivahaScannerService.PartnerBirthDetails(
                name = name,
                birthDate = if (useBirthDetails) birthDate else null,
                birthHour = birthHour,
                birthMinute = birthMinute,
                birthPlace = birthPlace
            )

        fun formattedBirthTime(): String =
            "${birthHour.toString().padStart(2, '0')}:${birthMinute.toString().padStart(2, '0')}"
    }

    data class YajamanaReadinessReport(
        val id: String,
        val role: String,
        val name: String,
        val janmaNakshatra: Nakshatra,
        val janmaRashi: Rashi,
        val natalChart: VivahaScannerService.NatalChartSummary?,
        val activeDasha: VimshottariDashaInfo?,
        val upcomingAshtamaChandraDates: List<CivilDate>,
        val readinessNote: String
    ) {
        val displayLabel: String get() = name.trim().ifEmpty { role }
    }

    data class ParticipantDateEval(
        val role: String,
        val name: String,
        val janmaNakshatra: Nakshatra,
        val janmaRashi: Rashi,
        val tarabala: VivahaScannerService.TarabalaResult,
        val chandrabala: VivahaScannerService.ChandrabalaResult,
        val isAshtamaChandra: Boolean
    ) {
        val displayLabel: String get() = name.trim().ifEmpty { role }
    }

    enum class DateSortOption(val label: String) {
        DATE_ASC("Date ↑"),
        TARA_BEST("Best Tarabala"),
        CHANDRA_BEST("Best Chandrabala"),
        UTTARAYANA("Uttarayana First")
    }

    data class SuiteDateResult(
        val date: CivilDate,
        val sunriseLocalText: String,
        val representativeTimeText: String,
        val tithi: TithiInfo,
        val nakshatra: Nakshatra,
        val nakshatraPada: Int,
        val moonRashi: Rashi,
        val fullPanchanga: FullPanchangaContext,
        val guruSunSeparationDeg: Double,
        val shukraSunSeparationDeg: Double,
        val isSundayOptional: Boolean,
        val activeAtSunrise: Boolean,
        val participantEvals: List<ParticipantDateEval>,
        val profileNote: String = ""
    ) {
        val hasTarabalaWarning: Boolean
            get() = participantEvals.any { it.tarabala.status == VivahaScannerService.MatchStatus.INAUSPICIOUS }

        val hasChandrabalaWarning: Boolean
            get() = participantEvals.any { it.chandrabala.houseFromJanma in setOf(6, 8, 12) }

        val hasAshtamaChandra: Boolean
            get() = participantEvals.any { it.isAshtamaChandra }

        val overallStatus: VivahaScannerService.MatchStatus
            get() = when {
                hasAshtamaChandra || hasTarabalaWarning -> VivahaScannerService.MatchStatus.INAUSPICIOUS
                hasChandrabalaWarning -> VivahaScannerService.MatchStatus.MODERATE
                else -> VivahaScannerService.MatchStatus.AUSPICIOUS
            }

        fun toLegacyAuspiciousDateResult(): VivahaScannerService.AuspiciousDateResult =
            VivahaScannerService.AuspiciousDateResult(
                date = date,
                sunriseLocalText = sunriseLocalText,
                representativeTimeText = representativeTimeText,
                tithi = tithi,
                nakshatra = nakshatra,
                nakshatraPada = nakshatraPada,
                moonRashi = moonRashi,
                guruSunSeparationDeg = guruSunSeparationDeg,
                shukraSunSeparationDeg = shukraSunSeparationDeg,
                isSundayOptional = isSundayOptional,
                activeAtSunrise = activeAtSunrise
            )
    }

    data class SuiteDateScanSummary(
        val profile: MuhurthaProfile,
        val totalDaysScanned: Int,
        val excludedByVara: Int,
        val excludedByCombustion: Int,
        val excludedByVishti: Int,
        val excludedByTithiOrNakshatra: Int,
        val chandrabalaWarningCount: Int,
        val passingDates: List<SuiteDateResult>,
        val excludedByShoonyaMasa: Int = 0,
        val excludedByMahadosha: Int = 0
    )

    data class SuiteMuhurthaWindow(
        val profileId: MuhurthaProfileId,
        val date: CivilDate,
        val location: GeoLocation,
        val ayanamsha: AyanamshaType,
        val masaSystem: MasaSystem,
        val startMinuteOfDay: Int,
        val endMinuteOfDay: Int,
        val durationMinutes: Int,
        val startLagnaDeg: Double,
        val endLagnaDeg: Double,
        val lagnaRashi: Rashi,
        val lagnaNavamsha: NavamshaInfo,
        val lagnaD60Deities: List<BphsD60Deity>,
        val representativeLagnaD60: BphsD60Deity,
        val targetCuspNumber: Int,
        val targetCuspDeg: Double,
        val targetCuspRashi: Rashi,
        val targetCsl: Planet,
        val targetCslSignification: KpAstrologyEngine.KpSignification,
        val matchedRequiredHouses: List<Int>,
        val d60Chain: KpAstrologyEngine.D60ChainEvaluation,
        val panchaka: PanchakaResult,
        val houseOccupancy: Map<Int, List<Planet>>,
        val tithi: TithiInfo,
        val nakshatra: Nakshatra,
        val nakshatraPada: Int,
        val moonRashi: Rashi,
        val fullPanchanga: FullPanchangaContext,
        val participantEvals: List<ParticipantDateEval>,
        val ashtamaWarnings: List<String> = emptyList(),
        val shastricEval: ShastricFilterEngine.ShastricEvaluation? = null
    ) {
        val shortlistKey: String
            get() = "${profileId.name}_${date.formatIso()}_${startMinuteOfDay}_${endMinuteOfDay}"

        val compositeScore: Int
            get() = d60Chain.totalScore + (shastricEval?.bonusScore ?: 0) - (shastricEval?.activePenalties?.size ?: 0)

        fun timeRangeText(): String =
            "${formatTimeMinutes(startMinuteOfDay)} – ${formatTimeMinutes(endMinuteOfDay)}"

        fun lagnaSpanText(): String =
            "${lagnaRashi.shortCode} ${formatDegMin(startLagnaDeg % 30.0)}–${formatDegMin(endLagnaDeg % 30.0)}"

        fun sankalpa(lang: PatrikaLanguage): String =
            VedicPanchangaExtras.formatSwastishreeSankalpa(
                lang = lang,
                profile = MuhurthaProfiles.byId(profileId),
                date = date,
                tithi = tithi,
                nakshatra = nakshatra,
                fullPanchanga = fullPanchanga,
                lagnaRashi = lagnaRashi,
                d60Deity = representativeLagnaD60,
                panchaka = panchaka,
                windowTimeRange = timeRangeText(),
                tzLabel = location.tzLabel
            )
    }

    data class SuiteMinuteDiagnostics(
        val totalMinutesScanned: Int,
        val passedPushkaraAndD60: Int,
        val passedTargetCsl: Int,
        val passedD60Chain: Int,
        val passedPureHouses: Int,
        val passedPanchaka: Int,
        val passedAllFive: Int,
        val passedTier1Shastric: Int = 0,
        val shieldedWindows: Int = 0,
        val blockedByPreNoon: Int = 0
    )

    data class SuiteMuhurthaScanReport(
        val profile: MuhurthaProfile,
        val date: CivilDate,
        val location: GeoLocation,
        val ayanamsha: AyanamshaType,
        val masaSystem: MasaSystem,
        val strictPanchakaRahita: Boolean,
        val startHour: Int,
        val endHour: Int,
        val minDurationMinutes: Int,
        val windows: List<SuiteMuhurthaWindow>,
        val diagnostics: SuiteMinuteDiagnostics
    )

    data class PatrikaMetadata(
        val yajamanaName: String = "",
        val gotra: String = "",
        val venueCity: String = "Bengaluru",
        val astrologerSignature: String = "Arunodaya Darpana — Jyotisha Acharya"
    )

    fun defaultParticipantsFor(profile: MuhurthaProfile): List<ParticipantInput> =
        when (profile.participantMode) {
            ParticipantMode.GROOM_BRIDE -> listOf(
                ParticipantInput(
                    id = "groom",
                    role = "Groom",
                    manualNakshatra = Nakshatra.ROHINI,
                    manualRashi = Rashi.VRISHABHA
                ),
                ParticipantInput(
                    id = "bride",
                    role = "Bride",
                    manualNakshatra = Nakshatra.HASTA,
                    manualRashi = Rashi.KANYA
                )
            )
            ParticipantMode.CHILD -> listOf(
                ParticipantInput(
                    id = "child",
                    role = "Child",
                    manualNakshatra = Nakshatra.ASHWINI,
                    manualRashi = Rashi.MESHA
                )
            )
            ParticipantMode.YAJAMANA -> listOf(
                ParticipantInput(
                    id = "yajamana",
                    role = "Yajamana",
                    manualNakshatra = Nakshatra.PUSHYA,
                    manualRashi = Rashi.KARKA
                )
            )
            ParticipantMode.VATU -> listOf(
                ParticipantInput(
                    id = "vatu",
                    role = "Vatu (Boy)",
                    manualNakshatra = Nakshatra.PUNARVASU,
                    manualRashi = Rashi.MITHUNA
                )
            )
            ParticipantMode.MOTHER -> listOf(
                ParticipantInput(
                    id = "mother",
                    role = "Expectant Mother",
                    manualNakshatra = Nakshatra.SHRAVANA,
                    manualRashi = Rashi.MAKARA
                )
            )
        }

    fun evaluateYajamanaReadiness(
        participants: List<ParticipantInput>,
        referenceDate: CivilDate,
        location: GeoLocation,
        ayanamsha: AyanamshaType
    ): List<YajamanaReadinessReport> {
        return participants.map { p ->
            val bd = p.toPartnerBirthDetails()
            val natal = if (p.useBirthDetails && p.birthDate != null) {
                VivahaScannerService.computeNatalChart(bd, ayanamsha)
            } else null

            val effNak = natal?.janmaNakshatra ?: p.manualNakshatra
            val effRashi = natal?.janmaRashi ?: p.manualRashi
            val activeDasha = if (p.useBirthDetails && p.birthDate != null && natal != null) {
                VedicPanchangaExtras.computeVimshottariDasha(
                    birthDate = p.birthDate,
                    birthMoonSidereal = natal.moonLongitude,
                    targetDate = referenceDate
                )
            } else null

            // Find upcoming Ashtama Chandra (Moon in 8th Rashi from Janma Rashi) dates in next 30 days
            val eighthRashi = Rashi.entries[(effRashi.number - 1 + 7) % 12]
            val warningDates = mutableListOf<CivilDate>()
            for (offset in 0 until 30) {
                val d = referenceDate.plusDays(offset)
                val noonJd = CivilDate.julianDay(d.year, d.month, d.day, 12.0 - location.tzOffsetHours)
                val snap = EphemerisEngine.computePlanetarySnapshot(noonJd, ayanamsha)
                val transitRashi = Rashi.fromLongitude(snap.siderealLongitudes.getValue(Planet.MOON))
                if (transitRashi == eighthRashi) {
                    warningDates += d
                }
            }

            val note = buildString {
                append("Avoid Moon in ${eighthRashi.sanskritName} (Ashtama Chandra).")
                if (activeDasha != null) {
                    append(" Active Dasha: ${activeDasha.summary}.")
                }
                if (natal != null) {
                    append(" Janma Lagna: ${natal.janmaLagnaRashi.sanskritName} ${formatDegMin(natal.janmaLagnaDeg % 30.0)}.")
                } else {
                    append(" Add birth date, time & place for Lagna & Dasha.")
                }
            }

            YajamanaReadinessReport(
                id = p.id,
                role = p.role,
                name = p.name,
                janmaNakshatra = effNak,
                janmaRashi = effRashi,
                natalChart = natal,
                activeDasha = activeDasha,
                upcomingAshtamaChandraDates = warningDates,
                readinessNote = note
            )
        }
    }

    fun scanPersonalizedDates(
        profile: MuhurthaProfile,
        participants: List<YajamanaReadinessReport>,
        startDate: CivilDate,
        endDate: CivilDate,
        location: GeoLocation,
        ayanamsha: AyanamshaType,
        masaSystem: MasaSystem,
        includeSunday: Boolean = false,
        excludeBadChandrabala: Boolean = false
    ): SuiteDateScanSummary {
        val totalDays = (startDate.daysUntil(endDate) + 1).coerceIn(1, 366)
        val passingDates = mutableListOf<SuiteDateResult>()
        var excludedVara = 0
        var excludedCombustion = 0
        var excludedVishti = 0
        var excludedPanchanga = 0
        var excludedShoonya = 0
        var excludedMahadosha = 0
        var chandraWarnCount = 0

        val allowedVaras = buildSet {
            addAll(profile.allowedVaras.filterNot { it in ShastricFilterEngine.STRICTLY_EXCLUDED_VARAS })
            if (profile.optionalSunday && includeSunday) add(0)
        }

        for (dayOffset in 0 until totalDays) {
            val date = startDate.plusDays(dayOffset)
            val dow = date.dayOfWeek()
            if (dow in ShastricFilterEngine.STRICTLY_EXCLUDED_VARAS || dow !in allowedVaras) {
                excludedVara++
                continue
            }

            val sunriseLocal = EphemerisEngine.computeSunriseLocalHours(date, location)
            val jdSunriseUt = CivilDate.julianDay(
                date.year, date.month, date.day, sunriseLocal - location.tzOffsetHours
            )
            val sunriseSnap = EphemerisEngine.computePlanetarySnapshot(jdSunriseUt, ayanamsha)
            val snapBefore = EphemerisEngine.computePlanetarySnapshot(jdSunriseUt - 0.05, ayanamsha)
            val snapAfter = EphemerisEngine.computePlanetarySnapshot(jdSunriseUt + 0.05, ayanamsha)
            val isVenusRetro = isVenusRetrograde(snapBefore, snapAfter)

            val sunSid = sunriseSnap.siderealLongitudes.getValue(Planet.SUN)
            val guruSid = sunriseSnap.siderealLongitudes.getValue(Planet.JUPITER)
            val shukraSid = sunriseSnap.siderealLongitudes.getValue(Planet.VENUS)
            val guruSep = angularSeparation(guruSid, sunSid)
            val shukraSep = angularSeparation(shukraSid, sunSid)

            // Tier 1 Shoonya Masa check at sunrise (both Solar Rashi & Lunar Masa; Upanayana Meena/Chaitra exception)
            val sunriseTithi = TithiInfo.fromLongitudes(sunriseSnap.tropicalSunLon, sunriseSnap.tropicalMoonLon)
            val sunriseMoonSid = sunriseSnap.siderealLongitudes.getValue(Planet.MOON)
            val sunrisePanchanga = VedicPanchangaExtras.buildFullPanchangaContext(
                date = date,
                tithi = sunriseTithi,
                tropicalSun = sunriseSnap.tropicalSunLon,
                tropicalMoon = sunriseSnap.tropicalMoonLon,
                siderealSun = sunSid,
                siderealMoon = sunriseMoonSid,
                masaSystem = masaSystem
            )
            if (ShastricFilterEngine.checkShoonyaMasa(profile, sunSid, sunrisePanchanga.masaEn) != null) {
                excludedShoonya++
                continue
            }

            // Tier 1 Guru/Shukra Asta (universal combustion block)
            if (ShastricFilterEngine.checkSunMoonCombustion(sunriseSnap, isVenusRetro).isNotEmpty()) {
                excludedCombustion++
                continue
            }

            val checkpoints = if (profile.preNoonOnly) {
                listOf(sunriseLocal, 7.5, 9.0, 10.5, 11.5)
            } else {
                listOf(sunriseLocal, 8.0, 10.0, 12.0, 14.0, 16.0, 18.0)
            }
            var matchedSlot: SuiteDateResult? = null
            var hitVishti = false
            var hitMahadosha = false
            var hitShoonya = false

            for ((idx, localHour) in checkpoints.withIndex()) {
                val snap = if (idx == 0) sunriseSnap else {
                    val jdUt = CivilDate.julianDay(
                        date.year, date.month, date.day, localHour - location.tzOffsetHours
                    )
                    EphemerisEngine.computePlanetarySnapshot(jdUt, ayanamsha)
                }

                val tithi = TithiInfo.fromLongitudes(snap.tropicalSunLon, snap.tropicalMoonLon)
                val moonSid = snap.siderealLongitudes.getValue(Planet.MOON)
                val chkSunSid = snap.siderealLongitudes.getValue(Planet.SUN)
                val nak = Nakshatra.fromLongitude(moonSid)
                val karana = VedicPanchangaExtras.computeKarana(snap.tropicalSunLon, snap.tropicalMoonLon)
                val yoga = VedicPanchangaExtras.computeYoga(chkSunSid, moonSid)

                // Tier 1 strictly excluded tithis (1, 4, 6, 8, 12, 14, 15) + Amavasya/Rikta
                if (tithi.pakshaNumber in ShastricFilterEngine.STRICTLY_EXCLUDED_TITHIS) continue
                if (profile.avoidAmavasya && tithi.absoluteNumber == 30) continue
                if (profile.avoidRikta && tithi.pakshaNumber in setOf(4, 9, 14)) continue
                if (profile.requireShuklaPaksha && tithi.paksha != Paksha.SHUKLA) continue

                val tithiOk = when (tithi.paksha) {
                    Paksha.SHUKLA -> tithi.pakshaNumber in profile.allowedTithiShukla
                    Paksha.KRISHNA -> tithi.pakshaNumber in profile.allowedTithiKrishna
                }
                if (!tithiOk || nak !in profile.allowedNakshatras) continue

                if (karana.isVishtiBhadra) {
                    hitVishti = true
                    continue
                }

                val fullPanchanga = VedicPanchangaExtras.buildFullPanchangaContext(
                    date = date,
                    tithi = tithi,
                    tropicalSun = snap.tropicalSunLon,
                    tropicalMoon = snap.tropicalMoonLon,
                    siderealSun = chkSunSid,
                    siderealMoon = moonSid,
                    masaSystem = masaSystem
                )
                if (ShastricFilterEngine.checkShoonyaMasa(profile, chkSunSid, fullPanchanga.masaEn) != null) {
                    hitShoonya = true
                    continue
                }

                // Tier 1 Yoga, Eclipse, Surya Sankramana blocks
                if (yoga.number in ShastricFilterEngine.BLOCKED_YOGAS ||
                    ShastricFilterEngine.isEclipseProximity(snap) ||
                    ShastricFilterEngine.isSuryaSankramana(chkSunSid)
                ) {
                    hitMahadosha = true
                    continue
                }

                val moonRashi = Rashi.fromLongitude(moonSid)
                val pada = Nakshatra.padaFromLongitude(moonSid)

                val evals = participants.map { p ->
                    val tara = VivahaScannerService.computeTarabala(p.janmaNakshatra, nak)
                    val chandra = VivahaScannerService.computeChandrabala(p.janmaRashi, moonRashi)
                    ParticipantDateEval(
                        role = p.role,
                        name = p.name,
                        janmaNakshatra = p.janmaNakshatra,
                        janmaRashi = p.janmaRashi,
                        tarabala = tara,
                        chandrabala = chandra,
                        isAshtamaChandra = (chandra.houseFromJanma == 8)
                    )
                }

                val hasBadChandra = evals.any { it.chandrabala.houseFromJanma in setOf(6, 8, 12) }
                if (hasBadChandra) chandraWarnCount++
                if (excludeBadChandrabala && hasBadChandra) {
                    continue
                }

                val notes = mutableListOf<String>()
                if (dow == 0) notes += "Sunday (Tier 2 minor · clean Lagna req)"
                if (profile.preNoonOnly) notes += "Purvahna (<12 PM)"
                if (profile.preferUttarayana && fullPanchanga.isUttarayana) notes += "Uttarayana Preferred ✓"
                else if (profile.preferUttarayana) notes += "Dakshinayana"

                matchedSlot = SuiteDateResult(
                    date = date,
                    sunriseLocalText = formatHoursToHHMM(sunriseLocal),
                    representativeTimeText = formatHoursToHHMM(localHour),
                    tithi = tithi,
                    nakshatra = nak,
                    nakshatraPada = pada,
                    moonRashi = moonRashi,
                    fullPanchanga = fullPanchanga,
                    guruSunSeparationDeg = guruSep,
                    shukraSunSeparationDeg = shukraSep,
                    isSundayOptional = (dow == 0),
                    activeAtSunrise = (idx == 0),
                    participantEvals = evals,
                    profileNote = notes.joinToString(" · ")
                )
                break
            }

            when {
                matchedSlot != null -> passingDates += matchedSlot
                hitShoonya -> excludedShoonya++
                hitVishti -> excludedVishti++
                hitMahadosha -> excludedMahadosha++
                else -> excludedPanchanga++
            }
        }

        return SuiteDateScanSummary(
            profile = profile,
            totalDaysScanned = totalDays,
            excludedByVara = excludedVara,
            excludedByCombustion = excludedCombustion,
            excludedByVishti = excludedVishti,
            excludedByTithiOrNakshatra = excludedPanchanga,
            chandrabalaWarningCount = chandraWarnCount,
            passingDates = passingDates,
            excludedByShoonyaMasa = excludedShoonya,
            excludedByMahadosha = excludedMahadosha
        )
    }

    private fun isVenusRetrograde(
        snapBefore: EphemerisEngine.PlanetarySnapshot,
        snapAfter: EphemerisEngine.PlanetarySnapshot
    ): Boolean {
        val before = snapBefore.siderealLongitudes.getValue(Planet.VENUS)
        val after = snapAfter.siderealLongitudes.getValue(Planet.VENUS)
        val delta = ((after - before + 540.0) % 360.0) - 180.0
        return delta < 0.0
    }

    private data class PassingSuiteSample(
        val minuteOfDay: Int,
        val lagnaDeg: Double,
        val lagnaRashi: Rashi,
        val lagnaNavamsha: NavamshaInfo,
        val lagnaD60: BphsD60Deity,
        val targetCuspNumber: Int,
        val targetCuspDeg: Double,
        val targetCuspRashi: Rashi,
        val targetCsl: Planet,
        val targetCslSig: KpAstrologyEngine.KpSignification,
        val matchedHouses: List<Int>,
        val d60Chain: KpAstrologyEngine.D60ChainEvaluation,
        val panchaka: PanchakaResult,
        val houseOccupancy: Map<Int, List<Planet>>,
        val tithi: TithiInfo,
        val nakshatra: Nakshatra,
        val nakshatraPada: Int,
        val moonRashi: Rashi,
        val fullPanchanga: FullPanchangaContext,
        val shastricEval: ShastricFilterEngine.ShastricEvaluation
    )

    fun scanExactMuhurthaWindows(
        profile: MuhurthaProfile,
        dateResult: SuiteDateResult,
        participants: List<YajamanaReadinessReport>,
        location: GeoLocation,
        ayanamsha: AyanamshaType,
        masaSystem: MasaSystem,
        strictPanchakaRahita: Boolean = true,
        startHour: Int = 5,
        endHour: Int = 21,
        minDurationMinutes: Int = 4
    ): SuiteMuhurthaScanReport {
        val date = dateResult.date
        val safeStart = startHour.coerceIn(0, 23)
        val safeEnd = endHour.coerceIn(safeStart + 1, 24)
        val startMin = safeStart * 60
        val endMin = (safeEnd * 60 - 1).coerceAtMost(1439)
        val dow = date.dayOfWeek()
        val varaSunOne = dow + 1 // 1=Sun..7=Sat

        val (sunriseLocal, sunsetLocal) = EphemerisEngine.computeSunriseSunsetLocalHours(date, location)
        val jdNoonUt = CivilDate.julianDay(date.year, date.month, date.day, 12.0 - location.tzOffsetHours)
        val venusRetroDay = isVenusRetrograde(
            EphemerisEngine.computePlanetarySnapshot(jdNoonUt - 0.05, ayanamsha),
            EphemerisEngine.computePlanetarySnapshot(jdNoonUt + 0.05, ayanamsha)
        )
        val participantJanmaLagnas = participants.mapNotNull { p ->
            p.natalChart?.janmaLagnaRashi?.let { p.displayLabel to it }
        }

        var totalScanned = 0
        var cPushkaraD60 = 0
        var cTargetCsl = 0
        var cD60Chain = 0
        var cPureHouses = 0
        var cPanchaka = 0
        var cTier1Shastric = 0
        var cPreNoonBlocked = 0
        var cAllFive = 0

        val passingSamples = mutableListOf<PassingSuiteSample>()

        for (minute in startMin..endMin) {
            totalScanned++
            if (profile.preNoonOnly && minute >= 720) {
                cPreNoonBlocked++
                continue
            }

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

            // Gate 1: Lagna Pushkara Navamsha AND Saumya BPHS D60 deity
            val lagnaLon = chart.ascendantSidereal
            val lagnaNavamsha = NavamshaInfo.fromLongitude(lagnaLon)
            val lagnaD60 = BphsD60Deity.fromLongitude(lagnaLon)
            val pass1 = lagnaNavamsha.isPushkaraNavamsha && lagnaD60.isSaumya
            if (pass1) cPushkaraD60++

            // Gate 2: Target KP Cusp Sub-Lord signifies profile's required positive houses
            var chosenCusp = profile.targetKpCusps.first()
            var chosenCuspLon = chart.cusp(chosenCusp)
            var chosenKp = KpAstrologyEngine.getKpPosition(chosenCuspLon)
            var chosenSig = KpAstrologyEngine.computeSignifications(chart, chosenKp.subLord)
            var matchedHouses = chosenSig.allSignifiedHouses.filter { it in profile.requiredKpHouses }
            var pass2 = matchedHouses.isNotEmpty()

            if (!pass2 && profile.targetKpCusps.size > 1) {
                for (altCusp in profile.targetKpCusps.drop(1)) {
                    val altLon = chart.cusp(altCusp)
                    val altKp = KpAstrologyEngine.getKpPosition(altLon)
                    val altSig = KpAstrologyEngine.computeSignifications(chart, altKp.subLord)
                    val altMatched = altSig.allSignifiedHouses.filter { it in profile.requiredKpHouses }
                    if (altMatched.isNotEmpty()) {
                        chosenCusp = altCusp
                        chosenCuspLon = altLon
                        chosenKp = altKp
                        chosenSig = altSig
                        matchedHouses = altMatched
                        pass2 = true
                        break
                    }
                }
            }
            if (pass2) cTargetCsl++

            // Gate 3: 3-layer D60 Chain Score >= 0
            val d60Chain = KpAstrologyEngine.evaluateThreeLayerD60Chain(snapshot, chosenKp.subLord)
            val pass3 = d60Chain.isNonNegative
            if (pass3) cD60Chain++

            // Gate 4: Required pure houses free of natural malefics + completelyEmptyHouses free of ALL planets
            val occupancy = (1..12).associateWith { h ->
                chart.planetHouses.filterValues { it == h }.keys.toList()
            }
            val maleficFreeOk = profile.pureMaleficFreeHouses.all { h ->
                occupancy[h].orEmpty().none { it.isNaturalMalefic }
            }
            val emptyOk = profile.completelyEmptyHouses.all { h ->
                occupancy[h].orEmpty().isEmpty()
            }
            val pass4 = maleficFreeOk && emptyOk
            if (pass4) cPureHouses++

            // Gate 5: Panchaka Rahita Test
            val moonSid = snapshot.siderealLongitudes.getValue(Planet.MOON)
            val tithi = TithiInfo.fromLongitudes(snapshot.tropicalSunLon, snapshot.tropicalMoonLon)
            val nak = Nakshatra.fromLongitude(moonSid)
            val pada = Nakshatra.padaFromLongitude(moonSid)
            val panchaka = VedicPanchangaExtras.computePanchaka(
                tithiNumber = tithi.pakshaNumber,
                varaSundayOne = varaSunOne,
                nakshatraNumber = nak.number,
                lagnaSignNumber = lagnaNavamsha.rashi.number
            )
            val pass5 = if (strictPanchakaRahita) {
                panchaka.isShubha
            } else {
                panchaka.type !in profile.blockedContextualPanchakas
            }
            if (pass5) cPanchaka++

            val fullPanchanga = VedicPanchangaExtras.buildFullPanchangaContext(
                date = date,
                tithi = tithi,
                tropicalSun = snapshot.tropicalSunLon,
                tropicalMoon = snapshot.tropicalMoonLon,
                siderealSun = snapshot.siderealLongitudes.getValue(Planet.SUN),
                siderealMoon = moonSid,
                masaSystem = masaSystem
            )

            // Tier 1 / Tier 2 Shastric Evaluation + Dosha Nullification Shield
            val shastricEval = ShastricFilterEngine.evaluateWindow(
                profile = profile,
                dayOfWeek = dow,
                minuteOfDay = minute,
                sunriseLocal = sunriseLocal,
                sunsetLocal = sunsetLocal,
                snap = snapshot,
                chart = chart,
                tithi = tithi,
                nakshatra = nak,
                fullPanchanga = fullPanchanga,
                participantJanmaLagnas = participantJanmaLagnas,
                isVenusRetrograde = venusRetroDay
            )
            if (shastricEval.tier1Passed) cTier1Shastric++

            if (pass1 && pass2 && pass3 && pass4 && pass5 && shastricEval.tier1Passed) {
                cAllFive++
                passingSamples += PassingSuiteSample(
                    minuteOfDay = minute,
                    lagnaDeg = lagnaLon,
                    lagnaRashi = lagnaNavamsha.rashi,
                    lagnaNavamsha = lagnaNavamsha,
                    lagnaD60 = lagnaD60,
                    targetCuspNumber = chosenCusp,
                    targetCuspDeg = chosenCuspLon,
                    targetCuspRashi = chosenKp.rashi,
                    targetCsl = chosenKp.subLord,
                    targetCslSig = chosenSig,
                    matchedHouses = matchedHouses,
                    d60Chain = d60Chain,
                    panchaka = panchaka,
                    houseOccupancy = occupancy,
                    tithi = tithi,
                    nakshatra = nak,
                    nakshatraPada = pada,
                    moonRashi = Rashi.fromLongitude(moonSid),
                    fullPanchanga = fullPanchanga,
                    shastricEval = shastricEval
                )
            }
        }

        val mergedWindows = mutableListOf<SuiteMuhurthaWindow>()
        if (passingSamples.isNotEmpty()) {
            var block = mutableListOf(passingSamples.first())

            fun finalizeBlock(items: List<PassingSuiteSample>) {
                val duration = items.size
                if (duration >= minDurationMinutes) {
                    val first = items.first()
                    val last = items.last()
                    val mid = items[items.size / 2]
                    val distinctDeities = items.map { it.lagnaD60 }.distinctBy { it.number }
                    val ashtamaWarnings = mutableListOf<String>()
                    participants.forEach { p ->
                        val eighthFromRashi = Rashi.entries[(p.janmaRashi.number - 1 + 7) % 12]
                        if (mid.lagnaRashi == eighthFromRashi) {
                            ashtamaWarnings += "${p.displayLabel}'s 8th from Janma Rashi (${eighthFromRashi.sanskritName})"
                        }
                        p.natalChart?.janmaLagnaRashi?.let { jl ->
                            val eighthFromLagna = Rashi.entries[(jl.number - 1 + 7) % 12]
                            if (mid.lagnaRashi == eighthFromLagna) {
                                ashtamaWarnings += "${p.displayLabel}'s 8th from Janma Lagna (${eighthFromLagna.sanskritName})"
                            }
                        }
                    }

                    mergedWindows += SuiteMuhurthaWindow(
                        profileId = profile.id,
                        date = date,
                        location = location,
                        ayanamsha = ayanamsha,
                        masaSystem = masaSystem,
                        startMinuteOfDay = first.minuteOfDay,
                        endMinuteOfDay = last.minuteOfDay,
                        durationMinutes = duration,
                        startLagnaDeg = first.lagnaDeg,
                        endLagnaDeg = last.lagnaDeg,
                        lagnaRashi = mid.lagnaRashi,
                        lagnaNavamsha = mid.lagnaNavamsha,
                        lagnaD60Deities = distinctDeities,
                        representativeLagnaD60 = mid.lagnaD60,
                        targetCuspNumber = mid.targetCuspNumber,
                        targetCuspDeg = mid.targetCuspDeg,
                        targetCuspRashi = mid.targetCuspRashi,
                        targetCsl = mid.targetCsl,
                        targetCslSignification = mid.targetCslSig,
                        matchedRequiredHouses = mid.matchedHouses,
                        d60Chain = mid.d60Chain,
                        panchaka = mid.panchaka,
                        houseOccupancy = mid.houseOccupancy,
                        tithi = mid.tithi,
                        nakshatra = mid.nakshatra,
                        nakshatraPada = mid.nakshatraPada,
                        moonRashi = mid.moonRashi,
                        fullPanchanga = mid.fullPanchanga,
                        participantEvals = dateResult.participantEvals,
                        ashtamaWarnings = ashtamaWarnings,
                        shastricEval = mid.shastricEval
                    )
                }
            }

            for (i in 1 until passingSamples.size) {
                val curr = passingSamples[i]
                val prev = passingSamples[i - 1]
                if (curr.minuteOfDay == prev.minuteOfDay + 1 && curr.lagnaRashi == prev.lagnaRashi) {
                    block += curr
                } else {
                    finalizeBlock(block)
                    block = mutableListOf(curr)
                }
            }
            finalizeBlock(block)
        }

        val shieldedCount = mergedWindows.count { it.shastricEval?.shields?.isNotEmpty() == true }

        return SuiteMuhurthaScanReport(
            profile = profile,
            date = date,
            location = location,
            ayanamsha = ayanamsha,
            masaSystem = masaSystem,
            strictPanchakaRahita = strictPanchakaRahita,
            startHour = safeStart,
            endHour = safeEnd,
            minDurationMinutes = minDurationMinutes,
            windows = mergedWindows,
            diagnostics = SuiteMinuteDiagnostics(
                totalMinutesScanned = totalScanned,
                passedPushkaraAndD60 = cPushkaraD60,
                passedTargetCsl = cTargetCsl,
                passedD60Chain = cD60Chain,
                passedPureHouses = cPureHouses,
                passedPanchaka = cPanchaka,
                passedAllFive = cAllFive,
                passedTier1Shastric = cTier1Shastric,
                shieldedWindows = shieldedCount,
                blockedByPreNoon = cPreNoonBlocked
            )
        )
    }

    fun sortDates(dates: List<SuiteDateResult>, sortOption: DateSortOption): List<SuiteDateResult> =
        when (sortOption) {
            DateSortOption.DATE_ASC -> dates.sortedBy { it.date.formatIso() }
            DateSortOption.TARA_BEST -> dates.sortedWith(
                compareBy<SuiteDateResult> { d ->
                    d.participantEvals.maxOfOrNull {
                        when (it.tarabala.status) {
                            VivahaScannerService.MatchStatus.AUSPICIOUS -> 0
                            VivahaScannerService.MatchStatus.MODERATE -> 1
                            VivahaScannerService.MatchStatus.INAUSPICIOUS -> 2
                        }
                    } ?: 0
                }.thenBy { it.date.formatIso() }
            )
            DateSortOption.CHANDRA_BEST -> dates.sortedWith(
                compareBy<SuiteDateResult> { d ->
                    d.participantEvals.maxOfOrNull {
                        when (it.chandrabala.houseFromJanma) {
                            in setOf(1, 3, 7, 10, 11) -> 0
                            in setOf(2, 5, 9) -> 1
                            6 -> 2
                            in setOf(4, 12) -> 3
                            else -> 4
                        }
                    } ?: 0
                }.thenBy { it.date.formatIso() }
            )
            DateSortOption.UTTARAYANA -> dates.sortedWith(
                compareByDescending<SuiteDateResult> { it.fullPanchanga.isUttarayana }
                    .thenBy { it.date.formatIso() }
            )
        }
}
