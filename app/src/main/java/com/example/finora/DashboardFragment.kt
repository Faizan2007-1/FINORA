
package com.example.finora

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import coil.load
import coil.transform.CircleCropTransformation
import com.example.finora.data.repository.AuthRepositoryImpl
import com.example.finora.databinding.FragmentDashboardBinding
import kotlinx.coroutines.launch

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private val authRepository = AuthRepositoryImpl()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding = FragmentDashboardBinding.inflate(
            inflater,
            container,
            false
        )

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        observeUserProfile()

        // ADD INCOME
        binding.btnAddIncome.setOnClickListener {
            val bundle = Bundle().apply {
                putString("transactionType", "Income")
            }

            findNavController().navigate(
                R.id.addTransactionFragment,
                bundle
            )
        }

        // ADD EXPENSE
        binding.btnAddExpense.setOnClickListener {
            val bundle = Bundle().apply {
                putString("transactionType", "Expense")
            }

            findNavController().navigate(
                R.id.addTransactionFragment,
                bundle
            )
        }

        // EXPLORE MORE FEATURES
        binding.btnExploreFeatures.setOnClickListener {
            findNavController().navigate(R.id.featuresFragment)
        }

        // OPEN PROFILE
        binding.ivProfile.setOnClickListener {
            findNavController().navigate(R.id.profileFragment)
        }
    }

    private fun observeUserProfile() {

        viewLifecycleOwner.lifecycleScope.launch {

            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {

                authRepository.currentUser.collect { profile ->

                    val userName = profile?.fullName
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }

                    binding.tvUserName.text = userName ?: "Your Name"

                    val photoUrl = profile?.photoUrl.orEmpty()

                    if (photoUrl.isNotBlank()) {

                        binding.ivProfile.setPadding(0, 0, 0, 0)

                        binding.ivProfile.load(photoUrl) {

                            crossfade(true)

                            transformations(
                                CircleCropTransformation()
                            )

                            listener(
                                onError = { _, _ ->
                                    binding.ivProfile.setImageResource(
                                        R.drawable.ic_profile_user
                                    )

                                    binding.ivProfile.setPadding(
                                        13, 13, 13, 13
                                    )
                                }
                            )
                        }

                    } else {

                        binding.ivProfile.setImageResource(
                            R.drawable.ic_profile_user
                        )

                        binding.ivProfile.setPadding(
                            13, 13, 13, 13
                        )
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
