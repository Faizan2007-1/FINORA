
package com.example.finora.data.repository

import com.example.finora.data.model.Budget
import com.example.finora.data.remote.FirebaseManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class BudgetRepositoryImpl(
    private val firestore: FirebaseFirestore = FirebaseManager.firestore
) : BudgetRepository {

    private fun budgetsCollection(userId: String) =
        firestore.collection("users")
            .document(userId)
            .collection("budgets")

    override fun getBudgets(
        userId: String,
        month: Int,
        year: Int
    ): Flow<List<Budget>> = callbackFlow {

        if (userId.isBlank()) {
            close(IllegalArgumentException("User ID cannot be empty"))
            return@callbackFlow
        }

        val listener = budgetsCollection(userId)
            .whereEqualTo("month", month)
            .whereEqualTo("year", year)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val budgets = snapshot?.documents?.mapNotNull {
                    it.toObject(Budget::class.java)
                } ?: emptyList()

                trySend(budgets)
            }

        awaitClose {
            listener.remove()
        }
    }

    override suspend fun addBudget(
        budget: Budget
    ): Result<String> {
        return try {
            require(budget.userId.isNotBlank()) {
                "User ID is required"
            }

            require(budget.category.isNotBlank()) {
                "Category is required"
            }

            require(budget.monthlyLimit > 0.0) {
                "Monthly limit must be greater than zero"
            }

            require(budget.month in 1..12) {
                "Month must be between 1 and 12"
            }

            require(budget.year > 0) {
                "Valid year is required"
            }

            val document = budgetsCollection(budget.userId).document()

            val budgetToSave = budget.copy(
                id = document.id
            )

            document.set(budgetToSave).await()

            Result.success(document.id)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateBudget(
        userId: String,
        budget: Budget
    ): Result<Unit> {
        return try {
            require(userId.isNotBlank()) {
                "User ID is required"
            }

            require(budget.userId == userId) {
                "User ID mismatch"
            }

            require(budget.id.isNotBlank()) {
                "Budget ID is required"
            }

            require(budget.category.isNotBlank()) {
                "Category is required"
            }

            require(budget.monthlyLimit > 0.0) {
                "Monthly limit must be greater than zero"
            }

            require(budget.month in 1..12) {
                "Month must be between 1 and 12"
            }

            require(budget.year > 0) {
                "Valid year is required"
            }

            budgetsCollection(userId)
                .document(budget.id)
                .set(budget)
                .await()

            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteBudget(
        userId: String,
        budgetId: String
    ): Result<Unit> {
        return try {
            require(userId.isNotBlank()) {
                "User ID is required"
            }

            require(budgetId.isNotBlank()) {
                "Budget ID is required"
            }

            budgetsCollection(userId)
                .document(budgetId)
                .delete()
                .await()

            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
