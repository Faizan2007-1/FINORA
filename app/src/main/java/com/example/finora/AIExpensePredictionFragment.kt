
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
import com.example.finora.databinding.FragmentAiExpensePredictionBinding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class AIExpensePredictionFragment : Fragment() {

    private var _binding: FragmentAiExpensePredictionBinding? = null
    private val binding get() = _binding!!

    private val transactionRepository by lazy {
        TransactionRepositoryImpl()
    }

    private var baselineExpenses = 0.0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAiExpensePredictionBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.predictionResultSection.visibility = View.GONE
        binding.btnPredictExpenses.isEnabled = false
        binding.tvCurrentExpenses.text = "Loading expense history..."

        binding.btnPredictExpenses.setOnClickListener {
            predictExpenses()
        }

        loadExpenseHistory()
    }

    private fun loadExpenseHistory() {
        val user = FirebaseManager.auth.currentUser

        if (user == null) {
            binding.tvCurrentExpenses.text = "Please login first"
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

                // Start of the current month
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)

                val currentMonthStart = calendar.timeInMillis

                val monthlyExpenses = mutableListOf<Double>()

                // Collect the previous 3 completed months
                for (monthOffset in 1..3) {
                    val monthCalendar = Calendar.getInstance()
                    monthCalendar.timeInMillis = currentMonthStart
                    monthCalendar.add(Calendar.MONTH, -monthOffset)

                    val monthStart = monthCalendar.timeInMillis

                    monthCalendar.add(Calendar.MONTH, 1)
                    val nextMonthStart = monthCalendar.timeInMillis

                    val total = transactions
                        .filter {
                            it.date >= monthStart &&
                                    it.date < nextMonthStart &&
                                    it.type.equals("Expense", ignoreCase = true)
                        }
                        .sumOf { it.amount }

                    monthlyExpenses.add(total)
                }

                // List order: latest month, previous month, oldest month
                // Weights: 3, 2, 1
                val weightedAverage = (
                        monthlyExpenses[0] * 3 +
                                monthlyExpenses[1] * 2 +
                                monthlyExpenses[2] * 1
                        ) / 6.0

                baselineExpenses = weightedAverage

                if (baselineExpenses <= 0.0) {
                    binding.tvCurrentExpenses.text =
                        "No expense history found"

                    binding.btnPredictExpenses.isEnabled = false

                    showMessage(
                        "Add expense transactions for previous months first."
                    )
                    return@launch
                }

                binding.tvCurrentExpenses.text =
                    "Rs. ${formatAmount(baselineExpenses)} " +
                            "(3-month weighted average)"

                binding.btnPredictExpenses.isEnabled = true

            } catch (e: Exception) {
                if (isAdded && _binding != null) {
                    binding.tvCurrentExpenses.text =
                        "Unable to load expense history"

                    showMessage(
                        "Failed to load data: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    private fun predictExpenses() {
        val input = binding.etExpectedIncrease.text
            .toString()
            .trim()

        if (input.isEmpty()) {
            binding.etExpectedIncrease.error =
                "Enter expected increase percentage"
            return
        }

        val percentage = input.toDoubleOrNull()

        if (
            percentage == null ||
            !percentage.isFinite() ||
            percentage !in 0.0..500.0
        ) {
            binding.etExpectedIncrease.error =
                "Enter a percentage between 0 and 500"
            return
        }

        if (baselineExpenses <= 0.0) {
            showMessage("Expense history is not available.")
            return
        }

        val predictedExpenses =
            baselineExpenses * (1 + percentage / 100.0)

        val increaseAmount =
            predictedExpenses - baselineExpenses

        binding.tvPredictedExpenses.text =
            "Rs. ${formatAmount(predictedExpenses)}"

        binding.tvExpenseIncreaseAmount.text =
            "Rs. ${formatAmount(increaseAmount)}"

        binding.tvPredictionInsight.text = when {
            percentage == 0.0 ->
                "Your expenses are expected to remain near the recent monthly average."

            percentage <= 10.0 ->
                "A small increase is projected. Monitor your spending to stay within budget."

            percentage <= 25.0 ->
                "A noticeable increase is projected. Consider reviewing unnecessary spending."

            else ->
                "A significant increase is projected. Review your budget and prepare accordingly."
        }

        binding.predictionResultSection.visibility = View.VISIBLE

        Toast.makeText(
            requireContext(),
            "Expense prediction calculated",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun formatAmount(amount: Double): String {
        return String.format(Locale.US, "%,.0f", amount)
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
