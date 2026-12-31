package com.example.parihara

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DateParserTest {

    private val refDate: LocalDate = LocalDate.of(2026, 12, 31)

    @Test
    fun parseFlexibleDate_handlesAllRequiredDobFormats() {
        val cases = listOf(
            "25:dec:80" to "1980-12-25",
            "25/Dec/1980" to "1980-12-25",
            "25dec80" to "1980-12-25",
            "05sept1994" to "1994-09-05",
            "251280" to "1980-12-25",
            "13/11/12" to "2012-11-13",
            "29/feb/2020" to "2020-02-29",
            "01/jan/27" to "1927-01-01",
            "1st May 1978" to "1978-05-01",
            "1980-12-25" to "1980-12-25",
            "25121980" to "1980-12-25"
        )
        for ((input, expectedIso) in cases) {
            val res = DateParser.parseFlexibleDate(input, rejectFuture = true, referenceDate = refDate)
            assertTrue("Expected valid for '$input', got error='${res.error}'", res.valid)
            assertEquals("Mismatch for '$input'", expectedIso, res.iso)
        }
    }

    @Test
    fun parseFlexibleDate_rejectsInvalidAndFutureDobDates() {
        val invalidInputs = listOf(
            "29/feb/2021",
            "31/apr/1990",
            "32/01/2000",
            "15/13/2000",
            "01/01/1899",
            "01/01/2027"
        )
        for (input in invalidInputs) {
            val res = DateParser.parseFlexibleDate(input, rejectFuture = true, referenceDate = refDate)
            assertFalse("Expected invalid for '$input', got iso='${res.iso}'", res.valid)
        }
    }

    @Test
    fun parseFlexibleDate_allowsFutureVisitDateAndFormatsDisplay() {
        val visit = DateParser.parseFlexibleDate("15/Jan/2027", rejectFuture = false, referenceDate = refDate)
        assertTrue(visit.valid)
        assertEquals("2027-01-15", visit.iso)
        assertEquals("15/Jan/2027", visit.slashDisplay)
        assertEquals("15 Jan 2027", visit.display)

        assertEquals("25/Dec/1980", DateParser.isoToDobDisplay("1980-12-25"))
        assertEquals("25 Dec 1980", DateParser.isoToDobReadable("1980-12-25"))
    }

    @Test
    fun pdfDetectionAndTypeFiltering_workAcrossAliasesAndCasing() {
        assertTrue(PariharaHelpers.isPdfRemedyFromFields(type = "PDF", pdfUrl = "https://cdn.example.com/a.pdf"))
        assertTrue(PariharaHelpers.isPdfRemedyFromFields(type = "PDF Link (R2)", url = "https://pdfs.arunodayadarpana.com/shani"))
        assertTrue(PariharaHelpers.isPdfRemedyFromFields(type = "pdf link (cloudflare r2)", content = "parihara/shani.pdf"))
        assertTrue(PariharaHelpers.isPdfRemedyFromFields(type = " pdf ", url = "https://pub-123.r2.dev/shanti"))
        assertTrue(PariharaHelpers.isPdfRemedyFromFields(type = "text", content = "https://cdn.example.com/stotra.PDF?v=2#page=1"))
        assertEquals(
            "https://pub-123.r2.dev/navagraha.pdf",
            PariharaHelpers.getPdfUrlFromFields(type = "PDF", fileUrl = "https://pub-123.r2.dev/navagraha.pdf")
        )
        assertEquals(
            "https://cdn.example.com/x.pdf",
            PariharaHelpers.getPdfUrlFromFields(type = null, pdfUrlCamel = "https://cdn.example.com/x.pdf")
        )
        assertEquals(
            "https://pub-123.r2.dev/parihara/shani.pdf",
            PariharaHelpers.getPdfUrlFromMap(
                mapOf("type" to "PDF Link (R2)", "r2Key" to "/parihara/shani.pdf"),
                r2BaseUrl = "https://pub-123.r2.dev/"
            )
        )
        assertEquals(
            "https://pub-123.r2.dev",
            PariharaHelpers.resolveR2BaseUrl("", listOf("https://pub-123.r2.dev/parihara/a.pdf"))
        )
        assertFalse(PariharaHelpers.isBarePdfKey("../secret.pdf"))
        assertFalse(PariharaHelpers.isBarePdfKey("javascript:alert(1).pdf"))
        assertTrue(PariharaHelpers.isPdfRemedyFromMap(mapOf("type" to "text", "objectKey" to "mantra/gayatri.pdf")))
        assertEquals(
            "https://pub-123.r2.dev/mantra/gayatri.pdf",
            PariharaHelpers.getPdfUrlFromMap(mapOf("file_url" to "https://pub-123.r2.dev/mantra/gayatri.pdf"))
        )
        assertFalse(PariharaHelpers.isPdfRemedyFromFields(type = "text", textContent = "Om Gam Ganapataye Namah"))

        val items = listOf(
            PariharaItem(id = "1", title = "Shani Japa", category = "Graha Shanti", type = PariharaType.TEXT, textContent = "Om Sham Shanicharaya Namah"),
            PariharaItem(id = "2", title = "Navagraha PDF", category = "Graha Shanti", type = PariharaType.PDF, pdfUrl = "https://pub-abc.r2.dev/navagraha.pdf"),
            PariharaItem(id = "3", title = "Legacy PDF", category = "Health", type = PariharaType.TEXT, textContent = "https://cdn.example.com/health.pdf"),
            PariharaItem(id = "4", title = "Bare R2 Key PDF", category = "General", type = PariharaType.PDF, rawPdfKey = "parihara/guru.pdf")
        )
        val counts = PariharaHelpers.countRemedyTypes(items)
        assertEquals(4, counts.all)
        assertEquals(1, counts.text)
        assertEquals(3, counts.pdf)
        assertEquals(4, PariharaHelpers.filterRepository(items, "", "ALL", "ALL").size)
        assertEquals(1, PariharaHelpers.filterRepository(items, "", "ALL", "TEXT").size)
        assertEquals(3, PariharaHelpers.filterRepository(items, "", "ALL", "PDF").size)
        assertEquals(1, PariharaHelpers.filterRepository(items, "", "Graha Shanti", "PDF").size)
    }
}
