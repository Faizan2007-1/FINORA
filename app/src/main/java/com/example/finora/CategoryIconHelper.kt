
package com.example.finora

object CategoryIconHelper {

    fun getCategoryDisplay(category: String): String {

        val cleanCategory = category.trim()
            .ifBlank { "Other" }

        val normalized = cleanCategory.lowercase()

        val icon = when {
            "food" in normalized -> "🍔"
            "transport" in normalized -> "🚗"
            "shopping" in normalized -> "🛍️"
            "bill" in normalized -> "🧾"
            "education" in normalized -> "📚"
            "health" in normalized -> "🏥"
            "entertainment" in normalized -> "🎬"
            "salary" in normalized -> "💰"
            "freelance" in normalized -> "💻"
            else -> "📌"
        }

        return "$icon  $cleanCategory"
    }
}
