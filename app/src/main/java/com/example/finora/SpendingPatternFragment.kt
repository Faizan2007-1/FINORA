
package com.example.finora

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.finora.databinding.FragmentSpendingPatternBinding
import java.util.Locale

class SpendingPatternFragment : Fragment() {

    private var _binding: FragmentSpendingPatternBinding? = null
    private val binding get() = _binding!!

    private data class SpendingCategory(
        val name: String,
        val amount: Double
    )

    private val categories = listOf(
        SpendingCategory("Food", 10000.0),
        SpendingCategory("Transport", 5000.0),
        SpendingCategory("Shopping", 5000.0),
        SpendingCategory("Bills", 3000.0),
        SpendingCategory("Other", 2000.0)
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
        showSpendingPattern()
    }

    private fun showSpendingPattern() {
        val total = categories.sumOf { it.amount }

        binding.tvTotalSpending.text = "Rs. ${formatAmount(total)}"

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

        val highestCategory = categories.maxByOrNull { it.amount }

        binding.tvSpendingInsight.text =
            if (highestCategory != null) {
                val highestPercentage = percentage(highestCategory.amount, total)
                "${highestCategory.name} is your highest spending category at " +
                        "$highestPercentage% of total expenses. Review this category " +
                        "to identify possible savings."
            } else {
                "No spending data is available."
            }
    }

    private fun categoryText(
        category: SpendingCategory,
        total: Double
    ): String {
        val percent = percentage(category.amount, total)
        return "${category.name}     Rs. ${formatAmount(category.amount)} ($percent%)"
    }

    private fun percentage(amount: Double, total: Double): Int {
        if (total <= 0) return 0
        return ((amount / total) * 100).toInt()
    }

    private fun formatAmount(amount: Double): String {
        return String.format(Locale.US, "%,.0f", amount)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
