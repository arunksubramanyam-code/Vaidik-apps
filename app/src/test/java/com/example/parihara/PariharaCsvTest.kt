package com.example.parihara

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PariharaCsvTest {

    @Test
    fun parseTemplateRoundTripPreservesMultilineUnicode() {
        val template = PariharaCsv.generateTemplateCsv()
        assertTrue(template.startsWith("\uFEFFid,title,category,language,type,tags,content"))
        val parsed = PariharaCsv.parseCsv(template)
        assertTrue(parsed.parseErrors.isEmpty())
        assertEquals(PariharaCsv.EXPECTED_HEADERS, parsed.fields)
        assertEquals(1, parsed.rows.size)
        val row = parsed.rows.first()
        assertEquals("surya-namaskara-te", row["id"])
        assertEquals("te", row["language"])
        assertTrue(row["content"]!!.contains("ఓం సూర్యాయ నమః\nఓం ఆదిత్యాయ నమః"))
        assertTrue(row["content"]!!.contains("Japa: 108 times"))
    }

    @Test
    fun handlesBomHeadersAliasesTagsAndValidation() {
        val csv = "\uFEFF  ID , Title , Category , Language , Type , Tags , Content \r\n" +
            "surya-1,Surya Stotra,Graha Shanti,తెలుగు,text,\"Surya, Sunday, surya\",\"ఓం సూర్యాయ నమః\nJapa: 108 times\"\r\n" +
            ",Custom Raksha,Raksha,sa_deva,Text Remedy,raksha,ॐ नमः शिवाय\r\n" +
            "bad/id,Bad ID,General,en,text,,hello\r\n" +
            "no-title,,General,en,text,,some text\r\n" +
            "pdf-ok,PDF OK,Health,en,pdf,pdf,https://pub-123.r2.dev/a.pdf\r\n" +
            "pdf-http,PDF HTTP,Health,en,pdf,,http://example.com/a.pdf\r\n" +
            "pdf-local,PDF Local,Health,en,pdf,,https://127.0.0.1/a.pdf\r\n" +
            "pdf-ftp,PDF FTP,Health,en,pdf,,ftp://example.com/a.pdf\r\n" +
            "surya-1,Surya Dup,General,kn,text,,\"om suryaya namaha adityaya namaha bhaskaraya\"\r\n"

        val parsed = PariharaCsv.parseCsv(csv)
        val preview = PariharaCsv.validateAndBuildPreview(parsed.rows, PariharaConstants.CATEGORIES)

        assertEquals(9, preview.summary.total)
        assertEquals(5, preview.summary.valid)
        assertEquals(4, preview.summary.errors)
        assertEquals(listOf("Raksha"), preview.unmappedCategories)

        // Tags lowercased and deduplicated
        assertEquals(listOf("surya", "sunday"), preview.rows[0].tags)
        // Prose lines ignored for Telugu script warnings
        assertTrue(preview.rows[0].warnings.isEmpty())

        // Language alias sa_deva -> sa and category mapping
        assertEquals("sa", preview.rows[1].language)
        assertEquals("Raksha", PariharaCsv.resolveFinalCategory(preview.rows[1], mapOf("Raksha" to PariharaCsv.KEEP_CATEGORY_TOKEN)))
        assertEquals("Dosha Nivarana", PariharaCsv.resolveFinalCategory(preview.rows[1], mapOf("Raksha" to "Dosha Nivarana")))

        // Invalid rows
        assertFalse(preview.rows[2].isValid)
        assertFalse(preview.rows[3].isValid)
        assertTrue(preview.rows[4].isValid)
        assertTrue(preview.rows[5].isValid)
        assertTrue(preview.rows[5].warnings.any { it.contains("http://") })
        assertFalse(preview.rows[6].isValid)
        assertFalse(preview.rows[7].isValid)

        // Duplicate ID + Baraha ASCII warning
        assertTrue(preview.rows[8].isValid)
        assertTrue(preview.rows[8].warnings.any { it.contains("Duplicate ID") })
        assertTrue(preview.rows[8].warnings.any { it.contains("Baraha") })
    }

    @Test
    fun flagsVedicSwarasUnderNonDevanagari() {
        val warnings = PariharaCsv.detectScriptWarnings("ॐ भूर्भुवः स्वः\u1CD0", "kn")
        assertTrue(warnings.any { it.contains("Vedic swara") })
    }
}
