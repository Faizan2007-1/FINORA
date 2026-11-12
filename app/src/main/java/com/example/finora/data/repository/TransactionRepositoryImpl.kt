
package com.example.finora.data.repository

import com.example.finora.data.model.Transaction
import com.example.finora.data.remote.FirebaseManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class TransactionRepositoryImpl(
    private val firestore: FirebaseFirestore = FirebaseManager.firestore
) : TransactionRepository {

    private fun transactionsCollection(userId: String) =
        firestore.collection("users")
            .document(userId)
            .collection("transactions")

    override fun getTransactions(
        userId: String
    ): Flow<List<Transaction>> = callbackFlow {

        if (userId.isBlank()) {
            close(IllegalArgumentException("User ID cannot be empty"))
            return@callbackFlow
        }

        val listener = transactionsCollection(userId)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val transactions = snapshot?.documents?.mapNotNull {
                    it.toObject(Transaction::class.java)
                } ?: emptyList()

                trySend(
                    transactions.sortedByDescending { it.date }
                )
            }

        awaitClose {
            listener.remove()
        }
    }

    override suspend fun addTransaction(
        transaction: Transaction
    ): Result<String> {
        return try {
            require(transaction.userId.isNotBlank()) {
                "User ID is required"
            }

            require(transaction.amount > 0.0) {
                "Amount must be greater than zero"
            }

            val document = transactionsCollection(transaction.userId)
                .document()

            val transactionToSave = transaction.copy(
                id = document.id
            )

            document.set(transactionToSave).await()

            Result.success(document.id)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateTransaction(
        userId: String,
        transaction: Transaction
    ): Result<Unit> {
        return try {
            require(userId.isNotBlank()) {
                "User ID is required"
            }

            require(transaction.userId == userId) {
                "User ID mismatch"
            }

            require(transaction.id.isNotBlank()) {
                "Transaction ID is required"
            }

            require(transaction.amount > 0.0) {
                "Amount must be greater than zero"
            }

            transactionsCollection(userId)
                .document(transaction.id)
                .set(transaction)
                .await()

            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteTransaction(
        userId: String,
        transactionId: String
    ): Result<Unit> {
        return try {
            require(userId.isNotBlank()) {
                "User ID is required"
            }

            require(transactionId.isNotBlank()) {
                "Transaction ID is required"
            }

            transactionsCollection(userId)
                .document(transactionId)
                .delete()
                .await()

            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
