
package com.example.finora.ui.auth

import android.os.Bundle
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.finora.R
import com.example.finora.data.repository.AuthRepositoryImpl
import com.example.finora.databinding.FragmentSignupBinding
import com.example.finora.ui.viewmodel.AuthViewModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class SignupFragment : Fragment() {

    private var _binding: FragmentSignupBinding? = null
    private val binding get() = _binding!!

    private lateinit var authViewModel: AuthViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSignupBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        authViewModel = ViewModelProvider(
            this,
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                        @Suppress("UNCHECKED_CAST")
                        return AuthViewModel(AuthRepositoryImpl()) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel")
                }
            }
        )[AuthViewModel::class.java]

        setupClickListeners()
        observeAuthState()
    }

    private fun setupClickListeners() {

        binding.btnCreateAccount.setOnClickListener {
            registerUser()
        }

        binding.tvGoToLogin.setOnClickListener {
            findNavController().navigate(
                R.id.action_signupFragment_to_loginFragment
            )
        }
    }

    private fun registerUser() {

        val fullName = binding.etFullName.text?.toString()?.trim().orEmpty()
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()
        val confirmPassword =
            binding.etConfirmPassword.text?.toString().orEmpty()

        binding.tilFullName.error = null
        binding.tilEmail.error = null
        binding.tilPassword.error = null
        binding.tilConfirmPassword.error = null

        if (fullName.isBlank()) {
            binding.tilFullName.error = "Please enter your full name."
            binding.etFullName.requestFocus()
            return
        }

        if (fullName.length < 3) {
            binding.tilFullName.error = "Name must contain at least 3 characters."
            binding.etFullName.requestFocus()
            return
        }

        if (email.isBlank()) {
            binding.tilEmail.error = "Please enter your email."
            binding.etEmail.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "Please enter a valid email address."
            binding.etEmail.requestFocus()
            return
        }

        if (password.isBlank()) {
            binding.tilPassword.error = "Please enter your password."
            binding.etPassword.requestFocus()
            return
        }

        if (password.length < 8) {
            binding.tilPassword.error = "Minimum 8 characters required."
            binding.etPassword.requestFocus()
            return
        }

        if (!password.any { it.isUpperCase() }) {
            binding.tilPassword.error = "Add at least one uppercase letter (A-Z)."
            binding.etPassword.requestFocus()
            return
        }

        if (!password.any { it.isLowerCase() }) {
            binding.tilPassword.error = "Add at least one lowercase letter (a-z)."
            binding.etPassword.requestFocus()
            return
        }

        if (!password.any { it.isDigit() }) {
            binding.tilPassword.error = "Add at least one number (0-9)."
            binding.etPassword.requestFocus()
            return
        }

        if (!password.any {
                !it.isLetterOrDigit() && !it.isWhitespace()
            }) {
            binding.tilPassword.error = "Add at least one special character (@, #, !)."
            binding.etPassword.requestFocus()
            return
        }

        if (confirmPassword.isBlank()) {
            binding.tilConfirmPassword.error = "Please confirm your password."
            binding.etConfirmPassword.requestFocus()
            return
        }

        if (password != confirmPassword) {
            binding.tilConfirmPassword.error = "Passwords do not match."
            binding.etConfirmPassword.requestFocus()
            return
        }

        authViewModel.signUp(
            fullName = fullName,
            email = email,
            password = password
        )
    }

    private fun observeAuthState() {

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {

                launch {
                    authViewModel.isLoading.collect { loading ->

                        binding.progressBar.visibility =
                            if (loading) View.VISIBLE else View.GONE

                        binding.btnCreateAccount.isEnabled = !loading

                        binding.btnCreateAccount.text =
                            if (loading) "Creating Account..." else "Create Account"
                    }
                }

                launch {
                    authViewModel.authState.collect { result ->

                        if (result == null) return@collect

                        if (result.isSuccess) {

                            authViewModel.clearAuthState()

                            val bundle = Bundle().apply {
                                putString(
                                    "verificationMessage",
                                    "Account created! Please check your email and verify your account before logging in."
                                )
                            }

                            findNavController().navigate(
                                R.id.action_signupFragment_to_loginFragment,
                                bundle
                            )

                        } else {

                            val message = result.exceptionOrNull()?.message
                                ?: "Account creation failed. Please try again."

                            Snackbar.make(
                                binding.root,
                                message,
                                Snackbar.LENGTH_LONG
                            ).show()

                            authViewModel.clearAuthState()
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
