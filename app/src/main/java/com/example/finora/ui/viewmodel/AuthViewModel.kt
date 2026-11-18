
package com.example.finora.ui.viewmodel

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finora.data.model.UserProfile
import com.example.finora.data.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _authState =
        MutableStateFlow<Result<UserProfile>?>(null)

    val authState: StateFlow<Result<UserProfile>?> =
        _authState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)

    val isLoading: StateFlow<Boolean> =
        _isLoading.asStateFlow()

    private val _verificationEmailState =
        MutableStateFlow<Result<Unit>?>(null)

    val verificationEmailState: StateFlow<Result<Unit>?> =
        _verificationEmailState.asStateFlow()

    val currentUser = authRepository.currentUser

    // SIGNUP
    fun signUp(
        fullName: String,
        email: String,
        password: String
    ) {
        val validationError = validateSignup(
            fullName,
            email,
            password
        )

        if (validationError != null) {
            _authState.value = Result.failure(
                IllegalArgumentException(validationError)
            )
            return
        }

        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = authRepository.signUp(
                    fullName.trim(),
                    email.trim(),
                    password
                )

                _authState.value = handleResult(result)

            } catch (e: Exception) {
                _authState.value = Result.failure(
                    IllegalStateException(getFriendlyError(e))
                )
            } finally {
                _isLoading.value = false
            }
        }
    }

    // LOGIN
    fun login(
        email: String,
        password: String
    ) {
        val validationError = validateLogin(email, password)

        if (validationError != null) {
            _authState.value = Result.failure(
                IllegalArgumentException(validationError)
            )
            return
        }

        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = authRepository.login(
                    email.trim(),
                    password
                )

                _authState.value = handleResult(result)

            } catch (e: Exception) {
                _authState.value = Result.failure(
                    IllegalStateException(getFriendlyError(e))
                )
            } finally {
                _isLoading.value = false
            }
        }
    }

    // GOOGLE SIGN-IN
    fun signInWithGoogle(idToken: String) {
        if (idToken.isBlank()) {
            _authState.value = Result.failure(
                IllegalArgumentException(
                    "Google authentication failed. Please try again."
                )
            )
            return
        }

        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = authRepository.signInWithGoogle(idToken)
                _authState.value = handleResult(result)

            } catch (e: Exception) {
                _authState.value = Result.failure(
                    IllegalStateException(getFriendlyError(e))
                )
            } finally {
                _isLoading.value = false
            }
        }
    }

    // RESEND VERIFICATION EMAIL
    fun resendVerificationEmail(
        email: String,
        password: String
    ) {
        val validationError = validateLogin(email, password)

        if (validationError != null) {
            _verificationEmailState.value = Result.failure(
                IllegalArgumentException(validationError)
            )
            return
        }

        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = authRepository.resendVerificationEmail(
                    email.trim(),
                    password
                )

                _verificationEmailState.value = result.fold(
                    onSuccess = {
                        Result.success(Unit)
                    },
                    onFailure = { error ->
                        Result.failure(
                            IllegalStateException(getFriendlyError(error))
                        )
                    }
                )

            } catch (e: Exception) {
                _verificationEmailState.value = Result.failure(
                    IllegalStateException(getFriendlyError(e))
                )
            } finally {
                _isLoading.value = false
            }
        }
    }

    // SIGNUP VALIDATION
    private fun validateSignup(
        fullName: String,
        email: String,
        password: String
    ): String? {

        if (fullName.isBlank()) {
            return "Please enter your full name."
        }

        if (fullName.trim().length < 3) {
            return "Name must contain at least 3 characters."
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            return "Please enter a valid email address."
        }

        if (password.length < 8) {
            return "Password must be at least 8 characters."
        }

        if (!password.any { it.isUpperCase() }) {
            return "Password must contain at least one uppercase letter."
        }

        if (!password.any { it.isLowerCase() }) {
            return "Password must contain at least one lowercase letter."
        }

        if (!password.any { it.isDigit() }) {
            return "Password must contain at least one number."
        }

        if (!password.any {
                !it.isLetterOrDigit() && !it.isWhitespace()
            }) {
            return "Password must contain at least one special character."
        }

        return null
    }

    // LOGIN VALIDATION
    private fun validateLogin(
        email: String,
        password: String
    ): String? {

        if (email.isBlank()) {
            return "Please enter your email address."
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            return "Please enter a valid email address."
        }

        if (password.isBlank()) {
            return "Please enter your password."
        }

        return null
    }

    // FRIENDLY FIREBASE ERRORS
    private fun getFriendlyError(exception: Throwable): String {

        if (exception is IllegalArgumentException) {
            return exception.message ?: "Please check your information."
        }

        if (exception is FirebaseAuthException) {
            return when (exception.errorCode) {

                "ERROR_INVALID_CREDENTIAL",
                "ERROR_WRONG_PASSWORD",
                "ERROR_USER_NOT_FOUND",
                "ERROR_INVALID_LOGIN_CREDENTIALS" ->
                    "Invalid email or password. Please try again or create an account."

                "ERROR_EMAIL_ALREADY_IN_USE" ->
                    "This email is already registered. Please login."

                "ERROR_INVALID_EMAIL" ->
                    "Please enter a valid email address."

                "ERROR_WEAK_PASSWORD" ->
                    "Please choose a stronger password."

                "ERROR_NETWORK_REQUEST_FAILED" ->
                    "Network error. Please check your internet connection."

                "ERROR_TOO_MANY_REQUESTS" ->
                    "Too many attempts. Please try again later."

                else ->
                    "Something went wrong. Please try again."
            }
        }

        return "Something went wrong. Please try again."
    }

    // HANDLE REPOSITORY RESULT
    private fun handleResult(
        result: Result<UserProfile>
    ): Result<UserProfile> {

        return result.fold(
            onSuccess = { user ->
                Result.success(user)
            },
            onFailure = { error ->
                Result.failure(
                    IllegalStateException(getFriendlyError(error))
                )
            }
        )
    }

    // LOGOUT
    fun logout() {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                authRepository.logout()
                _authState.value = null

            } catch (e: Exception) {
                _authState.value = Result.failure(
                    IllegalStateException(getFriendlyError(e))
                )
            } finally {
                _isLoading.value = false
            }
        }
    }

    // CLEAR AUTH STATE
    fun clearAuthState() {
        _authState.value = null
    }

    // CLEAR VERIFICATION EMAIL STATE
    fun clearVerificationEmailState() {
        _verificationEmailState.value = null
    }
}
