
package com.example.finora.data.repository

import com.example.finora.data.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface AuthRepository {

    val currentUser: Flow<UserProfile?>

    suspend fun signUp(
        fullName: String,
        email: String,
        password: String
    ): Result<UserProfile>

    suspend fun login(
        email: String,
        password: String
    ): Result<UserProfile>

    suspend fun signInWithGoogle(
        idToken: String
    ): Result<UserProfile>

    suspend fun resendVerificationEmail(
        email: String,
        password: String
    ): Result<Unit>

    suspend fun uploadProfilePhoto(
        imageBytes: ByteArray,
        contentType: String
    ): Result<String>

    suspend fun updateProfilePhoto(
        photoUrl: String
    ): Result<Unit>

    suspend fun deleteAccount(
        password: String? = null,
        googleIdToken: String? = null
    ): Result<Unit>

    suspend fun logout()
}
