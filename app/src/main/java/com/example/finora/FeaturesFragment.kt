
package com.example.finora

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.finora.databinding.FragmentFeaturesBinding

class FeaturesFragment : Fragment() {

    private var _binding: FragmentFeaturesBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFeaturesBinding.inflate(
            inflater,
            container,
            false
        )

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.cardAnalytics.setOnClickListener {
            findNavController().navigate(R.id.analyticsFragment)
        }

        binding.cardSavingsGoals.setOnClickListener {
            findNavController().navigate(R.id.savingsGoalsFragment)
        }

        binding.cardWhatIfSimulator.setOnClickListener {
            findNavController().navigate(R.id.whatIfSimulatorFragment)
        }

        binding.cardFinancialRisk.setOnClickListener {
            findNavController().navigate(R.id.financialRiskFragment)
        }

        binding.cardSecurityCenter.setOnClickListener {
            findNavController().navigate(R.id.securityCenterFragment)
        }

        binding.cardExpensePrediction.setOnClickListener {
            findNavController().navigate(R.id.expensePredictionFragment)
        }

        binding.cardBudgetRecommendation.setOnClickListener {
            findNavController().navigate(R.id.budgetRecommendationFragment)
        }

        binding.cardSpendingPattern.setOnClickListener {
            findNavController().navigate(R.id.spendingPatternFragment)
        }

        binding.cardUnusualSpending.setOnClickListener {
            findNavController().navigate(R.id.unusualSpendingFragment)
        }

        binding.cardSmartAssistant.setOnClickListener {
            findNavController().navigate(R.id.smartAssistantFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
