
package com.example.finora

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

        updateSecurityStatus()

        binding.checkStrongPassword.setOnCheckedChangeListener { _, _ ->
            updateSecurityStatus()
        }

        binding.checkEmailSecurity.setOnCheckedChangeListener { _, _ ->
            updateSecurityStatus()
        }

        binding.checkDeviceLock.setOnCheckedChangeListener { _, _ ->
            updateSecurityStatus()
        }

        binding.checkPrivacy.setOnCheckedChangeListener { _, _ ->
            updateSecurityStatus()
        }

        binding.btnSecurityReview.setOnClickListener {
            updateSecurityStatus()

            val completed = getCompletedChecks()

            binding.tvSecurityReview.text =
                "Security review completed. $completed out of 4 " +
                        "security practices are marked as completed."

            Toast.makeText(
                requireContext(),
                "Security review completed",
                Toast.LENGTH_SHORT
            ).show()
        }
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
                    android.graphics.Color.parseColor("#22C58B")
                )
            }

            score >= 50 -> {
                binding.tvSecurityLevel.text = "MODERATE PROTECTION"
                binding.tvSecurityLevel.setTextColor(
                    android.graphics.Color.parseColor("#F5B942")
                )
            }

            else -> {
                binding.tvSecurityLevel.text = "NEEDS ATTENTION"
                binding.tvSecurityLevel.setTextColor(
                    android.graphics.Color.parseColor("#FF6B6B")
                )
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
