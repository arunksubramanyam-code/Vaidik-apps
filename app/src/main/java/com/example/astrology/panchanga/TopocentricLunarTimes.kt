package com.example.astrology.panchanga

import com.example.ephemeris.CivilDate
import com.example.ephemeris.GeoLocation
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Topocentric Moonrise & Moonset solver (Meeus Ch. 47 & Ch. 13/15).
 * Accounts for horizontal parallax (~54'-61'), atmospheric refraction (34'),
 * and semi-diameter (~15'-16') for true local optical sighting times.
 */
object TopocentricLunarTimes {
    private const val EARTH_RADIUS_KM = 6378.14
    private const val MOON_RADIUS_KM = 1737.4
    private const val REFRACTION_DEG = 34.0 / 60.0

    // [D, M, M', F, sigmaL (1e-6 deg), sigmaR (m)]
    private val LON_DIST_TERMS = arrayOf(
        doubleArrayOf(0.0, 0.0, 1.0, 0.0, 6288774.0, -20905355.0),
        doubleArrayOf(2.0, 0.0, -1.0, 0.0, 1274027.0, -3699111.0),
        doubleArrayOf(2.0, 0.0, 0.0, 0.0, 658314.0, -2955968.0),
        doubleArrayOf(0.0, 0.0, 2.0, 0.0, 213618.0, -569925.0),
        doubleArrayOf(0.0, 1.0, 0.0, 0.0, -185116.0, 48888.0),
        doubleArrayOf(0.0, 0.0, 0.0, 2.0, -114332.0, -3149.0),
        doubleArrayOf(2.0, 0.0, -2.0, 0.0, 58793.0, 246158.0),
        doubleArrayOf(2.0, -1.0, -1.0, 0.0, 57066.0, -152138.0),
        doubleArrayOf(2.0, 0.0, 1.0, 0.0, 53322.0, -170733.0),
        doubleArrayOf(2.0, -1.0, 0.0, 0.0, 45758.0, -204586.0),
        doubleArrayOf(0.0, 1.0, -1.0, 0.0, -40923.0, -129620.0),
        doubleArrayOf(1.0, 0.0, 0.0, 0.0, -34720.0, 108743.0),
        doubleArrayOf(0.0, 1.0, 1.0, 0.0, -30383.0, 104755.0),
        doubleArrayOf(2.0, 0.0, 0.0, -2.0, 15327.0, 10321.0),
        doubleArrayOf(0.0, 0.0, 1.0, 2.0, -12528.0, 0.0),
        doubleArrayOf(0.0, 0.0, 1.0, -2.0, 10980.0, 79661.0),
        doubleArrayOf(4.0, 0.0, -1.0, 0.0, 10675.0, -34782.0),
        doubleArrayOf(0.0, 0.0, 3.0, 0.0, 10034.0, -23210.0),
        doubleArrayOf(4.0, 0.0, -2.0, 0.0, 8548.0, -21636.0),
        doubleArrayOf(2.0, 1.0, -1.0, 0.0, -7888.0, 24208.0),
        doubleArrayOf(2.0, 1.0, 0.0, 0.0, -6766.0, 30824.0),
        doubleArrayOf(1.0, 0.0, -1.0, 0.0, -5163.0, -8379.0),
        doubleArrayOf(1.0, 1.0, 0.0, 0.0, 4987.0, -16675.0),
        doubleArrayOf(2.0, -1.0, 1.0, 0.0, 4036.0, -12831.0),
        doubleArrayOf(2.0, 0.0, 2.0, 0.0, 3994.0, -10445.0),
        doubleArrayOf(4.0, 0.0, 0.0, 0.0, 3861.0, -11650.0),
        doubleArrayOf(2.0, 0.0, -3.0, 0.0, 3665.0, 14403.0),
        doubleArrayOf(0.0, 1.0, -2.0, 0.0, -2689.0, -7003.0),
        doubleArrayOf(2.0, 0.0, -1.0, 2.0, -2602.0, 0.0),
        doubleArrayOf(2.0, -1.0, -2.0, 0.0, 2390.0, 10056.0),
        doubleArrayOf(1.0, 0.0, 1.0, 0.0, -2348.0, 6322.0),
        doubleArrayOf(2.0, -2.0, 0.0, 0.0, 2236.0, -9884.0)
    )

    // [D, M, M', F, sigmaB (1e-6 deg)]
    private val LAT_TERMS = arrayOf(
        doubleArrayOf(0.0, 0.0, 0.0, 1.0, 5128122.0),
        doubleArrayOf(0.0, 0.0, 1.0, 1.0, 280602.0),
        doubleArrayOf(0.0, 0.0, 1.0, -1.0, 277693.0),
        doubleArrayOf(2.0, 0.0, 0.0, -1.0, 173237.0),
        doubleArrayOf(2.0, 0.0, -1.0, 1.0, 55413.0),
        doubleArrayOf(2.0, 0.0, -1.0, -1.0, 46271.0),
        doubleArrayOf(2.0, 0.0, 0.0, 1.0, 32573.0),
        doubleArrayOf(0.0, 0.0, 2.0, 1.0, 17198.0),
        doubleArrayOf(2.0, 0.0, 1.0, -1.0, 9266.0),
        doubleArrayOf(0.0, 0.0, 2.0, -1.0, 8822.0),
        doubleArrayOf(2.0, -1.0, 0.0, -1.0, 8216.0),
        doubleArrayOf(2.0, 0.0, -2.0, -1.0, 4324.0),
        doubleArrayOf(2.0, 0.0, 1.0, 1.0, 4200.0),
        doubleArrayOf(2.0, 1.0, 0.0, -1.0, -3359.0),
        doubleArrayOf(2.0, -1.0, -1.0, 1.0, 2463.0),
        doubleArrayOf(2.0, -1.0, 0.0, 1.0, 2211.0),
        doubleArrayOf(2.0, -1.0, -1.0, -1.0, 2065.0),
        doubleArrayOf(0.0, 1.0, -1.0, -1.0, -1870.0),
        doubleArrayOf(4.0, 0.0, -1.0, -1.0, 1828.0),
        doubleArrayOf(0.0, 1.0, 0.0, 1.0, -1794.0)
    )

    private data class ResidualSample(val residual: Double, val parallaxDeg: Double, val semiDiameterDeg: Double)
    private data class DayScan(
        val moonriseJd: Double?,
        val moonsetJd: Double?,
        val moonriseLocalHours: Double?,
        val moonsetLocalHours: Double?,
        val parallaxArcmin: Double,
        val semiDiameterArcmin: Double
    )

    private fun deltaTSeconds(jdUt: Double): Double {
        val year = 2000.0 + (jdUt - 2451545.0) / 365.25
        return if (year in 2005.0..2050.0) {
            val t = year - 2000.0
            62.92 + 0.32217 * t + 0.005589 * t * t
        } else {
            val u = (year - 1820.0) / 100.0
            -20.0 + 32.0 * u * u
        }
    }

    private fun gmstDeg(jdUt: Double): Double {
        val t = (jdUt - 2451545.0) / 36525.0
        return PanchangaMath.norm360(
            280.46061837 + 360.98564736629 * (jdUt - 2451545.0) +
                0.000387933 * t * t - t.pow(3) / 38710000.0
        )
    }

    private fun lunarAltitudeResidual(jdUt: Double, latDeg: Double, lonDeg: Double): ResidualSample {
        val jdEt = jdUt + deltaTSeconds(jdUt) / 86400.0
        val t = (jdEt - 2451545.0) / 36525.0
        val t2 = t * t
        val t3 = t2 * t
        val t4 = t3 * t

        val lp = PanchangaMath.norm360(218.3164477 + 481267.88123421 * t - 0.0015786 * t2 + t3 / 538841.0 - t4 / 65194000.0)
        val d = PanchangaMath.norm360(297.8501921 + 445267.1114034 * t - 0.0018819 * t2 + t3 / 545868.0 - t4 / 113065000.0)
        val m = PanchangaMath.norm360(357.5291092 + 35999.0502909 * t - 0.0001536 * t2 + t3 / 24490000.0)
        val mp = PanchangaMath.norm360(134.9633964 + 477198.8675055 * t + 0.0087414 * t2 + t3 / 69699.0 - t4 / 14712000.0)
        val f = PanchangaMath.norm360(93.2720950 + 483202.0175233 * t - 0.0036539 * t2 - t3 / 3526000.0 + t4 / 863310000.0)

        val a1 = PanchangaMath.norm360(119.75 + 131.849 * t)
        val a2 = PanchangaMath.norm360(53.09 + 479264.290 * t)
        val a3 = PanchangaMath.norm360(313.45 + 481266.484 * t)
        val e = 1.0 - 0.002516 * t - 0.0000074 * t2

        var sumL = 0.0
        var sumR = 0.0
        for (term in LON_DIST_TERMS) {
            val absM = abs(term[1]).toInt()
            val factor = when (absM) {
                1 -> e
                2 -> e * e
                else -> 1.0
            }
            val arg = term[0] * d + term[1] * m + term[2] * mp + term[3] * f
            sumL += term[4] * factor * PanchangaMath.sinDeg(arg)
            if (term[5] != 0.0) sumR += term[5] * factor * PanchangaMath.cosDeg(arg)
        }
        sumL += 3958.0 * PanchangaMath.sinDeg(a1) + 1962.0 * PanchangaMath.sinDeg(lp - f) + 318.0 * PanchangaMath.sinDeg(a2)

        var sumB = 0.0
        for (term in LAT_TERMS) {
            val absM = abs(term[1]).toInt()
            val factor = when (absM) {
                1 -> e
                2 -> e * e
                else -> 1.0
            }
            val arg = term[0] * d + term[1] * m + term[2] * mp + term[3] * f
            sumB += term[4] * factor * PanchangaMath.sinDeg(arg)
        }
        sumB += -2235.0 * PanchangaMath.sinDeg(lp) + 382.0 * PanchangaMath.sinDeg(a3) +
            175.0 * PanchangaMath.sinDeg(a1 - f) + 175.0 * PanchangaMath.sinDeg(a1 + f)

        val moonLonDeg = PanchangaMath.norm360(lp + sumL / 1_000_000.0)
        val moonLatDeg = sumB / 1_000_000.0
        val distKm = 385000.56 + sumR / 1000.0

        val epsDeg = 23.43929111 - (46.8150 * t + 0.00059 * t2 - 0.001813 * t3) / 3600.0
        val sinL = PanchangaMath.sinDeg(moonLonDeg)
        val cosL = PanchangaMath.cosDeg(moonLonDeg)
        val sinB = PanchangaMath.sinDeg(moonLatDeg)
        val cosB = PanchangaMath.cosDeg(moonLatDeg)
        val sinE = PanchangaMath.sinDeg(epsDeg)
        val cosE = PanchangaMath.cosDeg(epsDeg)

        val raDeg = PanchangaMath.norm360(PanchangaMath.atan2Deg(sinL * cosE - (sinB / cosB) * sinE, cosL))
        val decDeg = PanchangaMath.asinDeg(sinB * cosE + cosB * sinE * sinL)

        val parallaxDeg = PanchangaMath.asinDeg(EARTH_RADIUS_KM / distKm)
        val semiDiameterDeg = PanchangaMath.asinDeg(MOON_RADIUS_KM / distKm)

        val lstDeg = PanchangaMath.norm360(gmstDeg(jdUt) + lonDeg)
        val haDeg = PanchangaMath.norm180(lstDeg - raDeg)
        val sinAlt = PanchangaMath.sinDeg(latDeg) * PanchangaMath.sinDeg(decDeg) +
            PanchangaMath.cosDeg(latDeg) * PanchangaMath.cosDeg(decDeg) * PanchangaMath.cosDeg(haDeg)
        val geoAltDeg = PanchangaMath.asinDeg(sinAlt)

        val h0Deg = parallaxDeg * PanchangaMath.cosDeg(max(0.0, geoAltDeg)) - REFRACTION_DEG - semiDiameterDeg
        return ResidualSample(geoAltDeg - h0Deg, parallaxDeg, semiDiameterDeg)
    }

    private fun refineCrossing(loJd: Double, hiJd: Double, isRising: Boolean, latDeg: Double, lonDeg: Double): Double {
        var lo = loJd
        var hi = hiJd
        repeat(18) {
            val mid = (lo + hi) * 0.5
            val v = lunarAltitudeResidual(mid, latDeg, lonDeg).residual
            if (isRising) {
                if (v < 0.0) lo = mid else hi = mid
            } else {
                if (v >= 0.0) lo = mid else hi = mid
            }
        }
        return (lo + hi) * 0.5
    }

    private fun scanDay(date: CivilDate, location: GeoLocation): DayScan {
        val jdStart = CivilDate.julianDay(date.year, date.month, date.day, -location.tzOffsetHours)
        val steps = 144
        val stepDays = 1.0 / steps
        var moonriseJd: Double? = null
        var moonsetJd: Double? = null
        var prev = lunarAltitudeResidual(jdStart, location.latitude, location.longitude)
        val noon = lunarAltitudeResidual(jdStart + 0.5, location.latitude, location.longitude)

        for (i in 1..steps) {
            val jdCurr = jdStart + i * stepDays
            val curr = lunarAltitudeResidual(jdCurr, location.latitude, location.longitude)
            if (moonriseJd == null && prev.residual < 0.0 && curr.residual >= 0.0) {
                moonriseJd = refineCrossing(jdCurr - stepDays, jdCurr, true, location.latitude, location.longitude)
            }
            if (moonsetJd == null && prev.residual >= 0.0 && curr.residual < 0.0) {
                moonsetJd = refineCrossing(jdCurr - stepDays, jdCurr, false, location.latitude, location.longitude)
            }
            prev = curr
        }

        return DayScan(
            moonriseJd = moonriseJd,
            moonsetJd = moonsetJd,
            moonriseLocalHours = moonriseJd?.let { (it - jdStart) * 24.0 },
            moonsetLocalHours = moonsetJd?.let { (it - jdStart) * 24.0 },
            parallaxArcmin = (noon.parallaxDeg * 60.0 * 10.0).roundToLong() / 10.0,
            semiDiameterArcmin = (noon.semiDiameterDeg * 60.0 * 10.0).roundToLong() / 10.0
        )
    }

    fun computeLunarTimes(date: CivilDate, location: GeoLocation): PanchangaLunarTimes {
        val today = scanDay(date, location)
        var nextMrJd: Double? = null
        var nextMrHours: Double? = null
        var nextMrDateIso: String? = null

        if (today.moonriseJd == null) {
            val nextDate = date.plusDays(1)
            val tomorrow = scanDay(nextDate, location)
            if (tomorrow.moonriseJd != null) {
                nextMrJd = tomorrow.moonriseJd
                nextMrHours = tomorrow.moonriseLocalHours
                nextMrDateIso = nextDate.formatIso()
            }
        }

        return PanchangaLunarTimes(
            moonriseJd = today.moonriseJd,
            moonsetJd = today.moonsetJd,
            nextMoonriseJd = nextMrJd,
            moonriseLocalHours = today.moonriseLocalHours,
            moonsetLocalHours = today.moonsetLocalHours,
            nextMoonriseLocalHours = nextMrHours,
            nextMoonriseDateIso = nextMrDateIso,
            horizontalParallaxArcmin = today.parallaxArcmin,
            semiDiameterArcmin = today.semiDiameterArcmin
        )
    }
}
