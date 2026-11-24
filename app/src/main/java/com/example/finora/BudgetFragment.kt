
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
import com.example.finora.databinding.FragmentBudgetBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class BudgetFragment : Fragment() {

    private var _binding: FragmentBudgetBinding? = null
    private val binding get() = _binding!!

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val repository = TransactionRepositoryImpl()

    private val numberFormat = DecimalFormat("#,##0.##")

    private var monthlyBudget = 0.0
    private var monthlyExpenses = 0.0

    private val categoryColors = listOf(
        Color.rgb(54, 214, 165),
        Color.rgb(255, 180, 92),
        Color.rgb(88, 166, 255),
        Color.rgb(181, 139, 255),
        Color.rgb(255, 137, 146),
        Color.rgb(70, 190, 190)
    )

    private fun currentMonthKey(): String {
        return SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBudgetBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val userId = auth.currentUser?.uid

        if (userId == null) {
            binding.tvBudgetInsightTitle.text = "Login Required"
            binding.tvBudgetInsight.text =
                "Please login to manage your monthly budget."
            binding.btnSaveBudget.isEnabled = false
            return
        }

        binding.btnSaveBudget.setOnClickListener {
            saveMonthlyBudget(userId)
        }

        loadMonthlyBudget(userId)
        observeTransactions(userId)
    }

    private fun loadMonthlyBudget(userId: String) {
        firestore.collection("users")
            .document(userId)
            .collection("budgets")
            .document(currentMonthKey())
            .get()
            .addOnSuccessListener { document ->

                if (_binding == null) return@addOnSuccessListener

                monthlyBudget = document.getDouble("amount") ?: 0.0

                if (monthlyBudget > 0) {
                    binding.etMonthlyBudget.setText(
                        numberFormat.format(monthlyBudget)
                    )
                }

                updateBudgetSummary()
            }
            .addOnFailureListener {

                if (_binding != null) {
                    binding.tvBudgetMessage.text =
                        "Unable to load saved budget. Please check your connection."
                    binding.tvBudgetMessage.setTextColor(Color.RED)
                }
            }
    }

    private fun saveMonthlyBudget(userId: String) {

        val enteredAmount = binding.etMonthlyBudget.text
            .toString()
            .trim()
            .toDoubleOrNull()

        if (enteredAmount == null ||
            enteredAmount <= 0 ||
            enteredAmount.isNaN() ||
            enteredAmount.isInfinite()
        ) {
            binding.etMonthlyBudget.error = "Enter a valid budget amount"
            return
        }

        binding.btnSaveBudget.isEnabled = false
        binding.tvBudgetMessage.text = "Saving budget..."
        binding.tvBudgetMessage.setTextColor(Color.LTGRAY)

        val budgetData = hashMapOf(
            "amount" to enteredAmount,
            "month" to currentMonthKey(),
            "updatedAt" to System.currentTimeMillis()
        )

        firestore.collection("users")
            .document(userId)
            .collection("budgets")
            .document(currentMonthKey())
            .set(budgetData)
            .addOnSuccessListener {

                if (_binding == null) return@addOnSuccessListener

                monthlyBudget = enteredAmount
                binding.btnSaveBudget.isEnabled = true
                binding.tvBudgetMessage.text =
                    "Monthly budget saved successfully!"
                binding.tvBudgetMessage.setTextColor(
                    Color.rgb(54, 214, 165)
                )

                updateBudgetSummary()
            }
            .addOnFailureListener {

                if (_binding == null) return@addOnFailureListener

                binding.btnSaveBudget.isEnabled = true
                binding.tvBudgetMessage.text =
                    "Could not save budget. Please try again."
                binding.tvBudgetMessage.setTextColor(Color.RED)
            }
    }

    private fun observeTransactions(userId: String) {

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {

                repository.getTransactions(userId)
                    .catch {

                        if (_binding != null) {
                            binding.tvBudgetInsightTitle.text =
                                "Unable to Load Spending"
                            binding.tvBudgetInsight.text =
                                "Please check your internet connection."
                        }
                    }
                    .collect { transactions ->

                        val calendar = Calendar.getInstance()
                        val currentMonth = calendar.get(Calendar.MONTH)
                        val currentYear = calendar.get(Calendar.YEAR)

                        val currentMonthTransactions = transactions.filter {
                            val transactionCalendar =
                                Calendar.getInstance().apply {
                                    timeInMillis = it.date
                                }

                            transactionCalendar.get(Calendar.MONTH) == currentMonth &&
                                    transactionCalendar.get(Calendar.YEAR) == currentYear
                        }

                        val expenseTransactions =
                            currentMonthTransactions.filter {
                                it.type.equals("Expense", ignoreCase = true)
                            }

                        monthlyExpenses =
                            expenseTransactions.sumOf { it.amount }

                        showCategorySpending(expenseTransactions)
                        updateBudgetSummary()
                    }
            }
        }
    }

    private fun updateBudgetSummary() {

        val remaining = monthlyBudget - monthlyExpenses

        binding.tvBudgetAmount.text = formatAmount(monthlyBudget)
        binding.tvBudgetSpent.text = formatAmount(monthlyExpenses)

        binding.tvBudgetRemaining.text =
            formatAmount(remaining)

        val usagePercentage = if (monthlyBudget > 0) {
            (monthlyExpenses / monthlyBudget * 100).toInt()
        } else {
            0
        }

        binding.progressMonthlyBudget.progress =
            usagePercentage.coerceIn(0, 100)

        binding.tvBudgetUsage.text =
            "$usagePercentage% of your monthly budget used"

        when {

            monthlyBudget <= 0 -> {
                binding.tvBudgetRemaining.setTextColor(
                    Color.rgb(54, 214, 165)
                )

                binding.tvBudgetInsightTitle.text = "✦ Set Your Budget"
                binding.tvBudgetInsight.text =
                    "Enter your monthly budget above to track spending and see how much money remains."
            }

            monthlyExpenses > monthlyBudget -> {
                binding.tvBudgetRemaining.setTextColor(Color.RED)

                binding.progressMonthlyBudget.progressTintList =
                    ColorStateList.valueOf(Color.RED)

                binding.tvBudgetInsightTitle.text =
                    "✦ Budget Exceeded!"

                binding.tvBudgetInsight.text =
                    "You have exceeded your monthly budget by " +
                            "${formatAmount(monthlyExpenses - monthlyBudget)}. " +
                            "Consider reducing unnecessary expenses."
            }

            usagePercentage >= 80 -> {
                binding.tvBudgetRemaining.setTextColor(
                    Color.rgb(255, 180, 92)
                )

                binding.progressMonthlyBudget.progressTintList =
                    ColorStateList.valueOf(Color.rgb(255, 180, 92))

                binding.tvBudgetInsightTitle.text =
                    "✦ Budget Almost Used"

                binding.tvBudgetInsight.text =
                    "You have used $usagePercentage% of your monthly budget. " +
                            "Only ${formatAmount(remaining)} remains. " +
                            "Be careful with additional spending."
            }

            else -> {
                binding.tvBudgetRemaining.setTextColor(
                    Color.rgb(54, 214, 165)
                )

                binding.progressMonthlyBudget.progressTintList =
                    ColorStateList.valueOf(Color.WHITE)

                binding.tvBudgetInsightTitle.text =
                    "✦ Good Budget Progress!"

                binding.tvBudgetInsight.text =
                    "You have spent ${formatAmount(monthlyExpenses)} " +
                            "and still have ${formatAmount(remaining)} available. " +
                            "Keep managing your expenses wisely."
            }
        }
    }

    private fun showCategorySpending(
        expenses: List<Transaction>
    ) {

        binding.categoryBudgetContainer.removeAllViews()

        if (expenses.isEmpty()) {
            binding.tvNoBudgetCategories.visibility = View.VISIBLE
            binding.categoryBudgetContainer.addView(
                binding.tvNoBudgetCategories
            )
            return
        }

        binding.tvNoBudgetCategories.visibility = View.GONE

        val categories = expenses
            .groupBy { it.category.ifBlank { "Other" } }
            .mapValues { entry ->
                entry.value.sumOf { it.amount }
            }
            .toList()
            .sortedByDescending { it.second }

        categories.forEachIndexed { index, category ->

            val categoryName = category.first
            val amount = category.second

            val percentage = if (monthlyExpenses > 0) {
                (amount / monthlyExpenses * 100).toInt()
            } else {
                0
            }

            val color = categoryColors[index % categoryColors.size]

            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val name = TextView(requireContext()).apply {
                text = CategoryIconHelper.getCategoryDisplay(categoryName)
                textSize = 15f
                setTextColor(Color.WHITE)
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            val percent = TextView(requireContext()).apply {
                text = "$percentage%"
                textSize = 13f
                setTextColor(color)
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            row.addView(
                name,
                LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
            )

            row.addView(
                percent,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )

            binding.categoryBudgetContainer.addView(row)

            val amountText = TextView(requireContext()).apply {
                text = "${formatAmount(amount)} spent"
                setTextColor(Color.rgb(129, 144, 170))
                textSize = 12f
            }

            val amountParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dpToPx(8)
            }

            binding.categoryBudgetContainer.addView(
                amountText,
                amountParams
            )

            val progressBar = ProgressBar(
                requireContext(),
                null,
                android.R.attr.progressBarStyleHorizontal
            ).apply {
                max = 100
                progress = percentage.coerceIn(0, 100)
                progressTintList = ColorStateList.valueOf(color)
                progressBackgroundTintList =
                    ColorStateList.valueOf(Color.rgb(38, 55, 80))
            }

            val progressParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dpToPx(7)
            ).apply {
                topMargin = dpToPx(12)
            }

            binding.categoryBudgetContainer.addView(
                progressBar,
                progressParams
            )

            if (index != categories.lastIndex) {
                val spacer = View(requireContext())

                binding.categoryBudgetContainer.addView(
                    spacer,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dpToPx(20)
                    )
                )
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
