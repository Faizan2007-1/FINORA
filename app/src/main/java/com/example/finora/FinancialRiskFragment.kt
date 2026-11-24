
package com.example.finora

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.finora.data.remote.FirebaseManager
import com.example.finora.data.repository.TransactionRepositoryImpl
import com.example.finora.databinding.FragmentFinancialRiskBinding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class FinancialRiskFragment : Fragment() {

    private var _binding: FragmentFinancialRiskBinding? = null
    private val binding get() = _binding!!

    private val transactionRepository by lazy {
        TransactionRepositoryImpl()
    }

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
        loadFinancialData()
    }

    private fun loadFinancialData() {
        val user = FirebaseManager.auth.currentUser

        if (user == null) {
            showMessage("Please login first.")
            return
        }

        binding.tvRiskScore.text = "-- / 100"
        binding.tvRiskLevel.text = "ANALYZING..."

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val transactions = transactionRepository
                    .getTransactions(user.uid)
                    .first()

                if (!isAdded || _binding == null) return@launch

                val calendar = Calendar.getInstance()
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)

                val monthStart = calendar.timeInMillis

                calendar.add(Calendar.MONTH, 1)
                val nextMonthStart = calendar.timeInMillis

                val monthlyTransactions = transactions.filter {
                    it.date >= monthStart && it.date < nextMonthStart
                }

                val monthlyIncome = monthlyTransactions
                    .filter { it.type.equals("Income", true) }
                    .sumOf { it.amount }

                val monthlyExpenses = monthlyTransactions
                    .filter { it.type.equals("Expense", true) }
                    .sumOf { it.amount }

                calculateFinancialRisk(
                    monthlyIncome,
                    monthlyExpenses
                )

            } catch (e: Exception) {
                if (isAdded && _binding != null) {
                    binding.tvRiskLevel.text = "UNAVAILABLE"
                    showMessage(
                        "Unable to load financial data: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    private fun calculateFinancialRisk(
        monthlyIncome: Double,
        monthlyExpenses: Double
    ) {
        val savings = monthlyIncome - monthlyExpenses

        val expenseRatio = if (monthlyIncome > 0) {
            (monthlyExpenses / monthlyIncome * 100)
                .coerceIn(0.0, 100.0)
        } else if (monthlyExpenses > 0) {
            100.0
        } else {
            0.0
        }

        val savingsRatio = if (monthlyIncome > 0) {
            (savings / monthlyIncome * 100)
                .coerceIn(0.0, 100.0)
        } else {
            0.0
        }

        // Risk score uses actual income and expense data.
        // A deficit adds extra risk.
        val expenseRisk = expenseRatio * 0.70
        val deficitRisk = if (savings < 0) 30.0 else 0.0

        val riskScore = (expenseRisk + deficitRisk)
            .toInt()
            .coerceIn(0, 100)

        binding.tvExpenseRatio.text =
            "${expenseRatio.toInt()}% of your income is spent"

        binding.tvExpenseAmounts.text =
            "Rs. ${formatAmount(monthlyExpenses)} expenses / " +
                    "Rs. ${formatAmount(monthlyIncome)} income"

        binding.progressExpenseRatio.progress =
            expenseRatio.toInt()

        binding.tvSavingsHealth.text =
            if (monthlyIncome > 0) {
                "${savingsRatio.toInt()}% of your income remains after expenses."
            } else {
                "No income recorded this month."
            }

        binding.progressSavingsHealth.progress =
            savingsRatio.toInt()

        // Emergency fund is not stored separately in the current data model.
        binding.tvEmergencyStatus.text =
            "Not tracked: emergency fund data is unavailable"

        binding.tvEmergencyStatus.setTextColor(
            Color.parseColor("#F5B942")
        )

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
        return String.format(
            Locale.US,
            "%,.0f",
            amount
        )
    }

    private fun showMessage(message: String) {
        if (isAdded) {
            Toast.makeText(
                requireContext(),
                message,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
