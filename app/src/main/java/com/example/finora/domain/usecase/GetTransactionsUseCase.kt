
package com.example.finora.domain.usecase

import com.example.finora.data.model.Transaction
import com.example.finora.data.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow

class GetTransactionsUseCase(
    private val transactionRepository: TransactionRepository
) {

    operator fun invoke(userId: String): Flow<List<Transaction>> {
        return transactionRepository.getTransactions(userId)
    }
}
