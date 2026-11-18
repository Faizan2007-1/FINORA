
package com.example.finora.data.repository

import com.example.finora.data.model.UserProfile
import com.example.finora.data.remote.FirebaseManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AuthRepositoryImpl(
    private val auth: FirebaseAuth = FirebaseManager.auth,
    private val firestore: FirebaseFirestore = FirebaseManager.firestore
) : AuthRepository {

    private val usersCollection = firestore.collection("users")

    override val currentUser: Flow<UserProfile?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val firebaseUser = firebaseAuth.currentUser

            if (firebaseUser == null || !firebaseUser.isEmailVerified) {
                trySend(null)
            } else {
                usersCollection.document(firebaseUser.uid)
                    .get()
                    .addOnSuccessListener { document ->
                        val profile =
                            document.toObject(UserProfile::class.java)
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

        var createdUserUid: String? = null

        return try {
            val authResult = auth
                .createUserWithEmailAndPassword(
                    email.trim(),
                    password
                )
                .await()

            val firebaseUser = authResult.user
                ?: throw Exception("Firebase account creation failed.")

            createdUserUid = firebaseUser.uid

            val profile = UserProfile(
                uid = firebaseUser.uid,
                fullName = fullName.trim(),
                email = email.trim()
            )

            usersCollection
                .document(firebaseUser.uid)
                .set(profile)
                .await()

            firebaseUser.sendEmailVerification().await()

            auth.signOut()

            Result.success(profile)

        } catch (e: Exception) {

            if (createdUserUid != null) {
                try {
                    auth.currentUser?.delete()?.await()
                    auth.signOut()
                } catch (cleanupError: Exception) {
                    e.addSuppressed(cleanupError)
                }
            }

            Result.failure(e)
        }
    }

    override suspend fun login(
        email: String,
        password: String
    ): Result<UserProfile> {

        return try {
            val authResult = auth
                .signInWithEmailAndPassword(
                    email.trim(),
                    password
                )
                .await()

            val firebaseUser = authResult.user
                ?: throw Exception("Login failed.")

            if (!firebaseUser.isEmailVerified) {
                auth.signOut()

                throw IllegalArgumentException(
                    "Please verify your email before logging in. Check your inbox."
                )
            }

            val document = usersCollection
                .document(firebaseUser.uid)
                .get()
                .await()

            val profile = document.toObject(UserProfile::class.java)
                ?: throw Exception(
                    "Account profile not found. Please contact support."
                )

            Result.success(profile)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun resendVerificationEmail(
        email: String,
        password: String
    ): Result<Unit> {

        return try {
            val authResult = auth
                .signInWithEmailAndPassword(
                    email.trim(),
                    password
                )
                .await()

            val firebaseUser = authResult.user
                ?: throw Exception("Account not found.")

            if (firebaseUser.isEmailVerified) {
                auth.signOut()
                throw IllegalArgumentException(
                    "Your email is already verified. Please log in."
                )
            }

            firebaseUser.sendEmailVerification().await()

            auth.signOut()

            Result.success(Unit)

        } catch (e: Exception) {
            auth.signOut()
            Result.failure(e)
        }
    }

    override suspend fun logout() {
        auth.signOut()
    }
}
