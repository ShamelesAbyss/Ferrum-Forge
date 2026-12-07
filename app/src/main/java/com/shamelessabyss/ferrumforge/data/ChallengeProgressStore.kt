package com.shamelessabyss.ferrumforge.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

object ChallengeProgressStore {
    fun completedIds(context: Context): Flow<Set<String>> =
        ForgeDatabase.get(context).challengeProgressDao().observeCompletedIds().map { it.toSet() }

    suspend fun setCompleted(context: Context, challengeId: String, completed: Boolean) {
        setCompleted(ForgeDatabase.get(context).challengeProgressDao(), challengeId, completed)
    }

    internal suspend fun setCompleted(dao: ChallengeProgressDao, challengeId: String, completed: Boolean) {
        require(ProjectChallengeCatalog.challenges.any { it.id == challengeId }) {
            "Unknown project challenge."
        }
        if (completed) {
            dao.markCompleted(ChallengeProgressEntity(challengeId, System.currentTimeMillis()))
        } else {
            dao.markIncomplete(challengeId)
        }
    }
}
