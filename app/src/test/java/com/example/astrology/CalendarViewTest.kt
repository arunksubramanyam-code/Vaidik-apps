package com.example.astrology

import com.example.astrology.panchanga.JanmashtamiTradition
import com.example.astrology.panchanga.PanchangaCalendarEngine
import com.example.astrology.panchanga.PanchangaEngineId
import com.example.astrology.panchanga.PanchangaMonthSystem
import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.GeoLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CalendarViewTest {
    private val bengaluru = GeoLocation.BENGALURU

    @Before
    fun setUp() {
        PanchangaCalendarEngine.clearCache()
    }

    @Test
    fun cacheKeyMatchesExactSpecAndReturnsCachedOnSecondCall() {
        val key = PanchangaCalendarEngine.buildCacheKey(
            PanchangaEngineId.DRIG,
            JanmashtamiTradition.SMARTA,
            PanchangaMonthSystem.AMANTA,
            2026,
            3,
            bengaluru
        )
        assertEquals("drig_smarta_amanta_2026-03_12.97_77.59", key)

        val first = PanchangaCalendarEngine.getMonthGrid(
            2026, 3, bengaluru, AyanamshaType.LAHIRI,
            PanchangaEngineId.DRIG, PanchangaMonthSystem.AMANTA, JanmashtamiTradition.SMARTA
        )
        assertFalse(first.fromCache)
        assertEquals(key, first.cacheKey)
        assertEquals(31, first.totalDays)
        assertTrue("Expected two-pass Moonrise pruning (< 12 calls), got ${first.lunarCallCount}", first.lunarCallCount < 12)

        val second = PanchangaCalendarEngine.getMonthGrid(
            2026, 3, bengaluru, AyanamshaType.LAHIRI,
            PanchangaEngineId.DRIG, PanchangaMonthSystem.AMANTA, JanmashtamiTradition.SMARTA
        )
        assertTrue(second.fromCache)
        assertEquals(first.days.size, second.days.size)
    }

    @Test
    fun march2026DetectsUgadiAndSeptember2026DetectsJanmashtami() {
        val mar = PanchangaCalendarEngine.getMonthGrid(
            2026, 3, bengaluru, AyanamshaType.LAHIRI,
            PanchangaEngineId.DRIG, PanchangaMonthSystem.AMANTA, JanmashtamiTradition.SMARTA
        )
        val ugadiDays = mar.highlights.festivals.filter { it.second.id == "ugadi" }.map { it.first.dateIso }
        assertEquals(listOf("2026-03-19"), ugadiDays)
        assertTrue("Expected Ekadashis in March 2026", mar.highlights.ekadashis.isNotEmpty())
        assertTrue("Expected Anadhyayana clusters in March 2026", mar.highlights.anadhyayanaRuns.isNotEmpty())

        val sep = PanchangaCalendarEngine.getMonthGrid(
            2026, 9, bengaluru, AyanamshaType.LAHIRI,
            PanchangaEngineId.DRIG, PanchangaMonthSystem.AMANTA, JanmashtamiTradition.SMARTA
        )
        val janmaDays = sep.highlights.festivals.filter { it.second.id == "janmashtami" }.map { it.first.dateIso }
        assertEquals(listOf("2026-09-04"), janmaDays)
        assertTrue("Expected Sankashtahara with moonrise in Sep 2026", sep.highlights.sankashtaharas.all { !it.second.moonriseLabel.isNullOrBlank() })
    }

    @Test
    fun siddhantaUsesDistinctCacheKeyAndVakyaStaysPending() {
        val drig = PanchangaCalendarEngine.getMonthGrid(
            2026, 3, bengaluru, AyanamshaType.LAHIRI,
            PanchangaEngineId.DRIG, PanchangaMonthSystem.AMANTA, JanmashtamiTradition.SMARTA
        )
        val sidd = PanchangaCalendarEngine.getMonthGrid(
            2026, 3, bengaluru, AyanamshaType.LAHIRI,
            PanchangaEngineId.SIDDHANTA, PanchangaMonthSystem.SAURAMANA, JanmashtamiTradition.SMARTA
        )
        assertTrue(drig.cacheKey != sidd.cacheKey)
        assertTrue(sidd.cacheKey.startsWith("siddhanta_smarta_sauramana_2026-03_"))
        assertTrue(sidd.engineVerified)

        val vakya = PanchangaCalendarEngine.getMonthGrid(
            2026, 3, bengaluru, AyanamshaType.LAHIRI,
            PanchangaEngineId.VAKYA, PanchangaMonthSystem.AMANTA, JanmashtamiTradition.SMARTA
        )
        assertFalse(vakya.engineVerified)
        assertEquals(0, vakya.lunarCallCount)
        assertTrue(vakya.highlights.festivals.isEmpty())
    }
}
