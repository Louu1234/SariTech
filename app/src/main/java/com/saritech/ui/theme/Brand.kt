package com.saritech.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color

/** Signature color accent for each product category. */
data class CategoryStyle(
    val tint: Color,
    val container: Color,
    val icon: String,
)

fun categoryStyle(category: String): CategoryStyle = when (category.lowercase()) {
    "drinks" -> CategoryStyle(Color(0xFF0277BD), Color(0xFFE1F5FE), "🥤")
    "food" -> CategoryStyle(Color(0xFFE65100), Color(0xFFFFF0E0), "🍚")
    "snacks" -> CategoryStyle(Color(0xFFAD1457), Color(0xFFFCE4EC), "🍿")
    "household" -> CategoryStyle(Color(0xFF6A1B9A), Color(0xFFF3E5F5), "🧼")
    "load" -> CategoryStyle(Color(0xFF00838F), Color(0xFFE0F7FA), "📱")
    else -> CategoryStyle(SariGreen, Color(0xFFE8F5E9), "🛒")
}

/** Expense category presets with icons. */
val ExpenseCategories = listOf(
    "Delivery" to "🚚",
    "Electricity" to "💡",
    "Rent" to "🏠",
    "Supplies" to "📦",
    "Load" to "📱",
    "Other" to "🧾",
)

fun expenseIcon(category: String): String =
    ExpenseCategories.firstOrNull { it.first.equals(category, ignoreCase = true) }?.second ?: "🧾"

/** Applies a global font scale while preserving the base typography design. */
fun scaledTypography(scale: Float): Typography {
    val base = Typography
    if (scale == 1f) return base
    fun androidx.compose.ui.text.TextStyle.scale() = copy(
        fontSize = fontSize * scale,
        lineHeight = lineHeight * scale,
    )
    return base.copy(
        headlineLarge = base.headlineLarge.scale(),
        headlineMedium = base.headlineMedium.scale(),
        headlineSmall = base.headlineSmall.scale(),
        titleLarge = base.titleLarge.scale(),
        titleMedium = base.titleMedium.scale(),
        titleSmall = base.titleSmall.scale(),
        bodyLarge = base.bodyLarge.scale(),
        bodyMedium = base.bodyMedium.scale(),
        bodySmall = base.bodySmall.scale(),
        labelLarge = base.labelLarge.scale(),
        labelMedium = base.labelMedium.scale(),
        labelSmall = base.labelSmall.scale(),
    )
}
