
package com.example.finora.ui.auth

import android.os.Bundle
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
import com.example.finora.databinding.FragmentLoginBinding
import com.example.finora.ui.viewmodel.AuthViewModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private lateinit var authViewModel: AuthViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        authViewModel = ViewModelProvider(
            this,
            LoginAuthViewModelFactory()
        )[AuthViewModel::class.java]

        showVerificationMessage(view)
        setupClickListeners()
        observeAuthState()
        observeVerificationEmailState()
    }

    private fun showVerificationMessage(view: View) {
        val message = arguments?.getString("verificationMessage")

        if (!message.isNullOrBlank()) {
            Snackbar.make(
                view,
                message,
                Snackbar.LENGTH_LONG
            ).show()

            arguments?.remove("verificationMessage")
        }
    }

    private fun setupClickListeners() {

        binding.loginButton.setOnClickListener {
            loginUser()
        }

        binding.resendVerificationButton.setOnClickListener {
            resendVerificationEmail()
        }

        binding.signupButton.setOnClickListener {
            findNavController().navigate(
                R.id.action_loginFragment_to_signupFragment
            )
        }
    }

    private fun loginUser() {

        val email = binding.emailInput.text?.toString()?.trim().orEmpty()
        val password = binding.passwordInput.text?.toString().orEmpty()

        binding.tilLoginEmail.error = null
        binding.tilLoginPassword.error = null

        if (email.isBlank()) {
            binding.tilLoginEmail.error = "Please enter your email."
            binding.emailInput.requestFocus()
            return
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilLoginEmail.error = "Please enter a valid email address."
            binding.emailInput.requestFocus()
            return
        }

        if (password.isBlank()) {
            binding.tilLoginPassword.error = "Please enter your password."
            binding.passwordInput.requestFocus()
            return
        }

        authViewModel.login(email, password)
    }

    // RESEND VERIFICATION EMAIL
    private fun resendVerificationEmail() {

        val email = binding.emailInput.text?.toString()?.trim().orEmpty()
        val password = binding.passwordInput.text?.toString().orEmpty()

        binding.tilLoginEmail.error = null
        binding.tilLoginPassword.error = null

        if (email.isBlank()) {
            binding.tilLoginEmail.error = "Please enter your email first."
            binding.emailInput.requestFocus()
            return
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilLoginEmail.error = "Please enter a valid email address."
            binding.emailInput.requestFocus()
            return
        }

        if (password.isBlank()) {
            binding.tilLoginPassword.error = "Enter your password to resend verification email."
            binding.passwordInput.requestFocus()
            return
        }

        authViewModel.resendVerificationEmail(email, password)
    }

    private fun observeAuthState() {

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {

                launch {
                    authViewModel.isLoading.collect { loading ->

                        binding.progressBar.visibility =
                            if (loading) View.VISIBLE else View.GONE

                        binding.loginButton.isEnabled = !loading
                        binding.signupButton.isEnabled = !loading
                        binding.resendVerificationButton.isEnabled = !loading

                        binding.loginButton.text =
                            if (loading) "Signing In..." else "Login"
                    }
                }

                launch {
                    authViewModel.authState.collect { result ->

                        if (result == null) return@collect

                        result.fold(
                            onSuccess = { profile ->

                                authViewModel.clearAuthState()

                                Snackbar.make(
                                    binding.root,
                                    "Welcome ${profile.fullName}!",
                                    Snackbar.LENGTH_SHORT
                                ).show()

                                if (findNavController().currentDestination?.id ==
                                    R.id.loginFragment
                                ) {
                                    findNavController().navigate(
                                        R.id.action_loginFragment_to_dashboardFragment
                                    )
                                }
                            },

                            onFailure = { error ->

                                val message = error.message
                                    ?: "Login failed. Please try again."

                                Snackbar.make(
                                    binding.root,
                                    message,
                                    Snackbar.LENGTH_LONG
                                ).show()

                                authViewModel.clearAuthState()
                            }
                        )
                    }
                }
            }
        }
    }

    // OBSERVE RESEND EMAIL RESULT
    private fun observeVerificationEmailState() {

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {

                authViewModel.verificationEmailState.collect { result ->

                    if (result == null) return@collect

                    result.fold(
                        onSuccess = {
                            Snackbar.make(
                                binding.root,
                                "Verification email sent! Please check your inbox.",
                                Snackbar.LENGTH_LONG
                            ).show()
                        },

                        onFailure = { error ->
                            Snackbar.make(
                                binding.root,
                                error.message
                                    ?: "Unable to send verification email.",
                                Snackbar.LENGTH_LONG
                            ).show()
                        }
                    )

                    authViewModel.clearVerificationEmailState()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

private class LoginAuthViewModelFactory : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {

        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AuthViewModel(AuthRepositoryImpl()) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
