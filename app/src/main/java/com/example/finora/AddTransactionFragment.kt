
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
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.finora.data.model.Transaction
import com.example.finora.data.remote.FirebaseManager
import com.example.finora.data.repository.TransactionRepositoryImpl
import com.example.finora.databinding.FragmentAddTransactionBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AddTransactionFragment : Fragment() {

    private var _binding: FragmentAddTransactionBinding? = null
    private val binding get() = _binding!!

    private val calendar = Calendar.getInstance()
    private val transactionRepository by lazy {
        TransactionRepositoryImpl()
    }

    private var transactionId: String? = null
    private var originalCreatedAt: Long = System.currentTimeMillis()

    private val categories = listOf(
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

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddTransactionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupCategories()

        transactionId = arguments?.getString("transactionId")

        if (transactionId != null) {
            loadTransactionForEditing()
        } else {
            updateDate()

            val selectedType = arguments?.getString("transactionType", "Expense")
            binding.incomeRadio.isChecked = selectedType == "Income"
            binding.expenseRadio.isChecked = selectedType != "Income"
        }

        binding.dateInput.setOnClickListener {
            showDatePicker()
        }

        binding.saveButton.setOnClickListener {
            saveTransaction()
        }
    }

    private fun showDatePicker() {
        val datePicker = DatePickerDialog(
            requireContext(),
            R.style.FinoraDatePickerDialog,
            { _, year, month, day ->
                calendar.set(Calendar.YEAR, year)
                calendar.set(Calendar.MONTH, month)
                calendar.set(Calendar.DAY_OF_MONTH, day)

                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)

                updateDate()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )

        datePicker.setOnShowListener {
            datePicker.getButton(DatePickerDialog.BUTTON_POSITIVE)
                ?.setTextColor(Color.parseColor("#36D6A5"))

            datePicker.getButton(DatePickerDialog.BUTTON_NEGATIVE)
                ?.setTextColor(Color.WHITE)
        }

        datePicker.show()

        datePicker.getButton(DatePickerDialog.BUTTON_POSITIVE)
            ?.setTextColor(Color.parseColor("#36D6A5"))

        datePicker.getButton(DatePickerDialog.BUTTON_NEGATIVE)
            ?.setTextColor(Color.WHITE)
    }

    private fun loadTransactionForEditing() {
        val args = arguments ?: return

        val amount = args.getDouble("transactionAmount", 0.0)
        val category = args.getString("transactionCategory", "Other")
        val type = args.getString("transactionType", "Expense")
        val note = args.getString("transactionNote", "")
        val date = args.getLong("transactionDate", System.currentTimeMillis())

        originalCreatedAt = args.getLong(
            "transactionCreatedAt",
            System.currentTimeMillis()
        )

        binding.amountInput.setText(
            if (amount == 0.0) "" else amount.toString()
        )

        binding.noteInput.setText(note)

        binding.incomeRadio.isChecked = type == "Income"
        binding.expenseRadio.isChecked = type != "Income"

        val categoryPosition = categories.indexOf(category)

        if (categoryPosition >= 0) {
            binding.categorySpinner.setSelection(categoryPosition)
        }

        calendar.timeInMillis = date
        updateDate()

        binding.saveButton.text = "Update Transaction"
    }

    private fun saveTransaction() {
        val amountText = binding.amountInput.text.toString().trim()
        val note = binding.noteInput.text.toString().trim()
        val amount = amountText.toDoubleOrNull()

        if (amount == null || amount <= 0) {
            binding.amountInput.error = "Enter a valid amount"
            return
        }

        val currentUser = FirebaseManager.auth.currentUser

        if (currentUser == null) {
            Toast.makeText(
                requireContext(),
                "Please login first.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val type = if (binding.incomeRadio.isChecked) "Income" else "Expense"

        // Keep the original category name without emoji for Firestore.
        val category = binding.categorySpinner.selectedItem.toString()

        val transaction = Transaction(
            id = transactionId ?: "",
            userId = currentUser.uid,
            title = note.ifBlank { category },
            amount = amount,
            category = category,
            type = type,
            note = note,
            date = calendar.timeInMillis,
            createdAt = if (transactionId != null) {
                originalCreatedAt
            } else {
                System.currentTimeMillis()
            }
        )

        binding.saveButton.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val result = if (transactionId != null) {
                    transactionRepository.updateTransaction(
                        currentUser.uid,
                        transaction
                    )
                } else {
                    transactionRepository.addTransaction(transaction)
                }

                result.onSuccess {
                    if (!isAdded) return@onSuccess

                    val message = if (transactionId != null) {
                        "Transaction updated successfully!"
                    } else {
                        "$type saved successfully!"
                    }

                    Toast.makeText(
                        requireContext(),
                        message,
                        Toast.LENGTH_SHORT
                    ).show()

                    if (transactionId != null) {
                        findNavController().navigateUp()
                    } else {
                        binding.amountInput.text?.clear()
                        binding.noteInput.text?.clear()
                    }
                }

                result.onFailure { error ->
                    if (isAdded) {
                        Toast.makeText(
                            requireContext(),
                            "Operation failed: ${error.localizedMessage}",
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
            } finally {
                if (_binding != null) {
                    binding.saveButton.isEnabled = true
                }
            }
        }
    }

    private fun setupCategories() {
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

                textView.text =
                    CategoryIconHelper.getCategoryDisplay(categories[position])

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

                textView.text =
                    CategoryIconHelper.getCategoryDisplay(categories[position])

                textView.setTextColor(Color.WHITE)
                textView.textSize = 15f
                textView.setBackgroundColor(Color.parseColor("#172438"))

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

        binding.dateInput.text = formatter.format(calendar.time)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
