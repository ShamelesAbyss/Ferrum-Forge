package com.shamelessabyss.ferrumforge.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectChallengeCatalogTest {
    @Test
    fun containsUniqueSubstantiveChallengesAndWorkshopStarters() {
        val challenges = ProjectChallengeCatalog.challenges
        assertEquals(23, challenges.size)
        assertEquals(
            setOf("stockroom-planner", "rail-dispatch", "tide-alert", "forge-queue"),
            challenges.map { it.id }.filter(AcademyStarter::hasStarter).toSet()
        )
        assertTrue(!AcademyStarter.hasStarter("../rail-dispatch"))
        assertEquals(challenges.size, challenges.map { it.id }.toSet().size)
        assertEquals(challenges.size, challenges.map { it.title }.toSet().size)

        challenges.forEach { challenge ->
            assertTrue(challenge.id.isNotBlank())
            assertTrue(challenge.title.isNotBlank())
            assertTrue(challenge.brief.length >= 60)
            assertTrue(challenge.estimatedMinutes in 20..180)
            assertTrue(challenge.requirements.size >= 3)
            assertTrue(challenge.requirements.all { it.length >= 20 })
            assertTrue(challenge.acceptanceChecks.size >= 3)
            assertTrue(challenge.acceptanceChecks.all { it.length >= 20 })
            assertTrue(challenge.concepts.size >= 3)
        }
    }
}
