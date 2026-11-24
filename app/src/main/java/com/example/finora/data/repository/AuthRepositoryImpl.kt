
package com.example.finora.data.repository

import android.util.Base64
import com.example.finora.data.model.UserProfile
import com.example.finora.data.remote.FirebaseManager
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class AuthRepositoryImpl(
    private val auth: FirebaseAuth = FirebaseManager.auth,
    private val firestore: FirebaseFirestore = FirebaseManager.firestore
) : AuthRepository {

    companion object {
        private const val SUPABASE_FUNCTION_URL =
            "https://xbvrdzosojitphwlmazb.supabase.co/functions/v1/avatar-upload"

        private const val SUPABASE_PUBLISHABLE_KEY =
            "sb_publishable_x9NZEQCWTh9WDt2EK1lrpw_gRZ9B7m3"
    }

    private val usersCollection = firestore.collection("users")
    private val httpClient = OkHttpClient()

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

                        if (profile != null) {

                            val googlePhoto =
                                firebaseUser.photoUrl?.toString().orEmpty()

                            val finalProfile =
                                if (
                                    profile.photoUrl.isBlank() &&
                                    googlePhoto.isNotBlank()
                                ) {
                                    profile.copy(photoUrl = googlePhoto)
                                } else {
                                    profile
                                }

                            if (finalProfile != profile) {
                                usersCollection.document(firebaseUser.uid)
                                    .update("photoUrl", finalProfile.photoUrl)
                            }

                            trySend(finalProfile)

                        } else {

                            trySend(null)
                        }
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
                email = email.trim(),
                photoUrl = ""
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

    override suspend fun signInWithGoogle(
        idToken: String
    ): Result<UserProfile> {

        return try {

            val credential = GoogleAuthProvider.getCredential(
                idToken,
                null
            )

            val authResult = auth
                .signInWithCredential(credential)
                .await()

            val firebaseUser = authResult.user
                ?: throw Exception("Google sign-in failed.")

            val userDocument = usersCollection
                .document(firebaseUser.uid)
                .get()
                .await()

            val profile: UserProfile

            if (userDocument.exists()) {

                val existingProfile =
                    userDocument.toObject(UserProfile::class.java)
                        ?: throw Exception("User profile could not be loaded.")

                val googlePhoto =
                    firebaseUser.photoUrl?.toString().orEmpty()

                profile = if (
                    existingProfile.photoUrl.isBlank() &&
                    googlePhoto.isNotBlank()
                ) {
                    existingProfile.copy(photoUrl = googlePhoto)
                } else {
                    existingProfile
                }

                if (profile != existingProfile) {
                    usersCollection.document(firebaseUser.uid)
                        .set(profile)
                        .await()
                }

            } else {

                profile = UserProfile(
                    uid = firebaseUser.uid,
                    fullName = firebaseUser.displayName ?: "FINORA User",
                    email = firebaseUser.email ?: "",
                    photoUrl = firebaseUser.photoUrl?.toString() ?: ""
                )

                usersCollection
                    .document(firebaseUser.uid)
                    .set(profile)
                    .await()
            }

            Result.success(profile)

        } catch (e: Exception) {
            auth.signOut()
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

    override suspend fun uploadProfilePhoto(
        imageBytes: ByteArray,
        contentType: String
    ): Result<String> {

        return try {

            val firebaseUser = auth.currentUser
                ?: throw Exception("Please login first.")

            if (imageBytes.isEmpty() || imageBytes.size > 1024 * 1024) {
                throw Exception("Image must be smaller than 1 MB.")
            }

            val allowedTypes = listOf(
                "image/jpeg",
                "image/png",
                "image/webp"
            )

            if (contentType !in allowedTypes) {
                throw Exception("Only JPG, PNG and WebP images are allowed.")
            }

            val idToken = firebaseUser.getIdToken(true).await().token
                ?: throw Exception("Could not verify your account.")

            val imageBase64 = Base64.encodeToString(
                imageBytes,
                Base64.NO_WRAP
            )

            val jsonBody = JSONObject()
                .put("imageBase64", imageBase64)
                .put("contentType", contentType)
                .toString()

            val requestBody = jsonBody.toRequestBody(
                "application/json; charset=utf-8".toMediaType()
            )

            val request = Request.Builder()
                .url(SUPABASE_FUNCTION_URL)
                .addHeader("Authorization", "Bearer $idToken")
                .addHeader("apikey", SUPABASE_PUBLISHABLE_KEY)
                .post(requestBody)
                .build()

            withContext(Dispatchers.IO) {

                httpClient.newCall(request).execute().use { response ->

                    val responseText = response.body?.string().orEmpty()

                    if (!response.isSuccessful) {

                        val errorMessage = try {
                            JSONObject(responseText).optString(
                                "error",
                                "Photo upload failed."
                            )
                        } catch (e: Exception) {
                            "Photo upload failed. Please try again."
                        }

                        throw Exception(errorMessage)
                    }

                    val responseJson = JSONObject(responseText)
                    val photoUrl = responseJson.optString("photoUrl")

                    if (photoUrl.isBlank()) {
                        throw Exception("Photo URL was not received.")
                    }

                    Result.success(photoUrl)
                }
            }

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateProfilePhoto(
        photoUrl: String
    ): Result<Unit> {

        return try {

            val firebaseUser = auth.currentUser
                ?: throw Exception("Please login first.")

            usersCollection
                .document(firebaseUser.uid)
                .update("photoUrl", photoUrl)
                .await()

            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteAccount(
        password: String?,
        googleIdToken: String?
    ): Result<Unit> {

        return try {

            val firebaseUser = auth.currentUser
                ?: throw Exception("Please login again.")

            val uid = firebaseUser.uid

            // STEP 1: RE-AUTHENTICATE USER

            val providers = firebaseUser.providerData.map {
                it.providerId
            }

            val credential = when {

                !password.isNullOrBlank() &&
                        EmailAuthProvider.PROVIDER_ID in providers -> {

                    EmailAuthProvider.getCredential(
                        firebaseUser.email
                            ?: throw Exception("Account email not found."),
                        password
                    )
                }

                !googleIdToken.isNullOrBlank() &&
                        GoogleAuthProvider.PROVIDER_ID in providers -> {

                    GoogleAuthProvider.getCredential(
                        googleIdToken,
                        null
                    )
                }

                EmailAuthProvider.PROVIDER_ID in providers -> {
                    throw Exception(
                        "Please enter your account password to continue."
                    )
                }

                GoogleAuthProvider.PROVIDER_ID in providers -> {
                    throw Exception(
                        "Please sign in again with Google to continue."
                    )
                }

                else -> {
                    throw Exception(
                        "This account's sign-in method is not supported for deletion."
                    )
                }
            }

            firebaseUser.reauthenticate(credential).await()

            // STEP 2: DELETE SUPABASE AVATAR FILES

            val idToken = firebaseUser.getIdToken(true).await().token
                ?: throw Exception("Could not verify your account.")

            val deleteRequestBody = JSONObject()
                .put("action", "delete")
                .toString()
                .toRequestBody(
                    "application/json; charset=utf-8".toMediaType()
                )

            val request = Request.Builder()
                .url(SUPABASE_FUNCTION_URL)
                .addHeader("Authorization", "Bearer $idToken")
                .addHeader("apikey", SUPABASE_PUBLISHABLE_KEY)
                .post(deleteRequestBody)
                .build()

            withContext(Dispatchers.IO) {

                httpClient.newCall(request).execute().use { response ->

                    val responseText = response.body?.string().orEmpty()

                    if (!response.isSuccessful) {

                        val errorMessage = try {
                            JSONObject(responseText).optString(
                                "error",
                                "Could not delete profile photos."
                            )
                        } catch (e: Exception) {
                            "Could not delete profile photos. Please try again."
                        }

                        throw Exception(errorMessage)
                    }

                    val responseJson = JSONObject(responseText)

                    if (!responseJson.optBoolean("success", false)) {
                        throw Exception(
                            "Supabase did not confirm photo deletion."
                        )
                    }
                }
            }

            // STEP 3: DELETE FIRESTORE SUBCOLLECTIONS

            val subcollections = listOf(
                "transactions",
                "budgets",
                "savingsGoals",
                "insights"
            )

            for (collectionName in subcollections) {

                val userCollection = usersCollection
                    .document(uid)
                    .collection(collectionName)

                while (true) {

                    val documents = userCollection
                        .limit(400)
                        .get()
                        .await()

                    if (documents.isEmpty) {
                        break
                    }

                    val batch = firestore.batch()

                    for (document in documents.documents) {
                        batch.delete(document.reference)
                    }

                    batch.commit().await()
                }
            }

            // DELETE MAIN USER DOCUMENT

            usersCollection
                .document(uid)
                .delete()
                .await()

            // STEP 4: DELETE FIREBASE AUTH ACCOUNT LAST

            firebaseUser.delete().await()

            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun logout() {
        auth.signOut()
    }
}
