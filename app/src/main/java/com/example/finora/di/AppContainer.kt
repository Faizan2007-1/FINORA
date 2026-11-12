
package com.example.finora.di

import com.example.finora.data.repository.AuthRepositoryImpl
import com.example.finora.data.repository.TransactionRepositoryImpl
import com.example.finora.data.repository.SavingsGoalRepositoryImpl
import com.example.finora.data.repository.BudgetRepositoryImpl
import com.example.finora.data.repository.FinancialInsightRepositoryImpl
import com.example.finora.domain.usecase.*

object AppContainer {

    // Repositories
    val authRepository = AuthRepositoryImpl()

    val transactionRepository =
        TransactionRepositoryImpl()

    val savingsGoalRepository =
        SavingsGoalRepositoryImpl()

    val budgetRepository =
        BudgetRepositoryImpl()

    val financialInsightRepository =
        FinancialInsightRepositoryImpl()

    // Authentication Use Case is handled through AuthRepository.

    // Transaction Use Cases
    val addTransactionUseCase =
        AddTransactionUseCase(transactionRepository)

    val getTransactionsUseCase =
        GetTransactionsUseCase(transactionRepository)

    val updateTransactionUseCase =
        UpdateTransactionUseCase(transactionRepository)

    val deleteTransactionUseCase =
        DeleteTransactionUseCase(transactionRepository)

    // Savings Goal Use Cases
    val addSavingsGoalUseCase =
        AddSavingsGoalUseCase(savingsGoalRepository)

    val getSavingsGoalsUseCase =
        GetSavingsGoalsUseCase(savingsGoalRepository)

    val updateSavingsGoalUseCase =
        UpdateSavingsGoalUseCase(savingsGoalRepository)

    val deleteSavingsGoalUseCase =
        DeleteSavingsGoalUseCase(savingsGoalRepository)

    // Budget Use Cases
    val addBudgetUseCase =
        AddBudgetUseCase(budgetRepository)

    val getBudgetsUseCase =
        GetBudgetsUseCase(budgetRepository)

    val updateBudgetUseCase =
        UpdateBudgetUseCase(budgetRepository)

    val deleteBudgetUseCase =
        DeleteBudgetUseCase(budgetRepository)

    // Financial Insight Use Cases
    val addFinancialInsightUseCase =
        AddFinancialInsightUseCase(financialInsightRepository)

    val getFinancialInsightsUseCase =
        GetFinancialInsightsUseCase(financialInsightRepository)

    val deleteFinancialInsightUseCase =
        DeleteFinancialInsightUseCase(financialInsightRepository)
}
