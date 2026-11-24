
package com.example.finora

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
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
import androidx.lifecycle.lifecycleScope
import com.example.finora.databinding.FragmentSavingsGoalsBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.NumberFormat
import java.util.Locale

class SavingsGoalsFragment : Fragment() {

    private var _binding: FragmentSavingsGoalsBinding? = null
    private val binding get() = _binding!!

    private val firestore by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val numberFormat = NumberFormat.getNumberInstance(Locale.US)

    private val accentColor = Color.parseColor("#36D6A5")
    private val cancelColor = Color.WHITE
    private val deleteColor = Color.parseColor("#FF7185")

    private data class SavingsGoal(
        val id: String = "",
        val name: String = "",
        val target: Double = 0.0,
        val saved: Double = 0.0
    )

    private var goals = mutableListOf<SavingsGoal>()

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

        binding.btnCreateGoal.setOnClickListener {
            showCreateGoalDialog()
        }

        loadGoals()
    }

    private fun goalsCollection() =
        firestore.collection("users")
            .document(auth.currentUser?.uid ?: "")
            .collection("savingsGoals")

    private fun styleDialogButtons(dialog: AlertDialog) {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(accentColor)
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(cancelColor)
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL)?.setTextColor(cancelColor)
    }

    private fun loadGoals() {
        val userId = auth.currentUser?.uid

        if (userId.isNullOrEmpty()) {
            showMessage("Please login to view savings goals.")
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val snapshot = goalsCollection().get().await()

                goals = snapshot.documents.mapNotNull { document ->
                    val target = document.getDouble("target") ?: 0.0
                    val saved = document.getDouble("saved") ?: 0.0

                    if (target <= 0) {
                        null
                    } else {
                        SavingsGoal(
                            id = document.id,
                            name = document.getString("name") ?: "Savings Goal",
                            target = target,
                            saved = saved
                        )
                    }
                }.toMutableList()

                renderGoals()

            } catch (e: Exception) {
                showMessage("Unable to load goals: ${e.localizedMessage}")
            }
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
            inputType = InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_DECIMAL
        }

        val savedInput = EditText(context).apply {
            hint = "Already saved amount (Rs.)"
            inputType = InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_DECIMAL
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
            styleDialogButtons(dialog)

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val name = nameInput.text.toString().trim()

                    val target = targetInput.text.toString()
                        .toDoubleOrNull()

                    val saved = savedInput.text.toString()
                        .trim()
                        .ifEmpty { "0" }
                        .toDoubleOrNull()

                    when {
                        name.isEmpty() -> {
                            nameInput.error = "Enter goal name"
                        }

                        target == null || target <= 0 ||
                                target.isNaN() || target.isInfinite() -> {
                            targetInput.error = "Enter a valid target amount"
                        }

                        saved == null || saved < 0 ||
                                saved.isNaN() || saved.isInfinite() ||
                                saved > target -> {
                            savedInput.error =
                                "Saved amount must be between 0 and target"
                        }

                        else -> {
                            saveNewGoal(name, target, saved, dialog)
                        }
                    }
                }
        }

        dialog.show()
    }

    private fun saveNewGoal(
        name: String,
        target: Double,
        saved: Double,
        dialog: AlertDialog
    ) {
        val userId = auth.currentUser?.uid

        if (userId.isNullOrEmpty()) {
            showMessage("Please login first.")
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val document = goalsCollection().document()

                val goalData = hashMapOf(
                    "name" to name,
                    "target" to target,
                    "saved" to saved,
                    "createdAt" to System.currentTimeMillis(),
                    "updatedAt" to System.currentTimeMillis()
                )

                document.set(goalData).await()

                goals.add(
                    SavingsGoal(
                        id = document.id,
                        name = name,
                        target = target,
                        saved = saved
                    )
                )

                renderGoals()
                dialog.dismiss()

                showMessage("New savings goal created!")

            } catch (e: Exception) {
                showMessage("Could not create goal: ${e.localizedMessage}")
            }
        }
    }

    private fun updateSavedAmount(goal: SavingsGoal) {
        val context = requireContext()

        val input = EditText(context).apply {
            hint = "New total saved amount (Rs.)"
            inputType = InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(goal.saved.toString())
            setSelection(text.length)
        }

        val dialog = AlertDialog.Builder(context)
            .setTitle("Update ${goal.name}")
            .setMessage("Enter the total amount saved so far.")
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Update", null)
            .create()

        dialog.setOnShowListener {
            styleDialogButtons(dialog)

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val newSaved = input.text.toString().toDoubleOrNull()

                    when {
                        newSaved == null || newSaved < 0 ||
                                newSaved.isNaN() || newSaved.isInfinite() -> {
                            input.error = "Enter a valid saved amount."
                        }

                        newSaved > goal.target -> {
                            input.error = "Saved amount cannot exceed the target."
                        }

                        else -> {
                            saveUpdatedAmount(goal, newSaved)
                            dialog.dismiss()
                        }
                    }
                }
        }

        dialog.show()
    }

    private fun saveUpdatedAmount(goal: SavingsGoal, newSaved: Double) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                goalsCollection()
                    .document(goal.id)
                    .update(
                        mapOf(
                            "saved" to newSaved,
                            "updatedAt" to System.currentTimeMillis()
                        )
                    )
                    .await()

                val index = goals.indexOfFirst { it.id == goal.id }

                if (index != -1) {
                    goals[index] = goal.copy(saved = newSaved)
                }

                renderGoals()
                showMessage("Savings progress updated!")

            } catch (e: Exception) {
                showMessage("Update failed: ${e.localizedMessage}")
            }
        }
    }

    private fun confirmDeleteGoal(goal: SavingsGoal) {
        if (!isAdded) return

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Delete Savings Goal?")
            .setMessage(
                "Are you sure you want to delete \"${goal.name}\"? " +
                        "This action cannot be undone."
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete", null)
            .create()

        dialog.setOnShowListener {
            styleDialogButtons(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setTextColor(deleteColor)

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {
                    deleteGoal(goal)
                    dialog.dismiss()
                }
        }

        dialog.show()
    }

    private fun deleteGoal(goal: SavingsGoal) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                goalsCollection()
                    .document(goal.id)
                    .delete()
                    .await()

                goals.removeAll { it.id == goal.id }

                renderGoals()
                showMessage("Savings goal deleted successfully!")

            } catch (e: Exception) {
                showMessage("Could not delete goal: ${e.localizedMessage}")
            }
        }
    }

    private fun renderGoals() {
        val currentBinding = _binding ?: return

        currentBinding.goalsContainer.removeAllViews()

        if (goals.isEmpty()) {
            currentBinding.goalsContainer.addView(
                TextView(requireContext()).apply {
                    text = "No savings goals yet. Create your first goal!"
                    setTextColor(Color.rgb(154, 168, 189))
                    textSize = 14f
                    gravity = android.view.Gravity.CENTER
                    setPadding(24, 32, 24, 32)
                    background = ContextCompat.getDrawable(
                        requireContext(),
                        R.drawable.bg_surface_card
                    )
                }
            )
        } else {
            goals.forEach { goal ->
                currentBinding.goalsContainer.addView(createGoalCard(goal))
            }
        }

        updateSummary()
    }

    private fun createGoalCard(goal: SavingsGoal): View {
        val context = requireContext()

        val percentage = ((goal.saved / goal.target) * 100)
            .toInt()
            .coerceIn(0, 100)

        val remaining = (goal.target - goal.saved).coerceAtLeast(0.0)

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(17, 17, 17, 17)
            background = ContextCompat.getDrawable(
                context,
                R.drawable.bg_surface_card
            )
        }

        val title = TextView(context).apply {
            text = "🎯  ${goal.name}"
            setTextColor(Color.WHITE)
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
        }

        val amount = TextView(context).apply {
            text = "Rs. ${formatAmount(goal.saved)} saved of Rs. ${formatAmount(goal.target)}"
            setTextColor(Color.rgb(170, 182, 200))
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
                    Color.rgb(34, 197, 139)
                )

            progressBackgroundTintList =
                android.content.res.ColorStateList.valueOf(
                    Color.rgb(52, 65, 84)
                )
        }

        val progressText = TextView(context).apply {
            text = "$percentage% completed  •  Rs. ${formatAmount(remaining)} remaining"
            setTextColor(Color.rgb(34, 197, 139))
            textSize = 12f
            setPadding(0, 18, 0, 0)
        }

        val updateButton = TextView(context).apply {
            text = "＋ Update Saved Amount"
            setTextColor(Color.WHITE)
            textSize = 13f
            gravity = android.view.Gravity.CENTER
            setPadding(12, 14, 12, 14)
            background = ContextCompat.getDrawable(
                context,
                R.drawable.bg_balance_card
            )

            setOnClickListener {
                updateSavedAmount(goal)
            }
        }

        val deleteButton = TextView(context).apply {
            text = "🗑 Delete Goal"
            setTextColor(deleteColor)
            textSize = 13f
            gravity = android.view.Gravity.CENTER
            setPadding(12, 14, 12, 14)
            setBackgroundColor(Color.TRANSPARENT)

            setOnClickListener {
                confirmDeleteGoal(goal)
            }
        }

        card.addView(title)
        card.addView(amount)

        card.addView(
            progress,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(9)
            ).apply {
                topMargin = dpToPx(12)
            }
        )

        card.addView(progressText)

        card.addView(
            updateButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dpToPx(14)
            }
        )

        card.addView(
            deleteButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dpToPx(4)
            }
        )

        card.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dpToPx(13)
        }

        return card
    }

    private fun updateSummary() {
        val totalSaved = goals.sumOf { it.saved }
        val totalTarget = goals.sumOf { it.target }
        val activeGoals = goals.count { it.saved < it.target }
        val remaining = (totalTarget - totalSaved).coerceAtLeast(0.0)

        binding.tvTotalSaved.text =
            "Rs. ${formatAmount(totalSaved)}"

        binding.tvActiveGoals.text = activeGoals.toString()

        binding.tvRemainingAmount.text =
            "Rs. ${formatAmount(remaining)}"
    }

    private fun formatAmount(amount: Double): String {
        return numberFormat.format(amount)
    }

    private fun dpToPx(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun showMessage(message: String) {
        if (isAdded) {
            Toast.makeText(
                requireContext(),
                message,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
