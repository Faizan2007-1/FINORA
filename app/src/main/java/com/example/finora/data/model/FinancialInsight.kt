
package com.example.finora.data.model

data class FinancialInsight(
    val id: String = "",
    val userId: String = "",
    val type: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val predictedAmount: Double = 0.0,
    val confidence: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
)
