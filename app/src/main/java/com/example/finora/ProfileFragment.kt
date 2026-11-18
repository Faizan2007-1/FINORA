
package com.example.finora

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.example.finora.data.repository.AuthRepositoryImpl
import com.example.finora.databinding.FragmentProfileBinding
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val authRepository = AuthRepositoryImpl()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(
            inflater,
            container,
            false
        )

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        observeUserProfile()

        binding.btnLogout.setOnClickListener {
            logoutUser()
        }
    }

    private fun observeUserProfile() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                authRepository.currentUser.collect { profile ->

                    val name = profile?.fullName
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?: "User"

                    binding.tvProfileName.text = name
                    binding.tvProfileEmail.text =
                        profile?.email ?: ""

                    binding.tvProfileInitials.text =
                        name.firstOrNull()?.uppercase() ?: "U"
                }
            }
        }
    }

    private fun logoutUser() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                authRepository.logout()

                val navOptions = NavOptions.Builder()
                    .setPopUpTo(R.id.nav_graph, true)
                    .build()

                findNavController().navigate(
                    R.id.loginFragment,
                    null,
                    navOptions
                )

            } catch (e: Exception) {
                android.widget.Toast.makeText(
                    requireContext(),
                    "Logout failed. Please try again.",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
