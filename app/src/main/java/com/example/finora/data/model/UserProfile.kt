
package com.example.finora.data.model

data class UserProfile(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val currency: String = "PKR",
    val createdAt: Long = System.currentTimeMillis()
)
