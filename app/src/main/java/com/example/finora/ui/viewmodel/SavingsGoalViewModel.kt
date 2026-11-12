
package com.example.finora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finora.data.model.SavingsGoal
import com.example.finora.domain.usecase.AddSavingsGoalUseCase
import com.example.finora.domain.usecase.DeleteSavingsGoalUseCase
import com.example.finora.domain.usecase.GetSavingsGoalsUseCase
import com.example.finora.domain.usecase.UpdateSavingsGoalUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SavingsGoalViewModel(
    private val addSavingsGoalUseCase: AddSavingsGoalUseCase,
    private val getSavingsGoalsUseCase: GetSavingsGoalsUseCase,
    private val updateSavingsGoalUseCase: UpdateSavingsGoalUseCase,
    private val deleteSavingsGoalUseCase: DeleteSavingsGoalUseCase
) : ViewModel() {

    private val _savingsGoals =
        MutableStateFlow<List<SavingsGoal>>(emptyList())

    val savingsGoals: StateFlow<List<SavingsGoal>> =
        _savingsGoals.asStateFlow()

    private val _operationState =
        MutableStateFlow<Result<Unit>?>(null)

    val operationState: StateFlow<Result<Unit>?> =
        _operationState.asStateFlow()

    fun loadSavingsGoals(userId: String) {
        viewModelScope.launch {
            getSavingsGoalsUseCase(userId).collect { goals ->
                _savingsGoals.value = goals
            }
        }
    }

    fun addSavingsGoal(goal: SavingsGoal) {
        viewModelScope.launch {
            val result = addSavingsGoalUseCase(goal)

            _operationState.value = result.fold(
                onSuccess = { Result.success(Unit) },
                onFailure = { Result.failure(it) }
            )
        }
    }

    fun updateSavingsGoal(
        userId: String,
        goal: SavingsGoal
    ) {
        viewModelScope.launch {
            _operationState.value =
                updateSavingsGoalUseCase(userId, goal)
        }
    }

    fun deleteSavingsGoal(
        userId: String,
        goalId: String
    ) {
        viewModelScope.launch {
            _operationState.value =
                deleteSavingsGoalUseCase(userId, goalId)
        }
    }

    fun clearOperationState() {
        _operationState.value = null
    }
}
