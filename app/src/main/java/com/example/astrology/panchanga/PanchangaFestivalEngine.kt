package com.example.astrology.panchanga

import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.GeoLocation
import kotlin.math.floor
import kotlin.math.roundToInt

data class FestivalBannerItem(
    val id: String,
    val tier: Int,
    val category: String,
    val title: String,
    val titleKn: String,
    val titleTe: String,
    val titleSa: String,
    val subtitle: String,
    val ruleNote: String
)

data class AnadhyayanaBanner(
    val id: String,
    val count: Int,
    val title: String,
    val subtitle: String,
    val triggerTithis: List<String>,
    val tags: List<String>,
    val ruleNote: String
)

data class DayBannerBundle(
    val tier1: List<FestivalBannerItem> = emptyList(),
    val tier2: List<FestivalBannerItem> = emptyList(),
    val anadhyayana: AnadhyayanaBanner? = null
) {
    val isEmpty: Boolean get() = tier1.isEmpty() && tier2.isEmpty() && anadhyayana == null

    fun summaryTextForShare(): String {
        val lines = mutableListOf<String>()
        tier1.forEach { lines.add("• *${it.title}*${if (it.subtitle.isNotBlank()) " (${it.subtitle})" else ""}") }
        tier2.forEach { lines.add("• ${it.title}${if (it.subtitle.isNotBlank()) " (${it.subtitle})" else ""}") }
        anadhyayana?.let { lines.add("• ${it.title}: ${it.subtitle}") }
        return lines.joinToString("\n")
    }
}

/**
 * 3-Tier Festival, Vrata & Anadhyayana Banner Engine (Android mirror).
 * Evaluates over D-1 / D / D+1 (and D-3..D+3 for Anadhyayana clustering).
 */
object PanchangaFestivalEngine {
    private val TITHI_NAMES_EN = arrayOf(
        "Pratipadā", "Dvitīyā", "Tṛtīyā", "Caturthī", "Pañcamī",
        "Ṣaṣṭhī", "Saptamī", "Aṣṭamī", "Navamī", "Daśamī",
        "Ekādaśī", "Dvādaśī", "Trayodaśī", "Caturdaśī", "Pūrṇimā",
        "Pratipadā", "Dvitīyā", "Tṛtīyā", "Caturthī", "Pañcamī",
        "Ṣaṣṭhī", "Saptamī", "Aṣṭamī", "Navamī", "Daśamī",
        "Ekādaśī", "Dvādaśī", "Trayodaśī", "Caturdaśī", "Amāvāsyā"
    )
    private val ANADHYAYANA_TITHIS = setOf(1, 8, 14, 15, 16, 23, 29, 30)
    private val YUGADI_KEYS = setOf("0:1", "1:3", "7:9", "10:15", "5:28")
    private val MANVADI_KEYS = setOf("0:3", "0:15", "3:10", "3:15", "4:23", "5:3", "6:9", "7:12", "7:15", "9:11", "10:7", "11:15")

    private data class DaySnap(
        val date: CivilDate,
        val dow: Int,
        val solar: PanchangaSolarTimes,
        val lunar: PanchangaLunarTimes,
        val pradoshaStartHours: Double,
        val pradoshaEndHours: Double,
        val nishithaHours: Double,
        val masaIdx: Int,
        val isAdhikaMasa: Boolean,
        val sunSign: Int,
        val tithiSunrise: Int,
        val tithiPradosha: Int,
        val tithiNishitha: Int,
        val tithiMoonrise: Int?,
        val nakMoonrise: Int?,
        val isSankranti: Boolean,
        val isAnadhyayana: Boolean,
        val tags: List<String>
    )

    private fun fmtClock(localHours: Double?): String {
        if (localHours == null || !localHours.isFinite()) return ""
        val totalMin = (((localHours * 60.0).roundToInt() % 1440) + 1440) % 1440
        val h24 = totalMin / 60
        val m = totalMin % 60
        val h12 = if (h24 % 12 == 0) 12 else h24 % 12
        val suffix = if (h24 < 12) "AM" else "PM"
        return "$h12:${m.toString().padStart(2, '0')} $suffix"
    }

    private fun tithiAbs(inst: PanchangaInstant): Int =
        (floor(PanchangaMath.norm360(inst.moonLon - inst.sunLon) / 12.0).toInt() + 1).coerceIn(1, 30)

    private fun nakIdx(inst: PanchangaInstant): Int =
        floor(PanchangaMath.norm360(inst.moonLon) / (360.0 / 27.0)).toInt().coerceIn(0, 26)

    private fun sunSign(inst: PanchangaInstant): Int =
        floor(PanchangaMath.norm360(inst.sunLon) / 30.0).toInt().coerceIn(0, 11)

    private fun snapFor(
        date: CivilDate,
        engine: PanchangaEngineProvider,
        location: GeoLocation,
        ayanamsha: AyanamshaType
    ): DaySnap {
        val solar = engine.computeSolarTimes(date, location)
        val lunar = engine.computeLunarTimes(date, location)
        val nextSolar = engine.computeSolarTimes(date.plusDays(1), location)
        val jd0 = CivilDate.julianDay(date.year, date.month, date.day, -location.tzOffsetHours)
        val jdSr = jd0 + solar.sunriseLocalHours / 24.0
        val jdSs = jd0 + solar.sunsetLocalHours / 24.0
        val jdNextSr = jd0 + 1.0 + nextSolar.sunriseLocalHours / 24.0
        val jdNishitha = (jdSs + jdNextSr) * 0.5
        val jdPradoshaMid = jdSs + 36.0 / 1440.0

        val srInst = engine.computeInstant(jdSr, location, ayanamsha)
        val diff = PanchangaMath.norm360(srInst.moonLon - srInst.sunLon)
        val approxPrevNm = jdSr - diff / 12.190749
        val approxNextNm = approxPrevNm + 29.53059
        val prevSign = sunSign(engine.computeInstant(approxPrevNm, location, ayanamsha))
        val nextSign = sunSign(engine.computeInstant(approxNextNm, location, ayanamsha))
        val isAdhika = prevSign == nextSign
        val masaIdx = (prevSign + 1) % 12
        val srSign = sunSign(srInst)
        val nextSrSign = sunSign(engine.computeInstant(jdNextSr, location, ayanamsha))
        val isSankranti = srSign != nextSrSign

        val tSr = tithiAbs(srInst)
        val tPrad = tithiAbs(engine.computeInstant(jdPradoshaMid, location, ayanamsha))
        val tNish = tithiAbs(engine.computeInstant(jdNishitha, location, ayanamsha))
        val mrInst = lunar.moonriseJd?.let { engine.computeInstant(it, location, ayanamsha) }

        val tags = mutableListOf<String>()
        val ym = "$masaIdx:$tSr"
        if (!isAdhika && YUGADI_KEYS.contains(ym)) tags.add("Yugādi")
        if (!isAdhika && MANVADI_KEYS.contains(ym)) tags.add("Manvādi")
        if (isSankranti) tags.add("Saṅkrānti")

        return DaySnap(
            date = date,
            dow = date.dayOfWeek(),
            solar = solar,
            lunar = lunar,
            pradoshaStartHours = solar.sunsetLocalHours - 0.8,
            pradoshaEndHours = solar.sunsetLocalHours + 1.6,
            nishithaHours = (jdNishitha - jd0) * 24.0,
            masaIdx = masaIdx,
            isAdhikaMasa = isAdhika,
            sunSign = srSign,
            tithiSunrise = tSr,
            tithiPradosha = tPrad,
            tithiNishitha = tNish,
            tithiMoonrise = mrInst?.let { tithiAbs(it) },
            nakMoonrise = mrInst?.let { nakIdx(it) },
            isSankranti = isSankranti,
            isAnadhyayana = ANADHYAYANA_TITHIS.contains(tSr) || isSankranti,
            tags = tags
        )
    }

    fun evaluateDay(
        date: CivilDate,
        engine: PanchangaEngineProvider,
        location: GeoLocation,
        ayanamsha: AyanamshaType,
        tradition: JanmashtamiTradition = JanmashtamiTradition.SMARTA
    ): DayBannerBundle {
        if (!engine.isAvailable || !engine.isVerified) return DayBannerBundle()

        val prev = snapFor(date.plusDays(-1), engine, location, ayanamsha)
        val curr = snapFor(date, engine, location, ayanamsha)
        val next = snapFor(date.plusDays(1), engine, location, ayanamsha)
        val tier1Candidates = mutableListOf<FestivalBannerItem>()
        val tier2 = mutableListOf<FestivalBannerItem>()

        val isUgadiUdaya = curr.masaIdx == 0 && !curr.isAdhikaMasa && curr.tithiSunrise == 1
        val isUgadiKsaya = (curr.masaIdx == 11 || curr.masaIdx == 0) &&
            next.masaIdx == 0 && !next.isAdhikaMasa &&
            curr.tithiSunrise == 30 && next.tithiSunrise == 2
        if (isUgadiUdaya || isUgadiKsaya) {
            val sub = if (isUgadiKsaya) {
                "Pratipadā starts after Sūryodaya (${fmtClock(curr.solar.sunriseLocalHours)})"
            } else {
                "Sūryodaya: ${fmtClock(curr.solar.sunriseLocalHours)}"
            }
            tier1Candidates.add(FestivalBannerItem(
                "ugadi", 1, "festival", "Chandramana Ugadi", "ಚಂದ್ರಮಾನ ಯುಗಾದಿ", "చాంద్రమాన ఉగాది", "चान्द्रमान युगादिः",
                sub,
                "Chaitra Śukla Pratipadā (Dharmasindhu; handles kṣaya Pratipadā & skips Adhika Caitra)."
            ))
        }

        if ((curr.masaIdx == 4 && !curr.isAdhikaMasa) || curr.sunSign == 4) {
            val nightMrJd = when {
                curr.lunar.moonriseJd != null && (curr.lunar.moonriseLocalHours ?: 0.0) >= curr.solar.sunsetLocalHours -> curr.lunar.moonriseJd
                next.lunar.moonriseJd != null && (next.lunar.moonriseLocalHours ?: 24.0) < next.solar.sunriseLocalHours -> next.lunar.moonriseJd
                else -> curr.lunar.moonriseJd
            }
            val nightMrInst = nightMrJd?.let { engine.computeInstant(it, location, ayanamsha) }
            val nightMrTithi = nightMrInst?.let { tithiAbs(it) }
            val nightMrNak = nightMrInst?.let { nakIdx(it) }
            val nightMrHours = if (nightMrJd == next.lunar.moonriseJd) next.lunar.moonriseLocalHours else curr.lunar.moonriseLocalHours

            val sub = when (tradition) {
                JanmashtamiTradition.SMARTA -> {
                    val nishMatch = curr.masaIdx == 4 && !curr.isAdhikaMasa && curr.tithiNishitha == 23
                    val fallback = curr.masaIdx == 4 && !curr.isAdhikaMasa && curr.tithiSunrise == 23 && prev.tithiNishitha != 23 && next.tithiNishitha != 23
                    when {
                        nishMatch -> "Smārta · Niśītha: ${fmtClock(curr.nishithaHours)}"
                        fallback -> "Smārta · Udaya–Astamana Aṣṭamī"
                        else -> null
                    }
                }
                JanmashtamiTradition.VAISHNAVA -> if (curr.masaIdx == 4 && !curr.isAdhikaMasa && curr.tithiSunrise == 23) "Vaiṣṇava · Udaya: ${fmtClock(curr.solar.sunriseLocalHours)}" else null
                JanmashtamiTradition.MADHVA_UDUPI -> {
                    val exact = curr.sunSign == 4 && nightMrTithi == 23 && nightMrNak == 3
                    val fallback = curr.sunSign == 4 && nightMrTithi == 23 && prev.tithiMoonrise != 23
                    when {
                        exact -> "Mādhva–Udupi · Rohiṇī @ Chandrodaya: ${fmtClock(nightMrHours)}"
                        fallback -> "Mādhva–Udupi · Aṣṭamī @ Chandrodaya: ${fmtClock(nightMrHours)}"
                        else -> null
                    }
                }
            }
            if (sub != null) {
                tier1Candidates.add(FestivalBannerItem(
                    "janmashtami", 1, "festival", "Sri Krishna Janmashtami", "ಶ್ರೀ ಕೃಷ್ಣ ಜನ್ಮಾಷ್ಟಮಿ", "శ్రీ కృష్ణ జన్మాష్టమి", "श्रीकृष्णजन्माष्टमी",
                    sub, "Evaluated per selected tradition (${tradition.displayName})."
                ))
            }
        }

        if (curr.masaIdx == 6 && !curr.isAdhikaMasa && curr.tithiSunrise == 1) {
            tier1Candidates.add(FestivalBannerItem(
                "navaratri_start", 1, "festival", "Śārada Navaratri Begins", "ಶಾರದಾ ನವರಾತ್ರಿ ಆರಂಭ", "శారదా నవరాత్రి ప్రారంభం", "शारदनवरात्रारम्भः",
                "Sūryodaya: ${fmtClock(curr.solar.sunriseLocalHours)}", "Āśvayuja Śukla Pratipadā at sunrise."
            ))
        }
        if (curr.masaIdx == 6 && !curr.isAdhikaMasa && curr.tithiSunrise == 10) {
            tier1Candidates.add(FestivalBannerItem(
                "vijayadashami", 1, "festival", "Vijayadashami", "ವಿಜಯದಶಮಿ", "విజయదశమి", "विजयादशमी",
                "Sūryodaya: ${fmtClock(curr.solar.sunriseLocalHours)}", "Āśvayuja Śukla Daśamī at sunrise."
            ))
        }
        if (curr.masaIdx == 6 && !curr.isAdhikaMasa && curr.tithiPradosha == 30) {
            tier1Candidates.add(FestivalBannerItem(
                "deepavali", 1, "festival", "Deepavali (Lakshmi Puja)", "ದೀಪಾವಳಿ (ಲಕ್ಷ್ಮೀ ಪೂಜೆ)", "దీపావళి (లక్ష్మీ పూజ)", "दीपावलिः (लक्ष्मीपूजा)",
                "Pradoṣa: ${fmtClock(curr.pradoshaStartHours)}–${fmtClock(curr.pradoshaEndHours)}", "Āśvayuja Amāvāsyā at Pradoṣa kāla."
            ))
        }
        if (curr.masaIdx == 10 && !curr.isAdhikaMasa && curr.tithiNishitha == 29) {
            tier1Candidates.add(FestivalBannerItem(
                "mahashivaratri", 1, "festival", "Mahashivaratri", "ಮಹಾಶಿವರಾತ್ರಿ", "మహాశివరాత్రి", "महाशिवरात्रिः",
                "Niśītha: ${fmtClock(curr.nishithaHours)}", "Māgha Kṛṣṇa Caturdaśī at Niśītha."
            ))
        }

        if (curr.tithiSunrise == 11 && prev.tithiSunrise != 11) {
            tier1Candidates.add(FestivalBannerItem(
                "ekadashi_shukla", 1, "vrata", "Śukla Ekādaśī", "ಶುಕ್ಲ ಏಕಾದಶಿ", "శుక్ల ఏకాదశి", "शुक्ल एकादशी",
                "Sūryodaya: ${fmtClock(curr.solar.sunriseLocalHours)}", "Śukla Pakṣa Ekādaśī fasting vrata."
            ))
        } else if (curr.tithiSunrise == 26 && prev.tithiSunrise != 26) {
            tier1Candidates.add(FestivalBannerItem(
                "ekadashi_krishna", 1, "vrata", "Kṛṣṇa Ekādaśī", "ಕೃಷ್ಣ ಏಕಾದಶಿ", "కృష్ణ ఏకాదశి", "कृष्ण एकादशी",
                "Sūryodaya: ${fmtClock(curr.solar.sunriseLocalHours)}", "Kṛṣṇa Pakṣa Ekādaśī fasting vrata."
            ))
        }

        if (curr.tithiMoonrise == 19) {
            val isTue = curr.dow == 2
            val mr = fmtClock(curr.lunar.moonriseLocalHours)
            tier2.add(FestivalBannerItem(
                if (isTue) "angaraka_sankashtahara" else "sankashtahara",
                2, "vrata",
                if (isTue) "Aṅgāraka Saṅkaṣṭahara Chaturthi" else "Sankashtahara Chaturthi",
                if (isTue) "ಅಂಗಾರಕ ಸಂಕಷ್ಟಹರ ಚತುರ್ಥಿ" else "ಸಂಕಷ್ಟಹರ ಚತುರ್ಥಿ",
                if (isTue) "అంగారక సంకష్టహర చతుర్థి" else "సంకష్టహర చతుర్థి",
                if (isTue) "अङ्गारकसङ्कष्टहरचतुर्थी" else "सङ्कष्टहरचतुर्थी",
                "Chandrodaya: $mr",
                "Kṛṣṇa Caturthī prevailing at local Moonrise."
            ))
        }
        if (curr.tithiPradosha == 13 || curr.tithiPradosha == 28) {
            tier2.add(FestivalBannerItem(
                "pradosha", 2, "vrata", "Pradoṣa Vrata", "ಪ್ರದೋಷ ವ್ರತ", "ప్రదోష వ్రతం", "प्रदोषव्रतम्",
                "Pradoṣa kāla: ${fmtClock(curr.pradoshaStartHours)}–${fmtClock(curr.pradoshaEndHours)}",
                "Trayodaśī overlapping sunset-centered Pradoṣa kāla."
            ))
        }
        if (!(curr.masaIdx == 10 && !curr.isAdhikaMasa) && curr.tithiNishitha == 29) {
            tier2.add(FestivalBannerItem(
                "masa_shivaratri", 2, "vrata", "Māsa Śivarātri", "ಮಾಸ ಶಿವರಾತ್ರಿ", "మాస శివరాత్రి", "मासशिवरात्रिः",
                "Niśītha: ${fmtClock(curr.nishithaHours)}",
                "Kṛṣṇa Caturdaśī prevailing at Niśītha."
            ))
        }
        if (curr.tithiSunrise == 30) {
            tier2.add(FestivalBannerItem("amavasya", 2, "parva", "Amāvāsyā", "ಅಮಾವಾಸ್ಯೆ", "అమావాస్య", "अमावास्या", "Darśa / Amāvāsyā", "New Moon Parva."))
        } else if (curr.tithiSunrise == 15) {
            tier2.add(FestivalBannerItem("purnima", 2, "parva", "Pūrṇimā", "ಪೂರ್ಣಿಮಾ", "పూర్ణిమ", "पूर्णिमा", "Pūrṇimā", "Full Moon Parva."))
        }
        if (curr.isSankranti) {
            tier2.add(FestivalBannerItem("sankranti", 2, "parva", "Sūrya Saṅkrānti", "ಸೂರ್ಯ ಸಂಕ್ರಾಂತಿ", "సూర్య సంక్రాంతి", "सूर्यसंक्रान्तिः", "Saṅkramaṇa", "Sun enters next sidereal rāśi."))
        }

        val anadhyayana = if (curr.isAnadhyayana) {
            val window = (-3..3).map { d ->
                when (d) {
                    -1 -> prev
                    0 -> curr
                    else -> snapFor(date.plusDays(d), engine, location, ayanamsha)
                }
            }
            var lo = 3
            var hi = 3
            while (lo > 0 && window[lo - 1].isAnadhyayana) lo--
            while (hi < window.lastIndex && window[hi + 1].isAnadhyayana) hi++
            val cluster = window.subList(lo, hi + 1)
            val count = cluster.size
            val (id, baseTitle) = when {
                count <= 1 -> "anadhyayana_1" to "Anadhyayana"
                count == 2 -> "anadhyayana_2" to "Anadhyayana Dwaya"
                count == 3 -> "anadhyayana_3" to "Anadhyayana Traya"
                else -> "anadhyayana_4" to "Anadhyayana Chatushtaya"
            }
            val title = if (count > 4) "$baseTitle ($count days)" else baseTitle
            val triggers = cluster.map { TITHI_NAMES_EN[it.tithiSunrise - 1] }.distinct()
            val tagStr = if (curr.tags.isNotEmpty()) " · ${curr.tags.joinToString(", ")}" else ""
            AnadhyayanaBanner(
                id = id,
                count = count,
                title = title,
                subtitle = triggers.joinToString(" / ") + tagStr,
                triggerTithis = triggers,
                tags = curr.tags,
                ruleNote = "Anadhyayana pauses new Vedic study under a guru. It does not stop nitya-karma or personal revision."
            )
        } else null

        val tier1 = tier1Candidates.take(1)
        val overflow = if (tier1Candidates.size > 1) tier1Candidates.drop(1) else emptyList()
        return DayBannerBundle(tier1 = tier1, tier2 = overflow + tier2, anadhyayana = anadhyayana)
    }
}
