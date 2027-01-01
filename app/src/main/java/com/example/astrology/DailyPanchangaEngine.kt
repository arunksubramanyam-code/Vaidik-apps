package com.example.astrology

import com.example.astrology.panchanga.DayBannerBundle
import com.example.astrology.panchanga.DrigPanchangaEngine
import com.example.astrology.panchanga.JanmashtamiTradition
import com.example.astrology.panchanga.PanchangaEngineId
import com.example.astrology.panchanga.PanchangaEngineProvider
import com.example.astrology.panchanga.PanchangaFestivalEngine
import com.example.astrology.panchanga.PanchangaLunarTimes
import com.example.astrology.panchanga.PanchangaMath
import com.example.astrology.panchanga.PanchangaMonthSystem
import com.example.astrology.panchanga.SiddhantaPanchangaEngine
import com.example.astrology.panchanga.VakyaPanchangaEngine
import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.EphemerisEngine
import com.example.ephemeris.GeoLocation
import com.example.ephemeris.normalize360
import kotlin.math.floor
import kotlin.math.roundToInt

data class KalaWindow(
    val segmentNumber: Int,
    val startHours: Double,
    val endHours: Double,
    val startLabel: String,
    val endLabel: String
)

data class DailyPanchangaResult(
    val dateIso: String,
    val locationName: String,
    val engineId: PanchangaEngineId = PanchangaEngineId.DRIG,
    val engineLabel: String = PanchangaEngineId.DRIG.displayName,
    val engineVerified: Boolean = true,
    val engineNotice: String? = null,
    val monthSystem: PanchangaMonthSystem = PanchangaMonthSystem.AMANTA,
    val janmashtamiTradition: JanmashtamiTradition = JanmashtamiTradition.SMARTA,
    val sunriseHours: Double,
    val sunsetHours: Double,
    val sunriseLabel: String,
    val sunsetLabel: String,
    val lunarTimes: PanchangaLunarTimes? = null,
    val moonriseLabel: String = "",
    val moonsetLabel: String = "",
    val nextMoonriseLabel: String? = null,
    val moonriseTithi: String? = null,
    val moonriseNakshatra: String? = null,
    val gataShali: Int,
    val vartamanaShali: Int,
    val gataKali: Int,
    val vartamanaKali: Int,
    val samvatsaraKn: String,
    val ayanaKn: String,
    val rituKn: String,
    val masaKn: String,
    val pakshaKn: String,
    val tithiKn: String,
    val tithiEndLabel: String,
    val varaKn: String,
    val nakshatraKn: String,
    val nakshatraEndLabel: String,
    val yogaKn: String,
    val yogaGv: String,
    val karanaKn: String,
    val karanaGv: String,
    val vishamGv: String,
    val amritaGv: String,
    val lagnaSheshaGv: String,
    val dinamanaHours: Double,
    val segmentHours: Double,
    val rahu: KalaWindow,
    val yamaganda: KalaWindow,
    val gulika: KalaWindow,
    val banners: DayBannerBundle = DayBannerBundle(),
    val whatsappText: String
)

/**
 * Computes traditional Kannada Daily Panchanga (ದೈನಂದಿನ ಪಂಚಾಂಗ) with:
 * - Exact Sooryodaya-based Dinamana/8 Rahu, Yamaganda & Gulika Kala
 * - Ugadi-adjusted Shalivahana Shaka & Kali Yuga eras
 * - Kannada Tithi/Nakshatra end times with ಬೆ/ಮ/ಸಾ/ರಾ/ಮುಂ prefixes
 * - Yoga, Karana, ವಿಷಂ (Varjyam), ಅಮೃ (Amrita Kala), and ಲ, ಶಿ (Sunrise Lagna Shesha) in GG-VV (< 60)
 * - Exact WhatsApp markdown template preserving all underscores and symbols.
 */
object DailyPanchangaEngine {

    // 0=Sun..6=Sat -> 1-indexed segment (1..8) of Dinamana/8
    private val RAHU_SEGMENT = intArrayOf(8, 2, 7, 5, 6, 4, 3)
    private val YAMAGANDA_SEGMENT = intArrayOf(5, 4, 3, 2, 1, 7, 6)
    private val GULIKA_SEGMENT = intArrayOf(7, 6, 5, 4, 3, 2, 1)

    // Classical South Indian Varjyam (ವಿಷಂ) & Amrita Kala (ಅಮೃ) start Ghatis (out of 60)
    private val VARJYAM_START_GHATI = intArrayOf(
        50, 24, 30, 40, 14, 21, 30, 20, 32,
        30, 20, 18, 21, 20, 14, 14, 10, 14,
        20, 24, 20, 10, 10, 18, 16, 24, 30
    )
    private val AMRITA_START_GHATI = intArrayOf(
        42, 48, 54, 52, 38, 35, 54, 44, 56,
        54, 44, 42, 45, 44, 38, 38, 34, 38,
        44, 48, 44, 34, 34, 42, 40, 48, 54
    )

    private val SAMVATSARAS_KN = arrayOf(
        "ಪ್ರಭವ", "ವಿಭವ", "ಶುಕ್ಲ", "ಪ್ರಮೋದೂತ", "ಪ್ರಜೋತ್ಪತ್ತಿ", "ಆಂಗೀರಸ",
        "ಶ್ರೀಮುಖ", "ಭಾವ", "ಯುವ", "ಧಾತು", "ಈಶ್ವರ", "ಬಹುಧಾನ್ಯ",
        "ಪ್ರಮಾಥಿ", "ವಿಕ್ರಮ", "ವೃಷ", "ಚಿತ್ರಭಾನು", "ಸ್ವಭಾನು", "ತಾರಣ",
        "ಪಾರ್ಥಿವ", "ವ್ಯಯ", "ಸರ್ವಜಿತ್", "ಸರ್ವಧಾರಿ", "ವಿರೋಧಿ", "ವಿಕೃತಿ",
        "ಖರ", "ನಂದನ", "ವಿಜಯ", "ಜಯ", "ಮನ್ಮಥ", "ದುರ್ಮುಖಿ",
        "ಹೇವಿಳಂಬಿ", "ವಿಳಂಬಿ", "ವಿಕಾರಿ", "ಶಾರ್ವರಿ", "ಪ್ಲವ", "ಶುಭಕೃತ್",
        "ಶೋಭಕೃತ್", "ಕ್ರೋಧಿ", "ವಿಶ್ವಾವಸು", "ಪರಾಭವ", "ಪ್ಲವಂಗ", "ಕೀಲಕ",
        "ಸೌಮ್ಯ", "ಸಾಧಾರಣ", "ವಿರೋಧಿಕೃತ್", "ಪರಿಧಾವಿ", "ಪ್ರಮಾದೀಚ", "ಆನಂದ",
        "ರಾಕ್ಷಸ", "ನಳ", "ಪಿಂಗಳ", "ಕಾಳಯುಕ್ತ", "ಸಿದ್ಧಾರ್ಥಿ", "ರೌದ್ರ",
        "ದುರ್ಮತಿ", "ದುಂದುಭಿ", "ರುಧಿರೋದ್ಗಾರಿ", "ರಕ್ತಾಕ್ಷಿ", "ಕ್ರೋಧನ", "ಅಕ್ಷಯ"
    )

    private val MASAS_KN = arrayOf(
        "ಚೈತ್ರ", "ವೈಶಾಖ", "ಜ್ಯೇಷ್ಠ", "ಆಷಾಢ",
        "ಶ್ರಾವಣ", "ಭಾದ್ರಪದ", "ಆಶ್ವಯುಜ", "ಕಾರ್ತಿಕ",
        "ಮಾರ್ಗಶಿರ", "ಪುಷ್ಯ", "ಮಾಘ", "ಫಾಲ್ಗುಣ"
    )

    private val RITUS_KN = arrayOf("ವಸಂತ", "ಗ್ರೀಷ್ಮ", "ವರ್ಷಾ", "ಶರದ್", "ಹೇಮಂತ", "ಶಿಶಿರ")

    private val VARAS_KN = arrayOf(
        "ಭಾನುವಾರ", "ಸೋಮವಾರ", "ಮಂಗಳವಾರ", "ಬುಧವಾರ",
        "ಗುರುವಾರ", "ಶುಕ್ರವಾರ", "ಶನಿವಾರ"
    )

    private val TITHIS_KN = arrayOf(
        "ಪ್ರತಿಪತ್", "ದ್ವಿತೀಯಾ", "ತೃತೀಯಾ", "ಚತುರ್ಥೀ", "ಪಂಚಮೀ",
        "ಷಷ್ಠೀ", "ಸಪ್ತಮೀ", "ಅಷ್ಟಮೀ", "ನವಮೀ", "ದಶಮೀ",
        "ಏಕಾದಶೀ", "ದ್ವಾದಶೀ", "ತ್ರಯೋದಶೀ", "ಚತುರ್ದಶೀ", "ಪೂರ್ಣಿಮಾ"
    )

    private val NAKSHATRAS_KN = arrayOf(
        "ಅಶ್ವಿನಿ", "ಭರಣಿ", "ಕೃತ್ತಿಕಾ", "ರೋಹಿಣಿ", "ಮೃಗಶಿರ", "ಆರ್ದ್ರಾ",
        "ಪುನರ್ವಸು", "ಪುಷ್ಯ", "ಆಶ್ಲೇಷ", "ಮಘಾ", "ಪೂರ್ವ ಫಲ್ಗುಣಿ", "ಉತ್ತರ ಫಲ್ಗುಣಿ",
        "ಹಸ್ತ", "ಚಿತ್ರಾ", "ಸ್ವಾತಿ", "ವಿಶಾಖ", "ಅನುರಾಧಾ", "ಜ್ಯೇಷ್ಠ",
        "ಮೂಲ", "ಪೂರ್ವಾಷಾಢ", "ಉತ್ತರಾಷಾಢ", "ಶ್ರವಣ", "ಧನಿಷ್ಠ", "ಶತಭಿಷ",
        "ಪೂರ್ವಾಭಾದ್ರ", "ಉತ್ತರಾಭಾದ್ರ", "ರೇವತಿ"
    )

    private val YOGAS_KN = arrayOf(
        "ವಿಷ್ಕಂಭ", "ಪ್ರೀತಿ", "ಆಯುಷ್ಮಾನ್", "ಸೌಭಾಗ್ಯ", "ಶೋಭನ", "ಅತಿಗಂಡ",
        "ಸುಕರ್ಮ", "ಧೃತಿ", "ಶೂಲ", "ಗಂಡ", "ವೃದ್ಧಿ", "ಧ್ರುವ",
        "ವ್ಯಾಘಾತ", "ಹರ್ಷಣ", "ವಜ್ರ", "ಸಿದ್ಧಿ", "ವ್ಯತೀಪಾತ", "ವರೀಯಾನ್",
        "ಪರಿಘ", "ಶಿವ", "ಸಿದ್ಧ", "ಸಾಧ್ಯ", "ಶುಭ", "ಶುಕ್ಲ",
        "ಬ್ರಹ್ಮ", "ಇಂದ್ರ", "ವೈಧೃತಿ"
    )

    private val MOV_KARANAS_KN = arrayOf("ಬವ", "ಬಾಲವ", "ಕೌಲವ", "ತೈತಿಲ", "ಗರಜ", "ವಣಿಜ", "ವಿಷ್ಟಿ")

    private fun pad2(n: Int): String = n.coerceAtLeast(0).toString().padStart(2, '0')

    fun formatHours12Hyphen(localHours: Double): String {
        val totalMin = (((localHours * 60.0).roundToInt() % 1440) + 1440) % 1440
        val h24 = totalMin / 60
        val m = totalMin % 60
        val h12 = if (h24 % 12 == 0) 12 else h24 % 12
        return "$h12-${pad2(m)}"
    }

    fun kannadaTimePrefix(hour24: Int): String = when (hour24) {
        in 6..11 -> "ಬೆ"
        in 12..15 -> "ಮ"
        in 16..18 -> "ಸಾ"
        in 19..23 -> "ರಾ"
        else -> "ಮುಂ"
    }

    fun formatKannadaClockWithPrefix(localHours: Double): String {
        val totalMin = (((localHours * 60.0).roundToInt() % 1440) + 1440) % 1440
        val h24 = totalMin / 60
        val m = totalMin % 60
        val h12 = if (h24 % 12 == 0) 12 else h24 % 12
        return "${kannadaTimePrefix(h24)} $h12-${pad2(m)}"
    }

    fun formatGhatiVighati(hours: Double): String {
        val safeHours = if (hours.isFinite() && hours > 0.0) hours else 0.0
        val totalVighatis = (safeHours * 150.0).roundToInt() // 1 hr = 2.5 ghati = 150 vighati
        val ghatis = totalVighatis / 60
        val vighatis = totalVighatis % 60 // strictly 0..59
        return "${pad2(ghatis)}-${pad2(vighatis)}"
    }

    fun computeKalaWindows(sunriseHours: Double, sunsetHours: Double, weekday0Sun: Int): Triple<KalaWindow, KalaWindow, KalaWindow> {
        val dow = ((weekday0Sun % 7) + 7) % 7
        val dinamana = (sunsetHours - sunriseHours).coerceAtLeast(0.0)
        val segment = dinamana / 8.0
        fun windowFor(n: Int): KalaWindow {
            val start = sunriseHours + (n - 1) * segment
            val end = sunriseHours + n * segment
            return KalaWindow(
                segmentNumber = n,
                startHours = start,
                endHours = end,
                startLabel = formatHours12Hyphen(start),
                endLabel = formatHours12Hyphen(end)
            )
        }
        return Triple(
            windowFor(RAHU_SEGMENT[dow]),
            windowFor(YAMAGANDA_SEGMENT[dow]),
            windowFor(GULIKA_SEGMENT[dow])
        )
    }

    private fun findBoundaryJd(
        jdOrigin: Double,
        direction: Int,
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

    private fun karanaKnByHalf(half1to60: Int): String = when (half1to60) {
        1 -> "ಕಿಂಸ್ತುಘ್ನ"
        58 -> "ಶಕುನಿ"
        59 -> "ಚತುಷ್ಪಾದ"
        60 -> "ನಾಗ"
        else -> MOV_KARANAS_KN[(half1to60 - 2) % 7]
    }

    private fun tithiKnByAbs(abs1to30: Int): String = when (abs1to30) {
        15 -> "ಪೂರ್ಣಿಮಾ"
        30 -> "ಅಮಾವಾಸ್ಯೆ"
        else -> {
            val pakshaNum = if (abs1to30 <= 15) abs1to30 else abs1to30 - 15
            TITHIS_KN[(pakshaNum - 1).coerceIn(0, 14)]
        }
    }

    private fun resolveEngine(engineId: PanchangaEngineId): PanchangaEngineProvider = when (engineId) {
        PanchangaEngineId.SIDDHANTA -> SiddhantaPanchangaEngine
        PanchangaEngineId.VAKYA -> VakyaPanchangaEngine
        PanchangaEngineId.DRIG -> DrigPanchangaEngine
    }

    fun generate(
        date: CivilDate,
        location: GeoLocation = GeoLocation.BENGALURU,
        ayanamsha: AyanamshaType = AyanamshaType.LAHIRI,
        engineId: PanchangaEngineId = PanchangaEngineId.DRIG,
        monthSystem: PanchangaMonthSystem = PanchangaMonthSystem.AMANTA,
        janmashtamiTradition: JanmashtamiTradition = JanmashtamiTradition.SMARTA
    ): DailyPanchangaResult {
        val engine = resolveEngine(engineId)
        val solar = engine.computeSolarTimes(date, location)
        val sunrise = solar.sunriseLocalHours
        val sunset = solar.sunsetLocalHours
        val sunriseLabel = formatHours12Hyphen(sunrise)
        val sunsetLabel = formatHours12Hyphen(sunset)
        val dinamanaHours = (sunset - sunrise).coerceAtLeast(0.0)
        val dow = date.dayOfWeek()
        val varaKn = VARAS_KN[dow]
        val (rahu, yamaganda, gulika) = computeKalaWindows(sunrise, sunset, dow)
        val lunar = engine.computeLunarTimes(date, location)
        val moonriseLabel = lunar.moonriseLocalHours?.let { formatKannadaClockWithPrefix(it) } ?: "No Moonrise today"
        val moonsetLabel = lunar.moonsetLocalHours?.let { formatKannadaClockWithPrefix(it) } ?: "No Moonset today"
        val nextMoonriseLabel = lunar.nextMoonriseLocalHours?.let { formatKannadaClockWithPrefix(it) }
        val modeFooter = if (monthSystem == PanchangaMonthSystem.SAURAMANA) {
            "${engineId.displayName} · ${monthSystem.displayName}"
        } else {
            engineId.displayName
        }

        // Guard Vākya while 248-row Candravākya table is pending verification
        if (!engine.isVerified) {
            val noticeText = engine.notice ?: "Vākya 248-row Candravākya table pending verified import"
            return DailyPanchangaResult(
                dateIso = date.formatIso(),
                locationName = location.name,
                engineId = engineId,
                engineLabel = engineId.displayName,
                engineVerified = false,
                engineNotice = noticeText,
                monthSystem = monthSystem,
                janmashtamiTradition = janmashtamiTradition,
                sunriseHours = sunrise,
                sunsetHours = sunset,
                sunriseLabel = sunriseLabel,
                sunsetLabel = sunsetLabel,
                lunarTimes = lunar,
                moonriseLabel = moonriseLabel,
                moonsetLabel = moonsetLabel,
                nextMoonriseLabel = nextMoonriseLabel,
                gataShali = 0,
                vartamanaShali = 0,
                gataKali = 0,
                vartamanaKali = 0,
                samvatsaraKn = "",
                ayanaKn = "",
                rituKn = "",
                masaKn = "",
                pakshaKn = "",
                tithiKn = "",
                tithiEndLabel = "",
                varaKn = varaKn,
                nakshatraKn = "",
                nakshatraEndLabel = "",
                yogaKn = "",
                yogaGv = "",
                karanaKn = "",
                karanaGv = "",
                vishamGv = "",
                amritaGv = "",
                lagnaSheshaGv = "",
                dinamanaHours = dinamanaHours,
                segmentHours = dinamanaHours / 8.0,
                rahu = rahu,
                yamaganda = yamaganda,
                gulika = gulika,
                banners = DayBannerBundle(),
                whatsappText = "${location.name} · ${date.formatIso()} ($modeFooter)\n$noticeText"
            )
        }

        val jd0hLocalUt = CivilDate.julianDay(date.year, date.month, date.day, -location.tzOffsetHours)
        val jdSunrise = jd0hLocalUt + sunrise / 24.0

        fun instAt(jd: Double) = engine.computeInstant(jd, location, ayanamsha)
        fun sunAt(jd: Double) = instAt(jd).sunLon
        fun moonAt(jd: Double) = instAt(jd).moonLon

        val sunriseInst = instAt(jdSunrise)
        val sunSid = sunriseInst.sunLon
        val moonSid = sunriseInst.moonLon
        val sunSignIdx = floor(normalize360(sunSid) / 30.0).toInt().coerceIn(0, 11)

        val moonSunDiff = normalize360(moonSid - sunSid)
        val approxNewMoonJd = jdSunrise - (moonSunDiff / 12.190749)
        val newMoonSunSign = floor(normalize360(sunAt(approxNewMoonJd)) / 30.0).toInt().coerceIn(0, 11)
        val amantaMasaIdx = (newMoonSunSign + 1) % 12
        val rituIdx = (amantaMasaIdx / 2).coerceIn(0, 5)

        val gataShali = when {
            date.month <= 2 -> date.year - 79
            date.month >= 5 -> date.year - 78
            amantaMasaIdx == 0 || amantaMasaIdx == 1 -> date.year - 78
            else -> date.year - 79
        }
        val vartamanaShali = gataShali + 1
        val gataKali = gataShali + 3179
        val vartamanaKali = gataKali + 1

        val samvIdx = ((gataShali + 11) % 60 + 60) % 60
        val samvatsaraKn = SAMVATSARAS_KN[samvIdx]
        val isUttarayana = sunSignIdx >= 9 || sunSignIdx <= 2
        val ayanaKn = if (isUttarayana) "ಉತ್ತರಾಯಣ" else "ದಕ್ಷಿಣಾಯನ"
        val rituKn = RITUS_KN[rituIdx]
        val masaKn = if (monthSystem == PanchangaMonthSystem.SAURAMANA) {
            PanchangaMath.SAURAMANA_MONTHS_KN[sunSignIdx]
        } else {
            MASAS_KN[amantaMasaIdx]
        }

        val tithiIndexFn: (Double) -> Int = { jd ->
            val s = instAt(jd)
            floor(normalize360(s.moonLon - s.sunLon) / 12.0).toInt().coerceIn(0, 29)
        }
        val tithiIdx0 = tithiIndexFn(jdSunrise)
        val tithiAbs = tithiIdx0 + 1
        val pakshaKn = if (tithiAbs <= 15) "ಶುಕ್ಲ" else "ಕೃಷ್ಣ"
        val tithiKn = tithiKnByAbs(tithiAbs)
        val jdTithiEnd = findBoundaryJd(jdSunrise, 1, 1.5, 1.0, tithiIndexFn)
        val tithiEndLabel = formatKannadaClockWithPrefix((jdTithiEnd - jd0hLocalUt) * 24.0)

        val nakSpan = 360.0 / 27.0
        val nakIndexFn: (Double) -> Int = { jd ->
            floor(normalize360(moonAt(jd)) / nakSpan).toInt().coerceIn(0, 26)
        }
        val nakIdx0 = nakIndexFn(jdSunrise)
        val nakshatraKn = NAKSHATRAS_KN[nakIdx0]
        val jdNakStart = findBoundaryJd(jdSunrise, -1, 1.5, 1.0, nakIndexFn)
        val jdNakEnd = findBoundaryJd(jdSunrise, 1, 1.5, 1.0, nakIndexFn)
        val nakshatraEndLabel = formatKannadaClockWithPrefix((jdNakEnd - jd0hLocalUt) * 24.0)

        // Evaluate active Tithi & Nakṣatra at exact local Moonrise using the SELECTED engine
        val moonriseTithi: String?
        val moonriseNakshatra: String?
        if (lunar.moonriseJd != null) {
            val mrInst = instAt(lunar.moonriseJd)
            val mrTithiAbs = (floor(normalize360(mrInst.moonLon - mrInst.sunLon) / 12.0).toInt() + 1).coerceIn(1, 30)
            val mrNakIdx = floor(normalize360(mrInst.moonLon) / nakSpan).toInt().coerceIn(0, 26)
            val mrPaksha = if (mrTithiAbs <= 15) "ಶುಕ್ಲ" else "ಕೃಷ್ಣ"
            moonriseTithi = "$mrPaksha ${tithiKnByAbs(mrTithiAbs)}"
            moonriseNakshatra = NAKSHATRAS_KN[mrNakIdx]
        } else {
            moonriseTithi = null
            moonriseNakshatra = null
        }

        val yogaIndexFn: (Double) -> Int = { jd ->
            val s = instAt(jd)
            floor(normalize360(s.sunLon + s.moonLon) / nakSpan).toInt().coerceIn(0, 26)
        }
        val yogaKn = YOGAS_KN[yogaIndexFn(jdSunrise)]
        val jdYogaEnd = findBoundaryJd(jdSunrise, 1, 1.5, 1.0, yogaIndexFn)
        val yogaGv = formatGhatiVighati(((jdYogaEnd - jdSunrise) * 24.0).coerceAtLeast(0.0))

        val karanaIndexFn: (Double) -> Int = { jd ->
            val s = instAt(jd)
            floor(normalize360(s.moonLon - s.sunLon) / 6.0).toInt().coerceIn(0, 59)
        }
        val karanaIdx0 = karanaIndexFn(jdSunrise)
        val karanaKn = karanaKnByHalf(karanaIdx0 + 1)
        val jdKaranaEnd = findBoundaryJd(jdSunrise, 1, 1.0, 0.5, karanaIndexFn)
        val karanaGv = formatGhatiVighati(((jdKaranaEnd - jdSunrise) * 24.0).coerceAtLeast(0.0))

        val nakDurDays = (jdNakEnd - jdNakStart).coerceAtLeast(0.5)
        val nextNakIdx0 = (nakIdx0 + 1) % 27
        val jdNextNakEnd = findBoundaryJd(jdNakEnd + 0.002, 1, 1.5, 1.0, nakIndexFn)
        val nextNakDurDays = (jdNextNakEnd - jdNakEnd).coerceAtLeast(0.5)

        fun resolveGhatiOffsetHours(table: IntArray): Double {
            val currStartJd = jdNakStart + nakDurDays * (table[nakIdx0] / 60.0)
            if (currStartJd >= jdSunrise) {
                return (currStartJd - jdSunrise) * 24.0
            }
            val nextStartJd = jdNakEnd + nextNakDurDays * (table[nextNakIdx0] / 60.0)
            return ((nextStartJd - jdSunrise) * 24.0).coerceAtLeast(0.0)
        }

        val vishamGv = formatGhatiVighati(resolveGhatiOffsetHours(VARJYAM_START_GHATI))
        val amritaGv = formatGhatiVighati(resolveGhatiOffsetHours(AMRITA_START_GHATI))

        val lagnaSignIndexFn: (Double) -> Int = { jd ->
            val ch = EphemerisEngine.computePlacidusChart(EphemerisEngine.computePlanetarySnapshot(jd, ayanamsha), location.latitude, location.longitude)
            val offset = if (engineId == PanchangaEngineId.SIDDHANTA) sunriseInst.ayanamsha - ch.snapshot.ayanamshaDeg else 0.0
            floor(normalize360(ch.ascendantSidereal - offset) / 30.0).toInt().coerceIn(0, 11)
        }
        val jdLagnaEnd = findBoundaryJd(jdSunrise, 1, 0.25, 0.25, lagnaSignIndexFn)
        val lagnaSheshaGv = formatGhatiVighati(((jdLagnaEnd - jdSunrise) * 24.0).coerceAtLeast(0.0))

        val banners = PanchangaFestivalEngine.evaluateDay(date, engine, location, ayanamsha, janmashtamiTradition)
        val bannerSummary = banners.summaryTextForShare()
        val moonriseRelevant = banners.tier2.any { it.id == "sankashtahara" || it.id == "angaraka_sankashtahara" } ||
            banners.tier1.any { it.id == "janmashtami" }

        val lines = mutableListOf(
            "🔯ಶ್ರೀಮಾತಾ🔯",
            "🕉 ಶ್ರೀ ಶುಭಮಸ್ತು 🕉",
            "_ಮಂಗಳಂದಿಶತುಮೇ ವಿನಾಯಕೋ_ ",
            "_ಮಂಗಳಂದಿಶತುಮೇ ಸರಸ್ವತೀ |_",
            "_ಮಂಗಳಂದಿಶತುಮೇ ಮಹೇಶ್ವರೋ_ ",
            "_ಮಂಗಳಂದಿಶತುಮೇ ಮಹೇಶ್ವರೀ ||_",
            "",
            "_ತಿಥಿವಾರಂ ಚ ನಕ್ಷತ್ರಂ_",
            "_ಯೋಗಂ ಚ  ಕರಣಂ ತಥಾ_|",
            "_ಏತತ್ಪಂಚ ಶುಭಂ ಚೈವ_",
            "_ಪಂಚಾಂಗಂ ಶುದ್ಧಿ ಮದ್ಭವೇತ್_||",
            "",
            "_${location.name}_ · ${date.formatIso()} ($modeFooter)",
            "ಸೂ-ಉ (*$sunriseLabel*)",
            "ಸೂ-ಅ (*$sunsetLabel*)"
        )
        if (moonriseRelevant && lunar.moonriseLocalHours != null) {
            lines.add("ಚಂದ್ರೋದಯ (*$moonriseLabel*) · _Local sighting time_")
        }
        lines.add("")
        lines.add("ಶ್ರೀ ಮನ್ನೃಪ ಶಾಲಿವಾಹನ ಶಕವರ್ಷ ಗತಶಾಲಿ ($gataShali) ವರ್ತಮಾನಶಾಲಿ ($vartamanaShali) ಗತಕಲಿ ($gataKali) ವರ್ತಮಾನಕಲಿ ($vartamanaKali) ಸ್ವಸ್ತಿ ಶ್ರೀಮತು ಶ್ರೀ $samvatsaraKn ನಾಮ ಸಂವತ್ಸರ $ayanaKn $rituKn ಋತು $masaKn ಮಾಸ $pakshaKn ಪಕ್ಷ *$tithiKn ($tithiEndLabel)* *$varaKn* *$nakshatraKn ($nakshatraEndLabel)* *$yogaKn ($yogaGv)* *$karanaKn ($karanaGv)* *ವಿಷಂ ($vishamGv)* *ಅಮೃ ($amritaGv)* *ಲ, ಶಿ ($lagnaSheshaGv)*")
        if (bannerSummary.isNotBlank()) {
            lines.add("")
            lines.add(bannerSummary)
        }
        lines.addAll(listOf(
            "",
            "_ತಿಥೇಶ್ಚಶ್ರಿಯಮಾಪ್ನೋತಿ ವಾರಾದಾಯುಷ್ಯವರ್ಧನಂ | ನಕ್ಷತ್ರಾಧ್ಧರತೇಪಾಪಂ ಯೋಗಾದ್ರೋಗನಿವಾರಣಂ | ಕರಣಾತ್ಕಾರ್ಯಸಿದ್ಧಿಶ್ಚ ಪಂಚಾಂಗ ಫಲಮುತ್ತಮಂ || ಏತೇಷಾಂ ಶ್ರವಣಾನ್ನಿತ್ಯಂ ಗಂಗಾಸ್ನಾನಫಲಂ ಲಭೇತ್ ||_ ",
            "",
            "_ರಾಹುಕಾಲ *${rahu.startLabel} - ${rahu.endLabel}*,_",
            "_ಯಮಗಂಡಕಾಲ *${yamaganda.startLabel} - ${yamaganda.endLabel}*,_  ",
            "_ಗುಳಿಕಕಾಲ *${gulika.startLabel} - ${gulika.endLabel}*,_",
            "",
            "_ಸರ್ವಾಬಾಧಾ ವಿನಿರ್ಮುಕ್ತೋ ಧನಧಾನ್ಯ ಸಮನ್ವಿತಃ |_ _ಮನುಷ್ಯೋಮತ್ಪ್ರಸಾದೇನ ಭವಿಷ್ಯತಿ ನ ಸಂಶಯಃ ||_",
            "",
            "_|| ಕಲ್ಯಾಣಮಸ್ತು ||_",
            "_${modeFooter}_"
        ))

        return DailyPanchangaResult(
            dateIso = date.formatIso(),
            locationName = location.name,
            engineId = engineId,
            engineLabel = engineId.displayName,
            engineVerified = true,
            engineNotice = null,
            monthSystem = monthSystem,
            janmashtamiTradition = janmashtamiTradition,
            sunriseHours = sunrise,
            sunsetHours = sunset,
            sunriseLabel = sunriseLabel,
            sunsetLabel = sunsetLabel,
            lunarTimes = lunar,
            moonriseLabel = moonriseLabel,
            moonsetLabel = moonsetLabel,
            nextMoonriseLabel = nextMoonriseLabel,
            moonriseTithi = moonriseTithi,
            moonriseNakshatra = moonriseNakshatra,
            gataShali = gataShali,
            vartamanaShali = vartamanaShali,
            gataKali = gataKali,
            vartamanaKali = vartamanaKali,
            samvatsaraKn = samvatsaraKn,
            ayanaKn = ayanaKn,
            rituKn = rituKn,
            masaKn = masaKn,
            pakshaKn = pakshaKn,
            tithiKn = tithiKn,
            tithiEndLabel = tithiEndLabel,
            varaKn = varaKn,
            nakshatraKn = nakshatraKn,
            nakshatraEndLabel = nakshatraEndLabel,
            yogaKn = yogaKn,
            yogaGv = yogaGv,
            karanaKn = karanaKn,
            karanaGv = karanaGv,
            vishamGv = vishamGv,
            amritaGv = amritaGv,
            lagnaSheshaGv = lagnaSheshaGv,
            dinamanaHours = dinamanaHours,
            segmentHours = dinamanaHours / 8.0,
            rahu = rahu,
            yamaganda = yamaganda,
            gulika = gulika,
            banners = banners,
            whatsappText = lines.joinToString("\n")
        )
    }
}
