
package com.example.finora

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.finora.databinding.FragmentSmartAssistantBinding

class SmartAssistantFragment : Fragment() {

    private var _binding: FragmentSmartAssistantBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding = FragmentSmartAssistantBinding.inflate(
            inflater,
            container,
            false
        )

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.sendButton.setOnClickListener {
            val question = binding.messageInput.text.toString().trim()

            if (question.isEmpty()) {
                binding.messageInput.error = "Enter your question"
                return@setOnClickListener
            }

            addMessage(question, true)

            val response = generateSampleResponse(question)
            addMessage(response, false)

            binding.messageInput.text?.clear()
        }

        binding.questionOne.setOnClickListener {
            sendSuggestedQuestion("How can I save more money?")
        }

        binding.questionTwo.setOnClickListener {
            sendSuggestedQuestion("Which category has the highest expenses?")
        }

        binding.questionThree.setOnClickListener {
            sendSuggestedQuestion("How much should I save monthly?")
        }
    }

    private fun sendSuggestedQuestion(question: String) {
        addMessage(question, true)
        addMessage(generateSampleResponse(question), false)
    }

    private fun addMessage(message: String, isUser: Boolean) {
        val textView = TextView(requireContext()).apply {
            text = message
            textSize = 14f
            setTextColor(
                android.graphics.Color.parseColor("#FFFFFF")
            )
            setPadding(18, 14, 18, 14)
            setBackgroundColor(
                android.graphics.Color.parseColor(
                    if (isUser) "#176B52" else "#243449"
                )
            )

            val params = android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )

            params.topMargin = 10
            params.bottomMargin = 6

            if (isUser) {
                params.gravity = android.view.Gravity.END
            } else {
                params.gravity = android.view.Gravity.START
            }

            layoutParams = params
        }

        binding.chatContainer.addView(textView)
        binding.chatScrollView.post {
            binding.chatScrollView.fullScroll(View.FOCUS_DOWN)
        }
    }

    private fun generateSampleResponse(question: String): String {
        return when {
            question.contains("save", ignoreCase = true) ->
                "Try to reduce unnecessary shopping expenses and set a monthly savings goal. Even saving a small amount regularly can help."

            question.contains("category", ignoreCase = true) ->
                "Based on the sample data, Food is your highest spending category at Rs. 12,500."

            question.contains("monthly", ignoreCase = true) ->
                "A good starting point is to save 20% of your monthly income, depending on your needs and expenses."

            else ->
                "I can help you understand your income, expenses, budget and savings. More personalized financial analysis will be available after connecting your real financial data."
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
