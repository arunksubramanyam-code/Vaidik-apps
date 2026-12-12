package com.example

import com.example.astrology.*
import com.example.ephemeris.*
import com.example.ephemeris.EphemerisEngine.Planet
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class VivahaAstronomyUnitTest {

    @Test
    fun testAyanamshaAtJ2000() {
        val jdJ2000 = 2451545.0
        val lahiri = EphemerisEngine.computeAyanamsha(jdJ2000, AyanamshaType.LAHIRI, 0.0)
        val kp = EphemerisEngine.computeAyanamsha(jdJ2000, AyanamshaType.KP, 0.0)
        assertEquals(23.8571, lahiri, 0.001)
        assertEquals(23.7572, kp, 0.001)
        assertTrue("Lahiri should exceed KP by ~6 arcmin", (lahiri - kp) in 0.09..0.11)
    }

    @Test
    fun testPlacidusHouseSymmetryAndBengaluruSunrise() {
        val date = CivilDate(2026, 5, 14)
        val sunrise = EphemerisEngine.computeSunriseLocalHours(date, GeoLocation.BENGALURU)
        // Bengaluru May sunrise is around 05:55 IST
        assertTrue("Bengaluru May sunrise should be ~5.7-6.2 IST, got $sunrise", sunrise in 5.6..6.3)

        val jdUt = CivilDate.julianDay(2026, 5, 14, 9.5 - 5.5)
        val snap = EphemerisEngine.computePlanetarySnapshot(jdUt, AyanamshaType.LAHIRI)
        val chart = EphemerisEngine.computePlacidusChart(
            snap,
            GeoLocation.BENGALURU.latitude,
            GeoLocation.BENGALURU.longitude
        )

        // Opposite cusps must be exactly 180 degrees apart
        for (h in 1..6) {
            val sep = angularSeparation(chart.cusp(h), chart.cusp(h + 6))
            assertEquals("House $h and ${h + 6} must be opposite", 180.0, sep, 1e-6)
        }

        // Every planet must map to a valid house 1..12
        Planet.entries.forEach { p ->
            val house = chart.planetHouses[p]
            assertNotNull(house)
            assertTrue(house!! in 1..12)
        }
    }

    @Test
    fun testBphsD60OddForwardEvenReverse() {
        // Odd sign (Mesha = 0°..30°): 0°10' -> part 1 -> #1 Ghora (Krura)
        val meshaStart = BphsD60Deity.fromLongitude(0.16)
        assertEquals(1, meshaStart.number)
        assertEquals("Ghora", meshaStart.name)
        assertFalse(meshaStart.isSaumya)

        // Odd sign (Mesha): 1°15' -> part 3 -> #3 Deva (Saumya)
        val meshaPart3 = BphsD60Deity.fromLongitude(1.25)
        assertEquals(3, meshaPart3.number)
        assertEquals("Deva", meshaPart3.name)
        assertTrue(meshaPart3.isSaumya)

        // Even sign (Vrishabha = 30°..60°): 30°10' -> part0 = 0 -> reverse 60 -> #60 Indurekha (Saumya)
        val vrishabhaStart = BphsD60Deity.fromLongitude(30.16)
        assertEquals(60, vrishabhaStart.number)
        assertEquals("Indurekha", vrishabhaStart.name)
        assertTrue(vrishabhaStart.isSaumya)

        // Even sign (Vrishabha): 59°50' -> part0 = 59 -> reverse 1 -> #1 Ghora (Krura)
        val vrishabhaEnd = BphsD60Deity.fromLongitude(59.85)
        assertEquals(1, vrishabhaEnd.number)
        assertEquals("Ghora", vrishabhaEnd.name)
        assertFalse(vrishabhaEnd.isSaumya)
    }

    @Test
    fun testPushkaraNavamshaRules() {
        // Aries (Fire): 7th (20°-23°20') and 9th (26°40'-30°) are Pushkara
        assertTrue(NavamshaInfo.fromLongitude(21.0).isPushkaraNavamsha)
        assertTrue(NavamshaInfo.fromLongitude(28.0).isPushkaraNavamsha)
        assertFalse(NavamshaInfo.fromLongitude(10.0).isPushkaraNavamsha)

        // Taurus (Earth, 30°-60°): 3rd (36°40'-40°) and 5th (43°20'-46°40') are Pushkara
        assertTrue(NavamshaInfo.fromLongitude(38.0).isPushkaraNavamsha)
        assertTrue(NavamshaInfo.fromLongitude(45.0).isPushkaraNavamsha)
        assertFalse(NavamshaInfo.fromLongitude(31.0).isPushkaraNavamsha)

        // Gemini (Air, 60°-90°): 6th (76°40'-80°) and 8th (83°20'-86°40') are Pushkara
        assertTrue(NavamshaInfo.fromLongitude(78.0).isPushkaraNavamsha)
        assertTrue(NavamshaInfo.fromLongitude(85.0).isPushkaraNavamsha)

        // Cancer (Water, 90°-120°): 1st (90°-93°20') and 3rd (96°40'-100°) are Pushkara
        assertTrue(NavamshaInfo.fromLongitude(91.0).isPushkaraNavamsha)
        assertTrue(NavamshaInfo.fromLongitude(98.0).isPushkaraNavamsha)
    }

    @Test
    fun testKpSubLordBoundaries() {
        // Ashwini starts at 0°00' (Star Lord Ketu). Ketu sub = (7/120)*13.3333° = 0.7778° (0°46'40")
        val pos1 = KpAstrologyEngine.getKpPosition(0.5)
        assertEquals(Planet.KETU, pos1.starLord)
        assertEquals(Planet.KETU, pos1.subLord)

        // At 1.0°, still in Ashwini (Ketu star), now in Venus sub (0.7778°..3.0°)
        val pos2 = KpAstrologyEngine.getKpPosition(1.0)
        assertEquals(Planet.KETU, pos2.starLord)
        assertEquals(Planet.VENUS, pos2.subLord)
    }

    @Test
    fun testTarabalaAndChandrabala() {
        // Rohini (4) -> Mrigashira (5): count = 2 -> Sampat (Auspicious)
        val tara = VivahaScannerService.computeTarabala(Nakshatra.ROHINI, Nakshatra.MRIGASHIRA)
        assertEquals(2, tara.index)
        assertEquals("Sampat", tara.name)
        assertEquals(VivahaScannerService.MatchStatus.AUSPICIOUS, tara.status)

        // Mesha (1) -> Vrishchika (8): house = 8 -> Chandrashtama (Inauspicious)
        val chandra = VivahaScannerService.computeChandrabala(Rashi.MESHA, Rashi.VRISHCHIKA)
        assertEquals(8, chandra.houseFromJanma)
        assertEquals(VivahaScannerService.MatchStatus.INAUSPICIOUS, chandra.status)
    }

    @Test
    fun testEndToEndDateAndMinuteScanner() {
        val summary = VivahaScannerService.scanDateRange(
            startDate = CivilDate(2026, 11, 1),
            endDate = CivilDate(2027, 2, 28),
            location = GeoLocation.BENGALURU,
            ayanamsha = AyanamshaType.LAHIRI,
            includeSunday = false
        )
        assertTrue("Should find auspicious Vivaha dates across 4 months", summary.passingDates.isNotEmpty())
        summary.passingDates.forEach { item ->
            assertTrue(item.tithi.isVivahaTithi)
            assertTrue(item.nakshatra.isVivahaNakshatra)
            assertTrue(item.guruSunSeparationDeg >= 11.0)
            assertTrue(item.shukraSunSeparationDeg >= 10.0)
            assertTrue(item.date.dayOfWeek() in setOf(1, 3, 4, 5))
        }

        // Run Step 3 minute scanner across first 5 passing dates and validate invariants on returned windows
        var foundAtLeastOneWindow = false
        for (candidate in summary.passingDates.take(5)) {
            val report = VivahaScannerService.scanMuhurthaWindows(
                date = candidate.date,
                location = GeoLocation.BENGALURU,
                ayanamsha = AyanamshaType.KP,
                startHour = 0,
                endHour = 24,
                minDurationMinutes = 4
            )
            assertEquals(1440, report.diagnostics.totalMinutesScanned)
            report.windows.forEach { w ->
                foundAtLeastOneWindow = true
                assertTrue(w.durationMinutes >= 4)
                assertTrue(w.lagnaNavamsha.isPushkaraNavamsha)
                assertTrue(w.representativeLagnaD60.isSaumya)
                assertTrue(w.seventhCslSignification.signifiesVivahaHouses)
                assertTrue(w.d60Chain.totalScore >= 0)
                assertFalse((w.house7Planets + w.house8Planets).any { it.isNaturalMalefic })
            }
        }
        assertTrue("Expected at least one passing Muhurtha window across candidate dates", foundAtLeastOneWindow)
    }
}
