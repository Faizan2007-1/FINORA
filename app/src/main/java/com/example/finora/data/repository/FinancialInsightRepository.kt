
package com.example.finora.data.repository

import com.example.finora.data.model.FinancialInsight
import kotlinx.coroutines.flow.Flow

interface FinancialInsightRepository {

    fun getInsights(
        userId: String
    ): Flow<List<FinancialInsight>>

    suspend fun addInsight(
        insight: FinancialInsight
    ): Result<String>

    suspend fun deleteInsight(
        userId: String,
        insightId: String
    ): Result<Unit>

    suspend fun deleteAllInsights(
        userId: String
    ): Result<Unit>
}
