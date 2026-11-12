
package com.example.finora.data.repository

import com.example.finora.data.model.FinancialInsight
import com.example.finora.data.remote.FirebaseManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FinancialInsightRepositoryImpl(
    private val firestore: FirebaseFirestore = FirebaseManager.firestore
) : FinancialInsightRepository {

    private fun insightsCollection(userId: String) =
        firestore.collection("users")
            .document(userId)
            .collection("financialInsights")

    override fun getInsights(
        userId: String
    ): Flow<List<FinancialInsight>> = callbackFlow {

        if (userId.isBlank()) {
            close(IllegalArgumentException("User ID cannot be empty"))
            return@callbackFlow
        }

        val listener = insightsCollection(userId)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val insights = snapshot?.documents?.mapNotNull {
                    it.toObject(FinancialInsight::class.java)
                } ?: emptyList()

                trySend(insights.sortedByDescending { it.createdAt })
            }

        awaitClose {
            listener.remove()
        }
    }

    override suspend fun addInsight(
        insight: FinancialInsight
    ): Result<String> {
        return try {
            require(insight.userId.isNotBlank()) {
                "User ID is required"
            }

            require(insight.type.isNotBlank()) {
                "Insight type is required"
            }

            require(insight.title.isNotBlank()) {
                "Insight title is required"
            }

            require(insight.confidence in 0.0..1.0) {
                "Confidence must be between 0 and 1"
            }

            val document = insightsCollection(insight.userId).document()

            val insightToSave = insight.copy(
                id = document.id
            )

            document.set(insightToSave).await()

            Result.success(document.id)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteInsight(
        userId: String,
        insightId: String
    ): Result<Unit> {
        return try {
            require(userId.isNotBlank()) {
                "User ID is required"
            }

            require(insightId.isNotBlank()) {
                "Insight ID is required"
            }

            insightsCollection(userId)
                .document(insightId)
                .delete()
                .await()

            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteAllInsights(
        userId: String
    ): Result<Unit> {
        return try {
            require(userId.isNotBlank()) {
                "User ID is required"
            }

            val collection = insightsCollection(userId)

            while (true) {
                val snapshot = collection
                    .limit(400)
                    .get()
                    .await()

                if (snapshot.isEmpty) break

                val batch = firestore.batch()

                snapshot.documents.forEach { document ->
                    batch.delete(document.reference)
                }

                batch.commit().await()
            }

            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
