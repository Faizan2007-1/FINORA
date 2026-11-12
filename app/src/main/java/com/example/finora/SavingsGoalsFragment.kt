
package com.example.finora

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.finora.databinding.FragmentSavingsGoalsBinding
import java.text.NumberFormat
import java.util.Locale

class SavingsGoalsFragment : Fragment() {

    private var _binding: FragmentSavingsGoalsBinding? = null
    private val binding get() = _binding!!

    private var totalSaved = 45000.0
    private var totalTarget = 180000.0
    private var activeGoals = 3

    private val numberFormat = NumberFormat.getNumberInstance(Locale.US)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding = FragmentSavingsGoalsBinding.inflate(
            inflater,
            container,
            false
        )

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        updateSummary()

        binding.btnCreateGoal.setOnClickListener {
            showCreateGoalDialog()
        }
    }

    private fun showCreateGoalDialog() {

        val context = requireContext()

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 8, 24, 0)
        }

        val nameInput = EditText(context).apply {
            hint = "Goal name"
            setSingleLine(true)
        }

        val targetInput = EditText(context).apply {
            hint = "Target amount (Rs.)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                    android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }

        val savedInput = EditText(context).apply {
            hint = "Already saved amount (Rs.)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                    android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }

        container.addView(nameInput)
        container.addView(targetInput)
        container.addView(savedInput)

        val dialog = AlertDialog.Builder(context)
            .setTitle("Create New Goal")
            .setView(container)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Create", null)
            .create()

        dialog.setOnShowListener {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val name = nameInput.text.toString().trim()
                    val target = targetInput.text.toString().toDoubleOrNull()

                    val saved = savedInput.text.toString()
                        .trim()
                        .ifEmpty { "0" }
                        .toDoubleOrNull()

                    when {
                        name.isEmpty() -> {
                            nameInput.error = "Enter goal name"
                        }

                        target == null || target <= 0 -> {
                            targetInput.error = "Enter a valid target amount"
                        }

                        saved == null || saved < 0 || saved > target -> {
                            savedInput.error =
                                "Saved amount must be between 0 and target"
                        }

                        else -> {
                            addGoalCard(name, target, saved)

                            totalTarget += target
                            totalSaved += saved
                            activeGoals++

                            updateSummary()

                            Toast.makeText(
                                context,
                                "New savings goal created!",
                                Toast.LENGTH_SHORT
                            ).show()

                            dialog.dismiss()
                        }
                    }
                }
        }

        dialog.show()
    }

    private fun addGoalCard(
        name: String,
        target: Double,
        saved: Double
    ) {

        val context = requireContext()
        val rootLayout = binding.root.getChildAt(0) as LinearLayout

        val percentage = ((saved / target) * 100)
            .toInt()
            .coerceIn(0, 100)

        val remaining = target - saved

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(17, 17, 17, 17)
            background = ContextCompat.getDrawable(
                context,
                R.drawable.bg_surface_card
            )
        }

        val title = TextView(context).apply {
            text = "🎯  $name"
            setTextColor(android.graphics.Color.WHITE)
            textSize = 17f
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        val amount = TextView(context).apply {
            text = "Rs. ${formatAmount(saved)} saved of Rs. ${formatAmount(target)}"
            setTextColor(android.graphics.Color.rgb(170, 182, 200))
            textSize = 13f
            setPadding(0, 24, 0, 0)
        }

        val progress = ProgressBar(
            context,
            null,
            android.R.attr.progressBarStyleHorizontal
        ).apply {
            max = 100
            this.progress = percentage

            progressTintList =
                android.content.res.ColorStateList.valueOf(
                    android.graphics.Color.rgb(34, 197, 139)
                )

            progressBackgroundTintList =
                android.content.res.ColorStateList.valueOf(
                    android.graphics.Color.rgb(52, 65, 84)
                )
        }

        val progressText = TextView(context).apply {
            text = "$percentage% completed  •  Rs. ${formatAmount(remaining)} remaining"
            setTextColor(android.graphics.Color.rgb(34, 197, 139))
            textSize = 12f
            setPadding(0, 18, 0, 0)
        }

        card.addView(title)
        card.addView(amount)

        card.addView(
            progress,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                9
            ).apply {
                topMargin = 24
            }
        )

        card.addView(progressText)

        val cardParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = 13
        }

        rootLayout.addView(
            card,
            rootLayout.childCount - 1,
            cardParams
        )
    }

    private fun updateSummary() {

        binding.tvTotalSaved.text =
            "Rs. ${formatAmount(totalSaved)}"

        binding.tvActiveGoals.text = activeGoals.toString()

        binding.tvRemainingAmount.text =
            "Rs. ${formatAmount(totalTarget - totalSaved)}"
    }

    private fun formatAmount(amount: Double): String {
        return numberFormat.format(amount)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
