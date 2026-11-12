
package com.example.finora

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.finora.databinding.FragmentAiExpensePredictionBinding
import java.util.Locale

class AIExpensePredictionFragment : Fragment() {

    private var _binding: FragmentAiExpensePredictionBinding? = null
    private val binding get() = _binding!!

    private val currentExpenses = 15000.0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAiExpensePredictionBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvCurrentExpenses.text =
            "Rs. ${formatAmount(currentExpenses)}"

        binding.btnPredictExpenses.setOnClickListener {
            predictExpenses()
        }
    }

    private fun predictExpenses() {
        val input = binding.etExpectedIncrease.text.toString().trim()

        if (input.isEmpty()) {
            binding.etExpectedIncrease.error =
                "Enter expected increase percentage"
            return
        }

        val percentage = input.toDoubleOrNull()

        if (percentage == null ||
            !percentage.isFinite() ||
            percentage !in 0.0..500.0
        ) {
            binding.etExpectedIncrease.error =
                "Enter a percentage between 0 and 500"
            return
        }

        val predictedExpenses =
            currentExpenses * (1 + percentage / 100)

        val increaseAmount =
            predictedExpenses - currentExpenses

        binding.tvPredictedExpenses.text =
            "Rs. ${formatAmount(predictedExpenses)}"

        binding.tvExpenseIncreaseAmount.text =
            "Rs. ${formatAmount(increaseAmount)}"

        binding.tvPredictionInsight.text =
            when {
                percentage == 0.0 ->
                    "Your expenses are expected to remain unchanged."

                percentage <= 10.0 ->
                    "A small increase is expected. Monitor your spending to stay within budget."

                percentage <= 25.0 ->
                    "Your expenses may increase noticeably. Consider reviewing unnecessary spending."

                else ->
                    "A significant increase is projected. Review your budget and prepare accordingly."
            }

        binding.predictionResultSection.visibility = View.VISIBLE

        Toast.makeText(
            requireContext(),
            "Expense prediction calculated",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun formatAmount(amount: Double): String {
        return String.format(Locale.US, "%,.0f", amount)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
