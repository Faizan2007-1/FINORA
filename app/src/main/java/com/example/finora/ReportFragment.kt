
package com.example.finora

import android.content.res.ColorStateList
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
import com.example.finora.databinding.FragmentReportBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ReportFragment : Fragment() {

    private var _binding: FragmentReportBinding? = null
    private val binding get() = _binding!!

    private val repository = TransactionRepositoryImpl()
    private val auth = FirebaseAuth.getInstance()

    private val numberFormat = DecimalFormat("#,##0.##")

    private val categoryColors = listOf(
        Color.rgb(54, 214, 165),
        Color.rgb(88, 166, 255),
        Color.rgb(181, 139, 255),
        Color.rgb(255, 203, 112),
        Color.rgb(255, 139, 139),
        Color.rgb(70, 190, 190)
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        loadMonthlyReport()
    }

    private fun loadMonthlyReport() {
        val userId = auth.currentUser?.uid

        if (userId == null) {
            binding.tvReportInsightTitle.text = "Login Required"
            binding.tvReportInsight.text =
                "Please login to view your monthly financial report."

            binding.reportSpendingChart.updateCategoryData(
                emptyList(),
                emptyList(),
                0.0
            )
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {

                repository.getTransactions(userId)
                    .catch {
                        binding.tvReportInsightTitle.text = "Unable to Load Report"
                        binding.tvReportInsight.text =
                            "Please check your internet connection and try again."
                    }
                    .collect { transactions ->
                        calculateReport(transactions)
                    }
            }
        }
    }

    private fun calculateReport(transactions: List<Transaction>) {

        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH)
        val currentYear = calendar.get(Calendar.YEAR)

        val monthTransactions = transactions.filter { transaction ->
            val transactionCalendar = Calendar.getInstance().apply {
                timeInMillis = transaction.date
            }

            transactionCalendar.get(Calendar.MONTH) == currentMonth &&
                    transactionCalendar.get(Calendar.YEAR) == currentYear
        }

        val income = monthTransactions
            .filter { it.type.equals("Income", ignoreCase = true) }
            .sumOf { it.amount }

        val expenses = monthTransactions
            .filter { it.type.equals("Expense", ignoreCase = true) }
            .sumOf { it.amount }

        val savings = income - expenses

        val savingsPercentage = if (income > 0) {
            (savings / income) * 100
        } else {
            0.0
        }

        binding.tvReportMonth.text =
            SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date())

        binding.tvReportIncome.text = formatAmount(income)
        binding.tvReportExpenses.text = formatAmount(expenses)
        binding.tvReportSavings.text = formatAmount(savings)

        binding.tvReportSavingsPercentage.text =
            "You saved ${numberFormat.format(savingsPercentage)}% of your income"

        showCategoryBreakdown(monthTransactions, expenses)
        showFinancialInsight(income, expenses, savings, savingsPercentage)
    }

    private fun showCategoryBreakdown(
        transactions: List<Transaction>,
        totalExpenses: Double
    ) {
        val expenseTransactions = transactions.filter {
            it.type.equals("Expense", ignoreCase = true)
        }

        binding.reportCategoryContainer.removeAllViews()

        if (expenseTransactions.isEmpty()) {

            binding.reportSpendingChart.updateCategoryData(
                emptyList(),
                emptyList(),
                0.0
            )

            binding.reportCategoryContainer.addView(binding.tvReportNoCategories)
            return
        }

        val categoryTotals = expenseTransactions
            .groupBy {
                it.category.ifBlank { "Other" }
            }
            .mapValues { entry ->
                entry.value.sumOf { it.amount }
            }
            .toList()
            .sortedByDescending { it.second }

        // Send actual Firebase expense data to the donut chart.
        binding.reportSpendingChart.updateCategoryData(
            categoryTotals.map { it.first },
            categoryTotals.map { it.second },
            totalExpenses
        )

        categoryTotals.forEachIndexed { index, category ->

            val categoryName = category.first
            val categoryAmount = category.second

            val percentage = if (totalExpenses > 0) {
                ((categoryAmount / totalExpenses) * 100).toInt()
            } else {
                0
            }

            val color = categoryColors[index % categoryColors.size]

            val categoryRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val nameView = TextView(requireContext()).apply {
                text = CategoryIconHelper.getCategoryDisplay(categoryName)
                setTextColor(Color.WHITE)
                textSize = 13f
            }

            val amountView = TextView(requireContext()).apply {
                text = formatAmount(categoryAmount)
                setTextColor(Color.WHITE)
                textSize = 13f
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            categoryRow.addView(
                nameView,
                LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
            )

            categoryRow.addView(
                amountView,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )

            binding.reportCategoryContainer.addView(
                categoryRow,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )

            val progressBar = ProgressBar(
                requireContext(),
                null,
                android.R.attr.progressBarStyleHorizontal
            ).apply {
                max = 100
                progress = percentage
                progressTintList = ColorStateList.valueOf(color)
                progressBackgroundTintList =
                    ColorStateList.valueOf(Color.rgb(38, 55, 80))
            }

            val progressParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dpToPx(7)
            ).apply {
                topMargin = dpToPx(9)
            }

            binding.reportCategoryContainer.addView(
                progressBar,
                progressParams
            )

            if (index != categoryTotals.lastIndex) {
                val spacer = View(requireContext())

                val spacerParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dpToPx(20)
                )

                binding.reportCategoryContainer.addView(
                    spacer,
                    spacerParams
                )
            }
        }
    }

    private fun showFinancialInsight(
        income: Double,
        expenses: Double,
        savings: Double,
        savingsPercentage: Double
    ) {
        when {
            income == 0.0 && expenses == 0.0 -> {
                binding.tvReportInsightTitle.text = "✦ Start Tracking"
                binding.tvReportInsight.text =
                    "You have not recorded any income or expenses this month. " +
                            "Add transactions to see your financial insights."
            }

            savings < 0 -> {
                binding.tvReportInsightTitle.text = "✦ Expenses Exceed Income"
                binding.tvReportInsight.text =
                    "Your expenses are higher than your income by " +
                            "${formatAmount(kotlin.math.abs(savings))}. " +
                            "Review your spending and try to reduce unnecessary expenses."
            }

            savings == 0.0 -> {
                binding.tvReportInsightTitle.text = "✦ Break-Even Month"
                binding.tvReportInsight.text =
                    "Your income and expenses are equal this month. " +
                            "Try to reduce some expenses to start building savings."
            }

            savingsPercentage >= 30 -> {
                binding.tvReportInsightTitle.text = "✦ Great Saving Progress!"
                binding.tvReportInsight.text =
                    "You saved ${numberFormat.format(savingsPercentage)}% of your income. " +
                            "Your savings are ${formatAmount(savings)}. " +
                            "Keep maintaining this healthy financial habit."
            }

            else -> {
                binding.tvReportInsightTitle.text = "✦ Keep Improving!"
                binding.tvReportInsight.text =
                    "You saved ${formatAmount(savings)} this month. " +
                            "Your saving rate is ${numberFormat.format(savingsPercentage)}%. " +
                            "Try to reduce unnecessary spending to increase your savings."
            }
        }
    }

    private fun formatAmount(amount: Double): String {
        return "Rs. ${numberFormat.format(amount)}"
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
