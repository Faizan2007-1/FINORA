
package com.example.finora.domain.usecase

import com.example.finora.data.model.FinancialInsight
import com.example.finora.data.repository.FinancialInsightRepository
import kotlinx.coroutines.flow.Flow

class GetFinancialInsightsUseCase(
    private val financialInsightRepository: FinancialInsightRepository
) {

    operator fun invoke(
        userId: String
    ): Flow<List<FinancialInsight>> {

        return financialInsightRepository.getInsights(userId)
    }
}
