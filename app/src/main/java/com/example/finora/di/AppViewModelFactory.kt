
package com.example.finora.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.finora.ui.viewmodel.AuthViewModel
import com.example.finora.ui.viewmodel.TransactionViewModel
import com.example.finora.ui.viewmodel.SavingsGoalViewModel
import com.example.finora.ui.viewmodel.BudgetViewModel
import com.example.finora.ui.viewmodel.DashboardViewModel
import com.example.finora.ui.viewmodel.AnalyticsViewModel
import com.example.finora.ui.viewmodel.FinancialInsightViewModel

class AppViewModelFactory : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        return when {

            modelClass.isAssignableFrom(AuthViewModel::class.java) -> {
                AuthViewModel(
                    AppContainer.authRepository
                ) as T
            }

            modelClass.isAssignableFrom(TransactionViewModel::class.java) -> {
                TransactionViewModel(
                    AppContainer.addTransactionUseCase,
                    AppContainer.getTransactionsUseCase,
                    AppContainer.updateTransactionUseCase,
                    AppContainer.deleteTransactionUseCase
                ) as T
            }

            modelClass.isAssignableFrom(SavingsGoalViewModel::class.java) -> {
                SavingsGoalViewModel(
                    AppContainer.addSavingsGoalUseCase,
                    AppContainer.getSavingsGoalsUseCase,
                    AppContainer.updateSavingsGoalUseCase,
                    AppContainer.deleteSavingsGoalUseCase
                ) as T
            }

            modelClass.isAssignableFrom(BudgetViewModel::class.java) -> {
                BudgetViewModel(
                    AppContainer.addBudgetUseCase,
                    AppContainer.getBudgetsUseCase,
                    AppContainer.updateBudgetUseCase,
                    AppContainer.deleteBudgetUseCase
                ) as T
            }

            modelClass.isAssignableFrom(DashboardViewModel::class.java) -> {
                DashboardViewModel(
                    AppContainer.getTransactionsUseCase
                ) as T
            }

            modelClass.isAssignableFrom(AnalyticsViewModel::class.java) -> {
                AnalyticsViewModel(
                    AppContainer.getTransactionsUseCase
                ) as T
            }

            modelClass.isAssignableFrom(FinancialInsightViewModel::class.java) -> {
                FinancialInsightViewModel(
                    AppContainer.addFinancialInsightUseCase,
                    AppContainer.getFinancialInsightsUseCase,
                    AppContainer.deleteFinancialInsightUseCase
                ) as T
            }

            else -> throw IllegalArgumentException(
                "Unknown ViewModel class: ${modelClass.name}"
            )
        }
    }
}
