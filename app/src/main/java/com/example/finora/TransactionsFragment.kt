
package com.example.finora

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.finora.data.model.Transaction
import com.example.finora.data.repository.TransactionRepositoryImpl
import com.example.finora.databinding.FragmentTransactionsBinding
import com.example.finora.databinding.ItemTransactionBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class TransactionsFragment : Fragment() {

    private var _binding: FragmentTransactionsBinding? = null
    private val binding get() = _binding!!

    private val repository = TransactionRepositoryImpl()

    private var allTransactions: List<Transaction> = emptyList()
    private var selectedFilter = "All"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTransactionsBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnAddTransaction.setOnClickListener {
            findNavController().navigate(R.id.addTransactionFragment)
        }

        binding.filterAll.setOnClickListener {
            selectFilter("All")
        }

        binding.filterIncome.setOnClickListener {
            selectFilter("Income")
        }

        binding.filterExpense.setOnClickListener {
            selectFilter("Expense")
        }

        binding.etSearchTransactions.addTextChangedListener(
            object : TextWatcher {
                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) = Unit

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    updateTransactions()
                }

                override fun afterTextChanged(s: Editable?) = Unit
            }
        )

        updateFilterStyles()
        loadTransactions()
    }

    private fun loadTransactions() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid

        if (userId == null) {
            Toast.makeText(
                requireContext(),
                "Please login to view transactions",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                repository.getTransactions(userId).collect { transactions ->
                    allTransactions = transactions
                    updateTransactions()
                }
            } catch (e: Exception) {
                if (isAdded) {
                    Toast.makeText(
                        requireContext(),
                        "Unable to load transactions: ${e.localizedMessage}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun selectFilter(filter: String) {
        selectedFilter = filter
        updateFilterStyles()
        updateTransactions()
    }

    private fun updateFilterStyles() {
        val activeBackground = R.drawable.bg_balance_card
        val inactiveBackground = R.drawable.bg_action_card

        binding.filterAll.setBackgroundResource(
            if (selectedFilter == "All") activeBackground else inactiveBackground
        )

        binding.filterIncome.setBackgroundResource(
            if (selectedFilter == "Income") activeBackground else inactiveBackground
        )

        binding.filterExpense.setBackgroundResource(
            if (selectedFilter == "Expense") activeBackground else inactiveBackground
        )

        binding.filterAll.setTextColor(
            Color.parseColor(
                if (selectedFilter == "All") "#FFFFFF" else "#8190AA"
            )
        )

        binding.filterIncome.setTextColor(
            Color.parseColor(
                if (selectedFilter == "Income") "#FFFFFF" else "#36D6A5"
            )
        )

        binding.filterExpense.setTextColor(
            Color.parseColor(
                if (selectedFilter == "Expense") "#FFFFFF" else "#FF7B85"
            )
        )
    }

    private fun updateTransactions() {
        val query = binding.etSearchTransactions.text
            .toString()
            .trim()
            .lowercase(Locale.getDefault())

        val filteredTransactions = allTransactions.filter { transaction ->

            val matchesFilter =
                selectedFilter == "All" || transaction.type == selectedFilter

            val title = transaction.title.ifBlank {
                transaction.category
            }

            val searchableText = listOf(
                title,
                transaction.category,
                transaction.note,
                transaction.type,
                formatDate(transaction.date)
            ).joinToString(" ").lowercase(Locale.getDefault())

            matchesFilter && searchableText.contains(query)
        }

        binding.transactionListContainer.removeAllViews()

        binding.tvTotalTransactions.text =
            filteredTransactions.size.toString()

        if (filteredTransactions.isEmpty()) {
            binding.transactionListContainer.visibility = View.GONE
            binding.tvEmptyTransactions.visibility = View.VISIBLE
        } else {
            binding.transactionListContainer.visibility = View.VISIBLE
            binding.tvEmptyTransactions.visibility = View.GONE

            filteredTransactions.forEach { transaction ->

                val itemBinding = ItemTransactionBinding.inflate(
                    layoutInflater,
                    binding.transactionListContainer,
                    false
                )

                val title = transaction.title.ifBlank {
                    transaction.category.ifBlank { "Transaction" }
                }

                itemBinding.tvTransactionTitle.text = title

                itemBinding.tvTransactionCategory.text =
                    CategoryIconHelper.getCategoryDisplay(
                        transaction.category
                    )

                itemBinding.tvTransactionDate.text =
                    formatDate(transaction.date)

                val amountText = String.format(
                    Locale.US,
                    "%,.0f",
                    transaction.amount
                )

                if (transaction.type == "Income") {
                    itemBinding.tvTransactionAmount.text =
                        "+ Rs. $amountText"

                    itemBinding.tvTransactionAmount.setTextColor(
                        Color.parseColor("#36D6A5")
                    )
                } else {
                    itemBinding.tvTransactionAmount.text =
                        "- Rs. $amountText"

                    itemBinding.tvTransactionAmount.setTextColor(
                        Color.parseColor("#FF7B85")
                    )
                }

                itemBinding.root.setOnClickListener {
                    openEditScreen(transaction)
                }

                itemBinding.root.setOnLongClickListener {
                    showDeleteConfirmation(transaction)
                    true
                }

                binding.transactionListContainer.addView(itemBinding.root)
            }
        }
    }

    private fun openEditScreen(transaction: Transaction) {
        val args = Bundle().apply {
            putString("transactionId", transaction.id)
            putDouble("transactionAmount", transaction.amount)
            putString("transactionCategory", transaction.category)
            putString("transactionType", transaction.type)
            putString("transactionNote", transaction.note)
            putLong("transactionDate", transaction.date)
            putLong("transactionCreatedAt", transaction.createdAt)
        }

        findNavController().navigate(
            R.id.addTransactionFragment,
            args
        )
    }

    private fun showDeleteConfirmation(transaction: Transaction) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Transaction")
            .setMessage(
                "Are you sure you want to permanently delete this transaction?"
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                deleteTransaction(transaction)
            }
            .show()
    }

    private fun deleteTransaction(transaction: Transaction) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid

        if (userId == null) {
            Toast.makeText(
                requireContext(),
                "Please login first",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val result = repository.deleteTransaction(
                    userId,
                    transaction.id
                )

                result.onSuccess {
                    if (isAdded) {
                        Toast.makeText(
                            requireContext(),
                            "Transaction deleted successfully",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                result.onFailure { error ->
                    if (isAdded) {
                        Toast.makeText(
                            requireContext(),
                            "Delete failed: ${error.localizedMessage}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

            } catch (e: Exception) {
                if (isAdded) {
                    Toast.makeText(
                        requireContext(),
                        "Error: ${e.localizedMessage}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun formatDate(timestamp: Long): String {
        val transactionDate = Calendar.getInstance().apply {
            timeInMillis = timestamp
        }

        val today = Calendar.getInstance()

        val yesterday = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -1)
        }

        val timeFormat = SimpleDateFormat(
            "hh:mm a",
            Locale.getDefault()
        )

        val dateFormat = SimpleDateFormat(
            "dd MMM",
            Locale.getDefault()
        )

        val time = timeFormat.format(Date(timestamp))

        return when {
            isSameDay(transactionDate, today) -> "Today • $time"
            isSameDay(transactionDate, yesterday) -> "Yesterday • $time"
            else -> "${dateFormat.format(Date(timestamp))} • $time"
        }
    }

    private fun isSameDay(first: Calendar, second: Calendar): Boolean {
        return first.get(Calendar.YEAR) == second.get(Calendar.YEAR) &&
                first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
