package com.example.astrology

import com.example.ephemeris.EphemerisEngine.Planet
import com.example.ephemeris.angularSeparation
import com.example.ephemeris.normalize360
import kotlin.math.floor
import java.util.Locale

enum class PitruDoshaSeverity(val label: String) {
    NONE("None"),
    MILD("Mild"),
    MODERATE("Moderate"),
    STRONG("Strong")
}

data class PitruDoshaResult(
    val detected: Boolean,
    val rawSeverity: PitruDoshaSeverity,
    val severity: PitruDoshaSeverity,
    val mitigatedByJupiter: Boolean,
    val jupiterTargets: List<String>,
    val summary: String,
    val reasons: List<String>
) {
    companion object {
        val NONE = PitruDoshaResult(
            detected = false,
            rawSeverity = PitruDoshaSeverity.NONE,
            severity = PitruDoshaSeverity.NONE,
            mitigatedByJupiter = false,
            jupiterTargets = emptyList(),
            summary = "",
            reasons = emptyList()
        )
    }
}

/**
 * Automated Pitru Dosha detection engine (UI-only practitioner alert).
 * Strictly excluded from all PDF and print exports.
 */
object PitruDoshaEngine {

    // 0=Aries/Mesha .. 11=Pisces/Meena
    private val SIGN_LORDS = arrayOf(
        Planet.MARS, Planet.VENUS, Planet.MERCURY, Planet.MOON, Planet.SUN, Planet.MERCURY,
        Planet.VENUS, Planet.MARS, Planet.JUPITER, Planet.SATURN, Planet.SATURN, Planet.JUPITER
    )

    private val DEBILITATION_SIGN = mapOf(
        Planet.SUN to 6,
        Planet.MOON to 7,
        Planet.MARS to 3,
        Planet.MERCURY to 11,
        Planet.JUPITER to 9,
        Planet.VENUS to 5,
        Planet.SATURN to 0
    )

    private val PLANET_LABELS = mapOf(
        Planet.SUN to "Sun",
        Planet.MOON to "Moon",
        Planet.MARS to "Mars",
        Planet.MERCURY to "Mercury",
        Planet.JUPITER to "Jupiter",
        Planet.VENUS to "Venus",
        Planet.SATURN to "Saturn",
        Planet.RAHU to "Rahu",
        Planet.KETU to "Ketu"
    )

    private val DUSTHANA_HOUSES = setOf(6, 8, 12)
    private val NATURAL_MALEFICS = listOf(Planet.SATURN, Planet.MARS, Planet.RAHU, Planet.KETU)
    private val HEAVY_AFFLICTORS = listOf(Planet.RAHU, Planet.KETU, Planet.SATURN)

    private fun signOf(lon: Double): Int = floor(normalize360(lon) / 30.0).toInt().coerceIn(0, 11)

    private fun houseOf(signIdx: Int, lagnaSignIdx: Int): Int = ((signIdx - lagnaSignIdx + 12) % 12) + 1

    private fun ordinal(n: Int): String = when (n) {
        1 -> "1st"
        2 -> "2nd"
        3 -> "3rd"
        else -> "${n}th"
    }

    private fun aspectOffsets(planet: Planet): IntArray = when (planet) {
        Planet.SATURN -> intArrayOf(2, 6, 9) // 3rd, 7th, 10th
        Planet.MARS -> intArrayOf(3, 6, 7)   // 4th, 7th, 8th
        Planet.JUPITER, Planet.RAHU, Planet.KETU -> intArrayOf(4, 6, 8) // 5th, 7th, 9th
        else -> intArrayOf(6) // 7th
    }

    private fun planetAspectsSign(planet: Planet, fromSign: Int, targetSign: Int): Boolean {
        val delta = (targetSign - fromSign + 12) % 12
        return aspectOffsets(planet).contains(delta)
    }

    private data class AfflictionInfo(val occ: List<Planet>, val asp: List<Planet>) {
        val isAfflicted: Boolean get() = occ.isNotEmpty() || asp.isNotEmpty()
    }

    private fun findAfflictionsOnSign(
        targetSign: Int,
        signMap: Map<Planet, Int>,
        afflictors: List<Planet>
    ): AfflictionInfo {
        val occ = mutableListOf<Planet>()
        val asp = mutableListOf<Planet>()
        for (p in afflictors) {
            val ps = signMap[p] ?: continue
            if (ps == targetSign) occ.add(p)
            else if (planetAspectsSign(p, ps, targetSign)) asp.add(p)
        }
        return AfflictionInfo(occ, asp)
    }

    private fun findAfflictionsOnPlanet(
        target: Planet,
        signMap: Map<Planet, Int>,
        afflictors: List<Planet>
    ): AfflictionInfo {
        val targetSign = signMap[target] ?: return AfflictionInfo(emptyList(), emptyList())
        val occ = mutableListOf<Planet>()
        val asp = mutableListOf<Planet>()
        for (p in afflictors) {
            if (p == target) continue
            val ps = signMap[p] ?: continue
            if (ps == targetSign) occ.add(p)
            else if (planetAspectsSign(p, ps, targetSign)) asp.add(p)
        }
        return AfflictionInfo(occ, asp)
    }

    private fun formatNames(planets: List<Planet>): String =
        planets.joinToString("/") { PLANET_LABELS[it] ?: it.name }

    fun evaluatePitruDosha(
        lagnaRashiNumber: Int,
        longitudesDeg: Map<Planet, Double>,
        rashiNumbers: Map<Planet, Int> = emptyMap()
    ): PitruDoshaResult {
        val lagnaSign = (lagnaRashiNumber - 1).coerceIn(0, 11)
        val signMap = mutableMapOf<Planet, Int>()
        for (p in PLANET_LABELS.keys) {
            val lon = longitudesDeg[p]
            val rNum = rashiNumbers[p]
            when {
                lon != null && lon.isFinite() -> signMap[p] = signOf(lon)
                rNum != null -> signMap[p] = (rNum - 1).coerceIn(0, 11)
            }
        }

        val strongReasons = mutableListOf<String>()
        val moderateReasons = mutableListOf<String>()
        val mildReasons = mutableListOf<String>()

        fun orbBetween(a: Planet, b: Planet): Double? {
            val la = longitudesDeg[a]
            val lb = longitudesDeg[b]
            return if (la != null && lb != null && la.isFinite() && lb.isFinite()) {
                angularSeparation(la, lb)
            } else null
        }

        val sunSign = signMap[Planet.SUN]
        val moonSign = signMap[Planet.MOON]
        val saturnSign = signMap[Planet.SATURN]
        val jupSign = signMap[Planet.JUPITER]
        val sunHouse = sunSign?.let { houseOf(it, lagnaSign) }

        val ninthSign = (lagnaSign + 8) % 12
        val ninthLord = SIGN_LORDS[ninthSign]
        val ninthLordSign = signMap[ninthLord]
        val ninthLordHouse = ninthLordSign?.let { houseOf(it, lagnaSign) }

        val fifthSign = (lagnaSign + 4) % 12
        val fifthLord = SIGN_LORDS[fifthSign]

        // Sun–Rahu / Sun–Ketu conjunctions
        for (node in listOf(Planet.RAHU, Planet.KETU)) {
            if (sunSign != null && signMap[node] == sunSign) {
                val orb = orbBetween(Planet.SUN, node)
                val hText = if (sunHouse != null) "${ordinal(sunHouse)} house" else "same Rashi"
                if (orb != null && orb <= 10.0) {
                    val orbStr = String.format(Locale.US, "%.1f° orb", orb)
                    strongReasons.add("Sun–${PLANET_LABELS[node]} in $hText ($orbStr)")
                } else {
                    val orbNote = if (orb != null) String.format(Locale.US, " (%.1f° orb)", orb) else ""
                    moderateReasons.add("Sun–${PLANET_LABELS[node]} in same Rashi, $hText$orbNote")
                }
            }
        }

        // 9th house occupants (Rahu, Ketu, Saturn) & 9th lord affliction
        val ninthHeavyOcc = HEAVY_AFFLICTORS.filter { signMap[it] == ninthSign }
        val ninthLordHeavyAff = findAfflictionsOnPlanet(ninthLord, signMap, HEAVY_AFFLICTORS)
        val ninthLordDebilitated = ninthLordSign != null && DEBILITATION_SIGN[ninthLord] == ninthLordSign
        val ninthLordDusthana = ninthLordHouse != null && DUSTHANA_HOUSES.contains(ninthLordHouse)
        val ninthLordAnyAfflicted = ninthLordHeavyAff.isAfflicted || ninthLordDebilitated || ninthLordDusthana

        if (ninthHeavyOcc.isNotEmpty() && ninthLordAnyAfflicted) {
            val details = mutableListOf<String>()
            if (ninthLordHeavyAff.occ.isNotEmpty()) details.add("conjunct ${formatNames(ninthLordHeavyAff.occ)}")
            if (ninthLordHeavyAff.asp.isNotEmpty()) details.add("aspected by ${formatNames(ninthLordHeavyAff.asp)}")
            if (ninthLordDebilitated) details.add("debilitated")
            if (ninthLordDusthana && ninthLordHouse != null) details.add("in ${ordinal(ninthLordHouse)} house")
            strongReasons.add(
                "${formatNames(ninthHeavyOcc)} in 9th house & 9th lord (${PLANET_LABELS[ninthLord]}) ${details.joinToString(", ")}"
            )
        } else {
            if (ninthHeavyOcc.isNotEmpty()) {
                moderateReasons.add("${formatNames(ninthHeavyOcc)} placed in 9th house")
            }
            if (ninthLordHeavyAff.isAfflicted) {
                val parts = mutableListOf<String>()
                if (ninthLordHeavyAff.occ.isNotEmpty()) parts.add("conjunct ${formatNames(ninthLordHeavyAff.occ)}")
                if (ninthLordHeavyAff.asp.isNotEmpty()) parts.add("aspected by ${formatNames(ninthLordHeavyAff.asp)}")
                moderateReasons.add("9th lord (${PLANET_LABELS[ninthLord]}) ${parts.joinToString(" & ")}")
            }
        }

        // Sun in 8th or 12th house AND conjunct/aspected by Saturn
        if (sunSign != null && saturnSign != null && (sunHouse == 8 || sunHouse == 12)) {
            val satConj = saturnSign == sunSign
            val satAsp = !satConj && planetAspectsSign(Planet.SATURN, saturnSign, sunSign)
            if (satConj || satAsp) {
                moderateReasons.add(
                    "Sun in ${ordinal(sunHouse)} house ${if (satConj) "conjunct" else "aspected by"} Saturn"
                )
            }
        }

        // Classical Pitru Shapa: 5th house / 5th lord AND Sun simultaneously afflicted by natural malefics
        val fifthHouseAff = findAfflictionsOnSign(fifthSign, signMap, NATURAL_MALEFICS)
        val fifthLordAff = findAfflictionsOnPlanet(fifthLord, signMap, NATURAL_MALEFICS)
        val sunMalAff = findAfflictionsOnPlanet(Planet.SUN, signMap, NATURAL_MALEFICS)
        if ((fifthHouseAff.isAfflicted || fifthLordAff.isAfflicted) && sunMalAff.isAfflicted) {
            val fifthLabel = if (fifthHouseAff.isAfflicted) "5th house" else "5th lord (${PLANET_LABELS[fifthLord]})"
            moderateReasons.add("Pitru Shapa: $fifthLabel & Sun both afflicted by natural malefics")
        }

        // Mild indicators
        for (node in listOf(Planet.RAHU, Planet.KETU)) {
            if (moonSign != null && signMap[node] == moonSign) {
                val orb = orbBetween(Planet.MOON, node)
                val orbStr = if (orb != null) String.format(Locale.US, " (%.1f° orb)", orb) else ""
                mildReasons.add("Moon–${PLANET_LABELS[node]} conjunction (lineage indicator)$orbStr")
            }
        }

        val ninthLordHasMalConj = ninthLordHeavyAff.occ.isNotEmpty()
        if (ninthLordDusthana && ninthLordHouse != null && !ninthLordHasMalConj && !(ninthHeavyOcc.isNotEmpty() && ninthLordAnyAfflicted)) {
            mildReasons.add("9th lord (${PLANET_LABELS[ninthLord]}) in ${ordinal(ninthLordHouse)} house (Dusthana)")
        }

        val rawSeverity = when {
            strongReasons.isNotEmpty() -> PitruDoshaSeverity.STRONG
            moderateReasons.isNotEmpty() -> PitruDoshaSeverity.MODERATE
            mildReasons.isNotEmpty() -> PitruDoshaSeverity.MILD
            else -> PitruDoshaSeverity.NONE
        }

        if (rawSeverity == PitruDoshaSeverity.NONE) return PitruDoshaResult.NONE

        val reasons = mutableListOf<String>().apply {
            addAll(strongReasons)
            addAll(moderateReasons)
            addAll(mildReasons)
        }

        val jupTargets = mutableListOf<String>()
        if (jupSign != null) {
            fun jupCovers(targetSign: Int?): Boolean =
                targetSign != null && (jupSign == targetSign || planetAspectsSign(Planet.JUPITER, jupSign, targetSign))
            if (jupCovers(ninthSign)) jupTargets.add("9th house")
            if (ninthLord != Planet.JUPITER && jupCovers(ninthLordSign)) jupTargets.add("9th lord (${PLANET_LABELS[ninthLord]})")
            if (jupCovers(sunSign)) jupTargets.add("Sun")
        }

        val mitigated = jupTargets.isNotEmpty()
        val finalSeverity = if (mitigated) {
            when (rawSeverity) {
                PitruDoshaSeverity.STRONG -> PitruDoshaSeverity.MODERATE
                PitruDoshaSeverity.MODERATE -> PitruDoshaSeverity.MILD
                else -> rawSeverity
            }
        } else rawSeverity

        if (mitigated) {
            reasons.add("Mitigated by Jupiter's aspect (${jupTargets.joinToString(", ")})")
        }

        return PitruDoshaResult(
            detected = true,
            rawSeverity = rawSeverity,
            severity = finalSeverity,
            mitigatedByJupiter = mitigated,
            jupiterTargets = jupTargets,
            summary = reasons.firstOrNull().orEmpty(),
            reasons = reasons
        )
    }
}
