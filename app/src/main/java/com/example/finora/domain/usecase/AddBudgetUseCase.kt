
package com.example.finora.domain.usecase

import com.example.finora.data.model.Budget
import com.example.finora.data.repository.BudgetRepository

class AddBudgetUseCase(
    private val budgetRepository: BudgetRepository
) {

    suspend operator fun invoke(
        budget: Budget
    ): Result<String> {

        return budgetRepository.addBudget(budget)
    }
}
