
package com.example.finora.domain.usecase

import com.example.finora.data.repository.BudgetRepository

class DeleteBudgetUseCase(
    private val budgetRepository: BudgetRepository
) {

    suspend operator fun invoke(
        userId: String,
        budgetId: String
    ): Result<Unit> {

        return budgetRepository.deleteBudget(
            userId,
            budgetId
        )
    }
}
