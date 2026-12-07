package com.shamelessabyss.ferrumforge.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "project_metadata")
data class ProjectMetadataEntity(
    @PrimaryKey val folder: String,
    val name: String,
    val modifiedAtMillis: Long,
    val isFavorite: Boolean = false
)

@Entity(tableName = "challenge_progress")
data class ChallengeProgressEntity(
    @PrimaryKey val challengeId: String,
    val completedAtMillis: Long
)

@Dao
interface ProjectMetadataDao {
    @Query("SELECT * FROM project_metadata ORDER BY isFavorite DESC, modifiedAtMillis DESC, name COLLATE NOCASE ASC")
    suspend fun listAll(): List<ProjectMetadataEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ProjectMetadataEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(projects: List<ProjectMetadataEntity>)

    @Query("DELETE FROM project_metadata WHERE folder NOT IN (:activeFolders)")
    suspend fun deleteMissing(activeFolders: List<String>)

    @Query("DELETE FROM project_metadata")
    suspend fun deleteAll()

    @Transaction
    suspend fun reconcileProjects(discovered: List<ProjectMetadataEntity>) {
        val favoriteByFolder = listAll().associate { it.folder to it.isFavorite }
        val merged = discovered.map { project ->
            project.copy(isFavorite = favoriteByFolder[project.folder] ?: project.isFavorite)
        }
        if (merged.isEmpty()) {
            deleteAll()
        } else {
            upsertAll(merged)
            deleteMissing(merged.map { it.folder })
        }
    }

    @Query("UPDATE project_metadata SET isFavorite = :isFavorite WHERE folder = :folder")
    suspend fun setFavorite(folder: String, isFavorite: Boolean): Int
}

@Dao
interface ChallengeProgressDao {
    @Query("SELECT challengeId FROM challenge_progress ORDER BY completedAtMillis DESC")
    fun observeCompletedIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markCompleted(progress: ChallengeProgressEntity)

    @Query("DELETE FROM challenge_progress WHERE challengeId = :challengeId")
    suspend fun markIncomplete(challengeId: String)
}

@Database(
    entities = [ProjectMetadataEntity::class, ChallengeProgressEntity::class],
    version = 1,
    exportSchema = true
)
abstract class ForgeDatabase : RoomDatabase() {
    abstract fun projectMetadataDao(): ProjectMetadataDao
    abstract fun challengeProgressDao(): ChallengeProgressDao

    companion object {
        @Volatile
        private var instance: ForgeDatabase? = null

        fun get(context: Context): ForgeDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                ForgeDatabase::class.java,
                "ferrum_forge.db"
            ).build().also { instance = it }
        }
    }
}
