
package com.example.finora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finora.data.model.FinancialInsight
import com.example.finora.domain.usecase.AddFinancialInsightUseCase
import com.example.finora.domain.usecase.DeleteFinancialInsightUseCase
import com.example.finora.domain.usecase.GetFinancialInsightsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FinancialInsightViewModel(
    private val addFinancialInsightUseCase: AddFinancialInsightUseCase,
    private val getFinancialInsightsUseCase: GetFinancialInsightsUseCase,
    private val deleteFinancialInsightUseCase: DeleteFinancialInsightUseCase
) : ViewModel() {

    private val _insights =
        MutableStateFlow<List<FinancialInsight>>(emptyList())

    val insights: StateFlow<List<FinancialInsight>> =
        _insights.asStateFlow()

    private val _operationState =
        MutableStateFlow<Result<Unit>?>(null)

    val operationState: StateFlow<Result<Unit>?> =
        _operationState.asStateFlow()

    fun loadInsights(userId: String) {
        viewModelScope.launch {
            getFinancialInsightsUseCase(userId).collect { list ->
                _insights.value = list
            }
        }
    }

    fun addInsight(insight: FinancialInsight) {
        viewModelScope.launch {
            val result = addFinancialInsightUseCase(insight)

            _operationState.value = result.fold(
                onSuccess = { Result.success(Unit) },
                onFailure = { Result.failure(it) }
            )
        }
    }

    fun deleteInsight(
        userId: String,
        insightId: String
    ) {
        viewModelScope.launch {
            _operationState.value =
                deleteFinancialInsightUseCase(userId, insightId)
        }
    }

    fun clearOperationState() {
        _operationState.value = null
    }
}
