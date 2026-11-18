
package com.example.finora.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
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
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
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

        binding.googleSignInButton.setOnClickListener {
            signInWithGoogle()
        }
    }

    // EMAIL AND PASSWORD LOGIN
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
            binding.tilLoginPassword.error =
                "Enter your password to resend verification email."
            binding.passwordInput.requestFocus()
            return
        }

        authViewModel.resendVerificationEmail(email, password)
    }

    // GOOGLE SIGN-IN
    private fun signInWithGoogle() {

        viewLifecycleOwner.lifecycleScope.launch {

            try {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(
                        getString(R.string.default_web_client_id)
                    )
                    .setAutoSelectEnabled(false)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val credentialManager = CredentialManager.create(
                    requireContext()
                )

                val result = credentialManager.getCredential(
                    requireContext(),
                    request
                )

                val credential = result.credential

                if (
                    credential is CustomCredential &&
                    credential.type ==
                    GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {

                    val googleCredential =
                        GoogleIdTokenCredential.createFrom(credential.data)

                    authViewModel.signInWithGoogle(
                        googleCredential.idToken
                    )

                } else {
                    Snackbar.make(
                        binding.root,
                        "Google account selection failed. Please try again.",
                        Snackbar.LENGTH_LONG
                    ).show()
                }

            } catch (e: GetCredentialException) {

                if (_binding != null) {
                    Snackbar.make(
                        binding.root,
                        "Google Sign-In cancelled or failed. Please try again.",
                        Snackbar.LENGTH_LONG
                    ).show()
                }

            } catch (e: Exception) {

                if (_binding != null) {
                    Snackbar.make(
                        binding.root,
                        e.message ?: "Unable to sign in with Google.",
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    // OBSERVE AUTHENTICATION STATE
    private fun observeAuthState() {

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {

                launch {
                    authViewModel.isLoading.collect { loading ->

                        binding.progressBar.visibility =
                            if (loading) View.VISIBLE else View.GONE

                        binding.loginButton.isEnabled = !loading
                        binding.googleSignInButton.isEnabled = !loading
                        binding.signupButton.isEnabled = !loading
                        binding.resendVerificationButton.isEnabled = !loading

                        binding.loginButton.text =
                            if (loading) "Signing In..." else "Sign In"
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

                                if (
                                    findNavController().currentDestination?.id ==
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
