
package com.example.finora.data.repository

import com.example.finora.data.model.UserProfile
import com.example.finora.data.remote.FirebaseManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class AuthRepositoryImpl(
    private val auth: FirebaseAuth = FirebaseManager.auth,
    private val firestore: FirebaseFirestore = FirebaseManager.firestore
) : AuthRepository {

    private val usersCollection = firestore.collection("users")

    override val currentUser: Flow<UserProfile?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser

            if (user == null) {
                trySend(null)
            } else {
                usersCollection.document(user.uid)
                    .get()
                    .addOnSuccessListener { document ->
                        val profile = document.toObject(UserProfile::class.java)
                        trySend(profile)
                    }
                    .addOnFailureListener {
                        trySend(null)
                    }
            }
        }

        auth.addAuthStateListener(listener)

        awaitClose {
            auth.removeAuthStateListener(listener)
        }
    }

    override suspend fun signUp(
        fullName: String,
        email: String,
        password: String
    ): Result<UserProfile> {
        return try {
            val authResult = auth
                .createUserWithEmailAndPassword(email, password)
                .awaitResult()

            val firebaseUser = authResult.user
                ?: throw Exception("User creation failed")

            val profile = UserProfile(
                uid = firebaseUser.uid,
                fullName = fullName,
                email = email
            )

            usersCollection.document(firebaseUser.uid)
                .set(profile)
                .awaitResult()

            Result.success(profile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun login(
        email: String,
        password: String
    ): Result<UserProfile> {
        return try {
            val authResult = auth
                .signInWithEmailAndPassword(email, password)
                .awaitResult()

            val firebaseUser = authResult.user
                ?: throw Exception("Login failed")

            val document = usersCollection
                .document(firebaseUser.uid)
                .get()
                .awaitResult()

            val profile = document.toObject(UserProfile::class.java)
                ?: throw Exception("User profile not found")

            Result.success(profile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun logout() {
        auth.signOut()
    }

    private suspend fun <T> Task<T>.awaitResult(): T =
        suspendCancellableCoroutine { continuation ->
            addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    if (continuation.isActive) {
                        continuation.resume(task.result)
                    }
                } else {
                    if (continuation.isActive) {
                        continuation.resumeWithException(
                            task.exception ?: Exception("Firebase operation failed")
                        )
                    }
                }
            }
        }
}
