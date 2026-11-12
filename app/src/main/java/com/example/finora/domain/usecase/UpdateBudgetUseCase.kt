
package com.example.finora.domain.usecase

import com.example.finora.data.model.Budget
import com.example.finora.data.repository.BudgetRepository

class UpdateBudgetUseCase(
    private val budgetRepository: BudgetRepository
) {

    suspend operator fun invoke(
        userId: String,
        budget: Budget
    ): Result<Unit> {

        return budgetRepository.updateBudget(
            userId,
            budget
        )
    }
}
