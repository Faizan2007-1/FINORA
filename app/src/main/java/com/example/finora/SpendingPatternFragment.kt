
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
import com.example.finora.databinding.FragmentSpendingPatternBinding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class SpendingPatternFragment : Fragment() {

    private var _binding: FragmentSpendingPatternBinding? = null
    private val binding get() = _binding!!

    private val transactionRepository by lazy {
        TransactionRepositoryImpl()
    }

    private data class SpendingCategory(
        val name: String,
        val amount: Double
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSpendingPatternBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvTotalSpending.text = "Loading spending data..."
        binding.tvSpendingInsight.text = "Analyzing your spending pattern..."

        loadSpendingData()
    }

    private fun loadSpendingData() {
        val user = FirebaseManager.auth.currentUser

        if (user == null) {
            binding.tvTotalSpending.text = "Please login first"
            binding.tvSpendingInsight.text = "Login to view your spending pattern."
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

                val monthlyExpenses = transactions.filter {
                    it.date >= monthStart &&
                            it.date < nextMonthStart &&
                            it.type.equals("Expense", ignoreCase = true)
                }

                val categories = listOf(
                    SpendingCategory(
                        "Food",
                        monthlyExpenses.filter {
                            it.category.contains("food", true)
                        }.sumOf { it.amount }
                    ),
                    SpendingCategory(
                        "Transport",
                        monthlyExpenses.filter {
                            it.category.contains("transport", true)
                        }.sumOf { it.amount }
                    ),
                    SpendingCategory(
                        "Shopping",
                        monthlyExpenses.filter {
                            it.category.contains("shopping", true)
                        }.sumOf { it.amount }
                    ),
                    SpendingCategory(
                        "Bills",
                        monthlyExpenses.filter {
                            it.category.contains("bill", true)
                        }.sumOf { it.amount }
                    ),
                    SpendingCategory(
                        "Other",
                        monthlyExpenses.filter { transaction ->
                            !transaction.category.contains("food", true) &&
                                    !transaction.category.contains("transport", true) &&
                                    !transaction.category.contains("shopping", true) &&
                                    !transaction.category.contains("bill", true)
                        }.sumOf { it.amount }
                    )
                )

                showSpendingPattern(categories)

            } catch (e: Exception) {
                if (isAdded && _binding != null) {
                    binding.tvTotalSpending.text = "Unable to load data"
                    binding.tvSpendingInsight.text =
                        "Could not analyze spending history."

                    showMessage(
                        "Failed to load transactions: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    private fun showSpendingPattern(categories: List<SpendingCategory>) {
        val total = categories.sumOf { it.amount }

        binding.tvTotalSpending.text =
            "Rs. ${formatAmount(total)}"

        val food = categories[0]
        val transport = categories[1]
        val shopping = categories[2]
        val bills = categories[3]
        val other = categories[4]

        binding.tvFoodSpending.text = categoryText(food, total)
        binding.tvTransportSpending.text = categoryText(transport, total)
        binding.tvShoppingSpending.text = categoryText(shopping, total)
        binding.tvBillsSpending.text = categoryText(bills, total)
        binding.tvOtherSpending.text = categoryText(other, total)

        binding.progressFood.progress = percentage(food.amount, total)
        binding.progressTransport.progress = percentage(transport.amount, total)
        binding.progressShopping.progress = percentage(shopping.amount, total)
        binding.progressBills.progress = percentage(bills.amount, total)
        binding.progressOther.progress = percentage(other.amount, total)

        val highestCategory = categories
            .filter { it.amount > 0.0 }
            .maxByOrNull { it.amount }

        binding.tvSpendingInsight.text =
            if (total <= 0.0 || highestCategory == null) {
                "No expense transactions found for this month. Add expenses to see your spending pattern."
            } else {
                val highestPercentage =
                    percentage(highestCategory.amount, total)

                "${highestCategory.name} is your highest spending category " +
                        "at $highestPercentage% of total expenses. " +
                        "Review this category to identify possible savings."
            }
    }

    private fun categoryText(
        category: SpendingCategory,
        total: Double
    ): String {
        val percent = percentage(category.amount, total)

        return "${CategoryIconHelper.getCategoryDisplay(category.name)}     " +
                "Rs. ${formatAmount(category.amount)} ($percent%)"
    }

    private fun percentage(amount: Double, total: Double): Int {
        if (total <= 0.0) return 0
        return ((amount / total) * 100).toInt()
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
