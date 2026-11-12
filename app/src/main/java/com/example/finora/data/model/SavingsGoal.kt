
package com.example.finora.data.model

data class SavingsGoal(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val targetAmount: Double = 0.0,
    val savedAmount: Double = 0.0,
    val deadline: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val isCompleted: Boolean = false
)
