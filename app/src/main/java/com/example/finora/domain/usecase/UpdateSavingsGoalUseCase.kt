
package com.example.finora.domain.usecase

import com.example.finora.data.model.SavingsGoal
import com.example.finora.data.repository.SavingsGoalRepository

class UpdateSavingsGoalUseCase(
    private val savingsGoalRepository: SavingsGoalRepository
) {

    suspend operator fun invoke(
        userId: String,
        goal: SavingsGoal
    ): Result<Unit> {

        return savingsGoalRepository.updateSavingsGoal(
            userId,
            goal
        )
    }
}
