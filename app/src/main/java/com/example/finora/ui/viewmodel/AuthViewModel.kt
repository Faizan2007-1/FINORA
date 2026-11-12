
package com.example.finora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finora.data.model.UserProfile
import com.example.finora.data.repository.AuthRepository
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

    val currentUser = authRepository.currentUser

    fun signUp(
        fullName: String,
        email: String,
        password: String
    ) {
        viewModelScope.launch {
            _authState.value = authRepository.signUp(
                fullName,
                email,
                password
            )
        }
    }

    fun login(
        email: String,
        password: String
    ) {
        viewModelScope.launch {
            _authState.value = authRepository.login(
                email,
                password
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _authState.value = null
        }
    }

    fun clearAuthState() {
        _authState.value = null
    }
}
