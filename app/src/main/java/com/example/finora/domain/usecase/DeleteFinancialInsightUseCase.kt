
package com.example.finora.domain.usecase

import com.example.finora.data.repository.FinancialInsightRepository

class DeleteFinancialInsightUseCase(
    private val financialInsightRepository: FinancialInsightRepository
) {

    suspend operator fun invoke(
        userId: String,
        insightId: String
    ): Result<Unit> {

        return financialInsightRepository.deleteInsight(
            userId,
            insightId
        )
    }
}
