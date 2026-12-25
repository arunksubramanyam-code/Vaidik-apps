package com.example.ephemeris

import kotlin.math.*

/**
 * High-precision astronomical ephemeris engine implementing:
 * - Jean Meeus Astronomical Algorithms (2nd Ed.)
 * - Heliocentric VSOP87 truncated series for Earth, Mercury, Venus, Mars, Jupiter, Saturn
 * - Chapront ELP-2000/82 60-term lunar periodic series for high-precision Moon longitude
 * - IAU 1980 Nutation in longitude & obliquity + Laskar mean obliquity
 * - Mean Lunar Node (Rahu/Ketu)
 * - Lahiri (Chitra Paksha) and KP (Krishnamurti New) Ayanamsha
 * - Exact iterative Placidus house cusp calculation
 */
object EphemerisEngine {

    private const val DEG2RAD = PI / 180.0
    private const val RAD2DEG = 180.0 / PI

    enum class Planet(
        val displayName: String,
        val vedicName: String,
        val shortCode: String,
        val isNaturalMalefic: Boolean
    ) {
        SUN("Sun", "Surya", "Su", true),
        MOON("Moon", "Chandra", "Mo", false),
        MARS("Mars", "Mangala", "Ma", true),
        MERCURY("Mercury", "Budha", "Me", false),
        JUPITER("Jupiter", "Guru", "Ju", false),
        VENUS("Venus", "Shukra", "Ve", false),
        SATURN("Saturn", "Shani", "Sa", true),
        RAHU("Rahu", "Rahu", "Ra", true),
        KETU("Ketu", "Ketu", "Ke", true)
    }

    data class NutationResult(
        val deltaPsiDeg: Double,     // Nutation in longitude (degrees)
        val deltaEpsDeg: Double,     // Nutation in obliquity (degrees)
        val meanObliquityDeg: Double,
        val trueObliquityDeg: Double
    )

    data class PlanetarySnapshot(
        val jdUt: Double,
        val ayanamshaDeg: Double,
        val trueObliquityDeg: Double,
        val nutationPsiDeg: Double,
        val siderealLongitudes: Map<Planet, Double>,
        val tropicalSunLon: Double,
        val tropicalMoonLon: Double
    )

    data class PlacidusChart(
        val snapshot: PlanetarySnapshot,
        val cuspsSidereal: DoubleArray, // index 0 = Cusp 1 (Ascendant) .. index 11 = Cusp 12
        val cuspsTropical: DoubleArray,
        val ascendantSidereal: Double,
        val mcSidereal: Double,
        val planetHouses: Map<Planet, Int> // 1..12
    ) {
        fun cusp(houseNumber: Int): Double = cuspsSidereal[houseNumber - 1]
    }

    /** Delta-T (TT - UT) in seconds (Espenak & Meeus polynomial). */
    fun deltaTSeconds(yearDecimal: Double): Double {
        return when {
            yearDecimal in 2005.0..2050.0 -> {
                val t = yearDecimal - 2000.0
                62.92 + 0.32217 * t + 0.005589 * t * t
            }
            yearDecimal in 1986.0..2005.0 -> {
                val t = yearDecimal - 2000.0
                63.86 + 0.3345 * t - 0.060374 * t * t + 0.0017275 * t * t * t
            }
            yearDecimal > 2050.0 -> {
                val u = (yearDecimal - 1820.0) / 100.0
                -20.0 + 32.0 * u * u - 0.5628 * (2150.0 - yearDecimal)
            }
            else -> {
                val u = (yearDecimal - 1820.0) / 100.0
                -20.0 + 32.0 * u * u
            }
        }
    }

    fun jdUtToJdEt(jdUt: Double): Double {
        val yearDecimal = 2000.0 + (jdUt - 2451545.0) / 365.25
        return jdUt + deltaTSeconds(yearDecimal) / 86400.0
    }

    /**
     * IAU 1980 Nutation (top 22 periodic terms from Meeus Table 22.A) and Laskar obliquity.
     */
    fun computeNutation(jdEt: Double): NutationResult {
        val t = (jdEt - 2451545.0) / 36525.0
        val t2 = t * t
        val t3 = t2 * t

        // Mean elongation of Moon from Sun
        val d = normalize360(297.85036 + 445267.111480 * t - 0.0019142 * t2 + t3 / 189474.0)
        // Mean anomaly of Sun
        val m = normalize360(357.52772 + 35999.050340 * t - 0.0001603 * t2 - t3 / 300000.0)
        // Mean anomaly of Moon
        val mp = normalize360(134.96298 + 477198.867398 * t + 0.0086972 * t2 + t3 / 56250.0)
        // Moon's argument of latitude
        val f = normalize360(93.27191 + 483202.017538 * t - 0.0036825 * t2 + t3 / 327270.0)
        // Longitude of ascending node of Moon
        val om = normalize360(125.04452 - 1934.136261 * t + 0.0020708 * t2 + t3 / 450000.0)

        var sumPsi = 0.0
        var sumEps = 0.0
        for (term in NUTATION_TERMS) {
            val arg = (term[0] * d + term[1] * m + term[2] * mp + term[3] * f + term[4] * om) * DEG2RAD
            sumPsi += (term[5] + term[6] * t) * sin(arg)
            sumEps += (term[7] + term[8] * t) * cos(arg)
        }

        val deltaPsiDeg = (sumPsi * 0.0001) / 3600.0
        val deltaEpsDeg = (sumEps * 0.0001) / 3600.0

        val u = t / 100.0
        val eps0Sec = 84381.448 - 4680.93 * u - 1.55 * u * u + 1999.25 * u * u * u -
            51.38 * u.pow(4) - 249.67 * u.pow(5)
        val meanEpsDeg = eps0Sec / 3600.0
        return NutationResult(
            deltaPsiDeg = deltaPsiDeg,
            deltaEpsDeg = deltaEpsDeg,
            meanObliquityDeg = meanEpsDeg,
            trueObliquityDeg = meanEpsDeg + deltaEpsDeg
        )
    }

    /**
     * Compute true Ayanamsha (includes nutation in longitude so apparentTropical - ayanamsha
     * matches Swiss Ephemeris sidereal longitude).
     */
    fun computeAyanamsha(jdEt: Double, type: AyanamshaType, nutationPsiDeg: Double): Double {
        val t = (jdEt - 2451545.0) / 36525.0 // Julian centuries from J2000.0
        val meanAyanamsha = when (type) {
            AyanamshaType.LAHIRI -> {
                // Swiss Ephemeris SE_SIDM_LAHIRI: 23° 51' 25.5324" at J2000.0 (2451545.0 TT)
                // General precession in longitude (IAU 1976): 5029.0966"/cy * t + 1.11161"/cy² * t²
                23.8570923333 + (5029.0966 * t + 1.11161 * t * t) / 3600.0
            }
            AyanamshaType.KP -> {
                // Krishnamurti New Ayanamsha (SE_SIDM_KRISHNAMURTI): ~6' less than Lahiri
                // 23° 45' 25.88" at J2000.0 with Newcomb rate 5023.88475"/cy + 1.11"/cy² * t²
                23.7571888889 + (5023.88475 * t + 1.11 * t * t) / 3600.0
            }
        }
        return meanAyanamsha + nutationPsiDeg
    }

    /**
     * Apparent geocentric tropical longitude of the Moon via Chapront ELP-2000/82
     * (full 60-term periodic table from Meeus Chapter 47, accuracy ~10 arcseconds).
     */
    fun computeMoonTropicalLongitude(jdEt: Double, nutationPsiDeg: Double): Double {
        val t = (jdEt - 2451545.0) / 36525.0
        val t2 = t * t
        val t3 = t2 * t
        val t4 = t3 * t

        val lp = normalize360(
            218.3164477 + 481267.88123421 * t - 0.0015786 * t2 + t3 / 538841.0 - t4 / 65194000.0
        )
        val d = normalize360(
            297.8501921 + 445267.1114034 * t - 0.0018819 * t2 + t3 / 545868.0 - t4 / 113065000.0
        )
        val m = normalize360(
            357.5291092 + 35999.0502909 * t - 0.0001536 * t2 + t3 / 24490000.0
        )
        val mp = normalize360(
            134.9633964 + 477198.8675055 * t + 0.0087414 * t2 + t3 / 69699.0 - t4 / 14712000.0
        )
        val f = normalize360(
            93.2720950 + 483202.0175233 * t - 0.0036539 * t2 - t3 / 3526000.0 + t4 / 863310000.0
        )

        val a1 = normalize360(119.75 + 131.849 * t) * DEG2RAD
        val a2 = normalize360(53.09 + 479264.290 * t) * DEG2RAD
        val e = 1.0 - 0.002516 * t - 0.0000074 * t2

        var sumL = 0.0
        for (term in ELP_MOON_LON_TERMS) {
            val kd = term[0]
            val km = term[1]
            val kmp = term[2]
            val kf = term[3]
            val coeff = term[4]
            var factor = 1.0
            when (abs(km)) {
                1 -> factor = e
                2 -> factor = e * e
            }
            val arg = (kd * d + km * m + kmp * mp + kf * f) * DEG2RAD
            sumL += coeff * factor * sin(arg)
        }

        // Additive planetary & flattening corrections (Meeus Ch. 47)
        sumL += 3958.0 * sin(a1) + 1962.0 * sin((lp - f) * DEG2RAD) + 318.0 * sin(a2)

        return normalize360(lp + sumL / 1_000_000.0 + nutationPsiDeg)
    }

    /** Mean Ascending Lunar Node (Rahu), apparent tropical longitude. */
    fun computeMeanRahuTropicalLongitude(jdEt: Double, nutationPsiDeg: Double): Double {
        val t = (jdEt - 2451545.0) / 36525.0
        val t2 = t * t
        val t3 = t2 * t
        val t4 = t3 * t
        val omega = 125.0445479 - 1934.1362891 * t + 0.0020754 * t2 + t3 / 467441.0 - t4 / 60616000.0
        return normalize360(omega + nutationPsiDeg)
    }

    /**
     * Evaluate heliocentric VSOP87D coordinates (L rad, B rad, R AU) at Julian millennia tau.
     */
    private fun evalVsopSeries(tau: Double, series: Array<Array<DoubleArray>>): Double {
        var result = 0.0
        var tauPow = 1.0
        for (orderTerms in series) {
            var sum = 0.0
            for (term in orderTerms) {
                sum += term[0] * cos(term[1] + term[2] * tau)
            }
            result += sum * tauPow
            tauPow *= tau
        }
        return result
    }

    private fun heliocentricCoords(jdEt: Double, data: VsopPlanetData): Triple<Double, Double, Double> {
        val tau = (jdEt - 2451545.0) / 365250.0
        val l = evalVsopSeries(tau, data.lTerms)
        val b = evalVsopSeries(tau, data.bTerms)
        val r = evalVsopSeries(tau, data.rTerms)
        return Triple(l, b, r)
    }

    /**
     * Convert VSOP87 dynamical ecliptic longitude to FK5 apparent tropical longitude.
     */
    private fun vsopToFk5CorrectionDeg(lonDeg: Double, latDeg: Double, tCenturies: Double): Double {
        val lp = (lonDeg - 1.397 * tCenturies - 0.00031 * tCenturies * tCenturies) * DEG2RAD
        return (-0.09033 + 0.03916 * (cos(lp) + sin(lp)) * tan(latDeg * DEG2RAD)) / 3600.0
    }

    /**
     * Compute apparent geocentric tropical longitude of Sun and all major planets
     * with light-time iteration, FK5 correction, aberration, and nutation.
     */
    fun computePlanetarySnapshot(jdUt: Double, ayanamshaType: AyanamshaType): PlanetarySnapshot {
        val jdEt = jdUtToJdEt(jdUt)
        val t = (jdEt - 2451545.0) / 36525.0
        val nutation = computeNutation(jdEt)
        val ayanamsha = computeAyanamsha(jdEt, ayanamshaType, nutation.deltaPsiDeg)

        // Earth heliocentric (L0, B0, R0)
        val (l0, b0, r0) = heliocentricCoords(jdEt, Vsop87Data.EARTH)
        val x0 = r0 * cos(b0) * cos(l0)
        val y0 = r0 * cos(b0) * sin(l0)
        val z0 = r0 * sin(b0)

        // Apparent tropical Sun longitude
        val sunGeomLonDeg = normalize360(l0 * RAD2DEG + 180.0)
        val sunGeomLatDeg = -b0 * RAD2DEG
        val sunFk5 = vsopToFk5CorrectionDeg(sunGeomLonDeg, sunGeomLatDeg, t)
        val sunAberrationDeg = (-20.4898 / r0) / 3600.0
        val sunTrop = normalize360(sunGeomLonDeg + sunFk5 + sunAberrationDeg + nutation.deltaPsiDeg)

        // Helper for geocentric planet longitude with light-time correction
        fun geocentricPlanetTrop(planetData: VsopPlanetData): Double {
            var tauLight = 0.0
            var geoLonDeg = 0.0
            var geoLatDeg = 0.0
            for (iter in 0..1) {
                val (lp, bp, rp) = heliocentricCoords(jdEt - tauLight, planetData)
                val xp = rp * cos(bp) * cos(lp)
                val yp = rp * cos(bp) * sin(lp)
                val zp = rp * sin(bp)
                val dx = xp - x0
                val dy = yp - y0
                val dz = zp - z0
                val dist = sqrt(dx * dx + dy * dy + dz * dz)
                tauLight = 0.0057755183 * dist
                geoLonDeg = normalize360(atan2(dy, dx) * RAD2DEG)
                geoLatDeg = atan2(dz, sqrt(dx * dx + dy * dy)) * RAD2DEG
            }
            val fk5 = vsopToFk5CorrectionDeg(geoLonDeg, geoLatDeg, t)
            // Annual aberration in ecliptic longitude
            val aberrDeg = (-20.49552 * cos((sunTrop - geoLonDeg) * DEG2RAD) / cos(geoLatDeg * DEG2RAD)) / 3600.0
            return normalize360(geoLonDeg + fk5 + aberrDeg + nutation.deltaPsiDeg)
        }

        val moonTrop = computeMoonTropicalLongitude(jdEt, nutation.deltaPsiDeg)
        val mercuryTrop = geocentricPlanetTrop(Vsop87Data.MERCURY)
        val venusTrop = geocentricPlanetTrop(Vsop87Data.VENUS)
        val marsTrop = geocentricPlanetTrop(Vsop87Data.MARS)
        val jupiterTrop = geocentricPlanetTrop(Vsop87Data.JUPITER)
        val saturnTrop = geocentricPlanetTrop(Vsop87Data.SATURN)
        val rahuTrop = computeMeanRahuTropicalLongitude(jdEt, nutation.deltaPsiDeg)
        val ketuTrop = normalize360(rahuTrop + 180.0)

        val sidereal = mapOf(
            Planet.SUN to normalize360(sunTrop - ayanamsha),
            Planet.MOON to normalize360(moonTrop - ayanamsha),
            Planet.MARS to normalize360(marsTrop - ayanamsha),
            Planet.MERCURY to normalize360(mercuryTrop - ayanamsha),
            Planet.JUPITER to normalize360(jupiterTrop - ayanamsha),
            Planet.VENUS to normalize360(venusTrop - ayanamsha),
            Planet.SATURN to normalize360(saturnTrop - ayanamsha),
            Planet.RAHU to normalize360(rahuTrop - ayanamsha),
            Planet.KETU to normalize360(ketuTrop - ayanamsha)
        )

        return PlanetarySnapshot(
            jdUt = jdUt,
            ayanamshaDeg = ayanamsha,
            trueObliquityDeg = nutation.trueObliquityDeg,
            nutationPsiDeg = nutation.deltaPsiDeg,
            siderealLongitudes = sidereal,
            tropicalSunLon = sunTrop,
            tropicalMoonLon = moonTrop
        )
    }

    /**
     * Compute exact Placidus house cusps (1..12) and planet house placements
     * for a given planetary snapshot, latitude (N+), and longitude (E+).
     */
    fun computePlacidusChart(
        snapshot: PlanetarySnapshot,
        latitudeDeg: Double,
        longitudeDeg: Double
    ): PlacidusChart {
        val jdUt = snapshot.jdUt
        val tUt = (jdUt - 2451545.0) / 36525.0

        // Greenwich Mean Sidereal Time in degrees (IAU 1982 / Meeus Ch. 12 Eq 12.4)
        val gmstDeg = normalize360(
            280.46061837 + 360.98564736629 * (jdUt - 2451545.0) +
                0.000387933 * tUt * tUt - (tUt * tUt * tUt) / 38710000.0
        )

        val epsRad = snapshot.trueObliquityDeg * DEG2RAD
        val cosEps = cos(epsRad)
        val sinEps = sin(epsRad)
        val tanEps = tan(epsRad)
        val phiRad = latitudeDeg.coerceIn(-66.0, 66.0) * DEG2RAD
        val tanPhi = tan(phiRad)

        // Greenwich Apparent Sidereal Time -> Local RAMC (degrees)
        val gastDeg = normalize360(gmstDeg + snapshot.nutationPsiDeg * cosEps)
        val ramcDeg = normalize360(gastDeg + longitudeDeg)
        val ramcRad = ramcDeg * DEG2RAD

        // Midheaven (MC, 10th cusp tropical)
        val mcTrop = normalize360(atan2(sin(ramcRad), cos(ramcRad) * cosEps) * RAD2DEG)

        // Ascendant (ASC, 1st cusp tropical)
        val ascTrop = normalize360(
            atan2(cos(ramcRad), -(sin(ramcRad) * cosEps + tanPhi * sinEps)) * RAD2DEG
        )

        // Iterative Placidus semi-arc solver for diurnal (11, 12) and nocturnal (2, 3) cusps
        fun solvePlacidusCusp(isDiurnal: Boolean, fraction: Double, initOffsetDeg: Double): Double {
            var raDeg = normalize360(ramcDeg + initOffsetDeg)
            repeat(24) {
                val raRad = raDeg * DEG2RAD
                val declRad = atan(sin(raRad) * tanEps)
                val sinAd = (tanPhi * tan(declRad)).coerceIn(-0.999999, 0.999999)
                val adDeg = asin(sinAd) * RAD2DEG
                raDeg = if (isDiurnal) {
                    normalize360(ramcDeg + fraction * (90.0 + adDeg))
                } else {
                    normalize360(ramcDeg + 180.0 - fraction * (90.0 - adDeg))
                }
            }
            val finalRaRad = raDeg * DEG2RAD
            return normalize360(atan2(sin(finalRaRad), cos(finalRaRad) * cosEps) * RAD2DEG)
        }

        val cusp11Trop = solvePlacidusCusp(isDiurnal = true, fraction = 1.0 / 3.0, initOffsetDeg = 30.0)
        val cusp12Trop = solvePlacidusCusp(isDiurnal = true, fraction = 2.0 / 3.0, initOffsetDeg = 60.0)
        val cusp2Trop = solvePlacidusCusp(isDiurnal = false, fraction = 2.0 / 3.0, initOffsetDeg = 120.0)
        val cusp3Trop = solvePlacidusCusp(isDiurnal = false, fraction = 1.0 / 3.0, initOffsetDeg = 150.0)

        val cuspsTropical = doubleArrayOf(
            ascTrop,                         // House 1
            cusp2Trop,                       // House 2
            cusp3Trop,                       // House 3
            normalize360(mcTrop + 180.0),    // House 4 (IC)
            normalize360(cusp11Trop + 180.0),// House 5
            normalize360(cusp12Trop + 180.0),// House 6
            normalize360(ascTrop + 180.0),   // House 7 (DSC)
            normalize360(cusp2Trop + 180.0), // House 8
            normalize360(cusp3Trop + 180.0), // House 9
            mcTrop,                          // House 10 (MC)
            cusp11Trop,                      // House 11
            cusp12Trop                       // House 12
        )

        val cuspsSidereal = DoubleArray(12) { idx ->
            normalize360(cuspsTropical[idx] - snapshot.ayanamshaDeg)
        }

        val planetHouses = snapshot.siderealLongitudes.mapValues { (_, lon) ->
            findPlacidusHouse(lon, cuspsSidereal)
        }

        return PlacidusChart(
            snapshot = snapshot,
            cuspsSidereal = cuspsSidereal,
            cuspsTropical = cuspsTropical,
            ascendantSidereal = cuspsSidereal[0],
            mcSidereal = cuspsSidereal[9],
            planetHouses = planetHouses
        )
    }

    /**
     * Find which Placidus house (1..12) contains sidereal longitude [lon].
     */
    fun findPlacidusHouse(lon: Double, cuspsSidereal: DoubleArray): Int {
        val p = normalize360(lon)
        for (i in 0 until 12) {
            val start = cuspsSidereal[i]
            val end = cuspsSidereal[(i + 1) % 12]
            val span = normalize360(end - start)
            val offset = normalize360(p - start)
            if (offset < span) return i + 1
        }
        return 1
    }

    /**
     * Approximate local Sunrise and Sunset hours (standard upper limb with atmospheric refraction -0.833°).
     */
    fun computeSunriseSunsetLocalHours(date: CivilDate, location: GeoLocation): Pair<Double, Double> {
        val jdNoonUt = CivilDate.julianDay(date.year, date.month, date.day, 12.0 - location.tzOffsetHours)
        val jdEt = jdUtToJdEt(jdNoonUt)
        val nut = computeNutation(jdEt)
        val (l0, _, _) = heliocentricCoords(jdEt, Vsop87Data.EARTH)
        val sunLonRad = normalize360(l0 * RAD2DEG + 180.0) * DEG2RAD
        val epsRad = nut.trueObliquityDeg * DEG2RAD

        val declRad = asin(sin(epsRad) * sin(sunLonRad))
        val raDeg = normalize360(atan2(cos(epsRad) * sin(sunLonRad), cos(sunLonRad)) * RAD2DEG)

        // Equation of time via mean solar longitude L0
        val t = (jdEt - 2451545.0) / 36525.0
        val meanLonSun = normalize360(280.46646 + 36000.76983 * t + 0.0003032 * t * t)
        var eotDeg = meanLonSun - 0.0057183 - raDeg + nut.deltaPsiDeg * cos(epsRad)
        while (eotDeg > 180.0) eotDeg -= 360.0
        while (eotDeg < -180.0) eotDeg += 360.0
        val eotHours = eotDeg / 15.0

        val phiRad = location.latitude * DEG2RAD
        val cosH0 = (sin(-0.8333 * DEG2RAD) - sin(phiRad) * sin(declRad)) / (cos(phiRad) * cos(declRad))
        val h0Hours = acos(cosH0.coerceIn(-1.0, 1.0)) * RAD2DEG / 15.0

        val solarNoonLocal = 12.0 + location.tzOffsetHours - location.longitude / 15.0 - eotHours
        val sunrise = (solarNoonLocal - h0Hours).coerceIn(3.0, 9.5)
        val sunset = (solarNoonLocal + h0Hours).coerceIn(15.0, 22.0)
        return sunrise to sunset
    }

    /**
     * Approximate local Sunrise hour (standard upper limb with atmospheric refraction -0.833°).
     */
    fun computeSunriseLocalHours(date: CivilDate, location: GeoLocation): Double =
        computeSunriseSunsetLocalHours(date, location).first

    /**
     * Approximate local Sunset hour (standard upper limb with atmospheric refraction -0.833°).
     */
    fun computeSunsetLocalHours(date: CivilDate, location: GeoLocation): Double =
        computeSunriseSunsetLocalHours(date, location).second

    // IAU 1980 Nutation terms: [D, M, M', F, Omega, psi0, psiT, eps0, epsT] (in 0.0001")
    private val NUTATION_TERMS = arrayOf(
        doubleArrayOf(0.0, 0.0, 0.0, 0.0, 1.0, -171996.0, -174.2, 92025.0, 8.9),
        doubleArrayOf(-2.0, 0.0, 0.0, 2.0, 2.0, -13187.0, -1.6, 5736.0, -3.1),
        doubleArrayOf(0.0, 0.0, 0.0, 2.0, 2.0, -2274.0, -0.2, 977.0, -0.5),
        doubleArrayOf(0.0, 0.0, 0.0, 0.0, 2.0, 2062.0, 0.2, -895.0, 0.5),
        doubleArrayOf(0.0, 1.0, 0.0, 0.0, 0.0, 1426.0, -3.4, 54.0, -0.1),
        doubleArrayOf(0.0, 0.0, 1.0, 0.0, 0.0, 712.0, 0.1, -7.0, 0.0),
        doubleArrayOf(-2.0, 1.0, 0.0, 2.0, 2.0, -517.0, 1.2, 224.0, -0.6),
        doubleArrayOf(0.0, 0.0, 0.0, 2.0, 1.0, -386.0, -0.4, 200.0, 0.0),
        doubleArrayOf(0.0, 0.0, 1.0, 2.0, 2.0, -301.0, 0.0, 129.0, -0.1),
        doubleArrayOf(-2.0, -1.0, 0.0, 2.0, 2.0, 217.0, -0.5, -95.0, 0.3),
        doubleArrayOf(-2.0, 0.0, 1.0, 0.0, 0.0, -158.0, 0.0, 0.0, 0.0),
        doubleArrayOf(-2.0, 0.0, 0.0, 2.0, 1.0, 129.0, 0.1, -70.0, 0.0),
        doubleArrayOf(0.0, 0.0, -1.0, 2.0, 2.0, 123.0, 0.0, -53.0, 0.0),
        doubleArrayOf(2.0, 0.0, 0.0, 0.0, 0.0, 63.0, 0.0, 0.0, 0.0),
        doubleArrayOf(0.0, 0.0, 1.0, 0.0, 1.0, 63.0, 0.1, -33.0, 0.0),
        doubleArrayOf(2.0, 0.0, -1.0, 2.0, 2.0, -59.0, 0.0, 26.0, 0.0),
        doubleArrayOf(0.0, 0.0, -1.0, 0.0, 1.0, -58.0, -0.1, 32.0, 0.0),
        doubleArrayOf(0.0, 0.0, 1.0, 2.0, 1.0, -51.0, 0.0, 27.0, 0.0),
        doubleArrayOf(-2.0, 0.0, 2.0, 0.0, 0.0, 48.0, 0.0, 0.0, 0.0),
        doubleArrayOf(0.0, 0.0, -2.0, 2.0, 1.0, 46.0, 0.0, -24.0, 0.0),
        doubleArrayOf(2.0, 0.0, 0.0, 2.0, 2.0, -38.0, 0.0, 16.0, 0.0),
        doubleArrayOf(0.0, 0.0, 2.0, 2.0, 2.0, -31.0, 0.0, 13.0, 0.0)
    )

    // Chapront ELP-2000/82 60 periodic terms for Moon's longitude (Meeus Table 47.A)
    // Columns: [D, M, M', F, coefficient in 0.000001 deg]
    private val ELP_MOON_LON_TERMS = arrayOf(
        intArrayOf(0, 0, 1, 0, 6288774),
        intArrayOf(2, 0, -1, 0, 1274027),
        intArrayOf(2, 0, 0, 0, 658314),
        intArrayOf(0, 0, 2, 0, 213618),
        intArrayOf(0, 1, 0, 0, -185116),
        intArrayOf(0, 0, 0, 2, -114332),
        intArrayOf(2, 0, -2, 0, 58793),
        intArrayOf(2, -1, -1, 0, 57066),
        intArrayOf(2, 0, 1, 0, 53322),
        intArrayOf(2, -1, 0, 0, 45758),
        intArrayOf(0, 1, -1, 0, -40923),
        intArrayOf(1, 0, 0, 0, -34720),
        intArrayOf(0, 1, 1, 0, -30383),
        intArrayOf(2, 0, 0, -2, 15327),
        intArrayOf(0, 0, 1, 2, -12528),
        intArrayOf(0, 0, 1, -2, 10980),
        intArrayOf(4, 0, -1, 0, 10675),
        intArrayOf(0, 0, 3, 0, 10034),
        intArrayOf(4, 0, -2, 0, 8548),
        intArrayOf(2, 1, -1, 0, -7888),
        intArrayOf(2, 1, 0, 0, -6766),
        intArrayOf(1, 0, -1, 0, -5163),
        intArrayOf(1, 1, 0, 0, 4987),
        intArrayOf(2, -1, 1, 0, 4036),
        intArrayOf(2, 0, 2, 0, 3994),
        intArrayOf(4, 0, 0, 0, 3861),
        intArrayOf(2, 0, -3, 0, 3665),
        intArrayOf(0, 1, -2, 0, -2689),
        intArrayOf(2, 0, -1, 2, -2602),
        intArrayOf(2, -1, -2, 0, 2390),
        intArrayOf(1, 0, 1, 0, -2348),
        intArrayOf(2, -2, 0, 0, 2236),
        intArrayOf(0, 1, 2, 0, -2120),
        intArrayOf(0, 2, 0, 0, -2069),
        intArrayOf(2, -2, -1, 0, 2048),
        intArrayOf(2, 0, 1, -2, -1773),
        intArrayOf(2, 0, 0, 2, -1595),
        intArrayOf(4, -1, -1, 0, 1215),
        intArrayOf(0, 0, 2, 2, -1110),
        intArrayOf(3, 0, -1, 0, -892),
        intArrayOf(2, 1, 1, 0, -810),
        intArrayOf(4, -1, -2, 0, 759),
        intArrayOf(0, 2, -1, 0, -713),
        intArrayOf(2, 2, -1, 0, -700),
        intArrayOf(2, 1, -2, 0, 691),
        intArrayOf(2, -1, 0, -2, 596),
        intArrayOf(4, 0, 1, 0, 549),
        intArrayOf(0, 0, 4, 0, 537),
        intArrayOf(4, -1, 0, 0, 520),
        intArrayOf(1, 0, -2, 0, -487),
        intArrayOf(2, 1, 0, -2, -399),
        intArrayOf(0, 0, 2, -2, -381),
        intArrayOf(1, 1, 1, 0, 351),
        intArrayOf(3, 0, -2, 0, -340),
        intArrayOf(4, 0, -3, 0, 330),
        intArrayOf(2, -1, 2, 0, 327),
        intArrayOf(0, 2, 1, 0, -323),
        intArrayOf(1, 1, -1, 0, 299),
        intArrayOf(2, 0, 3, 0, 294)
    )
}
