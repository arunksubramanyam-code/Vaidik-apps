package com.example.astrology

import com.example.ephemeris.EphemerisEngine.PlacidusChart
import com.example.ephemeris.EphemerisEngine.Planet
import com.example.ephemeris.EphemerisEngine.PlanetarySnapshot
import com.example.ephemeris.angularSeparation
import com.example.ephemeris.normalize360

/**
 * Krishnamurti Paddhati (KP) Sub-Lord, House Significator, and 3-Layer BPHS D60 Chain evaluator.
 */
object KpAstrologyEngine {

    private val VIMSHOTTARI_ORDER = listOf(
        Planet.KETU,
        Planet.VENUS,
        Planet.SUN,
        Planet.MOON,
        Planet.MARS,
        Planet.RAHU,
        Planet.JUPITER,
        Planet.SATURN,
        Planet.MERCURY
    )

    private val VIMSHOTTARI_YEARS = mapOf(
        Planet.KETU to 7.0,
        Planet.VENUS to 20.0,
        Planet.SUN to 6.0,
        Planet.MOON to 10.0,
        Planet.MARS to 7.0,
        Planet.RAHU to 18.0,
        Planet.JUPITER to 16.0,
        Planet.SATURN to 19.0,
        Planet.MERCURY to 17.0
    )

    private const val TOTAL_VIMSHOTTARI_YEARS = 120.0

    data class KpPosition(
        val longitude: Double,
        val rashi: Rashi,
        val signLord: Planet,
        val nakshatra: Nakshatra,
        val starLord: Planet,
        val subLord: Planet,
        val pada: Int
    )

    data class KpSignification(
        val planet: Planet,
        val starLord: Planet,
        val starLordOccupiedHouse: Int,
        val planetOccupiedHouse: Int,
        val starLordOwnedHouses: Set<Int>,
        val planetOwnedHouses: Set<Int>,
        val nodeAgentHouses: Set<Int>,
        val allSignifiedHouses: List<Int>
    ) {
        val vivahaMatches: List<Int>
            get() = allSignifiedHouses.filter { it == 2 || it == 7 || it == 11 }

        val signifiesVivahaHouses: Boolean
            get() = vivahaMatches.isNotEmpty()
    }

    data class D60ChainLayer(
        val role: String,
        val planet: Planet,
        val longitude: Double,
        val deity: BphsD60Deity
    )

    data class D60ChainEvaluation(
        val planetLayer: D60ChainLayer,
        val starLordLayer: D60ChainLayer,
        val d9LordLayer: D60ChainLayer
    ) {
        val totalScore: Int
            get() = planetLayer.deity.score + starLordLayer.deity.score + d9LordLayer.deity.score

        val isNonNegative: Boolean
            get() = totalScore >= 0
    }

    /**
     * Compute KP Sign Lord, Star Lord, and Sub-Lord (249-division Vimshottari proportion)
     * for any sidereal longitude.
     */
    fun getKpPosition(siderealLon: Double): KpPosition {
        val norm = normalize360(siderealLon)
        val rashi = Rashi.fromLongitude(norm)
        val nakshatra = Nakshatra.fromLongitude(norm)
        val pada = Nakshatra.padaFromLongitude(norm)

        val degInNakshatra = norm % Nakshatra.NAKSHATRA_SPAN_DEG
        val startIndex = VIMSHOTTARI_ORDER.indexOf(nakshatra.starLord)

        var cursorDeg = 0.0
        var subLord = nakshatra.starLord
        for (offset in 0 until 9) {
            val lord = VIMSHOTTARI_ORDER[(startIndex + offset) % 9]
            val years = VIMSHOTTARI_YEARS.getValue(lord)
            val subSpanDeg = Nakshatra.NAKSHATRA_SPAN_DEG * (years / TOTAL_VIMSHOTTARI_YEARS)
            if (degInNakshatra < cursorDeg + subSpanDeg || offset == 8) {
                subLord = lord
                break
            }
            cursorDeg += subSpanDeg
        }

        return KpPosition(
            longitude = norm,
            rashi = rashi,
            signLord = rashi.lord,
            nakshatra = nakshatra,
            starLord = nakshatra.starLord,
            subLord = subLord,
            pada = pada
        )
    }

    /**
     * Compute KP Placidus house significators for [planet]:
     * Level 1 (A): Placidus house occupied by planet's Star Lord
     * Level 2 (B): Placidus house occupied by the planet itself
     * Level 3 (C): Placidus houses owned (by cusp sign lord) by planet's Star Lord
     * Level 4 (D): Placidus houses owned (by cusp sign lord) by the planet itself
     * Plus KP Node Agent Rule for Rahu & Ketu (conjunct planets within 3°20' and sign dispositor).
     */
    fun computeSignifications(chart: PlacidusChart, planet: Planet): KpSignification {
        val longitudes = chart.snapshot.siderealLongitudes
        val planetLon = longitudes.getValue(planet)
        val kpPos = getKpPosition(planetLon)
        val starLord = kpPos.starLord

        val cuspOwners: Map<Int, Planet> = (1..12).associateWith { house ->
            Rashi.fromLongitude(chart.cusp(house)).lord
        }

        fun housesOwnedBy(p: Planet): Set<Int> {
            if (p == Planet.RAHU || p == Planet.KETU) return emptySet()
            return cuspOwners.filterValues { it == p }.keys
        }

        val planetOcc = chart.planetHouses.getValue(planet)
        val starOcc = chart.planetHouses.getValue(starLord)
        val starOwned = housesOwnedBy(starLord)
        val planetOwned = housesOwnedBy(planet)

        val nodeAgentHouses = mutableSetOf<Int>()
        if (planet == Planet.RAHU || planet == Planet.KETU) {
            // Node acts as agent of its Sign Lord (dispositor) and planets closely conjunct it
            val signLord = kpPos.signLord
            nodeAgentHouses += chart.planetHouses.getValue(signLord)
            nodeAgentHouses += housesOwnedBy(signLord)

            for ((other, otherLon) in longitudes) {
                if (other != planet && other != Planet.RAHU && other != Planet.KETU) {
                    if (angularSeparation(planetLon, otherLon) <= 3.3333) {
                        nodeAgentHouses += chart.planetHouses.getValue(other)
                        nodeAgentHouses += housesOwnedBy(other)
                    }
                }
            }
        }

        val combined = buildSet {
            add(starOcc)
            add(planetOcc)
            addAll(starOwned)
            addAll(planetOwned)
            addAll(nodeAgentHouses)
        }.sorted()

        return KpSignification(
            planet = planet,
            starLord = starLord,
            starLordOccupiedHouse = starOcc,
            planetOccupiedHouse = planetOcc,
            starLordOwnedHouses = starOwned,
            planetOwnedHouses = planetOwned,
            nodeAgentHouses = nodeAgentHouses,
            allSignifiedHouses = combined
        )
    }

    /**
     * Evaluate the 3-layer BPHS Shashtiamsha (D60) Chain Score for a planet (e.g., 7th Cusp Sub-Lord):
     *   Layer 1: Planet itself -> BPHS D60 deity (+1 Saumya / -1 Krura)
     *   Layer 2: Planet's Star Lord -> BPHS D60 deity (+1 Saumya / -1 Krura)
     *   Layer 3: Planet's Navamsha (D9) Sign Lord -> BPHS D60 deity (+1 Saumya / -1 Krura)
     */
    fun evaluateThreeLayerD60Chain(
        snapshot: PlanetarySnapshot,
        planet: Planet
    ): D60ChainEvaluation {
        val longitudes = snapshot.siderealLongitudes

        val planetLon = longitudes.getValue(planet)
        val planetDeity = BphsD60Deity.fromLongitude(planetLon)

        val starLord = Nakshatra.fromLongitude(planetLon).starLord
        val starLordLon = longitudes.getValue(starLord)
        val starLordDeity = BphsD60Deity.fromLongitude(starLordLon)

        val d9Lord = NavamshaInfo.fromLongitude(planetLon).navamshaLord
        val d9LordLon = longitudes.getValue(d9Lord)
        val d9LordDeity = BphsD60Deity.fromLongitude(d9LordLon)

        return D60ChainEvaluation(
            planetLayer = D60ChainLayer("Planet", planet, planetLon, planetDeity),
            starLordLayer = D60ChainLayer("Star Lord", starLord, starLordLon, starLordDeity),
            d9LordLayer = D60ChainLayer("D9 Lord", d9Lord, d9LordLon, d9LordDeity)
        )
    }
}
