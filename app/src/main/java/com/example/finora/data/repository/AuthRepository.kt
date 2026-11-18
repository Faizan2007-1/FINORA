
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

    suspend fun resendVerificationEmail(
        email: String,
        password: String
    ): Result<Unit>

    suspend fun logout()
}
