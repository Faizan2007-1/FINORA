
package com.example.finora

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.finora.data.remote.FirebaseManager
import com.example.finora.data.repository.TransactionRepositoryImpl
import com.example.finora.databinding.FragmentAiBudgetRecommendationBinding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class AIBudgetRecommendationFragment : Fragment() {

    private var _binding: FragmentAiBudgetRecommendationBinding? = null
    private val binding get() = _binding!!

    private val transactionRepository by lazy {
        TransactionRepositoryImpl()
    }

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

        binding.budgetResultSection.visibility = View.GONE
        binding.btnGenerateBudget.isEnabled = false

        binding.etMonthlyIncome.hint = "Loading monthly income..."
        binding.etCurrentExpenses.hint = "Loading monthly expenses..."

        binding.btnGenerateBudget.setOnClickListener {
            generateBudget()
        }

        loadMonthlyTransactions()
    }

    private fun loadMonthlyTransactions() {
        val user = FirebaseManager.auth.currentUser

        if (user == null) {
            showMessage("Please login first.")
            return
        }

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

                val income = monthlyTransactions
                    .filter {
                        it.type.equals("Income", ignoreCase = true)
                    }
                    .sumOf { it.amount }

                val expenses = monthlyTransactions
                    .filter {
                        it.type.equals("Expense", ignoreCase = true)
                    }
                    .sumOf { it.amount }

                binding.etMonthlyIncome.setText(
                    formatInputAmount(income)
                )

                binding.etCurrentExpenses.setText(
                    formatInputAmount(expenses)
                )

                binding.btnGenerateBudget.isEnabled = true

                if (income == 0.0 && expenses == 0.0) {
                    showMessage(
                        "No transactions found this month. Enter your amounts manually."
                    )
                }

            } catch (e: Exception) {
                if (isAdded && _binding != null) {
                    binding.btnGenerateBudget.isEnabled = true

                    showMessage(
                        "Could not load transactions. You can enter amounts manually."
                    )
                }
            }
        }
    }

    private fun generateBudget() {
        val incomeText = binding.etMonthlyIncome.text
            .toString()
            .trim()

        val expensesText = binding.etCurrentExpenses.text
            .toString()
            .trim()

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

        if (income == null || !income.isFinite() || income <= 0.0) {
            binding.etMonthlyIncome.error = "Enter a valid income"
            return
        }

        if (
            expenses == null ||
            !expenses.isFinite() ||
            expenses < 0.0
        ) {
            binding.etCurrentExpenses.error =
                "Enter valid expenses"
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

        binding.tvBudgetMessage.text = when {
            remainingAmount < 0.0 ->
                "Your expenses exceed your income. Reduce spending and review essential costs first."

            expenses > recommendedBudget ->
                "Your expenses are above the recommended 80% spending limit. Consider reducing unnecessary spending."

            else ->
                "Your current expenses are within the recommended spending limit."
        }

        binding.tvNeedsBudget.text =
            "Needs (50%): Rs. ${formatAmount(needsBudget)}"

        binding.tvWantsBudget.text =
            "Wants (30%): Rs. ${formatAmount(wantsBudget)}"

        binding.tvSavingsBudget.text =
            "Savings Target (20%): Rs. ${formatAmount(savingsBudget)}"

        binding.tvRemainingBudget.text =
            if (remainingAmount >= 0.0) {
                "Remaining Income After Expenses: Rs. ${formatAmount(remainingAmount)}"
            } else {
                "Income Deficit: Rs. ${formatAmount(kotlin.math.abs(remainingAmount))}"
            }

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

    private fun formatInputAmount(amount: Double): String {
        return if (amount == amount.toLong().toDouble()) {
            amount.toLong().toString()
        } else {
            amount.toString()
        }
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
