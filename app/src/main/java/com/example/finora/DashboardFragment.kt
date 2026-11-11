
package com.example.finora

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.finora.databinding.FragmentDashboardBinding

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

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
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
