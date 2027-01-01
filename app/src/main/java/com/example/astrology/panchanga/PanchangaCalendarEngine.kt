package com.example.astrology.panchanga

import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.GeoLocation
import kotlin.math.floor
import kotlin.math.roundToInt

data class CalendarMarker(
    val kind: String,
    val glyph: String,
    val title: String
)

data class CalendarFestivalTag(
    val id: String,
    val tier: Int,
    val shortTitle: String,
    val fullTitle: String,
    val subtitle: String = "",
    val moonriseLabel: String? = null
)

data class CalendarAnadhyayanaRun(
    val startIso: String,
    val endIso: String,
    val day: Int,
    val runLen: Int,
    val label: String,
    val triggerTithis: List<String>
)

data class CalendarDayCell(
    val dateIso: String,
    val day: Int,
    val dow: Int,
    val shortCode: String,
    val tithiLabel: String,
    val nakshatraLabel: String,
    val amantaMasaIdx: Int = 0,
    val sunSign: Int = 0,
    val isSankranti: Boolean = false,
    val moonriseLabel: String? = null,
    val festivals: List<CalendarFestivalTag> = emptyList(),
    val markers: List<CalendarMarker> = emptyList(),
    val anadhyayanaLabel: String? = null,
    val tags: List<String> = emptyList()
)

data class MonthHighlights(
    val festivals: List<Pair<CalendarDayCell, CalendarFestivalTag>> = emptyList(),
    val ekadashis: List<Pair<CalendarDayCell, CalendarFestivalTag>> = emptyList(),
    val pradoshas: List<Pair<CalendarDayCell, CalendarFestivalTag>> = emptyList(),
    val sankashtaharas: List<Pair<CalendarDayCell, CalendarFestivalTag>> = emptyList(),
    val parvas: List<Pair<CalendarDayCell, String>> = emptyList(),
    val sankrantis: List<CalendarDayCell> = emptyList(),
    val anadhyayanaRuns: List<CalendarAnadhyayanaRun> = emptyList()
)

data class MonthCalendarGrid(
    val cacheKey: String,
    val year: Int,
    val month: Int,
    val firstWeekday: Int,
    val totalDays: Int,
    val engineId: PanchangaEngineId,
    val engineVerified: Boolean,
    val engineNotice: String?,
    val monthSystem: PanchangaMonthSystem,
    val tradition: JanmashtamiTradition,
    val gregTitle: String,
    val overlapLabel: String,
    val samvLine: String,
    val lunarCallCount: Int,
    val fromCache: Boolean,
    val days: List<CalendarDayCell>,
    val highlights: MonthHighlights
)

/**
 * Two-pass cached Karnataka Wall-Calendar (Kāladarśaka) engine for Android.
 * Computes Moonrise during the grid pass ONLY on candidate Kṛṣṇa Caturthī / Aṣṭamī days.
 */
object PanchangaCalendarEngine {
    private val cache = mutableMapOf<String, MonthCalendarGrid>()

    private val GREG_MONTHS = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val TITHI_SHORT = arrayOf(
        "Pr.", "Dv.", "Tṛ.", "Ca.", "Pa.", "Ṣa.", "Sa.", "Aṣ.", "Na.", "Da.",
        "Ek.", "Dvā.", "Tr.", "Ca.d.", "Pū.",
        "Pr.", "Dv.", "Tṛ.", "Ca.", "Pa.", "Ṣa.", "Sa.", "Aṣ.", "Na.", "Da.",
        "Ek.", "Dvā.", "Tr.", "Ca.d.", "Am."
    )
    private val TITHI_FULL = arrayOf(
        "Pratipadā", "Dvitīyā", "Tṛtīyā", "Caturthī", "Pañcamī",
        "Ṣaṣṭhī", "Saptamī", "Aṣṭamī", "Navamī", "Daśamī",
        "Ekādaśī", "Dvādaśī", "Trayodaśī", "Caturdaśī", "Pūrṇimā",
        "Pratipadā", "Dvitīyā", "Tṛtīyā", "Caturthī", "Pañcamī",
        "Ṣaṣṭhī", "Saptamī", "Aṣṭamī", "Navamī", "Daśamī",
        "Ekādaśī", "Dvādaśī", "Trayodaśī", "Caturdaśī", "Amāvāsyā"
    )
    private val NAK_SHORT = arrayOf(
        "Aśvinī", "Bharaṇī", "Kṛttikā", "Rohiṇī", "Mṛgaśira", "Ārdrā",
        "Punarvasu", "Puṣya", "Āśleṣā", "Maghā", "P.Phalgunī", "U.Phalgunī",
        "Hasta", "Citrā", "Svāti", "Viśākhā", "Anurādhā", "Jyeṣṭhā",
        "Mūla", "P.Āṣāḍhā", "U.Āṣāḍhā", "Śravaṇa", "Dhaniṣṭhā", "Śatabhiṣa",
        "P.Bhādra", "U.Bhādra", "Revatī"
    )
    private val AMANTA_MASAS = arrayOf(
        "Caitra", "Vaiśākha", "Jyeṣṭha", "Āṣāḍha",
        "Śrāvaṇa", "Bhādrapada", "Āśvayuja", "Kārtika",
        "Mārgaśira", "Puṣya", "Māgha", "Phālguṇa"
    )
    private val RITUS = arrayOf("Vasanta", "Grīṣma", "Varṣā", "Śarad", "Hemanta", "Śiśira")
    private val SAMVATSARAS = arrayOf(
        "Prabhava", "Vibhava", "Śukla", "Pramodūta", "Prajotpatti", "Āṅgīrasa",
        "Śrīmukha", "Bhāva", "Yuva", "Dhātu", "Īśvara", "Bahudhānya",
        "Pramāthi", "Vikrama", "Vṛṣa", "Citrabhānu", "Svabhānu", "Tāraṇa",
        "Pārthiva", "Vyaya", "Sarvajit", "Sarvadhārī", "Virodhi", "Vikṛti",
        "Khara", "Nandana", "Vijaya", "Jaya", "Manmatha", "Durmukhi",
        "Heviḷambi", "Viḷambi", "Vikāri", "Śārvari", "Plava", "Śubhakṛt",
        "Śobhakṛt", "Krodhi", "Viśvāvasu", "Parābhava", "Plavaṅga", "Kīlaka",
        "Saumya", "Sādhāraṇa", "Virodhikṛt", "Paridhāvi", "Pramādīca", "Ānanda",
        "Rākṣasa", "Naḷa", "Piṅgaḷa", "Kāḷayukta", "Siddhārthi", "Raudra",
        "Durmati", "Dundubhi", "Rudhirodgāri", "Raktākṣi", "Krodhana", "Akṣaya"
    )
    private val ANADHYAYANA_TITHIS = setOf(1, 8, 14, 15, 16, 23, 29, 30)
    private val YUGADI_KEYS = setOf("0:1", "1:3", "7:9", "10:15", "5:28")

    private data class FastDay(
        val date: CivilDate,
        val dow: Int,
        val solar: PanchangaSolarTimes,
        val lunar: PanchangaLunarTimes?,
        val sunSign: Int,
        val amantaMasaIdx: Int,
        val isAdhikaMasa: Boolean,
        val tithiSr: Int,
        val tithiSs: Int,
        val tithiPrad: Int,
        val tithiNish: Int,
        val nakSr: Int,
        val mrTithi: Int?,
        val mrNak: Int?,
        var isSankranti: Boolean = false,
        var isAnadhyayana: Boolean = false,
        val tags: MutableList<String> = mutableListOf()
    )

    fun buildCacheKey(
        engineId: PanchangaEngineId,
        tradition: JanmashtamiTradition,
        monthSystem: PanchangaMonthSystem,
        year: Int,
        month: Int,
        location: GeoLocation
    ): String {
        val ym = "$year-${month.toString().padStart(2, '0')}"
        val lat = String.format(java.util.Locale.US, "%.2f", location.latitude)
        val lon = String.format(java.util.Locale.US, "%.2f", location.longitude)
        return "${engineId.key}_${tradition.key}_${monthSystem.key}_${ym}_${lat}_$lon"
    }

    private fun fmtTime(localHours: Double?): String? {
        if (localHours == null || !localHours.isFinite()) return null
        val totalMin = (((localHours * 60.0).roundToInt() % 1440) + 1440) % 1440
        val h24 = totalMin / 60
        val m = totalMin % 60
        val h12 = if (h24 % 12 == 0) 12 else h24 % 12
        val suf = if (h24 < 12) "AM" else "PM"
        return "$h12:${m.toString().padStart(2, '0')} $suf"
    }

    private fun daysInMonth(year: Int, month1to12: Int): Int {
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        cal.set(year, month1to12 - 1, 1)
        return cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
    }

    private fun tithiAbs(inst: PanchangaInstant): Int =
        (floor(PanchangaMath.norm360(inst.moonLon - inst.sunLon) / 12.0).toInt() + 1).coerceIn(1, 30)

    private fun nakIdx(inst: PanchangaInstant): Int =
        floor(PanchangaMath.norm360(inst.moonLon) / (360.0 / 27.0)).toInt().coerceIn(0, 26)

    private fun sunSign(inst: PanchangaInstant): Int =
        floor(PanchangaMath.norm360(inst.sunLon) / 30.0).toInt().coerceIn(0, 11)

    fun clearCache() = cache.clear()

    fun getMonthGrid(
        year: Int,
        month: Int,
        location: GeoLocation = GeoLocation.BENGALURU,
        ayanamsha: AyanamshaType = AyanamshaType.LAHIRI,
        engineId: PanchangaEngineId = PanchangaEngineId.DRIG,
        monthSystem: PanchangaMonthSystem = PanchangaMonthSystem.AMANTA,
        tradition: JanmashtamiTradition = JanmashtamiTradition.SMARTA
    ): MonthCalendarGrid {
        val key = buildCacheKey(engineId, tradition, monthSystem, year, month, location)
        cache[key]?.let { return it.copy(fromCache = true) }

        val engine: PanchangaEngineProvider = when (engineId) {
            PanchangaEngineId.SIDDHANTA -> SiddhantaPanchangaEngine
            PanchangaEngineId.VAKYA -> VakyaPanchangaEngine
            PanchangaEngineId.DRIG -> DrigPanchangaEngine
        }
        val totalDays = daysInMonth(year, month)
        val firstDate = CivilDate(year, month, 1)
        val gregTitle = "${GREG_MONTHS[month - 1]} $year"

        if (!engine.isVerified) {
            val pending = MonthCalendarGrid(
                cacheKey = key,
                year = year,
                month = month,
                firstWeekday = firstDate.dayOfWeek(),
                totalDays = totalDays,
                engineId = engineId,
                engineVerified = false,
                engineNotice = engine.notice ?: "Vākya 248-row Candravākya table pending verified import",
                monthSystem = monthSystem,
                tradition = tradition,
                gregTitle = gregTitle,
                overlapLabel = "",
                samvLine = "",
                lunarCallCount = 0,
                fromCache = false,
                days = (1..totalDays).map { d ->
                    val cd = CivilDate(year, month, d)
                    CalendarDayCell(cd.formatIso(), d, cd.dayOfWeek(), "", "", "")
                },
                highlights = MonthHighlights()
            )
            cache[key] = pending
            return pending
        }

        var lunarCalls = 0
        val snaps = (-3..(totalDays + 3)).map { offset ->
            val cd = firstDate.plusDays(offset)
            val solar = engine.computeSolarTimes(cd, location)
            val jd0 = CivilDate.julianDay(cd.year, cd.month, cd.day, -location.tzOffsetHours)
            val jdSr = jd0 + solar.sunriseLocalHours / 24.0
            val jdSs = jd0 + solar.sunsetLocalHours / 24.0
            val sr = engine.computeInstant(jdSr, location, ayanamsha)
            val ss = engine.computeInstant(jdSs, location, ayanamsha)
            val prad = engine.computeInstant(jdSs + 36.0 / 1440.0, location, ayanamsha)
            val nish = engine.computeInstant(jdSs + (24.0 - solar.sunsetLocalHours + solar.sunriseLocalHours) / 48.0, location, ayanamsha)
            val tSr = tithiAbs(sr)
            val tSs = tithiAbs(ss)
            val tNish = tithiAbs(nish)
            val diff = PanchangaMath.norm360(sr.moonLon - sr.sunLon)
            val prevNm = jdSr - diff / 12.190749
            val prevSign = sunSign(engine.computeInstant(prevNm, location, ayanamsha))
            val nextSign = sunSign(engine.computeInstant(prevNm + 29.53059, location, ayanamsha))
            val isCandidate = tSr == 19 || tSs == 19 || tNish == 19 || tSr == 23 || tSs == 23 || tNish == 23
            var lunar: PanchangaLunarTimes? = null
            var mrT: Int? = null
            var mrN: Int? = null
            if (isCandidate) {
                lunarCalls++
                lunar = engine.computeLunarTimes(cd, location)
                lunar.moonriseJd?.let { mrJd ->
                    val mrInst = engine.computeInstant(mrJd, location, ayanamsha)
                    mrT = tithiAbs(mrInst)
                    mrN = nakIdx(mrInst)
                }
            }
            FastDay(
                date = cd, dow = cd.dayOfWeek(), solar = solar, lunar = lunar,
                sunSign = sunSign(sr), amantaMasaIdx = (prevSign + 1) % 12,
                isAdhikaMasa = prevSign == nextSign,
                tithiSr = tSr, tithiSs = tSs, tithiPrad = tithiAbs(prad), tithiNish = tNish,
                nakSr = nakIdx(sr), mrTithi = mrT, mrNak = mrN
            )
        }

        for (i in 0 until snaps.lastIndex) {
            snaps[i].isSankranti = snaps[i].sunSign != snaps[i + 1].sunSign
            snaps[i].isAnadhyayana = ANADHYAYANA_TITHIS.contains(snaps[i].tithiSr) || snaps[i].isSankranti
            if (!snaps[i].isAdhikaMasa && YUGADI_KEYS.contains("${snaps[i].amantaMasaIdx}:${snaps[i].tithiSr}")) snaps[i].tags.add("Yugādi")
            if (snaps[i].isSankranti) snaps[i].tags.add("Saṅkrānti")
        }

        val cells = mutableListOf<CalendarDayCell>()
        val hlFest = mutableListOf<Pair<CalendarDayCell, CalendarFestivalTag>>()
        val hlEk = mutableListOf<Pair<CalendarDayCell, CalendarFestivalTag>>()
        val hlPrad = mutableListOf<Pair<CalendarDayCell, CalendarFestivalTag>>()
        val hlSank = mutableListOf<Pair<CalendarDayCell, CalendarFestivalTag>>()
        val hlParva = mutableListOf<Pair<CalendarDayCell, String>>()
        val hlSankranti = mutableListOf<CalendarDayCell>()
        val hlAna = mutableListOf<CalendarAnadhyayanaRun>()
        val seenRuns = mutableSetOf<String>()
        val amantaSet = linkedSetOf<Int>()
        val solarSet = linkedSetOf<Int>()

        for (d in 1..totalDays) {
            val idx = d + 2
            val prev = snaps[idx - 1]
            val curr = snaps[idx]
            val next = snaps[idx + 1]
            amantaSet.add(curr.amantaMasaIdx)
            solarSet.add(curr.sunSign)
            val fests = mutableListOf<CalendarFestivalTag>()
            val markers = mutableListOf<CalendarMarker>()

            val isUgadi = (curr.amantaMasaIdx == 0 && !curr.isAdhikaMasa && curr.tithiSr == 1) ||
                ((curr.amantaMasaIdx == 11 || curr.amantaMasaIdx == 0) && next.amantaMasaIdx == 0 && !next.isAdhikaMasa && curr.tithiSr == 30 && next.tithiSr == 2)
            if (isUgadi) {
                fests.add(CalendarFestivalTag("ugadi", 1, "Ugadi", "Chandramana Ugadi"))
                markers.add(CalendarMarker("major", "★", "Ugadi"))
            }
            if ((curr.amantaMasaIdx == 4 && !curr.isAdhikaMasa) || curr.sunSign == 4) {
                val spanNext = (curr.lunar?.moonriseJd == null || (curr.lunar.moonriseLocalHours ?: 0.0) < curr.solar.sunsetLocalHours) &&
                    next.lunar?.moonriseJd != null && (next.lunar.moonriseLocalHours ?: 24.0) < next.solar.sunriseLocalHours
                val nightMrT = if (spanNext) next.mrTithi else curr.mrTithi
                val nightMrN = if (spanNext) next.mrNak else curr.mrNak
                val nightMrH = if (spanNext) next.lunar?.moonriseLocalHours else curr.lunar?.moonriseLocalHours
                val sub = when (tradition) {
                    JanmashtamiTradition.SMARTA -> if (curr.amantaMasaIdx == 4 && !curr.isAdhikaMasa && (curr.tithiNish == 23 || (curr.tithiSr == 23 && prev.tithiNish != 23 && next.tithiNish != 23))) "Smārta" else null
                    JanmashtamiTradition.VAISHNAVA -> if (curr.amantaMasaIdx == 4 && !curr.isAdhikaMasa && curr.tithiSr == 23) "Vaiṣṇava" else null
                    JanmashtamiTradition.MADHVA_UDUPI -> if (curr.sunSign == 4 && nightMrT == 23 && (nightMrN == 3 || prev.mrTithi != 23)) "Mādhva–Udupi" else null
                }
                if (sub != null) {
                    fests.add(CalendarFestivalTag("janmashtami", 1, "Janmashtami", "Sri Krishna Janmashtami", sub, fmtTime(nightMrH)))
                    markers.add(CalendarMarker("major", "★", "Janmashtami"))
                }
            }
            if (curr.amantaMasaIdx == 6 && !curr.isAdhikaMasa && curr.tithiSr == 1) {
                fests.add(CalendarFestivalTag("navaratri_start", 1, "Navaratri", "Śārada Navaratri Begins"))
                markers.add(CalendarMarker("major", "★", "Navaratri"))
            }
            if (curr.amantaMasaIdx == 6 && !curr.isAdhikaMasa && curr.tithiSr == 10) {
                fests.add(CalendarFestivalTag("vijayadashami", 1, "Vijayadashami", "Vijayadashami"))
                markers.add(CalendarMarker("major", "★", "Vijayadashami"))
            }
            if (curr.amantaMasaIdx == 6 && !curr.isAdhikaMasa && curr.tithiPrad == 30) {
                fests.add(CalendarFestivalTag("deepavali", 1, "Deepavali", "Deepavali (Lakshmi Puja)"))
                markers.add(CalendarMarker("major", "★", "Deepavali"))
            }
            if (curr.amantaMasaIdx == 10 && !curr.isAdhikaMasa && curr.tithiNish == 29) {
                fests.add(CalendarFestivalTag("mahashivaratri", 1, "Maha Shivaratri", "Mahashivaratri"))
                markers.add(CalendarMarker("major", "★", "Mahashivaratri"))
            }
            if ((curr.tithiSr == 11 && prev.tithiSr != 11) || (curr.tithiSr == 26 && prev.tithiSr != 26)) {
                val isSh = curr.tithiSr == 11
                fests.add(CalendarFestivalTag(if (isSh) "ekadashi_shukla" else "ekadashi_krishna", 1, "Ekādaśī", if (isSh) "Śukla Ekādaśī" else "Kṛṣṇa Ekādaśī"))
                markers.add(CalendarMarker("ekadashi", "◆", "Ekādaśī"))
            }
            if (curr.mrTithi == 19) {
                val isTue = curr.dow == 2
                val mrLbl = fmtTime(curr.lunar?.moonriseLocalHours)
                fests.add(CalendarFestivalTag(if (isTue) "angaraka_sankashtahara" else "sankashtahara", 2, if (isTue) "Aṅgāraka" else "Saṅkaṣṭahara", if (isTue) "Aṅgāraka Saṅkaṣṭahara Chaturthi" else "Sankashtahara Chaturthi", "", mrLbl))
                markers.add(CalendarMarker("sankashtahara", "☾", "Sankashtahara"))
            }
            if (curr.tithiPrad == 13 || curr.tithiPrad == 28) {
                fests.add(CalendarFestivalTag("pradosha", 2, "Pradoṣa", "Pradoṣa Vrata"))
            }
            if (curr.tithiSr == 30) markers.add(CalendarMarker("amavasya", "●", "Amāvāsyā"))
            else if (curr.tithiSr == 15) markers.add(CalendarMarker("purnima", "○", "Pūrṇimā"))
            if (curr.isSankranti) markers.add(CalendarMarker("sankranti", "✦", "Sūrya Saṅkrānti"))

            var anaLabel: String? = null
            if (curr.isAnadhyayana) {
                var lo = idx
                var hi = idx
                while (lo > 0 && snaps[lo - 1].isAnadhyayana) lo--
                while (hi < snaps.lastIndex && snaps[hi + 1].isAnadhyayana) hi++
                val len = hi - lo + 1
                anaLabel = when {
                    len <= 1 -> "Anadhyayana"
                    len == 2 -> "Anadhyayana Dwaya"
                    len == 3 -> "Anadhyayana Traya"
                    else -> "Anadhyayana Chatushtaya${if (len > 4) " (${len}d)" else ""}"
                }
                markers.add(CalendarMarker("anadhyayana", "▪", anaLabel))
                val sIso = snaps[lo].date.formatIso()
                if (seenRuns.add(sIso)) {
                    hlAna.add(CalendarAnadhyayanaRun(sIso, snaps[hi].date.formatIso(), d, len, anaLabel, snaps.subList(lo, hi + 1).map { TITHI_FULL[it.tithiSr - 1] }.distinct()))
                }
            }

            val pakshaCode = if (curr.tithiSr <= 15) "Śu." else "Kṛ."
            val shortCode = when (curr.tithiSr) {
                15 -> "Pūr."
                30 -> "Amā."
                else -> "$pakshaCode${TITHI_SHORT[curr.tithiSr - 1]}"
            }
            val tFull = TITHI_FULL[curr.tithiSr - 1]
            val tLabel = if (curr.tithiSr == 15 || curr.tithiSr == 30) tFull else "${if (curr.tithiSr <= 15) "Śukla" else "Kṛṣṇa"} $tFull"
            val cell = CalendarDayCell(
                dateIso = curr.date.formatIso(), day = d, dow = curr.dow,
                shortCode = shortCode, tithiLabel = tLabel, nakshatraLabel = NAK_SHORT[curr.nakSr],
                amantaMasaIdx = curr.amantaMasaIdx, sunSign = curr.sunSign, isSankranti = curr.isSankranti,
                moonriseLabel = fmtTime(curr.lunar?.moonriseLocalHours),
                festivals = fests, markers = markers, anadhyayanaLabel = anaLabel, tags = curr.tags
            )
            cells.add(cell)

            fests.forEach { f ->
                when (f.id) {
                    "ekadashi_shukla", "ekadashi_krishna" -> hlEk.add(cell to f)
                    "pradosha" -> hlPrad.add(cell to f)
                    "sankashtahara", "angaraka_sankashtahara" -> hlSank.add(cell to f)
                    else -> hlFest.add(cell to f)
                }
            }
            if (curr.tithiSr == 30) hlParva.add(cell to "● Amāvāsyā")
            else if (curr.tithiSr == 15) hlParva.add(cell to "○ Pūrṇimā")
            if (curr.isSankranti) hlSankranti.add(cell)
        }

        val mid = cells[(cells.size / 2).coerceIn(0, cells.lastIndex)]
        val gataShali = when {
            month <= 2 -> year - 79
            month >= 5 -> year - 78
            mid.amantaMasaIdx == 0 || mid.amantaMasaIdx == 1 -> year - 78
            else -> year - 79
        }
        val samv = SAMVATSARAS[((gataShali + 11) % 60 + 60) % 60]
        val ayana = if (mid.sunSign >= 9 || mid.sunSign <= 2) "Uttarāyaṇa" else "Dakṣiṇāyana"
        val ritu = RITUS[(mid.amantaMasaIdx / 2).coerceIn(0, 5)]
        val overlap = if (monthSystem == PanchangaMonthSystem.SAURAMANA) {
            solarSet.joinToString(" – ") { PanchangaMath.SAURAMANA_MONTHS_EN[it] }
        } else {
            amantaSet.joinToString(" – ") { AMANTA_MASAS[it] }
        }

        val grid = MonthCalendarGrid(
            cacheKey = key, year = year, month = month, firstWeekday = firstDate.dayOfWeek(),
            totalDays = totalDays, engineId = engineId, engineVerified = true, engineNotice = null,
            monthSystem = monthSystem, tradition = tradition, gregTitle = gregTitle,
            overlapLabel = overlap, samvLine = "$samv · $ayana · $ritu",
            lunarCallCount = lunarCalls, fromCache = false, days = cells,
            highlights = MonthHighlights(hlFest, hlEk, hlPrad, hlSank, hlParva, hlSankranti, hlAna)
        )
        cache[key] = grid
        return grid
    }
}
