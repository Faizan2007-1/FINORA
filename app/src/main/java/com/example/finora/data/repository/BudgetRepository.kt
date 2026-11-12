
package com.example.finora.data.repository

import com.example.finora.data.model.Budget
import kotlinx.coroutines.flow.Flow

interface BudgetRepository {

    fun getBudgets(
        userId: String,
        month: Int,
        year: Int
    ): Flow<List<Budget>>

    suspend fun addBudget(
        budget: Budget
    ): Result<String>

    suspend fun updateBudget(
        userId: String,
        budget: Budget
    ): Result<Unit>

    suspend fun deleteBudget(
        userId: String,
        budgetId: String
    ): Result<Unit>
}
