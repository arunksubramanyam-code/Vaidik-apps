package com.example.astrology.panchanga

import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.GeoLocation
import kotlin.math.abs

enum class SiddhantaSunriseMode { CENTER, UPPER_LIMB }

data class SiddhantaBijaCorrections(
    val sun: Double = 0.0,
    val moon: Double = 0.0,
    val moonApogee: Double = 0.0,
    val rahu: Double = 0.0
)

/**
 * Isolated tunable Sūrya Siddhānta configuration for calibrating against
 * printed Mysuru Ontikoppal Pañcāṅga editions.
 */
object SiddhantaConfig {
    var bijaCorrections: SiddhantaBijaCorrections = SiddhantaBijaCorrections()
    var sunriseMode: SiddhantaSunriseMode = SiddhantaSunriseMode.CENTER
    const val UJJAIN_LON_DEG: Double = 75.768
    const val KALI_EPOCH_JD_UT: Double = 588465.5 - UJJAIN_LON_DEG / 360.0
    const val MAHA_YUGA_DAYS: Double = 1577917828.0
    const val REV_SUN: Double = 4320000.0
    const val REV_MOON: Double = 57753336.0
    const val REV_MOON_APOGEE: Double = 488203.0
    const val REV_SUN_APOGEE: Double = 387.0
    const val REV_RAHU: Double = -232238.0
    const val EPOCH_SUN_DEG: Double = 0.0
    const val EPOCH_MOON_DEG: Double = 0.0
    const val EPOCH_MOON_APOGEE_DEG: Double = 90.0
    const val EPOCH_SUN_APOGEE_DEG: Double = 77.263
    const val EPOCH_RAHU_DEG: Double = 180.0
    const val TREPIDATION_EPOCH_YEAR: Double = 499.0
    const val TREPIDATION_RATE_ARCSEC_YR: Double = 54.0
    const val TREPIDATION_MAX_DEG: Double = 27.0
    const val OBLIQUITY_DEG: Double = 24.0
}

/**
 * Genuine classical Sūrya Siddhānta engine (Ahargaṇa, Maha Yuga mean motions,
 * Manda-phala equations, and 54"/yr trepidation ayanāṁśa from 499 CE epoch).
 */
object SiddhantaPanchangaEngine : PanchangaEngineProvider {
    override val id: PanchangaEngineId = PanchangaEngineId.SIDDHANTA
    override val isVerified: Boolean = true
    override val isAvailable: Boolean = true
    override val notice: String? = null

    fun computeTrepidationAyanamsha(jdUt: Double): Double {
        val yearDecimal = 2000.0 + (jdUt - 2451545.0) / 365.2425
        val rawDeg = (yearDecimal - SiddhantaConfig.TREPIDATION_EPOCH_YEAR) *
            (SiddhantaConfig.TREPIDATION_RATE_ARCSEC_YR / 3600.0)
        val maxD = SiddhantaConfig.TREPIDATION_MAX_DEG
        val period = 4.0 * maxD
        var phase = rawDeg % period
        if (phase < 0.0) phase += period
        return when {
            phase <= maxD -> phase
            phase <= 3.0 * maxD -> 2.0 * maxD - phase
            else -> phase - 4.0 * maxD
        }
    }

    private fun applyMandaPhala(meanLon: Double, apogeeLon: Double, pEvenDeg: Double, pOddDeg: Double): Double {
        val anomaly = PanchangaMath.norm360(meanLon - apogeeLon)
        val sinA = PanchangaMath.sinDeg(anomaly)
        val epicycle = pEvenDeg - (pEvenDeg - pOddDeg) * abs(sinA)
        val manda = PanchangaMath.asinDeg((epicycle / 360.0) * sinA)
        return PanchangaMath.norm360(meanLon - manda)
    }

    private fun meanLon(ahargana: Double, revPerYuga: Double, epochDeg: Double, bijaDeg: Double): Double {
        val degPerDay = (revPerYuga * 360.0) / SiddhantaConfig.MAHA_YUGA_DAYS
        return PanchangaMath.norm360(epochDeg + ahargana * degPerDay + bijaDeg)
    }

    override fun computeInstant(
        jdUt: Double,
        location: GeoLocation,
        ayanamsha: AyanamshaType
    ): PanchangaInstant {
        val ahargana = jdUt - SiddhantaConfig.KALI_EPOCH_JD_UT
        val b = SiddhantaConfig.bijaCorrections
        val mSun = meanLon(ahargana, SiddhantaConfig.REV_SUN, SiddhantaConfig.EPOCH_SUN_DEG, b.sun)
        val sunApogee = meanLon(ahargana, SiddhantaConfig.REV_SUN_APOGEE, SiddhantaConfig.EPOCH_SUN_APOGEE_DEG, 0.0)
        val mMoon = meanLon(ahargana, SiddhantaConfig.REV_MOON, SiddhantaConfig.EPOCH_MOON_DEG, b.moon)
        val moonApogee = meanLon(ahargana, SiddhantaConfig.REV_MOON_APOGEE, SiddhantaConfig.EPOCH_MOON_APOGEE_DEG, b.moonApogee)
        val rahu = meanLon(ahargana, SiddhantaConfig.REV_RAHU, SiddhantaConfig.EPOCH_RAHU_DEG, b.rahu)

        val sunLon = applyMandaPhala(mSun, sunApogee, 14.0, 14.0 - 1.0 / 3.0)
        val moonLon = applyMandaPhala(mMoon, moonApogee, 32.0, 32.0 - 1.0 / 3.0)
        val ayan = computeTrepidationAyanamsha(jdUt)

        return PanchangaInstant(
            engineId = PanchangaEngineId.SIDDHANTA,
            jdUt = jdUt,
            sunLon = sunLon,
            moonLon = moonLon,
            rahuLon = rahu,
            ayanamsha = ayan
        )
    }

    override fun computeSolarTimes(date: CivilDate, location: GeoLocation): PanchangaSolarTimes {
        val jdNoonUt = CivilDate.julianDay(date.year, date.month, date.day, 12.0 - location.tzOffsetHours)
        val inst = computeInstant(jdNoonUt, location)
        val eps = SiddhantaConfig.OBLIQUITY_DEG
        val sunSayana = PanchangaMath.norm360(inst.sunLon + inst.ayanamsha)
        val mSun = meanLon(jdNoonUt - SiddhantaConfig.KALI_EPOCH_JD_UT, SiddhantaConfig.REV_SUN, SiddhantaConfig.EPOCH_SUN_DEG, SiddhantaConfig.bijaCorrections.sun)
        val meanSayana = PanchangaMath.norm360(mSun + inst.ayanamsha)

        val dec = PanchangaMath.asinDeg(PanchangaMath.sinDeg(eps) * PanchangaMath.sinDeg(sunSayana))
        val ra = PanchangaMath.norm360(PanchangaMath.atan2Deg(PanchangaMath.cosDeg(eps) * PanchangaMath.sinDeg(sunSayana), PanchangaMath.cosDeg(sunSayana)))
        val eotHours = PanchangaMath.norm180(meanSayana - ra) / 15.0
        val h0Deg = if (SiddhantaConfig.sunriseMode == SiddhantaSunriseMode.UPPER_LIMB) -0.8333 else 0.0
        val cosH0 = (PanchangaMath.sinDeg(h0Deg) - PanchangaMath.sinDeg(location.latitude) * PanchangaMath.sinDeg(dec)) /
            (PanchangaMath.cosDeg(location.latitude) * PanchangaMath.cosDeg(dec))
        val h0Hours = PanchangaMath.acosDeg(cosH0) / 15.0
        val solarNoon = 12.0 + location.tzOffsetHours - location.longitude / 15.0 - eotHours
        return PanchangaSolarTimes(
            sunriseLocalHours = (solarNoon - h0Hours).coerceIn(3.0, 9.5),
            sunsetLocalHours = (solarNoon + h0Hours).coerceIn(15.0, 22.0)
        )
    }

    override fun computeLunarTimes(date: CivilDate, location: GeoLocation): PanchangaLunarTimes =
        TopocentricLunarTimes.computeLunarTimes(date, location)
}
