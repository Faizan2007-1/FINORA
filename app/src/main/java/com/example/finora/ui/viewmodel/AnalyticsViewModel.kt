
package com.example.finora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finora.data.model.Transaction
import com.example.finora.domain.usecase.GetTransactionsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

data class AnalyticsUiState(
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val netSavings: Double = 0.0,
    val savingsRate: Double = 0.0,
    val categoryExpenses: Map<String, Double> = emptyMap(),
    val transactions: List<Transaction> = emptyList()
)

class AnalyticsViewModel(
    private val getTransactionsUseCase: GetTransactionsUseCase
) : ViewModel() {

    private val _analyticsState =
        MutableStateFlow(AnalyticsUiState())

    val analyticsState: StateFlow<AnalyticsUiState> =
        _analyticsState.asStateFlow()

    fun loadAnalytics(userId: String) {
        viewModelScope.launch {
            getTransactionsUseCase(userId).collect { transactions ->

                val calendar = Calendar.getInstance()
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)

                val monthStart = calendar.timeInMillis

                val monthlyTransactions = transactions.filter {
                    it.date >= monthStart
                }

                val income = monthlyTransactions
                    .filter {
                        it.type.equals("income", ignoreCase = true)
                    }
                    .sumOf { it.amount }

                val expenses = monthlyTransactions.filter {
                    it.type.equals("expense", ignoreCase = true)
                }

                val totalExpense = expenses.sumOf { it.amount }

                val categoryExpenses = expenses
                    .groupBy { it.category }
                    .mapValues { (_, items) ->
                        items.sumOf { it.amount }
                    }

                val netSavings = income - totalExpense

                val savingsRate = if (income > 0.0) {
                    (netSavings / income) * 100.0
                } else {
                    0.0
                }

                _analyticsState.value = AnalyticsUiState(
                    totalIncome = income,
                    totalExpense = totalExpense,
                    netSavings = netSavings,
                    savingsRate = savingsRate,
                    categoryExpenses = categoryExpenses,
                    transactions = monthlyTransactions
                )
            }
        }
    }
}
