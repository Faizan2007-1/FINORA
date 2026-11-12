
package com.example.finora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finora.data.model.Transaction
import com.example.finora.domain.usecase.AddTransactionUseCase
import com.example.finora.domain.usecase.DeleteTransactionUseCase
import com.example.finora.domain.usecase.GetTransactionsUseCase
import com.example.finora.domain.usecase.UpdateTransactionUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TransactionViewModel(
    private val addTransactionUseCase: AddTransactionUseCase,
    private val getTransactionsUseCase: GetTransactionsUseCase,
    private val updateTransactionUseCase: UpdateTransactionUseCase,
    private val deleteTransactionUseCase: DeleteTransactionUseCase
) : ViewModel() {

    private val _transactions =
        MutableStateFlow<List<Transaction>>(emptyList())

    val transactions: StateFlow<List<Transaction>> =
        _transactions.asStateFlow()

    private val _operationState =
        MutableStateFlow<Result<Unit>?>(null)

    val operationState: StateFlow<Result<Unit>?> =
        _operationState.asStateFlow()

    fun loadTransactions(userId: String) {
        viewModelScope.launch {
            getTransactionsUseCase(userId).collect { list ->
                _transactions.value = list
            }
        }
    }

    fun addTransaction(transaction: Transaction) {
        viewModelScope.launch {
            val result = addTransactionUseCase(transaction)

            _operationState.value = result.fold(
                onSuccess = { Result.success(Unit) },
                onFailure = { Result.failure(it) }
            )
        }
    }

    fun updateTransaction(
        userId: String,
        transaction: Transaction
    ) {
        viewModelScope.launch {
            _operationState.value =
                updateTransactionUseCase(userId, transaction)
        }
    }

    fun deleteTransaction(
        userId: String,
        transactionId: String
    ) {
        viewModelScope.launch {
            _operationState.value =
                deleteTransactionUseCase(userId, transactionId)
        }
    }

    fun clearOperationState() {
        _operationState.value = null
    }
}
