
package com.example.finora

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.finora.databinding.FragmentTransactionsBinding
import com.example.finora.databinding.ItemTransactionBinding

class TransactionsFragment : Fragment() {

    private var _binding: FragmentTransactionsBinding? = null
    private val binding get() = _binding!!

    private data class Transaction(
        val title: String,
        val date: String,
        val amount: Int,
        val type: String
    )

    private val sampleTransactions = listOf(
        Transaction("Food & Dining", "Today • 02:30 PM", 2500, "Expense"),
        Transaction("Monthly Salary", "Today • 10:00 AM", 100000, "Income"),
        Transaction("Transport", "Yesterday • 05:15 PM", 800, "Expense"),
        Transaction("Freelance Work", "Yesterday • 11:30 AM", 15000, "Income"),
        Transaction("Shopping", "10 Nov • 04:20 PM", 3500, "Expense"),
        Transaction("Electricity Bill", "09 Nov • 01:00 PM", 4200, "Expense")
    )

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
        updateTransactions()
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
            ContextCompat.getColor(
                requireContext(),
                if (selectedFilter == "All") android.R.color.white
                else R.color.white
            )
        )

        binding.filterIncome.setTextColor(
            android.graphics.Color.parseColor(
                if (selectedFilter == "Income") "#FFFFFF" else "#36D6A5"
            )
        )

        binding.filterExpense.setTextColor(
            android.graphics.Color.parseColor(
                if (selectedFilter == "Expense") "#FFFFFF" else "#FF7B85"
            )
        )
    }

    private fun updateTransactions() {

        val query = binding.etSearchTransactions.text
            .toString()
            .trim()
            .lowercase()

        val filteredTransactions = sampleTransactions.filter { transaction ->

            val matchesFilter =
                selectedFilter == "All" || transaction.type == selectedFilter

            val matchesSearch =
                transaction.title.lowercase().contains(query) ||
                        transaction.date.lowercase().contains(query) ||
                        transaction.type.lowercase().contains(query)

            matchesFilter && matchesSearch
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

                itemBinding.tvTransactionTitle.text = transaction.title
                itemBinding.tvTransactionDate.text = transaction.date

                val amountText = String.format(
                    "%,d",
                    transaction.amount
                )

                if (transaction.type == "Income") {
                    itemBinding.tvTransactionAmount.text = "+ Rs. $amountText"
                    itemBinding.tvTransactionAmount.setTextColor(
                        android.graphics.Color.parseColor("#36D6A5")
                    )
                } else {
                    itemBinding.tvTransactionAmount.text = "- Rs. $amountText"
                    itemBinding.tvTransactionAmount.setTextColor(
                        android.graphics.Color.parseColor("#FF7B85")
                    )
                }

                binding.transactionListContainer.addView(itemBinding.root)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
