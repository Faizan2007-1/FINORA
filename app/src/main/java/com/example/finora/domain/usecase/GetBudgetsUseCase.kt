
package com.example.finora.domain.usecase

import com.example.finora.data.model.Budget
import com.example.finora.data.repository.BudgetRepository
import kotlinx.coroutines.flow.Flow

class GetBudgetsUseCase(
    private val budgetRepository: BudgetRepository
) {

    operator fun invoke(
        userId: String,
        month: Int,
        year: Int
    ): Flow<List<Budget>> {

        return budgetRepository.getBudgets(
            userId,
            month,
            year
        )
    }
}
