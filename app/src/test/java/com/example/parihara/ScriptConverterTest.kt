package com.example.parihara

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScriptConverterTest {

    @Test
    fun normalizesAllScriptAliases() {
        listOf("kn", "ka", "kannada", "kn-IN", "ಕನ್ನಡ").forEach {
            assertEquals("kn", ScriptConverter.normalizeScriptCode(it))
        }
        listOf("te", "telugu", "te-IN", "తెలుగు").forEach {
            assertEquals("te", ScriptConverter.normalizeScriptCode(it))
        }
        listOf("sa", "hi", "mr", "sa_deva", "sanskrit", "devanagari", "hindi", "देवनागरी", "संस्कृत", "हिंदी").forEach {
            assertEquals("sa_deva", ScriptConverter.normalizeScriptCode(it))
        }
        listOf("en", "english", "iso", "iso15919").forEach {
            assertEquals("iso15919", ScriptConverter.normalizeScriptCode(it))
        }
    }

    @Test
    fun convertsKartikeyaTeluguRowDynamicallyAcrossLanguages() {
        val teText = "యోగీశ్వరో మహాసేనః\nకార్తికేయో అగ్నినందనః ॥ 1 ॥\nJapa: 28 times (don't skip)\nVidhi: Offer lamp.\nNote: Tuesday."
        val item = PrescribedTextItem(
            sourceId = "kartikeya_prajnavivardhana_28",
            title = "Kartikeya Prajnavivardhana",
            category = "Graha Shanti",
            language = "te",
            textContent = teText,
            sourceContent = teText,
            sourceScript = "te",
            customContent = null
        )

        // Kannada
        val kn = item.resolvedText("kn")
        assertEquals("ಯೋಗೀಶ್ವರೋ ಮಹಾಸೇನಃ", kn.lineSequence().first())
        assertTrue(kn.contains("॥ 1 ॥"))
        assertTrue(kn.contains("Japa: 28 times (don't skip)"))
        assertTrue(kn.contains("Vidhi: Offer lamp."))
        assertTrue(kn.contains("Note: Tuesday."))
        assertEquals("TE → KN", item.conversionBadge("kn"))

        // Devanagari
        val deva = item.resolvedText("sa")
        assertEquals("योगीश्वरो महासेनः", deva.lineSequence().first())
        assertTrue(deva.contains("अग्निनन्दनः")) // parasavarṇa applied

        // English / ISO 15919
        val iso = item.resolvedText("en")
        assertEquals("yōgīśvarō mahāsēnaḥ", iso.lineSequence().first())

        // Missing/mismatched metadata still detects Telugu and converts to Kannada
        assertEquals("ಯೋಗೀಶ್ವರೋ ಮಹಾಸೇನಃ", ScriptConverter.convertPariharaText("యోగీశ్వరో మహాసేనః", "en", "kn"))

        // Manual edit overrides dynamic conversion until reset
        val edited = item.copy(customContent = "Custom manual text")
        assertEquals("Custom manual text", edited.resolvedText("kn"))
        assertEquals("", edited.conversionBadge("kn"))
        val reset = edited.copy(customContent = null)
        assertEquals("ಯೋಗೀಶ್ವರೋ ಮಹಾಸೇನಃ", reset.resolvedText("kn").lineSequence().first())
    }

    @Test
    fun normalizesShortEoAndAvagrahaOnShlokaLinesOnly() {
        assertEquals("नमोस्तुऽ ते", ScriptConverter.convertPariharaText("నమోస్తు' తే", "te", "sa_deva"))
        assertEquals("नेमो", ScriptConverter.convertPariharaText("నెమో", "te", "sa_deva"))
    }
}
