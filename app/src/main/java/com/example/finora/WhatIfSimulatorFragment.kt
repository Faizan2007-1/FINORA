
package com.example.finora

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.finora.databinding.FragmentWhatIfSimulatorBinding
import java.util.Locale
import kotlin.math.abs

class WhatIfSimulatorFragment : Fragment() {

    private var _binding: FragmentWhatIfSimulatorBinding? = null
    private val binding get() = _binding!!

    private val monthlyIncome = 100000.0
    private val monthlyExpenses = 15000.0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWhatIfSimulatorBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvCurrentSavings.text =
            "Rs. ${formatAmount(monthlyIncome - monthlyExpenses)}"

        binding.btnCalculateScenario.setOnClickListener {
            calculateScenario()
        }

        binding.etExpenseReduction.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) binding.etExpenseReduction.error = null
        }

        binding.etExtraIncome.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) binding.etExtraIncome.error = null
        }
    }

    private fun calculateScenario() {

        val reductionText =
            binding.etExpenseReduction.text.toString().trim()

        val extraIncomeText =
            binding.etExtraIncome.text.toString().trim()

        val reduction = if (reductionText.isEmpty()) {
            0.0
        } else {
            reductionText.toDoubleOrNull()
        }

        val extraIncome = if (extraIncomeText.isEmpty()) {
            0.0
        } else {
            extraIncomeText.toDoubleOrNull()
        }

        if (reduction == null || reduction !in 0.0..100.0) {
            binding.etExpenseReduction.error =
                "Enter a percentage between 0 and 100"
            return
        }

        if (extraIncome == null || !extraIncome.isFinite() || extraIncome < 0) {
            binding.etExtraIncome.error =
                "Enter a valid income amount"
            return
        }

        val currentSavings = monthlyIncome - monthlyExpenses

        val newExpenses =
            monthlyExpenses * (1 - reduction / 100)

        val newIncome = monthlyIncome + extraIncome

        val newSavings = newIncome - newExpenses

        val monthlyImpact = newSavings - currentSavings

        binding.tvNewSavings.text =
            "Rs. ${formatAmount(newSavings)}"

        binding.tvNewExpenses.text =
            "Rs. ${formatAmount(newExpenses)}"

        binding.tvMonthlyImpact.text =
            if (monthlyImpact >= 0) {
                "+ Rs. ${formatAmount(monthlyImpact)}"
            } else {
                "- Rs. ${formatAmount(abs(monthlyImpact))}"
            }

        binding.resultSection.visibility = View.VISIBLE
    }

    private fun formatAmount(amount: Double): String {
        return String.format(Locale.US, "%,.0f", amount)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
