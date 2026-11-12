
package com.example.finora

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.finora.databinding.FragmentAiBudgetRecommendationBinding
import java.util.Locale

class AIBudgetRecommendationFragment : Fragment() {

    private var _binding: FragmentAiBudgetRecommendationBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAiBudgetRecommendationBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnGenerateBudget.setOnClickListener {
            generateBudget()
        }
    }

    private fun generateBudget() {

        val incomeText = binding.etMonthlyIncome.text.toString().trim()
        val expensesText = binding.etCurrentExpenses.text.toString().trim()

        if (incomeText.isEmpty()) {
            binding.etMonthlyIncome.error = "Enter monthly income"
            return
        }

        if (expensesText.isEmpty()) {
            binding.etCurrentExpenses.error = "Enter monthly expenses"
            return
        }

        val income = incomeText.toDoubleOrNull()
        val expenses = expensesText.toDoubleOrNull()

        if (income == null || !income.isFinite() || income <= 0) {
            binding.etMonthlyIncome.error = "Enter a valid income"
            return
        }

        if (expenses == null || !expenses.isFinite() ||
            expenses < 0 || expenses > income
        ) {
            binding.etCurrentExpenses.error =
                "Expenses must be between 0 and your income"
            return
        }

        // 50/30/20 budgeting rule
        val needsBudget = income * 0.50
        val wantsBudget = income * 0.30
        val savingsBudget = income * 0.20

        val recommendedBudget = needsBudget + wantsBudget
        val remainingAmount = income - expenses

        binding.tvRecommendedBudget.text =
            "Rs. ${formatAmount(recommendedBudget)}"

        binding.tvBudgetMessage.text =
            if (expenses <= recommendedBudget) {
                "Your current expenses are within the recommended spending limit."
            } else {
                "Your expenses are above the recommended limit. Consider reducing unnecessary spending."
            }

        binding.tvNeedsBudget.text =
            "Needs (50%): Rs. ${formatAmount(needsBudget)}"

        binding.tvWantsBudget.text =
            "Wants (30%): Rs. ${formatAmount(wantsBudget)}"

        binding.tvSavingsBudget.text =
            "Savings Target (20%): Rs. ${formatAmount(savingsBudget)}"

        binding.tvRemainingBudget.text =
            "Remaining Income After Expenses: Rs. ${formatAmount(remainingAmount)}"

        binding.budgetResultSection.visibility = View.VISIBLE

        Toast.makeText(
            requireContext(),
            "Budget recommendation generated",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun formatAmount(amount: Double): String {
        return String.format(Locale.US, "%,.0f", amount)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
