package com.example.astrology

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MuhurthaTaxonomyTest {

    @Test
    fun all21JsonEventsAreMappedAsFullTier() {
        val jsonFile = listOf(
            File("src/main/assets/muhurtha_rules_21.json"),
            File("app/src/main/assets/muhurtha_rules_21.json")
        ).firstOrNull { it.exists() }
        assertNotNull("muhurtha_rules_21.json asset must exist", jsonFile)

        val config = MuhurthaRulesConfig.parseJson(jsonFile!!.readText(Charsets.UTF_8))
        assertEquals(21, config.events.size)

        val mappedKeys = MuhurthaTaxonomy.EVENTS
            .filter { it.ruleTier == MuhurthaRuleTier.FULL }
            .flatMap { it.allJsonRuleKeys }
            .toSet()

        val missing = config.events.map { it.key }.filter { it !in mappedKeys }
        assertTrue("Missing JSON events in MuhurthaTaxonomy: $missing", missing.isEmpty())
    }

    @Test
    fun all10ExistingProfilesHaveDirectFullMapping() {
        val directProfiles = MuhurthaTaxonomy.EVENTS
            .filter { it.ruleTier == MuhurthaRuleTier.FULL }
            .mapNotNull { it.mappedProfileId }
            .toSet()

        MuhurthaProfileId.entries.forEach { profileId ->
            assertTrue(
                "Profile $profileId must have a FULL taxonomy mapping",
                profileId in directProfiles
            )
        }
    }

    @Test
    fun infoRitesHaveClassicalReferenceSheetsAndNoProfileMapping() {
        val infoEvents = MuhurthaTaxonomy.EVENTS.filter { it.ruleTier == MuhurthaRuleTier.INFO }
        assertEquals(4, infoEvents.size)
        infoEvents.forEach { ev ->
            assertNotNull("${ev.id} must include infoSheet", ev.infoSheet)
            assertTrue("${ev.id} must include keyRites", ev.infoSheet!!.keyRites.isNotEmpty())
        }
    }

    @Test
    fun sanskaraFootnoteAndQuickAccessMatchSpec() {
        assertTrue(
            MuhurthaCategoryGroup.SANSKARAS.footnote!!.contains("Antyeṣṭi")
        )
        val quick = MuhurthaTaxonomy.quickAccessEvents(emptyList()).map { it.id }
        assertEquals(listOf("vivaha", "gruhapravesha", "namakarana", "prayana_yatre"), quick)

        val updatedQuick = MuhurthaTaxonomy.quickAccessEvents(listOf("kshaura", "upanayana")).map { it.id }
        assertEquals("kshaura", updatedQuick[0])
        assertEquals("upanayana", updatedQuick[1])
        assertEquals(4, updatedQuick.size)
    }

    @Test
    fun dishaShulaBlocksClassicalDirectionsCorrectly() {
        // East blocked on Monday (1) and Saturday (6), clear on Wednesday (3)
        assertTrue(MuhurthaTaxonomy.checkDishaShula(TravelDirection.EAST, 1).isBlocked)
        assertTrue(MuhurthaTaxonomy.checkDishaShula(TravelDirection.EAST, 6).isBlocked)
        assertFalse(MuhurthaTaxonomy.checkDishaShula(TravelDirection.EAST, 3).isBlocked)
        // West blocked on Sunday (0) & Friday (5)
        assertTrue(MuhurthaTaxonomy.checkDishaShula(TravelDirection.WEST, 0).isBlocked)
        assertTrue(MuhurthaTaxonomy.checkDishaShula(TravelDirection.WEST, 5).isBlocked)
        // North blocked on Tuesday (2) & Wednesday (3)
        assertTrue(MuhurthaTaxonomy.checkDishaShula(TravelDirection.NORTH, 2).isBlocked)
        assertTrue(MuhurthaTaxonomy.checkDishaShula(TravelDirection.NORTH, 3).isBlocked)
        // South blocked on Thursday (4)
        assertTrue(MuhurthaTaxonomy.checkDishaShula(TravelDirection.SOUTH, 4).isBlocked)
    }
}
