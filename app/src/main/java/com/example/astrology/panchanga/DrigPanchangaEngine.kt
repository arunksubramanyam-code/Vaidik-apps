package com.example.astrology.panchanga

import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.EphemerisEngine
import com.example.ephemeris.GeoLocation

/**
 * Default Dṛg Gaṇita provider wrapping the existing EphemerisEngine untouched.
 */
object DrigPanchangaEngine : PanchangaEngineProvider {
    override val id: PanchangaEngineId = PanchangaEngineId.DRIG
    override val isVerified: Boolean = true
    override val isAvailable: Boolean = true
    override val notice: String? = null

    override fun computeInstant(
        jdUt: Double,
        location: GeoLocation,
        ayanamsha: AyanamshaType
    ): PanchangaInstant {
        val snap = EphemerisEngine.computePlanetarySnapshot(jdUt, ayanamsha)
        return PanchangaInstant(
            engineId = PanchangaEngineId.DRIG,
            jdUt = jdUt,
            sunLon = snap.siderealLongitudes.getValue(EphemerisEngine.Planet.SUN),
            moonLon = snap.siderealLongitudes.getValue(EphemerisEngine.Planet.MOON),
            rahuLon = snap.siderealLongitudes.getValue(EphemerisEngine.Planet.RAHU),
            ayanamsha = snap.ayanamshaDeg
        )
    }

    override fun computeSolarTimes(date: CivilDate, location: GeoLocation): PanchangaSolarTimes {
        val (sr, ss) = EphemerisEngine.computeSunriseSunsetLocalHours(date, location)
        return PanchangaSolarTimes(sunriseLocalHours = sr, sunsetLocalHours = ss)
    }

    override fun computeLunarTimes(date: CivilDate, location: GeoLocation): PanchangaLunarTimes =
        TopocentricLunarTimes.computeLunarTimes(date, location)
}
