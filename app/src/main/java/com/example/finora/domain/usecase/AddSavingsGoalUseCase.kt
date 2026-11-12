
package com.example.finora.domain.usecase

import com.example.finora.data.model.SavingsGoal
import com.example.finora.data.repository.SavingsGoalRepository

class AddSavingsGoalUseCase(
    private val savingsGoalRepository: SavingsGoalRepository
) {

    suspend operator fun invoke(
        goal: SavingsGoal
    ): Result<String> {

        return savingsGoalRepository.addSavingsGoal(goal)
    }
}
