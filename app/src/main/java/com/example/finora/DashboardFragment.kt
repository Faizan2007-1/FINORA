
package com.example.finora

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import coil.load
import coil.transform.CircleCropTransformation
import com.example.finora.data.model.Transaction
import com.example.finora.data.repository.AuthRepositoryImpl
import com.example.finora.data.repository.TransactionRepositoryImpl
import com.example.finora.databinding.FragmentDashboardBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private val authRepository = AuthRepositoryImpl()
    private val transactionRepository = TransactionRepositoryImpl()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        observeUserProfile()
        observeTransactions()

        binding.btnAddIncome.setOnClickListener {
            val bundle = Bundle().apply {
                putString("transactionType", "Income")
            }

            findNavController().navigate(
                R.id.addTransactionFragment,
                bundle
            )
        }

        binding.btnAddExpense.setOnClickListener {
            val bundle = Bundle().apply {
                putString("transactionType", "Expense")
            }

            findNavController().navigate(
                R.id.addTransactionFragment,
                bundle
            )
        }

        binding.btnExploreFeatures.setOnClickListener {
            findNavController().navigate(
                R.id.featuresFragment
            )
        }

        binding.ivProfile.setOnClickListener {
            findNavController().navigate(
                R.id.profileFragment
            )
        }
    }

    private fun observeUserProfile() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {
                authRepository.currentUser.collect { profile ->

                    val userName = profile?.fullName
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }

                    binding.tvUserName.text = userName ?: "Your Name"

                    val photoUrl = profile?.photoUrl.orEmpty()

                    if (photoUrl.isNotBlank()) {

                        binding.ivProfile.setPadding(0, 0, 0, 0)

                        binding.ivProfile.load(photoUrl) {
                            crossfade(true)
                            transformations(
                                CircleCropTransformation()
                            )

                            listener(
                                onError = { _, _ ->
                                    binding.ivProfile.setImageResource(
                                        R.drawable.ic_profile_user
                                    )
                                    binding.ivProfile.setPadding(
                                        13, 13, 13, 13
                                    )
                                }
                            )
                        }

                    } else {

                        binding.ivProfile.setImageResource(
                            R.drawable.ic_profile_user
                        )

                        binding.ivProfile.setPadding(
                            13, 13, 13, 13
                        )
                    }
                }
            }
        }
    }

    private fun observeTransactions() {
        val userId = FirebaseAuth.getInstance()
            .currentUser?.uid ?: return

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {
                transactionRepository.getTransactions(userId).collect { transactions ->
                    updateDashboard(transactions)
                }
            }
        }
    }

    private fun updateDashboard(
        transactions: List<Transaction>
    ) {

        val totalIncome = transactions
            .filter {
                it.type.equals("Income", ignoreCase = true)
            }
            .sumOf { it.amount }

        val totalExpenses = transactions
            .filter {
                it.type.equals("Expense", ignoreCase = true)
            }
            .sumOf { it.amount }

        val balance = totalIncome - totalExpenses

        binding.tvTotalBalance.text = formatAmount(balance)
        binding.tvTotalIncome.text = formatAmount(totalIncome)
        binding.tvTotalExpenses.text = formatAmount(totalExpenses)

        val currentCalendar = Calendar.getInstance()

        val monthlyTransactions = transactions.filter {
            isSameMonth(it.date, currentCalendar)
        }

        val monthlyExpenses = monthlyTransactions
            .filter {
                it.type.equals("Expense", ignoreCase = true)
            }
            .sumOf { it.amount }

        binding.tvMonthlyExpenses.text = formatAmount(monthlyExpenses)

        updateCategorySpendingChart(monthlyTransactions)

        showRecentTransactions(
            transactions.take(5)
        )
    }

    private fun updateCategorySpendingChart(
        transactions: List<Transaction>
    ) {

        val categoryTotals = transactions
            .filter {
                it.type.equals("Expense", ignoreCase = true)
            }
            .groupBy {
                it.category.trim().ifBlank {
                    "Other"
                }
            }
            .mapValues { (_, categoryTransactions) ->
                categoryTransactions.sumOf { it.amount }
            }
            .filterValues { it > 0.0 }
            .toList()
            .sortedByDescending { it.second }

        val topCategories = categoryTotals.take(5)

        val otherAmount = categoryTotals
            .drop(5)
            .sumOf { it.second }

        val chartCategories = topCategories.toMutableList()

        if (otherAmount > 0.0) {
            chartCategories.add(
                "Other" to otherAmount
            )
        }

        val labels = chartCategories.map { it.first }
        val amounts = chartCategories.map { it.second }
        val total = amounts.sum()

        binding.spendingChart.updateCategoryData(
            labels,
            amounts,
            total
        )
    }

    private fun isSameMonth(
        timestamp: Long,
        currentCalendar: Calendar
    ): Boolean {

        val transactionCalendar = Calendar.getInstance().apply {
            timeInMillis = timestamp
        }

        return transactionCalendar.get(Calendar.YEAR) ==
                currentCalendar.get(Calendar.YEAR) &&
                transactionCalendar.get(Calendar.MONTH) ==
                currentCalendar.get(Calendar.MONTH)
    }

    private fun showRecentTransactions(
        transactions: List<Transaction>
    ) {

        binding.layoutRecentTransactions.removeAllViews()

        if (transactions.isEmpty()) {

            val emptyText = TextView(requireContext()).apply {
                text = "No transactions yet"
                setTextColor(Color.parseColor("#8190AA"))
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(12, 24, 12, 24)
            }

            binding.layoutRecentTransactions.addView(emptyText)
            return
        }

        transactions.forEachIndexed { index, transaction ->

            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(14), dp(14), dp(14))
                setBackgroundResource(R.drawable.bg_surface_card)

                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )

                params.topMargin = if (index == 0) 0 else dp(9)
                layoutParams = params
            }

            val details = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL

                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            val title = TextView(requireContext()).apply {
                text = transaction.title.ifBlank {
                    transaction.category.ifBlank {
                        "Transaction"
                    }
                }

                setTextColor(Color.WHITE)
                textSize = 14f
                setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )
            }

            val category = TextView(requireContext()).apply {
                text = CategoryIconHelper.getCategoryDisplay(
                    transaction.category
                )

                setTextColor(Color.parseColor("#36D6A5"))
                textSize = 12f
                setPadding(0, dp(4), 0, 0)
            }

            val date = TextView(requireContext()).apply {
                text = SimpleDateFormat(
                    "dd MMM yyyy · hh:mm a",
                    Locale.getDefault()
                ).format(Date(transaction.date))

                setTextColor(Color.parseColor("#8190AA"))
                textSize = 11f
                setPadding(0, dp(4), 0, 0)
            }

            details.addView(title)
            details.addView(category)
            details.addView(date)

            val isIncome = transaction.type.equals(
                "Income",
                ignoreCase = true
            )

            val amount = TextView(requireContext()).apply {
                val sign = if (isIncome) "+ " else "- "
                text = sign + formatAmount(transaction.amount)

                setTextColor(
                    Color.parseColor(
                        if (isIncome) "#36D6A5" else "#FF7185"
                    )
                )

                textSize = 13f
                setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )
            }

            row.addView(details)
            row.addView(amount)

            binding.layoutRecentTransactions.addView(row)
        }
    }

    private fun formatAmount(amount: Double): String {
        return "Rs. " + String.format(
            Locale.US,
            "%,.0f",
            amount
        )
    }

    private fun dp(value: Int): Int {
        return (
                value * resources.displayMetrics.density
                ).toInt()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
