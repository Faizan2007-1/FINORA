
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
import com.example.finora.databinding.FragmentWhatIfSimulatorBinding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class WhatIfSimulatorFragment : Fragment() {

    private var _binding: FragmentWhatIfSimulatorBinding? = null
    private val binding get() = _binding!!

    private val transactionRepository by lazy {
        TransactionRepositoryImpl()
    }

    private var monthlyIncome = 0.0
    private var monthlyExpenses = 0.0
    private var currentSavings = 0.0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWhatIfSimulatorBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.resultSection.visibility = View.GONE
        binding.btnCalculateScenario.isEnabled = false
        binding.tvCurrentSavings.text = "Loading current month data..."

        binding.btnCalculateScenario.setOnClickListener {
            calculateScenario()
        }

        binding.etExpenseReduction.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) binding.etExpenseReduction.error = null
        }

        binding.etExtraIncome.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) binding.etExtraIncome.error = null
        }

        loadMonthlyTransactions()
    }

    private fun loadMonthlyTransactions() {
        val user = FirebaseManager.auth.currentUser

        if (user == null) {
            binding.tvCurrentSavings.text = "Please login first"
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

                val currentMonthTransactions = transactions.filter {
                    it.date >= monthStart && it.date < nextMonthStart
                }

                monthlyIncome = currentMonthTransactions
                    .filter { it.type.equals("Income", ignoreCase = true) }
                    .sumOf { it.amount }

                monthlyExpenses = currentMonthTransactions
                    .filter { it.type.equals("Expense", ignoreCase = true) }
                    .sumOf { it.amount }

                currentSavings = monthlyIncome - monthlyExpenses

                binding.tvCurrentSavings.text =
                    "Rs. ${formatAmount(currentSavings)}"

                binding.btnCalculateScenario.isEnabled = true

            } catch (e: Exception) {
                if (isAdded && _binding != null) {
                    binding.tvCurrentSavings.text = "Unable to load data"
                    showMessage(
                        "Failed to load transactions: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    private fun calculateScenario() {

        val reductionText =
            binding.etExpenseReduction.text.toString().trim()

        val extraIncomeText =
            binding.etExtraIncome.text.toString().trim()

        val reduction = if (reductionText.isEmpty()) {
            0.0
        } else {
            reductionText.toDoubleOrNull()
        }

        val extraIncome = if (extraIncomeText.isEmpty()) {
            0.0
        } else {
            extraIncomeText.toDoubleOrNull()
        }

        if (reduction == null ||
            !reduction.isFinite() ||
            reduction !in 0.0..100.0
        ) {
            binding.etExpenseReduction.error =
                "Enter a percentage between 0 and 100"
            return
        }

        if (extraIncome == null ||
            !extraIncome.isFinite() ||
            extraIncome < 0.0
        ) {
            binding.etExtraIncome.error =
                "Enter a valid income amount"
            return
        }

        val newExpenses =
            monthlyExpenses * (1 - reduction / 100)

        val newIncome = monthlyIncome + extraIncome

        val newSavings = newIncome - newExpenses

        val monthlyImpact = newSavings - currentSavings

        binding.tvNewSavings.text =
            "Rs. ${formatAmount(newSavings)}"

        binding.tvNewExpenses.text =
            "Rs. ${formatAmount(newExpenses)}"

        binding.tvMonthlyImpact.text =
            if (monthlyImpact >= 0) {
                "+ Rs. ${formatAmount(monthlyImpact)}"
            } else {
                "- Rs. ${formatAmount(abs(monthlyImpact))}"
            }

        binding.resultSection.visibility = View.VISIBLE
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
