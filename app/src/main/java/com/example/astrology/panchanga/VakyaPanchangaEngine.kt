package com.example.astrology.panchanga

import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.GeoLocation
import kotlin.math.floor

data class AharganaReduction(
    val ahargana: Double,
    val grandCount: Int,
    val midCount: Int,
    val smallCount: Int,
    val vakyaDay: Int,
    val fracDay: Double
)

/**
 * Vākya Pañcāṅga engine provider implementing modular Kali Ahargaṇa reduction
 * (12372 / 3031 / 248 cycles) guarded by Candravakya248Table.isVerified.
 */
object VakyaPanchangaEngine : PanchangaEngineProvider {
    private const val PENDING_NOTICE = "Vākya 248-row Candravākya table pending verified import"

    override val id: PanchangaEngineId = PanchangaEngineId.VAKYA
    override val isVerified: Boolean
        get() = Candravakya248Table.isVerified && Candravakya248Table.rows.size == 248
    override val isAvailable: Boolean
        get() = isVerified
    override val notice: String = PENDING_NOTICE

    fun reduceAhargana(aharganaDays: Double): AharganaReduction {
        val safeDay = floor(aharganaDays).toInt()
        val grand = Candravakya248Table.GRAND_CYCLE_DAYS
        val mid = Candravakya248Table.MID_CYCLE_DAYS
        val small = Candravakya248Table.SMALL_CYCLE_DAYS
        val grandCount = Math.floorDiv(safeDay, grand)
        val remGrand = Math.floorMod(safeDay, grand)
        val midCount = remGrand / mid
        val remMid = remGrand % mid
        val smallCount = remMid / small
        val vakyaDay = remMid % small
        return AharganaReduction(
            ahargana = aharganaDays,
            grandCount = grandCount,
            midCount = midCount,
            smallCount = smallCount,
            vakyaDay = vakyaDay,
            fracDay = aharganaDays - safeDay
        )
    }

    override fun computeInstant(
        jdUt: Double,
        location: GeoLocation,
        ayanamsha: AyanamshaType
    ): PanchangaInstant {
        if (!isVerified) {
            return PanchangaInstant(
                engineId = PanchangaEngineId.VAKYA,
                jdUt = jdUt,
                sunLon = Double.NaN,
                moonLon = Double.NaN,
                rahuLon = Double.NaN,
                ayanamsha = Double.NaN,
                isAvailable = false,
                isVerified = false,
                notice = PENDING_NOTICE
            )
        }
        val red = reduceAhargana(jdUt - SiddhantaConfig.KALI_EPOCH_JD_UT)
        val rows = Candravakya248Table.rows
        val idx0 = Math.floorMod(red.vakyaDay, 248)
        val idx1 = (idx0 + 1) % 248
        val lon0 = rows[idx0].longitudeDeg
        val lon1 = rows[idx1].longitudeDeg
        val base = PanchangaMath.norm360(red.grandCount * 240.0 + red.midCount * 337.75 + red.smallCount * 27.727)
        val moonLon = PanchangaMath.norm360(base + lon0 + PanchangaMath.norm360(lon1 - lon0) * red.fracDay)
        val sidd = SiddhantaPanchangaEngine.computeInstant(jdUt, location, ayanamsha)
        return PanchangaInstant(
            engineId = PanchangaEngineId.VAKYA,
            jdUt = jdUt,
            sunLon = sidd.sunLon,
            moonLon = moonLon,
            rahuLon = sidd.rahuLon,
            ayanamsha = sidd.ayanamsha
        )
    }

    override fun computeSolarTimes(date: CivilDate, location: GeoLocation): PanchangaSolarTimes =
        SiddhantaPanchangaEngine.computeSolarTimes(date, location)

    override fun computeLunarTimes(date: CivilDate, location: GeoLocation): PanchangaLunarTimes =
        TopocentricLunarTimes.computeLunarTimes(date, location)
}
