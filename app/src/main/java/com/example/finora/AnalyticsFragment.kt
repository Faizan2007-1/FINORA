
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
    private val currencyFormat = NumberFormat.getNumberInstance(Locale.US)

    private data class MonthlyExpense(
        val year: Int,
        val month: Int,
        val amount: Double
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

        val userId = FirebaseAuth.getInstance().currentUser?.uid

        if (userId == null) {
            showEmptyAnalytics()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.getTransactions(userId)
                    .catch {
                        showEmptyAnalytics()
                    }
                    .collect { transactions ->
                        calculateAnalytics(transactions)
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
            .filter { it.type.equals("income", ignoreCase = true) }
            .sumOf { it.amount }

        val expenses = monthlyTransactions
            .filter { it.type.equals("expense", ignoreCase = true) }
            .sumOf { it.amount }

        val savings = income - expenses

        binding.tvSelectedMonth.text =
            SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date())

        binding.tvTotalIncome.text = formatCurrency(income)
        binding.tvTotalExpenses.text = formatCurrency(expenses)
        binding.tvNetSavings.text = formatCurrency(savings)

        val savingsPercentage = if (income > 0) {
            ((savings / income) * 100).toInt()
        } else {
            0
        }

        binding.tvSavingsPercentage.text =
            "$savingsPercentage% of your income retained"

        binding.progressSavings.progress =
            savingsPercentage.coerceIn(0, 100)

        // Income vs Expenses Donut Chart

        val total = income + expenses

        binding.analyticsIncomeExpenseChart.updateCategoryData(
            labels = listOf("Income", "Expenses"),
            amounts = listOf(income, expenses),
            total = total
        )

        val incomePercentage = if (total > 0) {
            ((income / total) * 100).toInt()
        } else {
            0
        }

        val expensePercentage = if (total > 0) {
            ((expenses / total) * 100).toInt()
        } else {
            0
        }

        binding.tvExpenseRatio.text =
            if (total > 0) {
                "Income: $incomePercentage%  •  Expenses: $expensePercentage%"
            } else {
                "No income or expenses recorded this month"
            }

        showCategoryBreakdown(monthlyTransactions)
        showFinancialInsight(income, expenses, savings)
        showBudgetPrediction(transactions)
    }

    private fun showCategoryBreakdown(transactions: List<Transaction>) {

        binding.categoryBreakdownContainer.removeAllViews()

        val categoryExpenses = transactions
            .filter { it.type.equals("expense", ignoreCase = true) }
            .groupBy { it.category.ifBlank { "Other" } }
            .mapValues { entry ->
                entry.value.sumOf { it.amount }
            }
            .toList()
            .sortedByDescending { it.second }

        if (categoryExpenses.isEmpty()) {
            binding.analyticsCategoryChart.updateCategoryData(
                emptyList(),
                emptyList(),
                0.0
            )

            binding.tvNoCategoryData.visibility = View.VISIBLE
            return
        }

        binding.tvNoCategoryData.visibility = View.GONE

        val totalExpenses = categoryExpenses.sumOf { it.second }

        // Category Spending Donut Chart

        binding.analyticsCategoryChart.updateCategoryData(
            labels = categoryExpenses.map { it.first },
            amounts = categoryExpenses.map { it.second },
            total = totalExpenses
        )

        categoryExpenses.forEach { (category, amount) ->

            val percentage = if (totalExpenses > 0) {
                ((amount / totalExpenses) * 100).toInt()
            } else {
                0
            }

            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dpToPx(8), 0, dpToPx(8))
            }

            val heading = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val categoryText = TextView(requireContext()).apply {
                text = CategoryIconHelper.getCategoryDisplay(category)
                textSize = 14f
                setTextColor(Color.WHITE)

                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            val amountText = TextView(requireContext()).apply {
                text = "${formatCurrency(amount)} ($percentage%)"
                textSize = 13f
                setTextColor(Color.parseColor("#36D6A5"))
            }

            heading.addView(categoryText)
            heading.addView(amountText)

            val progress = ProgressBar(
                requireContext(),
                null,
                android.R.attr.progressBarStyleHorizontal
            ).apply {
                max = 100
                this.progress = percentage

                progressTintList =
                    android.content.res.ColorStateList.valueOf(
                        Color.parseColor("#36D6A5")
                    )

                progressBackgroundTintList =
                    android.content.res.ColorStateList.valueOf(
                        Color.parseColor("#263244")
                    )

                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dpToPx(7)
                ).apply {
                    topMargin = dpToPx(8)
                }
            }

            row.addView(heading)
            row.addView(progress)

            binding.categoryBreakdownContainer.addView(row)
        }
    }

    private fun showFinancialInsight(
        income: Double,
        expenses: Double,
        savings: Double
    ) {

        val message = when {
            income == 0.0 && expenses == 0.0 ->
                "Start recording your income and expenses to receive financial insights."

            income == 0.0 ->
                "You have recorded expenses but no income. Add your income to understand your financial position."

            expenses > income ->
                "Your expenses are higher than your income. Review unnecessary spending and adjust your budget."

            savings > 0 ->
                "Good progress! You saved ${formatCurrency(savings)} this month. Keep maintaining this spending discipline."

            else ->
                "Your income and expenses are equal. Try reducing expenses to build savings."
        }

        binding.tvFinancialInsight.text = message
    }

    private fun showBudgetPrediction(transactions: List<Transaction>) {

        val monthlyExpenses = mutableListOf<MonthlyExpense>()

        for (offset in 1..3) {

            val monthCalendar = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -offset)
            }

            val targetMonth = monthCalendar.get(Calendar.MONTH)
            val targetYear = monthCalendar.get(Calendar.YEAR)

            val amount = transactions
                .filter { it.type.equals("expense", ignoreCase = true) }
                .filter { transaction ->
                    val transactionCalendar = Calendar.getInstance().apply {
                        timeInMillis = transaction.date
                    }

                    transactionCalendar.get(Calendar.MONTH) == targetMonth &&
                            transactionCalendar.get(Calendar.YEAR) == targetYear
                }
                .sumOf { it.amount }

            monthlyExpenses.add(
                MonthlyExpense(
                    year = targetYear,
                    month = targetMonth,
                    amount = amount
                )
            )
        }

        monthlyExpenses.reverse()

        val availableMonths = monthlyExpenses.filter {
            it.amount > 0.0
        }

        if (availableMonths.size < 2) {
            showPredictionUnavailable()
            return
        }

        val weights = when (availableMonths.size) {
            2 -> listOf(1.0, 2.0)
            else -> listOf(1.0, 2.0, 3.0)
        }

        var weightedTotal = 0.0
        var totalWeight = 0.0

        availableMonths.forEachIndexed { index, month ->
            weightedTotal += month.amount * weights[index]
            totalWeight += weights[index]
        }

        val weightedAverage = weightedTotal / totalWeight

        val firstExpense = availableMonths.first().amount
        val lastExpense = availableMonths.last().amount

        val trendPercentage = if (firstExpense > 0.0) {
            ((lastExpense - firstExpense) / firstExpense) * 100.0
        } else {
            0.0
        }

        val limitedTrend = trendPercentage.coerceIn(-20.0, 20.0)

        val predictedExpense =
            (weightedAverage * (1 + limitedTrend / 100.0))
                .coerceAtLeast(0.0)

        val nextMonthCalendar = Calendar.getInstance().apply {
            add(Calendar.MONTH, 1)
        }

        val nextMonthName = SimpleDateFormat(
            "MMMM yyyy",
            Locale.getDefault()
        ).format(nextMonthCalendar.time)

        binding.tvPredictionAmount.text =
            formatCurrency(predictedExpense)

        binding.tvPredictionLabel.text =
            "Predicted expenses for $nextMonthName"

        val trendMessage = when {
            trendPercentage > 5 ->
                "Your expenses are increasing. Consider reducing non-essential spending."

            trendPercentage < -5 ->
                "Your expenses are decreasing. Keep following your current spending habits."

            else ->
                "Your spending is relatively stable."
        }

        binding.tvPredictionTrend.text = trendMessage

        binding.tvPredictionInsight.text =
            "Estimate based on ${availableMonths.size} completed months of expense history. " +
                    "The model gives more importance to recent spending and adjusts for the trend."
    }

    private fun showPredictionUnavailable() {

        binding.tvPredictionAmount.text = "Rs. --"

        binding.tvPredictionLabel.text =
            "Predicted monthly expenses"

        binding.tvPredictionTrend.text =
            "More spending data needed"

        binding.tvPredictionInsight.text =
            "Record expenses for at least 2 completed months to generate a personalized prediction."
    }

    private fun showEmptyAnalytics() {

        binding.tvSelectedMonth.text =
            SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date())

        binding.tvTotalIncome.text = formatCurrency(0.0)
        binding.tvTotalExpenses.text = formatCurrency(0.0)
        binding.tvNetSavings.text = formatCurrency(0.0)

        binding.tvSavingsPercentage.text = "0% of your income retained"
        binding.progressSavings.progress = 0

        binding.analyticsIncomeExpenseChart.updateCategoryData(
            emptyList(),
            emptyList(),
            0.0
        )

        binding.tvExpenseRatio.text = "No financial data available"

        binding.analyticsCategoryChart.updateCategoryData(
            emptyList(),
            emptyList(),
            0.0
        )

        binding.categoryBreakdownContainer.removeAllViews()
        binding.tvNoCategoryData.visibility = View.VISIBLE

        binding.tvFinancialInsight.text =
            "Start adding transactions to see your financial insights."

        showPredictionUnavailable()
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
