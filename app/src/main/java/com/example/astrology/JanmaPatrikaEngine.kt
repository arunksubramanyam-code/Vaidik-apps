package com.example.astrology

import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.EphemerisEngine
import com.example.ephemeris.EphemerisEngine.Planet
import com.example.ephemeris.GeoLocation
import com.example.ephemeris.normalize360
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Computes all traditional Kannada Janma Patrika values (Panchanga Ghati/Vighati,
 * Ahah Pramana, Shadvargas, 9-planet table, South Indian Rashi & Amsha Kundali,
 * Nakshatra duration, and Ududasha elapsed/balance Y-M-D).
 */
enum class ChildGender(val label: String, val kannadaPrefix: String, val fallbackLabel: String) {
    MALE("Male / Boy", "ಕುಮಾರ", "ಪುತ್ರರತ್ನ"),
    FEMALE("Female / Girl", "ಕುಮಾರಿ", "ಪುತ್ರಿರತ್ನ"),
    UNSPECIFIED("Not Specified", "", "ಶಿಶು")
}

data class GhatiVighati(val ghati: Int, val vighati: Int) {
    fun format(): String = "${ghati.toString().padStart(2, '0')}-${vighati.toString().padStart(2, '0')}"
    fun ghatiStr(): String = ghati.toString().padStart(2, '0')
    fun vighatiStr(): String = vighati.toString().padStart(2, '0')

    companion object {
        fun fromHours(hours: Double): GhatiVighati {
            val totalVighati = (hours.coerceAtLeast(0.0) * 150.0).roundToInt()
            val vighati = totalVighati % 60
            val ghati = (totalVighati / 60) % 60
            return GhatiVighati(ghati, vighati)
        }
    }
}

data class DashaYmd(val years: Int, val months: Int, val days: Int) {
    fun format(): String = "$years ವ. $months ಮಾ. $days ದಿ."

    companion object {
        fun fromYears(decimalYears: Double): DashaYmd {
            val safe = decimalYears.coerceAtLeast(0.0)
            var y = floor(safe).toInt()
            val remMonths = (safe - y) * 12.0
            var m = floor(remMonths).toInt()
            var d = ((remMonths - m) * 30.0).roundToInt()
            if (d >= 30) { d -= 30; m += 1 }
            if (m >= 12) { m -= 12; y += 1 }
            return DashaYmd(y, m, d)
        }
    }
}

data class ChartPlanetEntry(
    val symbol: String,
    val isRetrograde: Boolean = false,
    val isCombust: Boolean = false
) {
    fun markerKn(): String = when {
        isRetrograde && isCombust -> "(ವ,ಅ)"
        isRetrograde -> "(ವ)"
        isCombust -> "(ಅ)"
        else -> ""
    }

    fun markerEn(): String = when {
        isRetrograde && isCombust -> "(r,c)"
        isRetrograde -> "(r)"
        isCombust -> "(c)"
        else -> ""
    }
}

data class PlanetPatrikaRow(
    val planet: Planet,
    val kannadaHeader: String,
    val chartSymbol: String,
    val nakshatraKnFull: String,
    val nakshatraKnShort: String,
    val pada: Int,
    val rashiNumber: Int,    // 1..12 (D1)
    val navamshaNumber: Int, // 1..12 (D9)
    val isRetrograde: Boolean = false,
    val isCombust: Boolean = false,
    val longitudeDeg: Double = 0.0
) {
    fun markerKn(): String = when {
        isRetrograde && isCombust -> "(ವ,ಅ)"
        isRetrograde -> "(ವ)"
        isCombust -> "(ಅ)"
        else -> ""
    }

    fun markerEn(): String = when {
        isRetrograde && isCombust -> "(r,c)"
        isRetrograde -> "(r)"
        isCombust -> "(c)"
        else -> ""
    }
}

data class JanmaPatrikaData(
    val name: String,
    val fatherName: String,
    val motherName: String,
    val gotra: String = "",
    val gender: ChildGender,
    val birthPlace: String,
    val dobAndTimeDisplay: String,
    val shakaYear: Int,
    val samvatsaraKn: String,
    val ayanaKn: String,
    val rituKn: String,
    val masaKn: String,
    val pakshaKn: String,
    val tithiKn: String,
    val vasaraKn: String,
    val tithiEndGv: GhatiVighati,
    val nakEndGv: GhatiVighati,
    val yogaKn: String,
    val yogaEndGv: GhatiVighati,
    val karanaKn: String,
    val karanaEndGv: GhatiVighati,
    val ahahPramanaGv: GhatiVighati,
    val bhuktaGv: GhatiVighati,
    val birthFromSunriseGv: GhatiVighati,
    val lagnaKn: String,
    val lagnaRashiNumber: Int,
    val lagnaNavamshaNumber: Int,
    val horaKn: String,
    val drekkanaKn: String,
    val navamshaKn: String,
    val dwadashamshaKn: String,
    val trimshamshaKn: String,
    val janmaNakshatraKn: String,
    val janmaPada: Int,
    val janmaRashiKn: String,
    val childGenderAndNameKn: String,
    val planetRows: List<PlanetPatrikaRow>, // Fixed order: Sun, Moon, Mars, Mercury, Jupiter, Venus, Saturn, Rahu, Ketu
    val totalNakGv: GhatiVighati,
    val elapsedNakGv: GhatiVighati,
    val birthMahadashaLordKn: String,
    val elapsedDashaYmd: DashaYmd,
    val balanceDashaYmd: DashaYmd,
    val rashiChartOccupancy: Map<Int, List<String>>,    // Rashi 1..12 -> Kannada symbols incl. "ಲ"
    val navamshaChartOccupancy: Map<Int, List<String>>, // Rashi 1..12 -> Kannada symbols incl. "ಲ"
    val rashiChartEntries: Map<Int, List<ChartPlanetEntry>> = emptyMap(),
    val navamshaChartEntries: Map<Int, List<ChartPlanetEntry>> = emptyMap(),
    val astrologerName: String = "",
    val astrologerTitle: String = "",
    val astrologerContact: String = "",
    val samvatsaraEn: String = "",
    val samvatsaraSa: String = "",
    val pitruDosha: PitruDoshaResult = PitruDoshaResult.NONE
) {
    fun safePdfFileName(): String {
        val cleaned = name.trim()
            .replace(Regex("[^A-Za-z0-9_\\- ]"), "")
            .replace(Regex("\\s+"), "_")
            .ifBlank { "Native" }
        return "${cleaned}_Janma_Patrika.pdf"
    }
}

object JanmaPatrikaEngine {

    val RASHIS_KN = listOf(
        "ಮೇಷ", "ವೃಷಭ", "ಮಿಥುನ", "ಕರ್ಕಾಟಕ", "ಸಿಂಹ", "ಕನ್ಯಾ",
        "ತುಲಾ", "ವೃಶ್ಚಿಕ", "ಧನು", "ಮಕರ", "ಕುಂಭ", "ಮೀನ"
    )

    private val NAKSHATRA_KN = listOf(
        "ಅಶ್ವಿನಿ" to "ಅಶ್ವಿ",
        "ಭರಣಿ" to "ಭರ",
        "ಕೃತ್ತಿಕಾ" to "ಕೃತ್ತಿ",
        "ರೋಹಿಣಿ" to "ರೋಹಿ",
        "ಮೃಗಶಿರಾ" to "ಮೃಗ",
        "ಆರ್ದ್ರಾ" to "ಆರ್ದ್ರಾ",
        "ಪುನರ್ವಸು" to "ಪುನ",
        "ಪುಷ್ಯ" to "ಪುಷ್ಯ",
        "ಆಶ್ಲೇಷಾ" to "ಆಶ್ಲೇ",
        "ಮಘಾ" to "ಮಘಾ",
        "ಪೂರ್ವ ಫಲ್ಗುಣಿ" to "ಪೂ.ಫ",
        "ಉತ್ತರ ಫಲ್ಗುಣಿ" to "ಉ.ಫ",
        "ಹಸ್ತಾ" to "ಹಸ್ತಾ",
        "ಚಿತ್ರಾ" to "ಚಿತ್ರಾ",
        "ಸ್ವಾತಿ" to "ಸ್ವಾತಿ",
        "ವಿಶಾಖಾ" to "ವಿಶಾ",
        "ಅನುರಾಧಾ" to "ಅನು",
        "ಜ್ಯೇಷ್ಠಾ" to "ಜ್ಯೇಷ್ಠಾ",
        "ಮೂಲಾ" to "ಮೂಲಾ",
        "ಪೂರ್ವಾಷಾಢಾ" to "ಪೂ.ಷಾ",
        "ಉತ್ತರಾಷಾಢಾ" to "ಉ.ಷಾ",
        "ಶ್ರವಣ" to "ಶ್ರವ",
        "ಧನಿಷ್ಠಾ" to "ಧನಿ",
        "ಶತಭಿಷಾ" to "ಶತ",
        "ಪೂರ್ವ ಭಾದ್ರಪದ" to "ಪೂ.ಭಾ",
        "ಉತ್ತರ ಭಾದ್ರಪದ" to "ಉ.ಭಾ",
        "ರೇವತಿ" to "ರೇವ"
    )

    private val TITHIS_KN = listOf(
        "ಪ್ರತಿಪದ", "ದ್ವಿತೀಯಾ", "ತೃತೀಯಾ", "ಚತುರ್ಥೀ", "ಪಂಚಮೀ",
        "ಷಷ್ಠೀ", "ಸಪ್ತಮೀ", "ಅಷ್ಟಮೀ", "ನವಮೀ", "ದಶಮೀ",
        "ಏಕಾದಶೀ", "ದ್ವಾದಶೀ", "ತ್ರಯೋದಶೀ", "ಚತುರ್ದಶೀ", "ಪೂರ್ಣಿಮಾ"
    )

    private val VARAS_KN = listOf(
        "ಭಾನು", "ಸೋಮ", "ಮಂಗಳ", "ಬುಧ", "ಗುರು", "ಶುಕ್ರ", "ಶನಿ"
    )

    private val PLANET_META_KN = listOf(
        Triple(Planet.SUN, "ರವಿ", "ರ"),
        Triple(Planet.MOON, "ಚಂದ್ರ", "ಚಂ"),
        Triple(Planet.MARS, "ಕುಜ", "ಕು"),
        Triple(Planet.MERCURY, "ಬುಧ", "ಬು"),
        Triple(Planet.JUPITER, "ಗುರು", "ಗು"),
        Triple(Planet.VENUS, "ಶುಕ್ರ", "ಶು"),
        Triple(Planet.SATURN, "ಶನಿ", "ಶ"),
        Triple(Planet.RAHU, "ರಾಹು", "ರಾ"),
        Triple(Planet.KETU, "ಕೇತು", "ಕೇ")
    )

    private val PLANET_FULL_KN = mapOf(
        Planet.SUN to "ಸೂರ್ಯ",
        Planet.MOON to "ಚಂದ್ರ",
        Planet.MARS to "ಕುಜ",
        Planet.MERCURY to "ಬುಧ",
        Planet.JUPITER to "ಗುರು",
        Planet.VENUS to "ಶುಕ್ರ",
        Planet.SATURN to "ಶನಿ",
        Planet.RAHU to "ರಾಹು",
        Planet.KETU to "ಕೇತು"
    )

    private val VIMSHOTTARI_ORDER = listOf(
        Planet.KETU, Planet.VENUS, Planet.SUN, Planet.MOON, Planet.MARS,
        Planet.RAHU, Planet.JUPITER, Planet.SATURN, Planet.MERCURY
    )

    private val VIMSHOTTARI_YEARS = mapOf(
        Planet.KETU to 7.0, Planet.VENUS to 20.0, Planet.SUN to 6.0, Planet.MOON to 10.0,
        Planet.MARS to 7.0, Planet.RAHU to 18.0, Planet.JUPITER to 16.0,
        Planet.SATURN to 19.0, Planet.MERCURY to 17.0
    )

    private fun tithiKnName(tithi: TithiInfo): String = when (tithi.absoluteNumber) {
        15 -> "ಪೂರ್ಣಿಮಾ"
        30 -> "ಅಮಾವಾಸ್ಯೆ"
        else -> TITHIS_KN[(tithi.pakshaNumber - 1).coerceIn(0, 14)]
    }

    private fun computeHoraKn(lon: Double): String {
        val signIdx = floor(normalize360(lon) / 30.0).toInt().coerceIn(0, 11)
        val degInSign = normalize360(lon) % 30.0
        val isOdd = signIdx % 2 == 0 // Mesha=0 is odd sign
        val isSunHora = if (isOdd) degInSign < 15.0 else degInSign >= 15.0
        return if (isSunHora) "ಸೂರ್ಯ" else "ಚಂದ್ರ"
    }

    private fun computeDrekkanaKn(lon: Double): String {
        val signIdx = floor(normalize360(lon) / 30.0).toInt().coerceIn(0, 11)
        val part = floor((normalize360(lon) % 30.0) / 10.0).toInt().coerceIn(0, 2)
        return RASHIS_KN[(signIdx + part * 4) % 12]
    }

    private fun computeDwadashamshaKn(lon: Double): String {
        val signIdx = floor(normalize360(lon) / 30.0).toInt().coerceIn(0, 11)
        val part = floor((normalize360(lon) % 30.0) / 2.5).toInt().coerceIn(0, 11)
        return RASHIS_KN[(signIdx + part) % 12]
    }

    private fun computeTrimshamshaKn(lon: Double): String {
        val signIdx = floor(normalize360(lon) / 30.0).toInt().coerceIn(0, 11)
        val deg = normalize360(lon) % 30.0
        val isOdd = signIdx % 2 == 0
        val lord = if (isOdd) {
            when {
                deg < 5.0 -> Planet.MARS
                deg < 10.0 -> Planet.SATURN
                deg < 18.0 -> Planet.JUPITER
                deg < 25.0 -> Planet.MERCURY
                else -> Planet.VENUS
            }
        } else {
            when {
                deg < 5.0 -> Planet.VENUS
                deg < 12.0 -> Planet.MERCURY
                deg < 20.0 -> Planet.JUPITER
                deg < 25.0 -> Planet.SATURN
                else -> Planet.MARS
            }
        }
        return PLANET_FULL_KN.getValue(lord)
    }

    /** Binary search forward/backward to find when an integer index function transitions from targetIdx. */
    private fun findBoundaryJd(
        jdOrigin: Double,
        direction: Int, // +1 forward, -1 backward
        maxDays: Double,
        stepHours: Double,
        indexFn: (Double) -> Int
    ): Double {
        val target = indexFn(jdOrigin)
        val stepDays = (stepHours / 24.0) * direction
        var prev = jdOrigin
        var curr = jdOrigin + stepDays
        var traveled = stepHours / 24.0
        while (traveled <= maxDays) {
            if (indexFn(curr) != target) {
                var lo = if (direction > 0) prev else curr
                var hi = if (direction > 0) curr else prev
                repeat(16) {
                    val mid = (lo + hi) * 0.5
                    val midMatches = indexFn(mid) == target
                    if (direction > 0) {
                        if (midMatches) lo = mid else hi = mid
                    } else {
                        if (midMatches) hi = mid else lo = mid
                    }
                }
                return (lo + hi) * 0.5
            }
            prev = curr
            curr += stepDays
            traveled += stepHours / 24.0
        }
        return jdOrigin + maxDays * direction
    }

    private val RETRO_PLANETS = setOf(
        Planet.MARS, Planet.MERCURY, Planet.JUPITER, Planet.VENUS, Planet.SATURN
    )

    private fun isPlanetRetrograde(planet: Planet, lonBefore: Double, lonAfter: Double): Boolean {
        if (planet !in RETRO_PLANETS) return false
        val signedDiff = (((lonAfter - lonBefore + 540.0) % 360.0) + 360.0) % 360.0 - 180.0
        return signedDiff < 0.0
    }

    private fun isPlanetCombust(planet: Planet, planetLon: Double, sunLon: Double, isRetro: Boolean): Boolean {
        val sep = com.example.ephemeris.angularSeparation(planetLon, sunLon)
        return when (planet) {
            Planet.MOON -> sep <= 12.0
            Planet.MARS -> sep <= 17.0
            Planet.MERCURY -> sep <= (if (isRetro) 12.0 else 14.0)
            Planet.JUPITER -> sep <= 11.0
            Planet.VENUS -> sep <= (if (isRetro) 8.0 else 10.0)
            Planet.SATURN -> sep <= 15.0
            else -> false
        }
    }

    fun generate(
        name: String,
        fatherName: String,
        motherName: String,
        gender: ChildGender,
        birthDate: CivilDate,
        birthHour: Int,
        birthMinute: Int,
        birthPlace: GeoLocation,
        ayanamsha: AyanamshaType,
        masaSystem: MasaSystem,
        gotra: String = "",
        astrologerName: String = "",
        astrologerTitle: String = "",
        astrologerContact: String = ""
    ): JanmaPatrikaData {
        val localBirthHours = birthHour.coerceIn(0, 23) + birthMinute.coerceIn(0, 59) / 60.0
        val jdBirthUt = CivilDate.julianDay(
            birthDate.year, birthDate.month, birthDate.day, localBirthHours - birthPlace.tzOffsetHours
        )

        val (sunriseLocal, sunsetLocal) = EphemerisEngine.computeSunriseSunsetLocalHours(birthDate, birthPlace)
        val isBeforeSunrise = localBirthHours < sunriseLocal
        val vedicDate = if (isBeforeSunrise) birthDate.plusDays(-1) else birthDate
        val (vedicSunriseLocal, vedicSunsetLocal) = if (isBeforeSunrise) {
            EphemerisEngine.computeSunriseSunsetLocalHours(vedicDate, birthPlace)
        } else {
            sunriseLocal to sunsetLocal
        }
        val jdVedicSunriseUt = CivilDate.julianDay(
            vedicDate.year, vedicDate.month, vedicDate.day, vedicSunriseLocal - birthPlace.tzOffsetHours
        )

        val birthHoursFromSunrise = (jdBirthUt - jdVedicSunriseUt) * 24.0
        val ahahPramanaHours = (vedicSunsetLocal - vedicSunriseLocal).coerceIn(8.0, 16.0)

        val snap = EphemerisEngine.computePlanetarySnapshot(jdBirthUt, ayanamsha)
        val snapBefore = EphemerisEngine.computePlanetarySnapshot(jdBirthUt - 0.05, ayanamsha)
        val snapAfter = EphemerisEngine.computePlanetarySnapshot(jdBirthUt + 0.05, ayanamsha)
        val chart = EphemerisEngine.computePlacidusChart(snap, birthPlace.latitude, birthPlace.longitude)
        val lagnaLon = chart.ascendantSidereal
        val sunSid = snap.siderealLongitudes.getValue(Planet.SUN)
        val moonSid = snap.siderealLongitudes.getValue(Planet.MOON)

        val tithi = TithiInfo.fromLongitudes(snap.tropicalSunLon, snap.tropicalMoonLon)
        val fullPanchanga = VedicPanchangaExtras.buildFullPanchangaContext(
            date = vedicDate,
            tithi = tithi,
            tropicalSun = snap.tropicalSunLon,
            tropicalMoon = snap.tropicalMoonLon,
            siderealSun = sunSid,
            siderealMoon = moonSid,
            masaSystem = masaSystem
        )

        // Exact transition JDs for Ghati / Vighati
        val tithiIdxFn: (Double) -> Int = { jd ->
            val s = EphemerisEngine.computePlanetarySnapshot(jd, ayanamsha)
            floor(normalize360(s.tropicalMoonLon - s.tropicalSunLon) / 12.0).toInt().coerceIn(0, 29)
        }
        val nakIdxFn: (Double) -> Int = { jd ->
            val s = EphemerisEngine.computePlanetarySnapshot(jd, ayanamsha)
            floor(normalize360(s.siderealLongitudes.getValue(Planet.MOON)) / (360.0 / 27.0)).toInt().coerceIn(0, 26)
        }
        val yogaIdxFn: (Double) -> Int = { jd ->
            val s = EphemerisEngine.computePlanetarySnapshot(jd, ayanamsha)
            floor(normalize360(s.siderealLongitudes.getValue(Planet.SUN) + s.siderealLongitudes.getValue(Planet.MOON)) / (360.0 / 27.0)).toInt().coerceIn(0, 26)
        }
        val karanaIdxFn: (Double) -> Int = { jd ->
            val s = EphemerisEngine.computePlanetarySnapshot(jd, ayanamsha)
            floor(normalize360(s.tropicalMoonLon - s.tropicalSunLon) / 6.0).toInt().coerceIn(0, 59)
        }

        val jdTithiStart = findBoundaryJd(jdBirthUt, -1, 1.5, 2.0, tithiIdxFn)
        val jdTithiEnd = findBoundaryJd(jdBirthUt, +1, 1.5, 2.0, tithiIdxFn)
        val jdNakStart = findBoundaryJd(jdBirthUt, -1, 1.5, 2.0, nakIdxFn)
        val jdNakEnd = findBoundaryJd(jdBirthUt, +1, 1.5, 2.0, nakIdxFn)
        val jdYogaEnd = findBoundaryJd(jdBirthUt, +1, 1.5, 2.0, yogaIdxFn)
        val jdKaranaEnd = findBoundaryJd(jdBirthUt, +1, 1.0, 1.0, karanaIdxFn)

        val tithiEndGv = GhatiVighati.fromHours((jdTithiEnd - jdVedicSunriseUt) * 24.0)
        val nakEndGv = GhatiVighati.fromHours((jdNakEnd - jdVedicSunriseUt) * 24.0)
        val yogaEndGv = GhatiVighati.fromHours((jdYogaEnd - jdVedicSunriseUt) * 24.0)
        val karanaEndGv = GhatiVighati.fromHours((jdKaranaEnd - jdVedicSunriseUt) * 24.0)
        val ahahPramanaGv = GhatiVighati.fromHours(ahahPramanaHours)
        val bhuktaGv = GhatiVighati.fromHours((jdBirthUt - jdTithiStart) * 24.0)
        val birthFromSunriseGv = GhatiVighati.fromHours(birthHoursFromSunrise)
        val totalNakGv = GhatiVighati.fromHours((jdNakEnd - jdNakStart) * 24.0)
        val elapsedNakGv = GhatiVighati.fromHours((jdBirthUt - jdNakStart) * 24.0)

        // Lagna Shadvargas
        val lagnaRashi = Rashi.fromLongitude(lagnaLon)
        val lagnaNav = NavamshaInfo.fromLongitude(lagnaLon)

        // Janma Nakshatra & Rashi
        val moonNakIdx0 = floor(normalize360(moonSid) / (360.0 / 27.0)).toInt().coerceIn(0, 26)
        val janmaPada = Nakshatra.padaFromLongitude(moonSid)
        val janmaRashi = Rashi.fromLongitude(moonSid)

        // Ududasha (Vimshottari) Balance at birth
        val nakSpan = 360.0 / 27.0
        val fracElapsed = (normalize360(moonSid) % nakSpan) / nakSpan
        val mdLord = VIMSHOTTARI_ORDER[moonNakIdx0 % 9]
        val mdTotalYears = VIMSHOTTARI_YEARS.getValue(mdLord)
        val elapsedDasha = DashaYmd.fromYears(mdTotalYears * fracElapsed)
        val balanceDasha = DashaYmd.fromYears(mdTotalYears * (1.0 - fracElapsed))

        // 9-planet table + South Indian chart occupancies
        val rashiMap = (1..12).associateWith { mutableListOf<String>() }
        val navMap = (1..12).associateWith { mutableListOf<String>() }
        val rashiEntries = (1..12).associateWith { mutableListOf<ChartPlanetEntry>() }
        val navEntries = (1..12).associateWith { mutableListOf<ChartPlanetEntry>() }
        rashiMap.getValue(lagnaRashi.number).add("ಲ")
        navMap.getValue(lagnaNav.navamshaRashi.number).add("ಲ")
        rashiEntries.getValue(lagnaRashi.number).add(ChartPlanetEntry("ಲ"))
        navEntries.getValue(lagnaNav.navamshaRashi.number).add(ChartPlanetEntry("ಲ"))

        val rows = PLANET_META_KN.map { (planet, knHeader, sym) ->
            val pLon = snap.siderealLongitudes.getValue(planet)
            val retro = isPlanetRetrograde(
                planet,
                snapBefore.siderealLongitudes.getValue(planet),
                snapAfter.siderealLongitudes.getValue(planet)
            )
            val combust = isPlanetCombust(planet, pLon, sunSid, retro)
            val pNakIdx0 = floor(normalize360(pLon) / nakSpan).toInt().coerceIn(0, 26)
            val (pNakFull, pNakShort) = NAKSHATRA_KN[pNakIdx0]
            val pPada = Nakshatra.padaFromLongitude(pLon)
            val pRashiNum = Rashi.fromLongitude(pLon).number
            val pNavNum = NavamshaInfo.fromLongitude(pLon).navamshaRashi.number
            rashiMap.getValue(pRashiNum).add(sym)
            navMap.getValue(pNavNum).add(sym)
            val entry = ChartPlanetEntry(sym, retro, combust)
            rashiEntries.getValue(pRashiNum).add(entry)
            navEntries.getValue(pNavNum).add(entry)
            PlanetPatrikaRow(
                planet = planet,
                kannadaHeader = knHeader,
                chartSymbol = sym,
                nakshatraKnFull = pNakFull,
                nakshatraKnShort = pNakShort,
                pada = pPada,
                rashiNumber = pRashiNum,
                navamshaNumber = pNavNum,
                isRetrograde = retro,
                isCombust = combust,
                longitudeDeg = normalize360(pLon)
            )
        }

        val cleanName = name.trim()
        val childGenderAndName = when {
            cleanName.isNotEmpty() && gender.kannadaPrefix.isNotEmpty() -> "${gender.kannadaPrefix} $cleanName"
            cleanName.isNotEmpty() -> cleanName
            else -> gender.fallbackLabel
        }

        val amPm = if (birthHour < 12) "AM" else "PM"
        val h12 = when {
            birthHour == 0 -> 12
            birthHour > 12 -> birthHour - 12
            else -> birthHour
        }
        val dobTimeStr = "${birthDate.day.toString().padStart(2, '0')}/${birthDate.month.toString().padStart(2, '0')}/${birthDate.year}  " +
            "${h12.toString().padStart(2, '0')}:${birthMinute.toString().padStart(2, '0')} $amPm"

        return JanmaPatrikaData(
            name = cleanName.ifEmpty { "—" },
            fatherName = fatherName.trim().ifEmpty { "—" },
            motherName = motherName.trim().ifEmpty { "—" },
            gotra = gotra.trim(),
            gender = gender,
            birthPlace = birthPlace.name,
            dobAndTimeDisplay = dobTimeStr,
            shakaYear = fullPanchanga.shakaYear,
            samvatsaraKn = fullPanchanga.samvatsaraKn,
            ayanaKn = fullPanchanga.ayanaKn,
            rituKn = fullPanchanga.rituKn,
            masaKn = fullPanchanga.masaKn,
            pakshaKn = if (tithi.paksha == Paksha.SHUKLA) "ಶುಕ್ಲ" else "ಕೃಷ್ಣ",
            tithiKn = tithiKnName(tithi),
            vasaraKn = VARAS_KN[vedicDate.dayOfWeek().coerceIn(0, 6)],
            tithiEndGv = tithiEndGv,
            nakEndGv = nakEndGv,
            yogaKn = fullPanchanga.yoga.kn,
            yogaEndGv = yogaEndGv,
            karanaKn = fullPanchanga.karana.kn,
            karanaEndGv = karanaEndGv,
            ahahPramanaGv = ahahPramanaGv,
            bhuktaGv = bhuktaGv,
            birthFromSunriseGv = birthFromSunriseGv,
            lagnaKn = RASHIS_KN[(lagnaRashi.number - 1).coerceIn(0, 11)],
            lagnaRashiNumber = lagnaRashi.number,
            lagnaNavamshaNumber = lagnaNav.navamshaRashi.number,
            horaKn = computeHoraKn(lagnaLon),
            drekkanaKn = computeDrekkanaKn(lagnaLon),
            navamshaKn = RASHIS_KN[(lagnaNav.navamshaRashi.number - 1).coerceIn(0, 11)],
            dwadashamshaKn = computeDwadashamshaKn(lagnaLon),
            trimshamshaKn = computeTrimshamshaKn(lagnaLon),
            janmaNakshatraKn = NAKSHATRA_KN[moonNakIdx0].first,
            janmaPada = janmaPada,
            janmaRashiKn = RASHIS_KN[(janmaRashi.number - 1).coerceIn(0, 11)],
            childGenderAndNameKn = childGenderAndName,
            planetRows = rows,
            totalNakGv = totalNakGv,
            elapsedNakGv = elapsedNakGv,
            birthMahadashaLordKn = PLANET_FULL_KN.getValue(mdLord),
            elapsedDashaYmd = elapsedDasha,
            balanceDashaYmd = balanceDasha,
            rashiChartOccupancy = rashiMap,
            navamshaChartOccupancy = navMap,
            rashiChartEntries = rashiEntries,
            navamshaChartEntries = navEntries,
            astrologerName = astrologerName.trim(),
            astrologerTitle = astrologerTitle.trim(),
            astrologerContact = astrologerContact.trim(),
            samvatsaraEn = fullPanchanga.samvatsaraEn,
            samvatsaraSa = fullPanchanga.samvatsaraSa,
            pitruDosha = PitruDoshaEngine.evaluatePitruDosha(
                lagnaRashiNumber = lagnaRashi.number,
                longitudesDeg = rows.associate { it.planet to it.longitudeDeg },
                rashiNumbers = rows.associate { it.planet to it.rashiNumber }
            )
        )
    }
}
