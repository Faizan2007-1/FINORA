
package com.example.finora.domain.usecase

import com.example.finora.data.repository.SavingsGoalRepository

class DeleteSavingsGoalUseCase(
    private val savingsGoalRepository: SavingsGoalRepository
) {

    suspend operator fun invoke(
        userId: String,
        goalId: String
    ): Result<Unit> {

        return savingsGoalRepository.deleteSavingsGoal(
            userId,
            goalId
        )
    }
}
