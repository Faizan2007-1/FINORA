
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
import android.content.res.ColorStateList
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.finora.data.model.Transaction
import com.example.finora.data.repository.TransactionRepositoryImpl
import com.example.finora.databinding.FragmentSmartInsightsBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class SmartInsightsFragment : Fragment() {

    private var _binding: FragmentSmartInsightsBinding? = null
    private val binding get() = _binding!!

    private val transactionRepository = TransactionRepositoryImpl()

    private val chartColors = intArrayOf(
        Color.rgb(54, 214, 165),
        Color.rgb(79, 172, 254),
        Color.rgb(170, 120, 255),
        Color.rgb(255, 174, 82),
        Color.rgb(255, 113, 133),
        Color.rgb(255, 211, 92)
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSmartInsightsBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        observeTransactions()
    }

    private fun observeTransactions() {

        val userId = FirebaseAuth.getInstance().currentUser?.uid

        if (userId.isNullOrBlank()) {
            showEmptyInsights()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {

            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {

                transactionRepository.getTransactions(userId).collect { transactions ->

                    val monthlyTransactions = transactions.filter {
                        isCurrentMonth(it.date)
                    }

                    updateInsights(monthlyTransactions)
                }
            }
        }
    }

    private fun isCurrentMonth(timestamp: Long): Boolean {

        val transactionCalendar = Calendar.getInstance().apply {
            timeInMillis = timestamp
        }

        val currentCalendar = Calendar.getInstance()

        return transactionCalendar.get(Calendar.YEAR) ==
                currentCalendar.get(Calendar.YEAR) &&
                transactionCalendar.get(Calendar.MONTH) ==
                currentCalendar.get(Calendar.MONTH)
    }

    private fun updateInsights(transactions: List<Transaction>) {

        val expenses = transactions.filter {
            it.type.equals("Expense", ignoreCase = true)
        }

        val incomes = transactions.filter {
            it.type.equals("Income", ignoreCase = true)
        }

        val totalExpenses = expenses.sumOf { it.amount }
        val totalIncome = incomes.sumOf { it.amount }

        binding.tvInsightsTotalSpending.text = formatAmount(totalExpenses)

        updateFinancialHealth(totalIncome, totalExpenses)

        updateSpendingChart(expenses, totalExpenses)

        updateCategoryBreakdown(expenses, totalExpenses)

        updateRecommendations(
            totalIncome,
            totalExpenses,
            expenses
        )
    }

    private fun updateFinancialHealth(
        totalIncome: Double,
        totalExpenses: Double
    ) {

        if (totalIncome <= 0.0) {

            binding.tvHealthStatus.text = "Add Income"
            binding.tvHealthScore.text = "--/100"

            binding.tvHealthDescription.text =
                "Add your monthly income to calculate your savings health."

            binding.progressHealth.progress = 0

            return
        }

        val savingsRate =
            ((totalIncome - totalExpenses) / totalIncome) * 100.0

        val score = savingsRate.coerceIn(0.0, 100.0).toInt()

        val status: String
        val description: String

        when {
            score >= 30 -> {
                status = "Excellent"
                description = "You are maintaining a healthy savings rate."
            }

            score >= 15 -> {
                status = "Good"
                description = "Your savings are moving in a positive direction."
            }

            score > 0 -> {
                status = "Fair"
                description = "Try to increase your monthly savings."
            }

            else -> {
                status = "Needs Attention"
                description = "Your expenses are equal to or greater than your income."
            }
        }

        binding.tvHealthStatus.text = status
        binding.tvHealthScore.text = "$score/100"
        binding.tvHealthDescription.text = description
        binding.progressHealth.progress = score
    }

    private fun updateSpendingChart(
        expenses: List<Transaction>,
        totalExpenses: Double
    ) {

        val groupedCategories = expenses
            .filter { it.amount > 0.0 }
            .groupBy {
                it.category.trim().ifBlank { "Other" }
            }
            .mapValues { entry ->
                entry.value.sumOf { it.amount }
            }
            .filterValues { it > 0.0 }
            .toList()
            .sortedByDescending { it.second }

        val topCategories = groupedCategories.take(5)
        val remainingCategories = groupedCategories.drop(5)

        val labels = topCategories.map { it.first }.toMutableList()
        val amounts = topCategories.map { it.second }.toMutableList()

        val otherAmount = remainingCategories.sumOf { it.second }

        if (otherAmount > 0.0) {
            labels.add("Other")
            amounts.add(otherAmount)
        }

        binding.insightsSpendingChart.updateCategoryData(
            labels,
            amounts,
            totalExpenses
        )
    }

    private fun updateCategoryBreakdown(
        expenses: List<Transaction>,
        totalExpenses: Double
    ) {

        val container = binding.layoutCategoryBreakdown
        container.removeAllViews()

        val categories = expenses
            .filter { it.amount > 0.0 }
            .groupBy {
                it.category.trim().ifBlank { "Other" }
            }
            .mapValues { entry ->
                entry.value.sumOf { it.amount }
            }
            .filterValues { it > 0.0 }
            .toList()
            .sortedByDescending { it.second }

        if (categories.isEmpty()) {

            val emptyText = TextView(requireContext()).apply {
                text = "No expense records for this month yet."
                setTextColor(Color.rgb(129, 144, 170))
                textSize = 13f
                setPadding(0, dp(10), 0, dp(10))
            }

            container.addView(emptyText)
            return
        }

        categories.forEachIndexed { index, category ->

            val name = category.first
            val amount = category.second

            val percentage = if (totalExpenses > 0.0) {
                (amount / totalExpenses * 100.0).toInt()
            } else {
                0
            }

            val color = chartColors[index % chartColors.size]

            val categoryRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val colorDot = View(requireContext()).apply {
                backgroundTintList = ColorStateList.valueOf(color)
            }

            categoryRow.addView(
                colorDot,
                LinearLayout.LayoutParams(dp(9), dp(9))
            )

            val categoryName = TextView(requireContext()).apply {
                text = name
                setTextColor(Color.WHITE)
                textSize = 13f
                maxLines = 1
            }

            val nameParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                marginStart = dp(10)
            }

            categoryRow.addView(categoryName, nameParams)

            val amountText = TextView(requireContext()).apply {
                text = formatAmount(amount)
                setTextColor(Color.WHITE)
                textSize = 12f
            }

            categoryRow.addView(amountText)

            container.addView(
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
                dp(6)
            ).apply {
                topMargin = dp(9)
                bottomMargin = dp(16)
            }

            container.addView(progressBar, progressParams)
        }
    }

    private fun updateRecommendations(
        totalIncome: Double,
        totalExpenses: Double,
        expenses: List<Transaction>
    ) {

        val highestCategory = expenses
            .groupBy {
                it.category.trim().ifBlank { "Other" }
            }
            .mapValues { entry ->
                entry.value.sumOf { it.amount }
            }
            .maxByOrNull { it.value }

        if (highestCategory == null || highestCategory.value <= 0.0) {

            binding.tvRecommendationOneTitle.text =
                "✦ Start tracking your expenses"

            binding.tvRecommendationOneDescription.text =
                "Add your daily expenses to discover your biggest spending categories."

        } else {

            val categoryName = highestCategory.key
            val categoryAmount = highestCategory.value

            val percentage = if (totalExpenses > 0.0) {
                (categoryAmount / totalExpenses * 100.0).toInt()
            } else {
                0
            }

            binding.tvRecommendationOneTitle.text =
                "✦ Review your $categoryName spending"

            binding.tvRecommendationOneDescription.text =
                "$categoryName is your highest spending category at " +
                        "${formatAmount(categoryAmount)} ($percentage% of expenses). " +
                        "Review this category to identify possible savings."
        }

        when {
            totalIncome <= 0.0 -> {

                binding.tvRecommendationTwoTitle.text =
                    "✦ Record your income"

                binding.tvRecommendationTwoDescription.text =
                    "Add your monthly income to understand your savings rate and financial health."
            }

            totalExpenses > totalIncome -> {

                binding.tvRecommendationTwoTitle.text =
                    "⚠ Expenses exceed income"

                binding.tvRecommendationTwoDescription.text =
                    "You have spent ${formatAmount(totalExpenses - totalIncome)} " +
                            "more than your recorded income. Review non-essential expenses."
            }

            else -> {

                val savings = totalIncome - totalExpenses

                val savingsRate =
                    (savings / totalIncome * 100.0).toInt()

                binding.tvRecommendationTwoTitle.text =
                    "✦ Keep building your savings"

                binding.tvRecommendationTwoDescription.text =
                    "You have ${formatAmount(savings)} remaining from your recorded income. " +
                            "Your current savings rate is $savingsRate%."
            }
        }
    }

    private fun showEmptyInsights() {

        binding.tvInsightsTotalSpending.text = formatAmount(0.0)

        binding.tvHealthStatus.text = "Add Income"
        binding.tvHealthScore.text = "--/100"

        binding.tvHealthDescription.text =
            "Sign in and record your income to calculate your financial health."

        binding.progressHealth.progress = 0

        binding.insightsSpendingChart.updateCategoryData(
            emptyList(),
            emptyList(),
            0.0
        )

        binding.layoutCategoryBreakdown.removeAllViews()

        binding.tvRecommendationOneTitle.text =
            "✦ Start tracking your expenses"

        binding.tvRecommendationOneDescription.text =
            "Add your expenses to receive personalized spending insights."

        binding.tvRecommendationTwoTitle.text =
            "✦ Record your income"

        binding.tvRecommendationTwoDescription.text =
            "Your financial health and savings recommendations will appear here."
    }

    private fun formatAmount(amount: Double): String {
        return "Rs. " + String.format(
            Locale.US,
            "%,.0f",
            amount
        )
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
