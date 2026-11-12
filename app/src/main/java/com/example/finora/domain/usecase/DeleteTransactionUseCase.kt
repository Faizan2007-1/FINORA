
package com.example.finora.domain.usecase

import com.example.finora.data.repository.TransactionRepository

class DeleteTransactionUseCase(
    private val transactionRepository: TransactionRepository
) {

    suspend operator fun invoke(
        userId: String,
        transactionId: String
    ): Result<Unit> {

        return transactionRepository.deleteTransaction(
            userId,
            transactionId
        )
    }
}
