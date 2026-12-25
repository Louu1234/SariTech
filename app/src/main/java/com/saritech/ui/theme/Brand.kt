package com.saritech.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import com.saritech.R

/** Signature color accent for each product category. */
data class CategoryStyle(
    val tint: Color,
    val container: Color,
    @param:DrawableRes val icon: Int,
)

@Composable
@ReadOnlyComposable
fun categoryStyle(category: String): CategoryStyle {
    val (tint, icon) = when (category.lowercase()) {
        "drinks" -> Color(0xFF0B6BA8) to R.drawable.ic_local_cafe
        "food" -> Color(0xFFB8430F) to R.drawable.ic_rice_bowl
        "snacks" -> Color(0xFFA8265E) to R.drawable.ic_cookie
        "household" -> Color(0xFF6B4BA3) to R.drawable.ic_soap
        "load" -> Color(0xFF00727D) to R.drawable.ic_smartphone
        else -> PandanGreen to R.drawable.ic_category
    }
    val surface = MaterialTheme.colorScheme.surface
    return if (LocalDarkTheme.current) {
        CategoryStyle(lerp(tint, Color.White, 0.55f), tint.copy(alpha = 0.38f).compositeOver(surface), icon)
    } else {
        CategoryStyle(tint, tint.copy(alpha = 0.12f).compositeOver(surface), icon)
    }
}

/** Expense category presets with icons. */
val ExpenseCategories = listOf(
    "Delivery" to R.drawable.ic_local_shipping,
    "Electricity" to R.drawable.ic_bolt,
    "Rent" to R.drawable.ic_home_work,
    "Supplies" to R.drawable.ic_inventory_2,
    "Load" to R.drawable.ic_smartphone,
    "Other" to R.drawable.ic_receipt,
)

@DrawableRes
fun expenseIcon(category: String): Int =
    ExpenseCategories.firstOrNull { it.first.equals(category, ignoreCase = true) }?.second ?: R.drawable.ic_receipt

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
