
package com.example.finora.domain.usecase

import com.example.finora.data.model.Transaction
import com.example.finora.data.repository.TransactionRepository

class AddTransactionUseCase(
    private val transactionRepository: TransactionRepository
) {

    suspend operator fun invoke(
        transaction: Transaction
    ): Result<String> {

        return transactionRepository.addTransaction(transaction)
    }
}
