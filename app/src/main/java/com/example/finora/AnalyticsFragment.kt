
package com.example.finora

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.finora.data.model.Transaction
import com.example.finora.data.repository.TransactionRepositoryImpl
import com.example.finora.databinding.FragmentAnalyticsBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AnalyticsFragment : Fragment() {

    private var _binding: FragmentAnalyticsBinding? = null
    private val binding get() = _binding!!

    private val repository = TransactionRepositoryImpl()
    private val auth = FirebaseAuth.getInstance()

    private val currencyFormat = NumberFormat.getNumberInstance(Locale.US)

    private val categoryColors = listOf(
        Color.rgb(54, 214, 165),
        Color.rgb(93, 169, 255),
        Color.rgb(178, 138, 255),
        Color.rgb(255, 184, 107),
        Color.rgb(255, 123, 133),
        Color.rgb(80, 200, 190)
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAnalyticsBinding.inflate(
            inflater,
            container,
            false
        )

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        showSelectedMonth()
        observeTransactions()
    }

    private fun showSelectedMonth() {
        val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        binding.tvSelectedMonth.text = monthFormat.format(Date())
    }

    private fun observeTransactions() {
        val userId = auth.currentUser?.uid

        if (userId == null) {
            showEmptyAnalytics()
            binding.tvFinancialInsight.text =
                "Please log in to view your financial analytics."
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.getTransactions(userId)
                    .catch {
                        if (_binding != null) {
                            showEmptyAnalytics()
                            binding.tvFinancialInsight.text =
                                "Unable to load analytics. Please try again."
                        }
                    }
                    .collect { transactions ->
                        if (_binding != null) {
                            calculateAnalytics(transactions)
                        }
                    }
            }
        }
    }

    private fun calculateAnalytics(transactions: List<Transaction>) {

        val calendar = Calendar.getInstance()

        val currentMonth = calendar.get(Calendar.MONTH)
        val currentYear = calendar.get(Calendar.YEAR)

        val monthlyTransactions = transactions.filter { transaction ->
            val transactionCalendar = Calendar.getInstance().apply {
                timeInMillis = transaction.date
            }

            transactionCalendar.get(Calendar.MONTH) == currentMonth &&
                    transactionCalendar.get(Calendar.YEAR) == currentYear
        }

        val income = monthlyTransactions
            .filter { it.type.equals("Income", ignoreCase = true) }
            .sumOf { it.amount }

        val expenses = monthlyTransactions
            .filter { it.type.equals("Expense", ignoreCase = true) }
            .sumOf { it.amount }

        val savings = income - expenses

        val savingsPercentage = if (income > 0) {
            (savings / income * 100).toInt()
        } else {
            0
        }

        val expensePercentage = if (income > 0) {
            (expenses / income * 100).toInt()
        } else {
            0
        }

        val totalForComparison = income + expenses

        val incomeBar = if (totalForComparison > 0) {
            (income / totalForComparison * 100).toInt()
        } else {
            0
        }

        val expenseBar = if (totalForComparison > 0) {
            (expenses / totalForComparison * 100).toInt()
        } else {
            0
        }

        binding.tvTotalIncome.text = formatCurrency(income)
        binding.tvTotalExpenses.text = formatCurrency(expenses)
        binding.tvNetSavings.text = formatCurrency(savings)

        binding.tvSavingsPercentage.text =
            "$savingsPercentage% of your income retained"

        binding.progressSavings.progress =
            savingsPercentage.coerceIn(0, 100)

        binding.progressIncome.progress =
            incomeBar.coerceIn(0, 100)

        binding.progressExpenses.progress =
            expenseBar.coerceIn(0, 100)

        binding.tvExpenseRatio.text =
            "You spent $expensePercentage% of your total income."

        showCategoryBreakdown(monthlyTransactions)
        showFinancialInsight(income, expenses, savings, savingsPercentage)
    }

    private fun showCategoryBreakdown(transactions: List<Transaction>) {

        val expenseTransactions = transactions.filter {
            it.type.equals("Expense", ignoreCase = true)
        }

        val categoryTotals = expenseTransactions
            .groupBy {
                it.category.ifBlank { "Other" }
            }
            .mapValues { (_, items) ->
                items.sumOf { it.amount }
            }
            .toList()
            .sortedByDescending { it.second }

        val totalExpenses = expenseTransactions.sumOf { it.amount }

        binding.categoryBreakdownContainer.removeAllViews()

        if (categoryTotals.isEmpty() || totalExpenses <= 0) {
            binding.tvNoCategoryData.visibility = View.VISIBLE
            return
        }

        binding.tvNoCategoryData.visibility = View.GONE

        categoryTotals.forEachIndexed { index, (category, amount) ->

            val percentage = (amount / totalExpenses * 100).toInt()
            val color = categoryColors[index % categoryColors.size]

            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val categoryText = TextView(requireContext()).apply {
                text = category
                setTextColor(color)
                textSize = 13f
                setTypeface(null, android.graphics.Typeface.BOLD)
                maxLines = 1
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            val amountText = TextView(requireContext()).apply {
                text = "${formatCurrency(amount)}  ($percentage%)"
                setTextColor(Color.WHITE)
                textSize = 12f
                gravity = Gravity.END
            }

            row.addView(categoryText)
            row.addView(amountText)

            val progressBar = ProgressBar(
                requireContext(),
                null,
                android.R.attr.progressBarStyleHorizontal
            ).apply {
                max = 100
                progress = percentage.coerceIn(0, 100)
                progressTintList =
                    android.content.res.ColorStateList.valueOf(color)
                progressBackgroundTintList =
                    android.content.res.ColorStateList.valueOf(
                        Color.rgb(38, 55, 80)
                    )

                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dpToPx(7)
                ).apply {
                    topMargin = dpToPx(9)
                }
            }

            val itemContainer = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                addView(row)
                addView(progressBar)
            }

            binding.categoryBreakdownContainer.addView(
                itemContainer,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dpToPx(18)
                }
            )
        }
    }

    private fun showFinancialInsight(
        income: Double,
        expenses: Double,
        savings: Double,
        savingsPercentage: Int
    ) {
        val insight = when {
            income <= 0 && expenses <= 0 ->
                "No transactions recorded this month. Start adding your income and expenses to see your financial performance."

            income <= 0 ->
                "You have recorded expenses but no income this month. Keep tracking your transactions to understand your spending."

            savings < 0 ->
                "Your expenses are higher than your income this month. Review your spending categories and try to reduce unnecessary expenses."

            savingsPercentage >= 50 ->
                "Excellent! You are retaining $savingsPercentage% of your income. Keep maintaining this healthy saving habit."

            savingsPercentage >= 20 ->
                "Good progress! You are saving ${formatCurrency(savings)} this month. Continue monitoring your expenses to improve your savings."

            else ->
                "You are retaining only $savingsPercentage% of your income. Review your spending categories and look for opportunities to save more."
        }

        binding.tvFinancialInsight.text = insight
    }

    private fun showEmptyAnalytics() {
        binding.tvTotalIncome.text = formatCurrency(0.0)
        binding.tvTotalExpenses.text = formatCurrency(0.0)
        binding.tvNetSavings.text = formatCurrency(0.0)

        binding.tvSavingsPercentage.text = "0% of your income retained"
        binding.tvExpenseRatio.text = "You spent 0% of your total income."

        binding.progressSavings.progress = 0
        binding.progressIncome.progress = 0
        binding.progressExpenses.progress = 0

        binding.categoryBreakdownContainer.removeAllViews()
        binding.tvNoCategoryData.visibility = View.VISIBLE
    }

    private fun formatCurrency(amount: Double): String {
        return "Rs. ${currencyFormat.format(amount)}"
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
