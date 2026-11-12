
package com.example.finora.domain.usecase

import com.example.finora.data.model.FinancialInsight
import com.example.finora.data.repository.FinancialInsightRepository

class AddFinancialInsightUseCase(
    private val financialInsightRepository: FinancialInsightRepository
) {

    suspend operator fun invoke(
        insight: FinancialInsight
    ): Result<String> {

        return financialInsightRepository.addInsight(insight)
    }
}
