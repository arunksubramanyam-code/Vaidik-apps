package com.example.parihara

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaseIdTest {

    @Test
    fun buildSlug_stripsHonorificsAndUppercases() {
        assertEquals("RAMESH", CaseId.buildYajamanaSlug("Sri Ramesh"))
        assertEquals("RAMESHK", CaseId.buildYajamanaSlug("Mr. Ramesh Kulkarni"))
        assertEquals("YAJAMANA", CaseId.buildYajamanaSlug("Sri Smt"))
        assertEquals("YAJAMANA", CaseId.buildYajamanaSlug(""))
    }

    @Test
    fun buildSlug_transliteratesIndicNamesOffline() {
        val knSlug = CaseId.buildYajamanaSlug("ಶ್ರೀ ರಮೇಶ್")
        assertTrue("Expected ASCII uppercase slug for Kannada, got $knSlug", knSlug.matches(Regex("^[A-Z0-9]{1,12}$")))
        assertTrue("Expected RAMES prefix, got $knSlug", knSlug.startsWith("RAMES"))

        val teSlug = CaseId.buildYajamanaSlug("శ్రీ రమేష్")
        assertTrue("Expected ASCII uppercase slug for Telugu, got $teSlug", teSlug.matches(Regex("^[A-Z0-9]{1,12}$")))
        assertTrue("Expected RAMES prefix, got $teSlug", teSlug.startsWith("RAMES"))

        val devaSlug = CaseId.buildYajamanaSlug("श्री रमेश")
        assertTrue("Expected ASCII uppercase slug for Devanagari, got $devaSlug", devaSlug.matches(Regex("^[A-Z0-9]{1,12}$")))
        assertTrue("Expected RAMES prefix, got $devaSlug", devaSlug.startsWith("RAMES"))
    }

    @Test
    fun formatDisplayId_followsExactThreePartSpec() {
        assertEquals("RAMESH-202612-V01_202612", CaseId.formatDisplayId("RAMESH", "202612", 1, "202612"))
        assertEquals("RAMESH-202612-V02_202703", CaseId.formatDisplayId("RAMESH", "202612", 2, "202703"))
        assertEquals("RAMESH-202612-V03_202703", CaseId.formatDisplayId("RAMESH", "202612", 3, "202703"))
        assertEquals("RAMESH-202612-V10_202708", CaseId.formatDisplayId("RAMESH", "202612", 10, "202708"))
    }

    @Test
    fun collisionSuffix_staysInsidePart1WithinMaxLen() {
        assertEquals("RAMESH", CaseId.applyCollisionSuffix("RAMESH", 1))
        assertEquals("RAMESH2", CaseId.applyCollisionSuffix("RAMESH", 2))
        assertEquals("RAMESH3", CaseId.applyCollisionSuffix("RAMESH", 3))
        val longBase = "VENKATESWARA"
        val suffixed = CaseId.applyCollisionSuffix(longBase, 2)
        assertEquals(12, suffixed.length)
        assertTrue(suffixed.endsWith("2"))
        assertFalse(suffixed.contains("-"))
    }

    @Test
    fun dateParsingAndFormatting_roundTripsCleanly() {
        assertEquals("2026-12-30", CaseId.parseDdMmYyyyToIso("30/12/2026"))
        assertEquals("1988-08-14", CaseId.parseDdMmYyyyToIso("14/08/1988"))
        assertEquals("2026-12-30", CaseId.parseDdMmYyyyToIso("2026-12-30"))
        assertEquals("", CaseId.parseDdMmYyyyToIso("31/02/2026"))
        assertEquals("30/12/2026", CaseId.isoToDdMmYyyy("2026-12-30"))
        assertEquals("202612", CaseId.isoToYm("2026-12-30"))
        assertEquals("4821", CaseId.sanitizePhoneLast4("+91 98450 14821"))
    }
}
