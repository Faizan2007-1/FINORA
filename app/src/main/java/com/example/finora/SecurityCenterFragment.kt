
package com.example.finora

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.finora.databinding.FragmentSecurityCenterBinding

class SecurityCenterFragment : Fragment() {

    private var _binding: FragmentSecurityCenterBinding? = null
    private val binding get() = _binding!!

    private val preferences by lazy {
        requireContext().getSharedPreferences(
            "finora_security_checklist",
            android.content.Context.MODE_PRIVATE
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSecurityCenterBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        loadSavedChecks()
        updateSecurityStatus()

        binding.checkStrongPassword.setOnCheckedChangeListener { _, checked ->
            saveCheck("strong_password", checked)
            updateSecurityStatus()
        }

        binding.checkEmailSecurity.setOnCheckedChangeListener { _, checked ->
            saveCheck("email_security", checked)
            updateSecurityStatus()
        }

        binding.checkDeviceLock.setOnCheckedChangeListener { _, checked ->
            saveCheck("device_lock", checked)
            updateSecurityStatus()
        }

        binding.checkPrivacy.setOnCheckedChangeListener { _, checked ->
            saveCheck("privacy", checked)
            updateSecurityStatus()
        }

        binding.btnSecurityReview.setOnClickListener {
            updateSecurityStatus()

            val completed = getCompletedChecks()

            binding.tvSecurityReview.text =
                "Self-assessment completed: $completed out of 4 " +
                        "security practices marked as completed. " +
                        "These answers are based on your selections."

            Toast.makeText(
                requireContext(),
                "Security review completed",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun loadSavedChecks() {
        binding.checkStrongPassword.isChecked =
            preferences.getBoolean("strong_password", false)

        binding.checkEmailSecurity.isChecked =
            preferences.getBoolean("email_security", false)

        binding.checkDeviceLock.isChecked =
            preferences.getBoolean("device_lock", false)

        binding.checkPrivacy.isChecked =
            preferences.getBoolean("privacy", false)
    }

    private fun saveCheck(key: String, checked: Boolean) {
        preferences.edit()
            .putBoolean(key, checked)
            .apply()
    }

    private fun getCompletedChecks(): Int {
        var completed = 0

        if (binding.checkStrongPassword.isChecked) completed++
        if (binding.checkEmailSecurity.isChecked) completed++
        if (binding.checkDeviceLock.isChecked) completed++
        if (binding.checkPrivacy.isChecked) completed++

        return completed
    }

    private fun updateSecurityStatus() {
        val completed = getCompletedChecks()
        val score = completed * 25

        binding.tvSecurityScore.text = "$score / 100"

        binding.tvChecklistProgress.text =
            "$completed of 4 security practices completed"

        when {
            score >= 75 -> {
                binding.tvSecurityLevel.text = "GOOD PROTECTION"
                binding.tvSecurityLevel.setTextColor(
                    Color.parseColor("#22C58B")
                )
            }

            score >= 50 -> {
                binding.tvSecurityLevel.text = "MODERATE PROTECTION"
                binding.tvSecurityLevel.setTextColor(
                    Color.parseColor("#F5B942")
                )
            }

            else -> {
                binding.tvSecurityLevel.text = "NEEDS ATTENTION"
                binding.tvSecurityLevel.setTextColor(
                    Color.parseColor("#FF6B6B")
                )
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
