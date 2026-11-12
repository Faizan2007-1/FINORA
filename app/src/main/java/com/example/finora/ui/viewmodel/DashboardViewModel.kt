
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

data class DashboardUiState(
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val balance: Double = 0.0,
    val recentTransactions: List<Transaction> = emptyList()
)

class DashboardViewModel(
    private val getTransactionsUseCase: GetTransactionsUseCase
) : ViewModel() {

    private val _dashboardState =
        MutableStateFlow(DashboardUiState())

    val dashboardState: StateFlow<DashboardUiState> =
        _dashboardState.asStateFlow()

    fun loadDashboard(userId: String) {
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
                    .filter { it.type.equals("income", ignoreCase = true) }
                    .sumOf { it.amount }

                val expense = monthlyTransactions
                    .filter { it.type.equals("expense", ignoreCase = true) }
                    .sumOf { it.amount }

                _dashboardState.value = DashboardUiState(
                    totalIncome = income,
                    totalExpense = expense,
                    balance = income - expense,
                    recentTransactions = transactions.take(5)
                )
            }
        }
    }
}
