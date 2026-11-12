
package com.example.finora.data.model

data class Budget(
    val id: String = "",
    val userId: String = "",
    val category: String = "",
    val monthlyLimit: Double = 0.0,
    val month: Int = 0,
    val year: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
