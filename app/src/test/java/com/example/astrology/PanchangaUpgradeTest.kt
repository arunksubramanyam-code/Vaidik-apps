package com.example.astrology

import com.example.astrology.panchanga.Candravakya248Table
import com.example.astrology.panchanga.DrigPanchangaEngine
import com.example.astrology.panchanga.JanmashtamiTradition
import com.example.astrology.panchanga.PanchangaEngineId
import com.example.astrology.panchanga.PanchangaFestivalEngine
import com.example.astrology.panchanga.PanchangaMonthSystem
import com.example.astrology.panchanga.SiddhantaPanchangaEngine
import com.example.astrology.panchanga.TopocentricLunarTimes
import com.example.astrology.panchanga.VakyaPanchangaEngine
import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.GeoLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PanchangaUpgradeTest {

    private val blr = GeoLocation.BENGALURU

    @Test
    fun drigAndSiddhantaProduceGenuineLongitudinalDifferences() {
        val jd = CivilDate.julianDay(2026, 12, 31, 0.5)
        val drig = DrigPanchangaEngine.computeInstant(jd, blr, AyanamshaType.LAHIRI)
        val sidd = SiddhantaPanchangaEngine.computeInstant(jd, blr, AyanamshaType.LAHIRI)

        assertTrue("Sun longitudes should genuinely differ", abs(sidd.sunLon - drig.sunLon) > 0.1)
        assertTrue("Moon longitudes should genuinely differ", abs(sidd.moonLon - drig.moonLon) > 0.5)
        assertTrue("Ayanamsha should genuinely differ", abs(sidd.ayanamsha - drig.ayanamsha) > 0.5)
    }

    @Test
    fun vakyaIsUnverifiedAndNeverReturnsFabricatedValues() {
        assertFalse(Candravakya248Table.isVerified)
        assertEquals(0, Candravakya248Table.rows.size)
        assertFalse(VakyaPanchangaEngine.isVerified)

        val res = DailyPanchangaEngine.generate(
            date = CivilDate(2026, 12, 31),
            location = blr,
            engineId = PanchangaEngineId.VAKYA
        )
        assertFalse(res.engineVerified)
        assertTrue(res.engineNotice?.contains("pending verified import", ignoreCase = true) == true)
        assertTrue(res.tithiKn.isEmpty())
    }

    @Test
    fun topocentricMoonriseAndNoMoonriseDayHandledCleanly() {
        val normal = TopocentricLunarTimes.computeLunarTimes(CivilDate(2026, 12, 31), blr)
        assertNotNull(normal.moonriseLocalHours)
        assertNotNull(normal.moonsetLocalHours)
        assertTrue(normal.horizontalParallaxArcmin in 53.0..62.0)

        var sawNoMoonrise = false
        for (day in 1..31) {
            val lt = TopocentricLunarTimes.computeLunarTimes(CivilDate(2027, 1, day), blr)
            if (lt.moonriseLocalHours == null) {
                sawNoMoonrise = true
                assertNotNull("Next day's moonrise should be populated", lt.nextMoonriseLocalHours)
                break
            }
        }
        assertTrue("Expected at least one lunar cycle day without Moonrise in January 2027", sawNoMoonrise)
    }

    @Test
    fun monthSystemAndEngineStampsReflectInResult() {
        val amanta = DailyPanchangaEngine.generate(
            CivilDate(2026, 12, 31), blr, AyanamshaType.LAHIRI,
            PanchangaEngineId.DRIG, PanchangaMonthSystem.AMANTA
        )
        val solarSidd = DailyPanchangaEngine.generate(
            CivilDate(2026, 12, 31), blr, AyanamshaType.LAHIRI,
            PanchangaEngineId.SIDDHANTA, PanchangaMonthSystem.SAURAMANA
        )
        assertTrue(amanta.whatsappText.contains("Dṛg Gaṇita"))
        assertTrue(solarSidd.whatsappText.contains("Sūrya Siddhānta"))
        assertTrue(solarSidd.whatsappText.contains("Sauramāna"))
        assertTrue(amanta.masaKn != solarSidd.masaKn)
    }

    @Test
    fun festivalEngineDetectsCoreFestivalsAndAnadhyayanaClusters() {
        val foundIds = mutableSetOf<String>()
        val foundAnadhyayanaCounts = mutableSetOf<Int>()
        var d = CivilDate(2026, 1, 1)
        for (i in 0 until 365) {
            val bundle = PanchangaFestivalEngine.evaluateDay(
                d, DrigPanchangaEngine, blr, AyanamshaType.LAHIRI, JanmashtamiTradition.SMARTA
            )
            bundle.tier1.forEach { foundIds.add(it.id) }
            bundle.tier2.forEach { foundIds.add(it.id) }
            bundle.anadhyayana?.let { foundAnadhyayanaCounts.add(it.count) }
            d = d.plusDays(1)
        }
        assertTrue("Should detect Ugadi", "ugadi" in foundIds)
        assertTrue("Should detect Janmashtami", "janmashtami" in foundIds)
        assertTrue("Should detect Sankashtahara Chaturthi", "sankashtahara" in foundIds || "angaraka_sankashtahara" in foundIds)
        assertTrue("Should detect Pradosha", "pradosha" in foundIds)
        assertTrue("Should detect Ekadashi", "ekadashi_shukla" in foundIds || "ekadashi_krishna" in foundIds)
        assertTrue("Should detect Masa Shivaratri", "masa_shivaratri" in foundIds)
        assertTrue("Should detect Anadhyayana clusters", foundAnadhyayanaCounts.any { it >= 2 })
    }
}
