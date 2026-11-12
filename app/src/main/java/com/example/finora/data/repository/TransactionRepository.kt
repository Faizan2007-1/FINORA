
package com.example.finora.data.repository

import com.example.finora.data.model.Transaction
import kotlinx.coroutines.flow.Flow

interface TransactionRepository {

    fun getTransactions(userId: String): Flow<List<Transaction>>

    suspend fun addTransaction(
        transaction: Transaction
    ): Result<String>

    suspend fun updateTransaction(
        userId: String,
        transaction: Transaction
    ): Result<Unit>

    suspend fun deleteTransaction(
        userId: String,
        transactionId: String
    ): Result<Unit>
}
