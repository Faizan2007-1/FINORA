
package com.example.finora.data.repository

import com.example.finora.data.model.SavingsGoal
import com.example.finora.data.remote.FirebaseManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class SavingsGoalRepositoryImpl(
    private val firestore: FirebaseFirestore = FirebaseManager.firestore
) : SavingsGoalRepository {

    private fun goalsCollection(userId: String) =
        firestore.collection("users")
            .document(userId)
            .collection("savingsGoals")

    override fun getSavingsGoals(
        userId: String
    ): Flow<List<SavingsGoal>> = callbackFlow {

        if (userId.isBlank()) {
            close(IllegalArgumentException("User ID cannot be empty"))
            return@callbackFlow
        }

        val listener = goalsCollection(userId)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val goals = snapshot?.documents?.mapNotNull {
                    it.toObject(SavingsGoal::class.java)
                } ?: emptyList()

                trySend(goals.sortedByDescending { it.createdAt })
            }

        awaitClose {
            listener.remove()
        }
    }

    override suspend fun addSavingsGoal(
        goal: SavingsGoal
    ): Result<String> {
        return try {
            require(goal.userId.isNotBlank()) {
                "User ID is required"
            }

            require(goal.title.isNotBlank()) {
                "Goal title is required"
            }

            require(goal.targetAmount > 0.0) {
                "Target amount must be greater than zero"
            }

            require(goal.savedAmount >= 0.0) {
                "Saved amount cannot be negative"
            }

            require(goal.savedAmount <= goal.targetAmount) {
                "Saved amount cannot exceed target amount"
            }

            val document = goalsCollection(goal.userId).document()

            val goalToSave = goal.copy(
                id = document.id,
                isCompleted = goal.savedAmount >= goal.targetAmount
            )

            document.set(goalToSave).await()

            Result.success(document.id)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateSavingsGoal(
        userId: String,
        goal: SavingsGoal
    ): Result<Unit> {
        return try {
            require(userId.isNotBlank()) {
                "User ID is required"
            }

            require(goal.userId == userId) {
                "User ID mismatch"
            }

            require(goal.id.isNotBlank()) {
                "Goal ID is required"
            }

            require(goal.title.isNotBlank()) {
                "Goal title is required"
            }

            require(goal.targetAmount > 0.0) {
                "Target amount must be greater than zero"
            }

            require(goal.savedAmount >= 0.0) {
                "Saved amount cannot be negative"
            }

            require(goal.savedAmount <= goal.targetAmount) {
                "Saved amount cannot exceed target amount"
            }

            val updatedGoal = goal.copy(
                isCompleted = goal.savedAmount >= goal.targetAmount
            )

            goalsCollection(userId)
                .document(goal.id)
                .set(updatedGoal)
                .await()

            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteSavingsGoal(
        userId: String,
        goalId: String
    ): Result<Unit> {
        return try {
            require(userId.isNotBlank()) {
                "User ID is required"
            }

            require(goalId.isNotBlank()) {
                "Goal ID is required"
            }

            goalsCollection(userId)
                .document(goalId)
                .delete()
                .await()

            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
