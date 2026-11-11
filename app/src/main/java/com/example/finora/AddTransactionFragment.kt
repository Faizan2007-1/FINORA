
package com.example.finora

import android.app.DatePickerDialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.finora.databinding.FragmentAddTransactionBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AddTransactionFragment : Fragment() {

    private var _binding: FragmentAddTransactionBinding? = null
    private val binding get() = _binding!!

    private val calendar = Calendar.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddTransactionBinding.inflate(
            inflater,
            container,
            false
        )

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupCategories()
        updateDate()

        val selectedType = arguments?.getString(
            "transactionType",
            "Expense"
        )

        binding.incomeRadio.isChecked = selectedType == "Income"
        binding.expenseRadio.isChecked = selectedType != "Income"

        binding.dateInput.setOnClickListener {
            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    calendar.set(year, month, day)
                    updateDate()
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        binding.saveButton.setOnClickListener {

            val amountText = binding.amountInput.text.toString().trim()
            val note = binding.noteInput.text.toString().trim()

            val amount = amountText.toDoubleOrNull()

            if (amount == null || amount <= 0) {
                binding.amountInput.error = "Enter a valid amount"
                return@setOnClickListener
            }

            val type = if (binding.expenseRadio.isChecked) {
                "Expense"
            } else {
                "Income"
            }

            val category = binding.categorySpinner.selectedItem.toString()

            Toast.makeText(
                requireContext(),
                "$type details entered. Firebase saving will be connected later.",
                Toast.LENGTH_LONG
            ).show()

            binding.amountInput.text?.clear()
            binding.noteInput.text?.clear()
        }
    }

    private fun setupCategories() {

        val categories = listOf(
            "Food",
            "Transport",
            "Shopping",
            "Bills",
            "Education",
            "Health",
            "Entertainment",
            "Salary",
            "Freelance",
            "Other"
        )

        val adapter = object : ArrayAdapter<String>(
            requireContext(),
            android.R.layout.simple_spinner_item,
            categories
        ) {

            override fun getView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {

                val textView = super.getView(
                    position,
                    convertView,
                    parent
                ) as TextView

                textView.setTextColor(Color.WHITE)
                textView.textSize = 15f

                return textView
            }

            override fun getDropDownView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {

                val textView = super.getDropDownView(
                    position,
                    convertView,
                    parent
                ) as TextView

                textView.setTextColor(Color.WHITE)
                textView.textSize = 15f
                textView.setBackgroundColor(
                    Color.parseColor("#172438")
                )

                val padding = (12 * resources.displayMetrics.density).toInt()

                textView.setPadding(
                    padding,
                    padding,
                    padding,
                    padding
                )

                return textView
            }
        }

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        binding.categorySpinner.adapter = adapter
    }

    private fun updateDate() {

        val formatter = SimpleDateFormat(
            "dd MMM yyyy",
            Locale.getDefault()
        )

        binding.dateInput.setText(formatter.format(calendar.time))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
