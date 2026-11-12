
package com.example.finora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finora.data.model.Budget
import com.example.finora.domain.usecase.AddBudgetUseCase
import com.example.finora.domain.usecase.DeleteBudgetUseCase
import com.example.finora.domain.usecase.GetBudgetsUseCase
import com.example.finora.domain.usecase.UpdateBudgetUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BudgetViewModel(
    private val addBudgetUseCase: AddBudgetUseCase,
    private val getBudgetsUseCase: GetBudgetsUseCase,
    private val updateBudgetUseCase: UpdateBudgetUseCase,
    private val deleteBudgetUseCase: DeleteBudgetUseCase
) : ViewModel() {

    private val _budgets =
        MutableStateFlow<List<Budget>>(emptyList())

    val budgets: StateFlow<List<Budget>> =
        _budgets.asStateFlow()

    private val _operationState =
        MutableStateFlow<Result<Unit>?>(null)

    val operationState: StateFlow<Result<Unit>?> =
        _operationState.asStateFlow()

    fun loadBudgets(
        userId: String,
        month: Int,
        year: Int
    ) {
        viewModelScope.launch {
            getBudgetsUseCase(userId, month, year).collect { list ->
                _budgets.value = list
            }
        }
    }

    fun addBudget(budget: Budget) {
        viewModelScope.launch {
            val result = addBudgetUseCase(budget)

            _operationState.value = result.fold(
                onSuccess = { Result.success(Unit) },
                onFailure = { Result.failure(it) }
            )
        }
    }

    fun updateBudget(
        userId: String,
        budget: Budget
    ) {
        viewModelScope.launch {
            _operationState.value =
                updateBudgetUseCase(userId, budget)
        }
    }

    fun deleteBudget(
        userId: String,
        budgetId: String
    ) {
        viewModelScope.launch {
            _operationState.value =
                deleteBudgetUseCase(userId, budgetId)
        }
    }

    fun clearOperationState() {
        _operationState.value = null
    }
}
