package com.shamelessabyss.ferrumforge.data

import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
class ForgeDatabaseTest {
    private val context = RuntimeEnvironment.getApplication()
    private val databaseName = "forge-test-${UUID.randomUUID()}.db"
    private lateinit var database: ForgeDatabase

    @Before
    fun createDatabase() {
        database = openDatabase()
    }

    @After
    fun closeDatabase() {
        if (::database.isInitialized) database.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun reconciliationPreservesFavoritesSortsFirstAndPrunesMissingProjects() = runBlocking {
        val dao = database.projectMetadataDao()
        dao.reconcileProjects(
            listOf(
                ProjectMetadataEntity("/projects/older", "older", 100L),
                ProjectMetadataEntity("/projects/favorite", "favorite", 50L)
            )
        )
        assertEquals(1, dao.setFavorite("/projects/favorite", true))
        dao.reconcileProjects(
            listOf(
                ProjectMetadataEntity("/projects/older", "older", 100L),
                ProjectMetadataEntity("/projects/favorite", "favorite", 200L)
            )
        )

        assertEquals("/projects/favorite", dao.listAll().first().folder)
        database.close()
        database = openDatabase()

        val restored = database.projectMetadataDao().listAll()
        assertEquals(2, restored.size)
        assertTrue(restored.first().isFavorite)
        assertEquals("/projects/favorite", restored.first().folder)

        database.projectMetadataDao().reconcileProjects(
            listOf(ProjectMetadataEntity("/projects/older", "older", 100L))
        )
        assertEquals(listOf("/projects/older"), database.projectMetadataDao().listAll().map { it.folder })
        database.projectMetadataDao().reconcileProjects(emptyList())
        assertTrue(database.projectMetadataDao().listAll().isEmpty())
    }

    @Test
    fun challengeCompletionCanBeObservedAndCleared() = runBlocking {
        val dao = database.challengeProgressDao()
        ChallengeProgressStore.setCompleted(dao, "habit-tracker", true)
        assertEquals(listOf("habit-tracker"), dao.observeCompletedIds().first())

        ChallengeProgressStore.setCompleted(dao, "habit-tracker", false)
        assertTrue(dao.observeCompletedIds().first().isEmpty())

        try {
            ChallengeProgressStore.setCompleted(dao, "not-a-real-challenge", true)
            throw AssertionError("Unknown challenge IDs must be rejected.")
        } catch (_: IllegalArgumentException) {
            // Expected: only catalog challenges may be marked complete.
        }
    }

    private fun openDatabase(): ForgeDatabase =
        Room.databaseBuilder(context, ForgeDatabase::class.java, databaseName)
            .allowMainThreadQueries()
            .build()
}
