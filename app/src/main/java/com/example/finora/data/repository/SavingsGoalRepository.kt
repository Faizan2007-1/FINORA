
package com.example.finora.data.repository

import com.example.finora.data.model.SavingsGoal
import kotlinx.coroutines.flow.Flow

interface SavingsGoalRepository {

    fun getSavingsGoals(userId: String): Flow<List<SavingsGoal>>

    suspend fun addSavingsGoal(
        goal: SavingsGoal
    ): Result<String>

    suspend fun updateSavingsGoal(
        userId: String,
        goal: SavingsGoal
    ): Result<Unit>

    suspend fun deleteSavingsGoal(
        userId: String,
        goalId: String
    ): Result<Unit>
}
