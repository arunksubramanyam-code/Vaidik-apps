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
            masaSystem = MasaSystem.AMANTA,
            astrologerName = "Pt. Raghavendra Shastri",
            astrologerContact = "+91 98450 00000"
        )
        assertEquals("Aarav_Rao_Janma_Patrika.pdf", data.safePdfFileName())
        assertEquals("Bharadwaja", data.gotra)
        assertEquals("Pt. Raghavendra Shastri", data.astrologerName)
        assertEquals("+91 98450 00000", data.astrologerContact)
        assertEquals(9, data.planetRows.size)
        assertEquals(
            listOf("ರವಿ", "ಚಂದ್ರ", "ಕುಜ", "ಬುಧ", "ಗುರು", "ಶುಕ್ರ", "ಶನಿ", "ರಾಹು", "ಕೇತು"),
            data.planetRows.map { it.kannadaHeader }
        )
        assertTrue(data.planetRows.all { it.pada in 1..4 && it.rashiNumber in 1..12 && it.navamshaNumber in 1..12 })
        // Sun, Rahu, Ketu must never be combust; Sun, Moon, Rahu, Ketu never marked retrograde
        assertFalse(data.planetRows.first { it.planet == Planet.SUN }.isCombust)
        assertFalse(data.planetRows.first { it.planet == Planet.SUN }.isRetrograde)
        assertFalse(data.planetRows.first { it.planet == Planet.MOON }.isRetrograde)
        assertTrue(data.planetRows.all {
            it.markerKn() in setOf("", "(ವ)", "(ಅ)", "(ವ,ಅ)") &&
                it.markerEn() in setOf("", "(r)", "(c)", "(r,c)")
        })
        assertTrue(data.rashiChartOccupancy.getValue(data.lagnaRashiNumber).contains("ಲ"))
        assertTrue(data.navamshaChartOccupancy.getValue(data.lagnaNavamshaNumber).contains("ಲ"))
        assertTrue(data.rashiChartEntries.getValue(data.lagnaRashiNumber).any { it.symbol == "ಲ" })
        // All Ghati and Vighati values strictly stay in 0..59
        listOf(
            data.tithiEndGv, data.nakEndGv, data.yogaEndGv, data.karanaEndGv,
            data.ahahPramanaGv, data.bhuktaGv, data.birthFromSunriseGv,
            data.totalNakGv, data.elapsedNakGv,
            GhatiVighati.fromHours(28.75), GhatiVighati.fromHours(49.99)
        ).forEach { gv ->
            assertTrue("ghati must be 0..59, got ${gv.ghati}", gv.ghati in 0..59)
            assertTrue("vighati must be 0..59, got ${gv.vighati}", gv.vighati in 0..59)
        }
        assertTrue(data.ahahPramanaGv.ghati in 25..36)
        assertTrue(data.childGenderAndNameKn.startsWith("ಕುಮಾರ Aarav Rao"))
        val elapsedYears = data.elapsedDashaYmd.years + data.elapsedDashaYmd.months / 12.0 + data.elapsedDashaYmd.days / 360.0
        val balanceYears = data.balanceDashaYmd.years + data.balanceDashaYmd.months / 12.0 + data.balanceDashaYmd.days / 360.0
        assertTrue("Ududasha elapsed+balance should match a valid Mahadasha duration (6..20y)", (elapsedYears + balanceYears) in 5.9..20.1)
    }

    @Test
    fun testMuhurthaRules21JsonAndProfileAlignment() {
        val rawJson = java.io.File("src/main/assets/muhurtha_rules_21.json").readText()
        val cfg = MuhurthaRulesConfig.parseJson(rawJson)
        assertEquals(21, cfg.events.size)
        assertEquals(9, cfg.core9OverlapEvents.size)
        assertEquals(12, cfg.futureExpansionEvents.size)
        assertEquals(listOf("Tue", "Sat"), cfg.strictlyExcludedVaras)
        assertEquals(listOf(1, 4, 6, 8, 12, 14, 15), cfg.strictlyExcludedTithis)
        assertTrue(cfg.eventByKey("upanayana")!!.preNoonOnly)
        assertEquals("VIVAHA", cfg.eventByKey("vivaha")!!.mappedProfileId)

        // All 9 profiles must strictly exclude tithis 1,4,6,8,12,14,15 and weekdays Tue(2)/Sat(6)
        MuhurthaProfiles.ALL.forEach { p ->
            assertFalse("${p.id} must not allow Tue", 2 in p.allowedVaras)
            assertFalse("${p.id} must not allow Sat", 6 in p.allowedVaras)
            assertTrue("${p.id} Shukla excludes Tier 1 tithis", (p.allowedTithiShukla intersect ShastricFilterEngine.STRICTLY_EXCLUDED_TITHIS).isEmpty())
            assertTrue("${p.id} Krishna excludes Tier 1 tithis", (p.allowedTithiKrishna intersect ShastricFilterEngine.STRICTLY_EXCLUDED_TITHIS).isEmpty())
        }
        assertTrue(MuhurthaProfiles.UPANAYANA.preNoonOnly)
    }

    @Test
    fun testTwoTierShastricFilterAndShield() {
        // Shoonya Masa (both Solar Rashi & Lunar Masa) + Upanayana Meena/Chaitra exception
        assertNotNull(ShastricFilterEngine.checkShoonyaMasa(MuhurthaProfiles.VIVAHA, 65.0, "Vaishakha"))   // Mithuna
        assertNotNull(ShastricFilterEngine.checkShoonyaMasa(MuhurthaProfiles.VIVAHA, 155.0, "Shravana"))   // Kanya
        assertNotNull(ShastricFilterEngine.checkShoonyaMasa(MuhurthaProfiles.VIVAHA, 245.0, "Magha"))      // Dhanu
        assertNotNull(ShastricFilterEngine.checkShoonyaMasa(MuhurthaProfiles.VIVAHA, 335.0, "Phalguna"))   // Meena
        assertNotNull(ShastricFilterEngine.checkShoonyaMasa(MuhurthaProfiles.VIVAHA, 45.0, "Ashadha"))     // Ashadha
        assertNotNull(ShastricFilterEngine.checkShoonyaMasa(MuhurthaProfiles.VIVAHA, 45.0, "Bhadrapada"))  // Bhadrapada
        assertNotNull(ShastricFilterEngine.checkShoonyaMasa(MuhurthaProfiles.VIVAHA, 45.0, "Pausha"))      // Pausha
        assertNotNull(ShastricFilterEngine.checkShoonyaMasa(MuhurthaProfiles.VIVAHA, 45.0, "Chaitra"))     // Chaitra
        // Upanayana allows Meena / Chaitra, still blocks Mithuna / Ashadha
        assertNull(ShastricFilterEngine.checkShoonyaMasa(MuhurthaProfiles.UPANAYANA, 335.0, "Chaitra"))
        assertNotNull(ShastricFilterEngine.checkShoonyaMasa(MuhurthaProfiles.UPANAYANA, 65.0, "Ashadha"))

        // Gandanta & Surya Sankramana
        assertTrue(ShastricFilterEngine.isGandanta(1.5))
        assertTrue(ShastricFilterEngine.isGandanta(358.5))
        assertTrue(ShastricFilterEngine.isGandanta(119.0))
        assertFalse(ShastricFilterEngine.isGandanta(45.0))
        assertTrue(ShastricFilterEngine.isSuryaSankramana(30.1))
        assertFalse(ShastricFilterEngine.isSuryaSankramana(45.0))

        fun buildMockContext(
            masa: String = "Vaishakha",
            yogaNum: Int = 2,
            isVishti: Boolean = false
        ) = FullPanchangaContext(
            1948, "Parabhava", "ಪರಾಭವ", "पराभव", "Uttarayana", "ಉತ್ತರಾಯಣ", "उत्तरायण",
            true, "Vasanta", "ವಸಂತ", "वसन्त", masa, "", "", MasaSystem.AMANTA,
            YogaInfo(yogaNum, "Priti", "", ""),
            KaranaInfo(2, "Bava", "", "", isVishti)
        )

        fun buildEval(
            profile: MuhurthaProfile = MuhurthaProfiles.VIVAHA,
            dow: Int = 0, // Sunday triggers Tier 2 minor penalty
            minute: Int = 540, // 09:00 AM
            guruHouse: Int = 5,
            guruSepDeg: Double = 60.0,
            sunHouse: Int = 3,
            moonHouse: Int = 4,
            moonLon: Double = 95.0,
            venusHouse: Int = 1,
            marsHouse: Int = 3,
            mercuryHouse: Int = 10,
            saturnHouse: Int = 11,
            rahuHouse: Int = 6,
            ketuHouse: Int = 12,
            yogaNum: Int = 2,
            isVishti: Boolean = false,
            janmaLagnas: List<Pair<String, Rashi>> = emptyList()
        ): ShastricFilterEngine.ShastricEvaluation {
            val sunLon = 45.0
            val lons = mapOf(
                Planet.SUN to sunLon,
                Planet.MOON to moonLon,
                Planet.MARS to 105.0,
                Planet.MERCURY to 315.0,
                Planet.JUPITER to (sunLon + guruSepDeg) % 360.0,
                Planet.VENUS to 65.0,
                Planet.SATURN to 340.0,
                Planet.RAHU to 200.0,
                Planet.KETU to 20.0
            )
            val snap = EphemerisEngine.PlanetarySnapshot(2461175.0, 24.2, 23.4, 0.0, lons, 69.2, 119.2)
            val houses = mapOf(
                Planet.SUN to sunHouse,
                Planet.MOON to moonHouse,
                Planet.MARS to marsHouse,
                Planet.MERCURY to mercuryHouse,
                Planet.JUPITER to guruHouse,
                Planet.VENUS to venusHouse,
                Planet.SATURN to saturnHouse,
                Planet.RAHU to rahuHouse,
                Planet.KETU to ketuHouse
            )
            val cusps = DoubleArray(12) { (45.0 + it * 30.0) % 360.0 } // Lagna Vrishabha (Rashi 2)
            val chart = EphemerisEngine.PlacidusChart(snap, cusps, cusps, 45.0, 315.0, houses)
            val tithi = TithiInfo(2, Paksha.SHUKLA, 2, "Dwitiya", true)
            return ShastricFilterEngine.evaluateWindow(
                profile = profile, dayOfWeek = dow, minuteOfDay = minute,
                sunriseLocal = 6.0, sunsetLocal = 18.5, snap = snap, chart = chart,
                tithi = tithi, nakshatra = Nakshatra.ROHINI,
                fullPanchanga = buildMockContext(yogaNum = yogaNum, isVishti = isVishti),
                participantJanmaLagnas = janmaLagnas
            )
        }

        // Clean Guru in H5 (non-combust, unafflicted) shields Sunday Tier 2 penalty + grants Venus/Mercury bonus
        val shielded = buildEval(guruHouse = 5, guruSepDeg = 60.0, venusHouse = 1, mercuryHouse = 10)
        assertTrue(shielded.tier1Passed)
        assertTrue(shielded.shields.contains(ShastricFilterEngine.BADGE_GURU_SHIELD))
        assertTrue(shielded.activePenalties.isEmpty())
        assertTrue(shielded.clearedPenalties.contains("Sunday Vara (minor)"))
        assertEquals(4, shielded.bonusScore)

        // Guru in 7th MUST NOT trigger Guru shield
        val guru7 = buildEval(guruHouse = 7, guruSepDeg = 60.0, sunHouse = 3)
        assertFalse(guru7.shields.contains(ShastricFilterEngine.BADGE_GURU_SHIELD))
        assertTrue(guru7.activePenalties.contains("Sunday Vara (minor)"))

        // Sun in 11th triggers Surya shield even when Guru is in 7th
        val sun11 = buildEval(guruHouse = 7, guruSepDeg = 60.0, sunHouse = 11)
        assertTrue(sun11.shields.contains(ShastricFilterEngine.BADGE_SURYA_SHIELD))
        assertTrue(sun11.activePenalties.isEmpty())

        // Afflicted Guru (with Rahu in same house) MUST NOT trigger Guru shield
        val guruAfflicted = buildEval(guruHouse = 5, rahuHouse = 5, sunHouse = 3)
        assertFalse(guruAfflicted.shields.contains(ShastricFilterEngine.BADGE_GURU_SHIELD))

        // Hard blocks: Upanayana after noon, Bhrigu Shatka, Kujashtama, Moon H8, Karthari, Yoga, Vishti
        assertFalse(buildEval(profile = MuhurthaProfiles.UPANAYANA, minute = 720).tier1Passed)
        assertTrue(buildEval(profile = MuhurthaProfiles.VIVAHA, venusHouse = 6).tier1Blocks.any { it.contains("Bhrigu") })
        assertTrue(buildEval(profile = MuhurthaProfiles.VIVAHA, marsHouse = 8).tier1Blocks.any { it.contains("Kujashtama") })
        assertTrue(buildEval(profile = MuhurthaProfiles.GRUHA_PRAVESHA, marsHouse = 8).tier1Blocks.any { it.contains("Kujashtama") })
        // Sagittarius (255°) is 8th sign from Lagna Vrishabha (45°)
        assertTrue(buildEval(moonHouse = 8, moonLon = 255.0).tier1Blocks.any { it.contains("Moon in H8") })
        // Karthari Dosha is now Tier 2 (soft penalty, NOT a Tier 1 hard block)
        val karthari = buildEval(marsHouse = 2, saturnHouse = 12, sunHouse = 3, guruHouse = 7)
        assertTrue("Karthari must not hard-block Tier 1", karthari.tier1Passed)
        assertTrue(karthari.rawTier2Penalties.any { it.contains("Karthari") })
        assertTrue(buildEval(yogaNum = 17).tier1Blocks.any { it.contains("Yoga") })
        assertTrue(buildEval(isVishti = true).tier1Blocks.any { it.contains("Bhadra") })
        // Ashtama Lagna: Lagna Vrishabha(2) is 8th from Tula(7)
        assertTrue(buildEval(janmaLagnas = listOf("Groom" to Rashi.TULA)).tier1Blocks.any { it.contains("Ashtama Lagna") })
    }

    @Test
    fun testNormalizedRashiIndicesSliceTrimmingAndDaytimeScan() {
        // 1. Numeric Rashi index normalization prevents English vs Sanskrit mismatches
        assertEquals(0, ShastricFilterEngine.normalizeRashiIndex("Aries"))
        assertEquals(0, ShastricFilterEngine.normalizeRashiIndex("Mesha"))
        assertEquals(1, ShastricFilterEngine.normalizeRashiIndex("Taurus"))
        assertEquals(1, ShastricFilterEngine.normalizeRashiIndex("Vrishabha"))
        assertEquals(11, ShastricFilterEngine.normalizeRashiIndex("Pisces"))
        assertEquals(11, ShastricFilterEngine.normalizeRashiIndex("Meena"))
        assertEquals(
            ShastricFilterEngine.normalizeRashiIndex("Taurus"),
            ShastricFilterEngine.normalizeRashiIndex("Vrishabha")
        )

        // 2. JSON config maps English Lagna strings to normalized 0..11 indices
        val rawJson = java.io.File("src/main/assets/muhurtha_rules_21.json").readText()
        val cfg = MuhurthaRulesConfig.parseJson(rawJson)
        val vivahaAllowed = ShastricFilterEngine.allowedLagnaIndicesFor(MuhurthaProfiles.VIVAHA, cfg)
        assertTrue("Taurus (1) must be allowed for Vivaha", 1 in vivahaAllowed)
        assertTrue("Allowed indices must stay in 0..11", vivahaAllowed.all { it in 0..11 })

        // 3. Gandanta & Durmuhurtha flag slice trimming without hard-blocking Tier 1
        val sunLon = 45.0
        val lons = mapOf(
            Planet.SUN to sunLon,
            Planet.MOON to 160.0, // Virgo (5): 2nd from Leo (4), avoids Moon in 6/8/12
            Planet.MARS to 105.0,
            Planet.MERCURY to 315.0,
            Planet.JUPITER to 105.0,
            Planet.VENUS to 65.0,
            Planet.SATURN to 340.0,
            Planet.RAHU to 200.0,
            Planet.KETU to 20.0
        )
        val snap = EphemerisEngine.PlanetarySnapshot(2461175.0, 24.2, 23.4, 0.0, lons, 69.2, 119.2)
        val houses = mapOf(
            Planet.SUN to 3, Planet.MOON to 4, Planet.MARS to 3, Planet.MERCURY to 10,
            Planet.JUPITER to 5, Planet.VENUS to 1, Planet.SATURN to 11, Planet.RAHU to 6, Planet.KETU to 12
        )
        // Lagna at 120.5° is Gandanta (water-fire junction at Cancer/Leo boundary)
        val gandantaCusps = DoubleArray(12) { (120.5 + it * 30.0) % 360.0 }
        val gandantaChart = EphemerisEngine.PlacidusChart(snap, gandantaCusps, gandantaCusps, 120.5, 30.5, houses)
        val tithi = TithiInfo(2, Paksha.SHUKLA, 2, "Dwitiya", true)
        val gandantaEval = ShastricFilterEngine.evaluateWindow(
            profile = MuhurthaProfiles.VIVAHA,
            dayOfWeek = 1, // Monday
            minuteOfDay = 540,
            sunriseLocal = 6.0,
            sunsetLocal = 18.0,
            snap = snap,
            chart = gandantaChart,
            tithi = tithi,
            nakshatra = Nakshatra.ROHINI,
            fullPanchanga = FullPanchangaContext(
                1948, "Parabhava", "ಪರಾಭವ", "पराभव", "Uttarayana", "ಉತ್ತರಾಯಣ", "उत्तरायण",
                true, "Vasanta", "ವಸಂತ", "वसन्त", "Vaishakha", "", "", MasaSystem.AMANTA,
                YogaInfo(2, "Priti", "", ""), KaranaInfo(2, "Bava", "", "", false)
            ),
            participantJanmaLagnas = emptyList(),
            enforceAllowedLagna = false
        )
        assertTrue("Gandanta should NOT hard-block Tier 1", gandantaEval.tier1Passed)
        assertTrue("Gandanta flag must be set for slice trimming", gandantaEval.hasGandantaSlice)

        // 4. Full daytime 15-min Lagna scan returns valid windows & diagnostics
        val readiness = MuhurthaSuiteEngine.evaluateYajamanaReadiness(
            MuhurthaSuiteEngine.defaultParticipantsFor(MuhurthaProfiles.VIVAHA),
            CivilDate(2026, 11, 1),
            GeoLocation.BENGALURU,
            AyanamshaType.LAHIRI
        )
        val dateSummary = MuhurthaSuiteEngine.scanPersonalizedDates(
            profile = MuhurthaProfiles.VIVAHA,
            participants = readiness,
            startDate = CivilDate(2026, 11, 1),
            endDate = CivilDate(2026, 12, 31),
            location = GeoLocation.BENGALURU,
            ayanamsha = AyanamshaType.LAHIRI,
            masaSystem = MasaSystem.AMANTA
        )
        assertTrue("Expected passing Vivaha dates", dateSummary.passingDates.isNotEmpty())
        val firstDate = dateSummary.passingDates.first()
        val scanReport = MuhurthaSuiteEngine.scanExactMuhurthaWindows(
            profile = MuhurthaProfiles.VIVAHA,
            dateResult = firstDate,
            participants = readiness,
            location = GeoLocation.BENGALURU,
            ayanamsha = AyanamshaType.LAHIRI,
            masaSystem = MasaSystem.AMANTA,
            rulesConfig = cfg,
            useDaytimeBounds = true
        )
        assertEquals(15, scanReport.diagnostics.intervalMinutes)
        assertTrue(scanReport.diagnostics.totalSlotsScanned > 0)
        assertTrue(
            "Expected clean daytime Lagna windows or populated rejection diagnostics",
            scanReport.windows.isNotEmpty() || scanReport.diagnostics.rejectionCounts.isNotEmpty()
        )
        var anyWindowFound = scanReport.windows.isNotEmpty()
        if (!anyWindowFound) {
            for (d in dateSummary.passingDates.drop(1).take(5)) {
                val r = MuhurthaSuiteEngine.scanExactMuhurthaWindows(
                    profile = MuhurthaProfiles.VIVAHA,
                    dateResult = d,
                    participants = readiness,
                    location = GeoLocation.BENGALURU,
                    ayanamsha = AyanamshaType.LAHIRI,
                    masaSystem = MasaSystem.AMANTA,
                    rulesConfig = cfg,
                    useDaytimeBounds = true
                )
                if (r.windows.isNotEmpty()) {
                    anyWindowFound = true
                    break
                }
            }
        }
        assertTrue("Expected at least one clean daytime Lagna window across passing Vivaha dates", anyWindowFound)
    }

    @Test
    fun testMultiLanguageLocalizationAndShadvargaOrder() {
        val codes = PatrikaLanguage.entries.map { it.code }
        assertTrue(codes.containsAll(listOf("en", "kn", "hi", "te", "ta", "sa")))

        // Localized retrograde & combust markers
        assertEquals("(r)", JyotishaLocalizer.formatMarker(true, false, PatrikaLanguage.EN))
        assertEquals("(c)", JyotishaLocalizer.formatMarker(false, true, PatrikaLanguage.EN))
        assertEquals("(r,c)", JyotishaLocalizer.formatMarker(true, true, PatrikaLanguage.EN))
        assertEquals("(ವ)", JyotishaLocalizer.formatMarker(true, false, PatrikaLanguage.KN))
        assertEquals("(ಅ)", JyotishaLocalizer.formatMarker(false, true, PatrikaLanguage.KN))
        assertEquals("(ವ,ಅ)", JyotishaLocalizer.formatMarker(true, true, PatrikaLanguage.KN))
        assertEquals("(व)", JyotishaLocalizer.formatMarker(true, false, PatrikaLanguage.HI))
        assertEquals("(अ)", JyotishaLocalizer.formatMarker(false, true, PatrikaLanguage.HI))
        assertEquals("(व,अ)", JyotishaLocalizer.formatMarker(true, true, PatrikaLanguage.HI))
        assertEquals("(వ)", JyotishaLocalizer.formatMarker(true, false, PatrikaLanguage.TE))
        assertEquals("(అ)", JyotishaLocalizer.formatMarker(false, true, PatrikaLanguage.TE))
        assertEquals("(వ,అ)", JyotishaLocalizer.formatMarker(true, true, PatrikaLanguage.TE))
        assertEquals("(வ)", JyotishaLocalizer.formatMarker(true, false, PatrikaLanguage.TA))
        assertEquals("(அ)", JyotishaLocalizer.formatMarker(false, true, PatrikaLanguage.TA))
        assertEquals("(வ,அ)", JyotishaLocalizer.formatMarker(true, true, PatrikaLanguage.TA))

        // Pausha alias resolves cleanly across all languages
        assertEquals("पौष", JyotishaLocalizer.masaByEn("Pausha", PatrikaLanguage.HI))
        assertEquals("పుష్యం", JyotishaLocalizer.masaByEn("Pausha", PatrikaLanguage.TE))
        assertEquals("தை", JyotishaLocalizer.masaByEn("Pausha", PatrikaLanguage.TA))

        // Samvatsara and Shadvarga [Value] [Label] phrasing after Lagna
        val data = JanmaPatrikaEngine.generate(
            name = "Aarav",
            fatherName = "Suresh",
            motherName = "Lakshmi",
            gotra = "Bharadwaja",
            gender = ChildGender.MALE,
            birthDate = CivilDate(2026, 5, 15),
            birthHour = 8,
            birthMinute = 30,
            birthPlace = GeoLocation.BENGALURU,
            ayanamsha = AyanamshaType.LAHIRI,
            masaSystem = MasaSystem.AMANTA
        )
        assertTrue(data.samvatsaraEn.isNotBlank())
        assertTrue(data.samvatsaraSa.isNotBlank())
        assertEquals("Parabhava", JyotishaLocalizer.samvatsara(data, PatrikaLanguage.EN))
        assertEquals("पराभव", JyotishaLocalizer.samvatsara(data, PatrikaLanguage.HI))
        assertEquals("పరాభవ", JyotishaLocalizer.samvatsara(data, PatrikaLanguage.TE))
        assertEquals("பராபவ", JyotishaLocalizer.samvatsara(data, PatrikaLanguage.TA))

        // Verify Shadvarga [Value] [Label] order from Hora onwards after Lagna
        val hiPhrase = JyotishaLocalizer.shadvargaPhrase(data, PatrikaLanguage.HI)
        val tePhrase = JyotishaLocalizer.shadvargaPhrase(data, PatrikaLanguage.TE)
        val taPhrase = JyotishaLocalizer.shadvargaPhrase(data, PatrikaLanguage.TA)
        val hiHoraPlanet = JyotishaLocalizer.planetByKn(data.horaKn, PatrikaLanguage.HI)
        val teHoraPlanet = JyotishaLocalizer.planetByKn(data.horaKn, PatrikaLanguage.TE)
        val taHoraPlanet = JyotishaLocalizer.planetByKn(data.horaKn, PatrikaLanguage.TA)
        assertTrue(hiPhrase.indexOf("लग्ने") < hiPhrase.indexOf(hiHoraPlanet) && hiPhrase.indexOf(hiHoraPlanet) < hiPhrase.indexOf("होरायां"))
        assertTrue(tePhrase.indexOf("లగ్నే") < tePhrase.indexOf(teHoraPlanet) && tePhrase.indexOf(teHoraPlanet) < tePhrase.indexOf("హోరాయాం"))
        assertTrue(taPhrase.indexOf("லக்னம்") < taPhrase.indexOf(taHoraPlanet) && taPhrase.indexOf(taHoraPlanet) < taPhrase.indexOf("ஹோரையில்"))

        // Shield badge translations for all languages
        PatrikaLanguage.entries.forEach { lang ->
            assertTrue(JyotishaLocalizer.translateShield(ShastricFilterEngine.BADGE_GURU_SHIELD, lang).isNotBlank())
            assertTrue(JyotishaLocalizer.translateShield(ShastricFilterEngine.BADGE_SURYA_SHIELD, lang).isNotBlank())
            assertTrue(JyotishaLocalizer.profileTitle(MuhurthaProfiles.VIVAHA, lang).isNotBlank())
            assertTrue(JyotishaLocalizer.patrikaLabels(lang).title.isNotBlank())
            assertTrue(JyotishaLocalizer.dashaFormatted(DashaYmd(5, 3, 12), lang).isNotBlank())
        }
    }
}
