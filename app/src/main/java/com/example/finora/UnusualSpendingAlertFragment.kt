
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
import com.example.finora.databinding.FragmentUnusualSpendingAlertBinding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class UnusualSpendingAlertFragment : Fragment() {

    private var _binding: FragmentUnusualSpendingAlertBinding? = null
    private val binding get() = _binding!!

    private val transactionRepository by lazy {
        TransactionRepositoryImpl()
    }

    private data class CategoryResult(
        val name: String,
        val currentAmount: Double,
        val averageAmount: Double,
        val isUnusual: Boolean
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUnusualSpendingAlertBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvAlertCount.text = "Analyzing..."
        binding.tvAlertSummary.text = "Checking your transaction history..."

        loadSpendingData()
    }

    private fun loadSpendingData() {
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

                val now = Calendar.getInstance()

                val currentStart = Calendar.getInstance().apply {
                    timeInMillis = now.timeInMillis
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                val currentStartTime = currentStart.timeInMillis
                val currentEndTime = now.timeInMillis

                val currentExpenses = transactions.filter {
                    it.type.equals("Expense", true) &&
                            it.date >= currentStartTime &&
                            it.date <= currentEndTime
                }

                val transportCurrent = currentExpenses
                    .filter { it.category.contains("transport", true) }
                    .sumOf { it.amount }

                val shoppingCurrent = currentExpenses
                    .filter { it.category.contains("shopping", true) }
                    .sumOf { it.amount }

                val currentDay = now.get(Calendar.DAY_OF_MONTH)

                val previousTransportTotals = mutableListOf<Double>()
                val previousShoppingTotals = mutableListOf<Double>()

                // Compare the same elapsed period in the previous 3 months
                for (offset in 1..3) {
                    val previousStart = Calendar.getInstance().apply {
                        timeInMillis = currentStartTime
                        add(Calendar.MONTH, -offset)
                    }

                    val previousEnd = Calendar.getInstance().apply {
                        timeInMillis = previousStart.timeInMillis
                        add(Calendar.DAY_OF_MONTH, currentDay - 1)
                    }

                    val startTime = previousStart.timeInMillis
                    val endTime = previousEnd.timeInMillis

                    val previousExpenses = transactions.filter {
                        it.type.equals("Expense", true) &&
                                it.date >= startTime &&
                                it.date < endTime
                    }

                    previousTransportTotals.add(
                        previousExpenses
                            .filter {
                                it.category.contains("transport", true)
                            }
                            .sumOf { it.amount }
                    )

                    previousShoppingTotals.add(
                        previousExpenses
                            .filter {
                                it.category.contains("shopping", true)
                            }
                            .sumOf { it.amount }
                    )
                }

                val transportAverage =
                    previousTransportTotals.average()

                val shoppingAverage =
                    previousShoppingTotals.average()

                val transportResult = createResult(
                    "Transport",
                    transportCurrent,
                    transportAverage
                )

                val shoppingResult = createResult(
                    "Shopping",
                    shoppingCurrent,
                    shoppingAverage
                )

                displayResults(transportResult, shoppingResult)

            } catch (e: Exception) {
                if (isAdded && _binding != null) {
                    binding.tvAlertCount.text = "Analysis unavailable"
                    binding.tvAlertSummary.text =
                        "Unable to analyze your transaction history."

                    showMessage(
                        "Failed to load transactions: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    private fun createResult(
        name: String,
        current: Double,
        average: Double
    ): CategoryResult {

        val unusual = average > 0.0 &&
                current > average * 1.25 &&
                current - average >= 500.0

        return CategoryResult(
            name = name,
            currentAmount = current,
            averageAmount = average,
            isUnusual = unusual
        )
    }

    private fun displayResults(
        transport: CategoryResult,
        shopping: CategoryResult
    ) {
        val results = listOf(transport, shopping)
        val alerts = results.filter { it.isUnusual }

        binding.tvAlertCount.text =
            "${alerts.size} Alerts Found"

        binding.tvAlertSummary.text = when {
            alerts.size == 2 ->
                "Transport and Shopping spending are higher than their usual levels."

            alerts.size == 1 ->
                "${alerts[0].name} spending is higher than its usual level."

            else ->
                "No unusual increase detected in Transport or Shopping."
        }

        binding.tvTransportAlert.text =
            resultDescription(transport)

        binding.tvShoppingAlert.text =
            resultDescription(shopping)

        binding.tvUnusualRecommendation.text =
            if (alerts.isEmpty()) {
                "Your Transport and Shopping spending is not showing an unusual increase. Continue monitoring your expenses and maintain your budget."
            } else {
                "Review your ${alerts.joinToString(" and ") { it.name }} expenses. Compare recent purchases with your usual spending and consider setting category limits."
            }
    }

    private fun resultDescription(result: CategoryResult): String {
        return if (result.isUnusual) {
            val increase = result.currentAmount - result.averageAmount

            "Current spending: Rs. ${formatAmount(result.currentAmount)}. " +
                    "Previous average: Rs. ${formatAmount(result.averageAmount)}. " +
                    "Higher by Rs. ${formatAmount(increase)}."
        } else {
            "Current spending: Rs. ${formatAmount(result.currentAmount)}. " +
                    "Previous average: Rs. ${formatAmount(result.averageAmount)}. " +
                    "No unusual increase detected."
        }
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
