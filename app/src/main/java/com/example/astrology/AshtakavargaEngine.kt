package com.example.astrology

/**
 * Classical Parashari Ashtakavarga (BAV & SAV) Engine.
 * Exact BPHS Bindu Matrices for the 7 classical Grahas (Sun through Saturn)
 * receiving bindus from the 7 Grahas + Lagna (total SAV = 337 bindus).
 */
data class BhinnashtakavargaRow(
    val planetId: String,
    val bindus: IntArray, // length 12, index 0 = Mesha .. 11 = Meena
    val total: Int
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BhinnashtakavargaRow) return false
        return planetId == other.planetId && total == other.total && bindus.contentEquals(other.bindus)
    }

    override fun hashCode(): Int {
        var result = planetId.hashCode()
        result = 31 * result + bindus.contentHashCode()
        result = 31 * result + total
        return result
    }
}

data class AshtakavargaHouseSummary(
    val house: Int,     // 1..12 from Lagna
    val rashiIndex: Int, // 0..11
    val bindus: Int
) {
    val isHigh: Boolean get() = bindus >= 30
    val isLow: Boolean get() = bindus < 25
}

data class AshtakavargaData(
    val lagnaRashiIndex: Int,
    val bavRows: List<BhinnashtakavargaRow>,
    val savByRashi: IntArray, // length 12
    val savTotal: Int,
    val houseSummaries: List<AshtakavargaHouseSummary>
) {
    val highHouses: List<AshtakavargaHouseSummary> get() = houseSummaries.filter { it.isHigh }
    val avgHouses: List<AshtakavargaHouseSummary> get() = houseSummaries.filter { !it.isHigh && !it.isLow }
    val lowHouses: List<AshtakavargaHouseSummary> get() = houseSummaries.filter { it.isLow }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AshtakavargaData) return false
        return lagnaRashiIndex == other.lagnaRashiIndex &&
            savTotal == other.savTotal &&
            bavRows == other.bavRows &&
            savByRashi.contentEquals(other.savByRashi) &&
            houseSummaries == other.houseSummaries
    }

    override fun hashCode(): Int {
        var result = lagnaRashiIndex
        result = 31 * result + bavRows.hashCode()
        result = 31 * result + savByRashi.contentHashCode()
        result = 31 * result + savTotal
        result = 31 * result + houseSummaries.hashCode()
        return result
    }
}

object AshtakavargaEngine {

    val PLANET_ORDER = listOf("SUN", "MOON", "MARS", "MERCURY", "JUPITER", "VENUS", "SATURN")
    private val CONTRIB_ORDER = listOf("SUN", "MOON", "MARS", "MERCURY", "JUPITER", "VENUS", "SATURN", "LAGNA")

    private val BPHS_BINDUS: Map<String, Map<String, IntArray>> = mapOf(
        "SUN" to mapOf(
            "SUN" to intArrayOf(1, 2, 4, 7, 8, 9, 10, 11),
            "MOON" to intArrayOf(3, 6, 10, 11),
            "MARS" to intArrayOf(1, 2, 4, 7, 8, 9, 10, 11),
            "MERCURY" to intArrayOf(3, 5, 6, 9, 10, 11, 12),
            "JUPITER" to intArrayOf(5, 6, 9, 11),
            "VENUS" to intArrayOf(6, 7, 12),
            "SATURN" to intArrayOf(1, 2, 4, 7, 8, 9, 10, 11),
            "LAGNA" to intArrayOf(3, 4, 6, 10, 11, 12)
        ),
        "MOON" to mapOf(
            "SUN" to intArrayOf(3, 6, 7, 8, 10, 11),
            "MOON" to intArrayOf(1, 3, 6, 7, 10, 11),
            "MARS" to intArrayOf(2, 3, 5, 6, 9, 10, 11),
            "MERCURY" to intArrayOf(1, 3, 4, 5, 7, 8, 10, 11),
            "JUPITER" to intArrayOf(1, 4, 7, 8, 10, 11, 12),
            "VENUS" to intArrayOf(3, 4, 5, 7, 9, 10, 11),
            "SATURN" to intArrayOf(3, 5, 6, 11),
            "LAGNA" to intArrayOf(3, 6, 10, 11)
        ),
        "MARS" to mapOf(
            "SUN" to intArrayOf(3, 5, 6, 10, 11),
            "MOON" to intArrayOf(3, 6, 11),
            "MARS" to intArrayOf(1, 2, 4, 7, 8, 10, 11),
            "MERCURY" to intArrayOf(3, 5, 6, 11),
            "JUPITER" to intArrayOf(6, 10, 11, 12),
            "VENUS" to intArrayOf(6, 8, 11, 12),
            "SATURN" to intArrayOf(1, 4, 7, 8, 9, 10, 11),
            "LAGNA" to intArrayOf(1, 3, 6, 10, 11)
        ),
        "MERCURY" to mapOf(
            "SUN" to intArrayOf(5, 6, 9, 11, 12),
            "MOON" to intArrayOf(2, 4, 6, 8, 10, 11),
            "MARS" to intArrayOf(1, 2, 4, 7, 8, 9, 10, 11),
            "MERCURY" to intArrayOf(1, 3, 5, 6, 9, 10, 11, 12),
            "JUPITER" to intArrayOf(6, 8, 11, 12),
            "VENUS" to intArrayOf(1, 2, 3, 4, 5, 8, 9, 11),
            "SATURN" to intArrayOf(1, 2, 4, 7, 8, 9, 10, 11),
            "LAGNA" to intArrayOf(1, 2, 4, 6, 8, 10, 11)
        ),
        "JUPITER" to mapOf(
            "SUN" to intArrayOf(1, 2, 3, 4, 7, 8, 9, 10, 11),
            "MOON" to intArrayOf(2, 5, 7, 9, 11),
            "MARS" to intArrayOf(1, 2, 4, 7, 8, 10, 11),
            "MERCURY" to intArrayOf(1, 2, 4, 5, 6, 9, 10, 11),
            "JUPITER" to intArrayOf(1, 2, 3, 4, 7, 8, 10, 11),
            "VENUS" to intArrayOf(2, 5, 6, 9, 10, 11),
            "SATURN" to intArrayOf(3, 5, 6, 12),
            "LAGNA" to intArrayOf(1, 2, 4, 5, 6, 7, 9, 10, 11)
        ),
        "VENUS" to mapOf(
            "SUN" to intArrayOf(8, 11, 12),
            "MOON" to intArrayOf(1, 2, 3, 4, 5, 8, 9, 11, 12),
            "MARS" to intArrayOf(3, 5, 6, 9, 11, 12),
            "MERCURY" to intArrayOf(3, 5, 6, 9, 11),
            "JUPITER" to intArrayOf(5, 8, 9, 10, 11),
            "VENUS" to intArrayOf(1, 2, 3, 4, 5, 8, 9, 10, 11),
            "SATURN" to intArrayOf(3, 4, 5, 8, 9, 10, 11),
            "LAGNA" to intArrayOf(1, 2, 3, 4, 5, 8, 9, 11)
        ),
        "SATURN" to mapOf(
            "SUN" to intArrayOf(1, 2, 4, 7, 8, 10, 11),
            "MOON" to intArrayOf(3, 6, 11),
            "MARS" to intArrayOf(3, 5, 6, 10, 11, 12),
            "MERCURY" to intArrayOf(6, 8, 9, 10, 11, 12),
            "JUPITER" to intArrayOf(5, 6, 11, 12),
            "VENUS" to intArrayOf(6, 11, 12),
            "SATURN" to intArrayOf(3, 5, 6, 11),
            "LAGNA" to intArrayOf(1, 3, 4, 6, 10, 11)
        )
    )

    private fun norm(idx: Int): Int = ((idx % 12) + 12) % 12

    fun calculateFromIndices(positions: Map<String, Int>): AshtakavargaData {
        val lagnaIdx = norm(positions["LAGNA"] ?: 0)
        val sav = IntArray(12)
        val rows = PLANET_ORDER.map { target ->
            val counts = IntArray(12)
            val matrix = BPHS_BINDUS[target].orEmpty()
            for (contrib in CONTRIB_ORDER) {
                val contribIdx = norm(positions[contrib] ?: 0)
                val houses = matrix[contrib] ?: continue
                for (h in houses) {
                    counts[(contribIdx + h - 1) % 12] += 1
                }
            }
            for (s in 0 until 12) sav[s] += counts[s]
            BhinnashtakavargaRow(target, counts, counts.sum())
        }
        val houses = (1..12).map { h ->
            val rIdx = (lagnaIdx + h - 1) % 12
            AshtakavargaHouseSummary(h, rIdx, sav[rIdx])
        }
        return AshtakavargaData(
            lagnaRashiIndex = lagnaIdx,
            bavRows = rows,
            savByRashi = sav,
            savTotal = sav.sum(),
            houseSummaries = houses
        )
    }

    fun calculate(data: JanmaPatrikaData): AshtakavargaData {
        val positions = mutableMapOf("LAGNA" to norm(data.lagnaRashiNumber - 1))
        data.planetRows.forEach { row ->
            val key = row.planet.name
            if (key in PLANET_ORDER) {
                positions[key] = norm(row.rashiNumber - 1)
            }
        }
        return calculateFromIndices(positions)
    }
}
