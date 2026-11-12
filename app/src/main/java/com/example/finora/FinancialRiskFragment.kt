
package com.example.finora

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.finora.databinding.FragmentFinancialRiskBinding
import java.util.Locale

class FinancialRiskFragment : Fragment() {

    private var _binding: FragmentFinancialRiskBinding? = null
    private val binding get() = _binding!!

    // Sample monthly financial data
    private val monthlyIncome = 100000.0
    private val monthlyExpenses = 15000.0
    private val emergencyFund = 45000.0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFinancialRiskBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        calculateFinancialRisk()
    }

    private fun calculateFinancialRisk() {

        if (monthlyIncome <= 0) return

        // Calculate financial ratios
        val expenseRatio =
            (monthlyExpenses / monthlyIncome * 100).coerceIn(0.0, 100.0)

        val savingsRatio =
            ((monthlyIncome - monthlyExpenses) / monthlyIncome * 100)
                .coerceIn(0.0, 100.0)

        // Emergency fund target: 3 months of expenses
        val emergencyTarget = monthlyExpenses * 3

        val emergencyProgress =
            if (emergencyTarget > 0) {
                (emergencyFund / emergencyTarget * 100).coerceIn(0.0, 100.0)
            } else {
                100.0
            }

        // Calculate risk score (0 = low risk, 100 = high risk)
        val expenseRisk = (expenseRatio / 70 * 50).coerceIn(0.0, 50.0)
        val savingsRisk = ((100 - savingsRatio) / 100 * 25)
            .coerceIn(0.0, 25.0)
        val emergencyRisk = ((100 - emergencyProgress) / 100 * 25)
            .coerceIn(0.0, 25.0)

        val riskScore =
            (expenseRisk + savingsRisk + emergencyRisk).toInt()

        // Update expense ratio
        binding.tvExpenseRatio.text =
            "${expenseRatio.toInt()}% of your income is spent"

        binding.tvExpenseAmounts.text =
            "Rs. ${formatAmount(monthlyExpenses)} expenses / " +
                    "Rs. ${formatAmount(monthlyIncome)} income"

        binding.progressExpenseRatio.progress =
            expenseRatio.toInt()

        // Update savings health
        binding.tvSavingsHealth.text =
            "${savingsRatio.toInt()}% of your income remains after expenses."

        binding.progressSavingsHealth.progress =
            savingsRatio.toInt()

        // Update emergency fund status
        binding.tvEmergencyStatus.text =
            when {
                emergencyProgress >= 100 ->
                    "Status: Fully funded"

                emergencyProgress >= 50 ->
                    "Status: Good progress"

                else ->
                    "Status: Needs improvement"
            }

        binding.tvEmergencyStatus.setTextColor(
            when {
                emergencyProgress >= 100 -> Color.parseColor("#22C58B")
                emergencyProgress >= 50 -> Color.parseColor("#F5B942")
                else -> Color.parseColor("#F5B942")
            }
        )

        // Update overall risk score
        binding.tvRiskScore.text = "$riskScore / 100"

        when {
            riskScore <= 30 -> {
                binding.tvRiskLevel.text = "LOW RISK"
                binding.tvRiskLevel.setTextColor(
                    Color.parseColor("#22C58B")
                )
            }

            riskScore <= 60 -> {
                binding.tvRiskLevel.text = "MODERATE RISK"
                binding.tvRiskLevel.setTextColor(
                    Color.parseColor("#F5B942")
                )
            }

            else -> {
                binding.tvRiskLevel.text = "HIGH RISK"
                binding.tvRiskLevel.setTextColor(
                    Color.parseColor("#FF6B6B")
                )
            }
        }
    }

    private fun formatAmount(amount: Double): String {
        return String.format(Locale.US, "%,.0f", amount)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
