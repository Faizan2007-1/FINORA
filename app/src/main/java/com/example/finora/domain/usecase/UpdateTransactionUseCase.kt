
package com.example.finora.domain.usecase

import com.example.finora.data.model.Transaction
import com.example.finora.data.repository.TransactionRepository

class UpdateTransactionUseCase(
    private val transactionRepository: TransactionRepository
) {

    suspend operator fun invoke(
        userId: String,
        transaction: Transaction
    ): Result<Unit> {

        return transactionRepository.updateTransaction(
            userId,
            transaction
        )
    }
}
