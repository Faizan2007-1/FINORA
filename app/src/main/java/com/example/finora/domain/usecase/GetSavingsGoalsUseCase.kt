
package com.example.finora.domain.usecase

import com.example.finora.data.model.SavingsGoal
import com.example.finora.data.repository.SavingsGoalRepository
import kotlinx.coroutines.flow.Flow

class GetSavingsGoalsUseCase(
    private val savingsGoalRepository: SavingsGoalRepository
) {

    operator fun invoke(userId: String): Flow<List<SavingsGoal>> {
        return savingsGoalRepository.getSavingsGoals(userId)
    }
}
