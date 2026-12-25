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

    @Test
    fun testNatalChartAndAshtamaShuddhi() {
        val groomDetails = VivahaScannerService.PartnerBirthDetails(
            name = "Arjun",
            birthDate = CivilDate(1995, 5, 15),
            birthHour = 8,
            birthMinute = 30,
            birthPlace = GeoLocation.BENGALURU
        )
        val brideDetails = VivahaScannerService.PartnerBirthDetails(
            name = "Meera",
            birthDate = CivilDate(1997, 8, 22),
            birthHour = 10,
            birthMinute = 15,
            birthPlace = GeoLocation.BENGALURU
        )
        val groomNatal = VivahaScannerService.computeNatalChart(groomDetails, AyanamshaType.LAHIRI)
        assertNotNull(groomNatal)
        assertTrue(groomNatal!!.janmaLagnaDeg in 0.0..360.0)
        assertTrue(groomNatal.janmaNakshatraPada in 1..4)

        val report = VivahaScannerService.evaluateCoupleCompatibility(
            date = CivilDate(2026, 11, 20),
            location = GeoLocation.BENGALURU,
            ayanamsha = AyanamshaType.LAHIRI,
            transitNakshatra = Nakshatra.ROHINI,
            transitRashi = Rashi.VRISHABHA,
            groomNakshatra = Nakshatra.ASHWINI,
            groomRashi = Rashi.MESHA,
            brideNakshatra = Nakshatra.ASHWINI,
            brideRashi = Rashi.MESHA,
            groomBirthDetails = groomDetails,
            brideBirthDetails = brideDetails
        )
        assertEquals("Arjun", report.groom.displayLabel)
        assertEquals("Meera", report.bride.displayLabel)
        assertNotNull(report.groom.ashtamaShuddhi.janmaLagnaRashi)
        assertNotNull(report.groom.ashtamaShuddhi.eighthFromLagnaRashi)
        assertNotNull(report.bride.ashtamaShuddhi.janmaLagnaRashi)
        assertEquals(groomNatal.janmaNakshatra, report.groom.janmaNakshatra)
        assertEquals(groomNatal.janmaRashi, report.groom.janmaRashi)

        val eighth = report.groom.ashtamaShuddhi.eighthFromLagnaRashi!!
        val conflicts = VivahaScannerService.checkWindowAshtamaLagnaConflicts(eighth, report)
        assertTrue(conflicts.any { it.contains("Arjun") && it.contains("Janma Lagna") })
    }

    @Test
    fun testArunodayaNineProfilesAndPanchaka() {
        assertEquals(9, MuhurthaProfiles.ALL.size)
        assertEquals(setOf(10), MuhurthaProfiles.ANNA_PRASHANA.completelyEmptyHouses)
        assertTrue(MuhurthaProfiles.NEW_JOB.avoidVishtiBhadra)
        assertTrue(MuhurthaProfiles.SEEMANTA.requireShuklaPaksha)
        assertTrue(MuhurthaProfiles.GRUHA_PRAVESHA.blockedContextualPanchakas.contains(PanchakaType.AGNI))
        assertTrue(MuhurthaProfiles.SHOP_OPENING.blockedContextualPanchakas.contains(PanchakaType.CHORA))
        assertTrue(MuhurthaProfiles.NEW_JOB.blockedContextualPanchakas.contains(PanchakaType.RAJA))

        // Panchaka Rahita classification: (Tithi + Vara + Nakshatra + Lagna) % 9
        assertEquals(PanchakaType.MRITYU, VedicPanchangaExtras.computePanchaka(1, 1, 1, 7).type) // 10 % 9 = 1
        assertEquals(PanchakaType.AGNI, VedicPanchangaExtras.computePanchaka(2, 1, 1, 7).type)   // 11 % 9 = 2
        assertEquals(PanchakaType.SHUBHA, VedicPanchangaExtras.computePanchaka(3, 1, 1, 7).type) // 12 % 9 = 3
        assertEquals(PanchakaType.RAJA, VedicPanchangaExtras.computePanchaka(4, 1, 1, 7).type)   // 13 % 9 = 4
        assertEquals(PanchakaType.CHORA, VedicPanchangaExtras.computePanchaka(6, 1, 1, 7).type)  // 15 % 9 = 6
        assertEquals(PanchakaType.ROGA, VedicPanchangaExtras.computePanchaka(8, 1, 1, 7).type)   // 17 % 9 = 8
        assertTrue(VedicPanchangaExtras.computePanchaka(9, 1, 1, 7).isShubha)                   // 18 % 9 = 0 (9)
    }

    @Test
    fun testShakaSamvatsaraDashaAndSwastishreeSankalpa() {
        val date = CivilDate(2026, 5, 14)
        val tithi = TithiInfo(13, Paksha.SHUKLA, 13, "Trayodashi", true)
        val full = VedicPanchangaExtras.buildFullPanchangaContext(
            date = date,
            tithi = tithi,
            tropicalSun = 53.0,
            tropicalMoon = 200.0,
            siderealSun = 29.0,
            siderealMoon = 176.0,
            masaSystem = MasaSystem.AMANTA
        )
        assertEquals(1948, full.shakaYear)
        assertEquals("Parabhava", full.samvatsaraEn)
        assertEquals("ಪರಾಭವ", full.samvatsaraKn)
        assertEquals("पराभव", full.samvatsaraSa)

        val dasha = VedicPanchangaExtras.computeVimshottariDasha(
            birthDate = CivilDate(1995, 5, 15),
            birthMoonSidereal = 42.0,
            targetDate = CivilDate(2026, 5, 14)
        )
        assertNotNull(dasha.summary)
        assertTrue(dasha.summary.contains("MD"))

        val pan = VedicPanchangaExtras.computePanchaka(13, 5, 4, 2)
        val en = VedicPanchangaExtras.formatSwastishreeSankalpa(
            PatrikaLanguage.EN, MuhurthaProfiles.VIVAHA, date, tithi, Nakshatra.HASTA,
            full, Rashi.VRISHABHA, BphsD60Deity.fromLongitude(30.2), pan, "08:12 – 08:28", "IST"
        )
        val kn = VedicPanchangaExtras.formatSwastishreeSankalpa(
            PatrikaLanguage.KN, MuhurthaProfiles.VIVAHA, date, tithi, Nakshatra.HASTA,
            full, Rashi.VRISHABHA, BphsD60Deity.fromLongitude(30.2), pan, "08:12 – 08:28", "IST"
        )
        val sa = VedicPanchangaExtras.formatSwastishreeSankalpa(
            PatrikaLanguage.SA, MuhurthaProfiles.VIVAHA, date, tithi, Nakshatra.HASTA,
            full, Rashi.VRISHABHA, BphsD60Deity.fromLongitude(30.2), pan, "08:12 – 08:28", "IST"
        )
        assertTrue(en.startsWith("Swasti Shri Vijayabhyudaya Shalivahana Shaka 1948, Parabhava"))
        assertTrue(kn.startsWith("ಸ್ವಸ್ತಿ ಶ್ರೀ ವಿಜಯಾಭ್ಯುದಯ ಶಾಲಿವಾಹನ ಶಕ 1948"))
        assertTrue(sa.startsWith("स्वस्ति श्री विजयाभ्युदय शालिवाहन शक 1948"))
    }

    @Test
    fun testJanmaPatrikaEngineCalculations() {
        val data = JanmaPatrikaEngine.generate(
            name = "Aarav Rao",
            fatherName = "Suresh Rao",
            motherName = "Lakshmi Rao",
            gotra = "Bharadwaja",
            gender = ChildGender.MALE,
            birthDate = CivilDate(1996, 5, 15),
            birthHour = 8,
            birthMinute = 30,
            birthPlace = GeoLocation.BENGALURU,
            ayanamsha = AyanamshaType.LAHIRI,
            masaSystem = MasaSystem.AMANTA
        )
        assertEquals("Aarav_Rao_Janma_Patrika.pdf", data.safePdfFileName())
        assertEquals("Bharadwaja", data.gotra)
        assertEquals(9, data.planetRows.size)
        assertEquals(
            listOf("ರವಿ", "ಚಂದ್ರ", "ಕುಜ", "ಬುಧ", "ಗುರು", "ಶುಕ್ರ", "ಶನಿ", "ರಾಹು", "ಕೇತು"),
            data.planetRows.map { it.kannadaHeader }
        )
        assertTrue(data.planetRows.all { it.pada in 1..4 && it.rashiNumber in 1..12 && it.navamshaNumber in 1..12 })
        assertTrue(data.rashiChartOccupancy.getValue(data.lagnaRashiNumber).contains("ಲ"))
        assertTrue(data.navamshaChartOccupancy.getValue(data.lagnaNavamshaNumber).contains("ಲ"))
        assertTrue(data.ahahPramanaGv.ghati in 25..36)
        assertTrue(data.birthFromSunriseGv.ghati in 0..59)
        assertTrue(data.totalNakGv.ghati in 45..70)
        assertTrue(data.elapsedNakGv.ghati <= data.totalNakGv.ghati + 1)
        assertTrue(data.childGenderAndNameKn.startsWith("ಕುಮಾರ Aarav Rao"))
        val elapsedYears = data.elapsedDashaYmd.years + data.elapsedDashaYmd.months / 12.0 + data.elapsedDashaYmd.days / 360.0
        val balanceYears = data.balanceDashaYmd.years + data.balanceDashaYmd.months / 12.0 + data.balanceDashaYmd.days / 360.0
        assertTrue("Ududasha elapsed+balance should match a valid Mahadasha duration (6..20y)", (elapsedYears + balanceYears) in 5.9..20.1)
    }
}
