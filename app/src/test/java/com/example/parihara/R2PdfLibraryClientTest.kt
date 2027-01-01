package com.example.parihara

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class R2PdfLibraryClientTest {

    @Test
    fun normalizeWorkerBaseUrl_stripsTrailingSlashAndPdfsPath() {
        assertEquals(
            "https://arunodaya-r2-pdf-library.example.workers.dev",
            R2PdfLibraryClient.normalizeWorkerBaseUrl(" https://arunodaya-r2-pdf-library.example.workers.dev/pdfs/ ")
        )
        assertEquals(
            "https://arunodaya-r2-pdf-library.example.workers.dev",
            R2PdfLibraryClient.normalizeWorkerBaseUrl("https://arunodaya-r2-pdf-library.example.workers.dev/")
        )
    }

    @Test
    fun parsePdfListJson_handlesWorkerEnvelopeAndInfersCategoryAndTitle() {
        val json = """
            {
              "ok": true,
              "count": 2,
              "baseUrl": "https://r2.example.workers.dev/files",
              "items": [
                {
                  "key": "Graha_Shanti/Shani_Shanti_Stotra.pdf",
                  "size": 12345
                },
                {
                  "key": "dosha/kuja.pdf",
                  "title": "Kuja Dosha Guide",
                  "category": "Dosha Nivarana",
                  "language": "kn",
                  "tags": ["kuja", "mangal"],
                  "url": "https://r2.example.workers.dev/files/dosha/kuja.pdf"
                }
              ]
            }
        """.trimIndent()

        val items = R2PdfLibraryClient.parsePdfListJson(json, "https://r2.example.workers.dev")
        assertEquals(2, items.size)

        val kuja = items.first { it.title == "Kuja Dosha Guide" }
        assertEquals("Dosha Nivarana", kuja.category)
        assertEquals("kn", kuja.language)
        assertEquals("r2", kuja.source)
        assertEquals(PariharaType.PDF, kuja.type)
        assertEquals("https://r2.example.workers.dev/files/dosha/kuja.pdf", kuja.pdfUrl)
        assertTrue(PariharaHelpers.isPdfRemedy(kuja))

        val shani = items.first { it.title == "Shani Shanti Stotra" }
        assertEquals("Graha Shanti", shani.category)
        assertEquals("https://r2.example.workers.dev/files/Graha_Shanti/Shani_Shanti_Stotra.pdf", shani.pdfUrl)
        assertEquals(12345L, shani.fileSizeBytes)
    }
}
