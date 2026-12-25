package com.saritech.data

/** A sari-sari store item. Prices are in Philippine pesos. */
data class Product(
    val id: Long,
    val name: String,
    val emoji: String,
    val price: Double,
    val cost: Double,
    val stock: Int,
    val lowStockAt: Int,
    val category: String,
    val expiry: Long? = null,
    val sku: String = "",
    val unit: String = "pc",
) {
    val stockStatus: StockStatus
        get() = when {
            stock <= 0 -> StockStatus.OUT
            stock <= lowStockAt -> StockStatus.LOW
            else -> StockStatus.OK
        }

    val margin: Double get() = price - cost

    val marginPercent: Double
        get() = if (price > 0) margin / price * 100.0 else 0.0

    /** Suggested retail price at a 20% margin over cost. */
    val suggestedPrice: Double get() = cost * 1.25
}

enum class StockStatus { OK, LOW, OUT }

data class Customer(
    val id: Long,
    val name: String,
    val phone: String,
    val createdAt: Long,
)

data class CustomerWithBalance(
    val customer: Customer,
    val balance: Double,
)

enum class CreditType { UTANG, PAYMENT }

data class CreditEntry(
    val id: Long,
    val customerId: Long,
    val type: CreditType,
    val amount: Double,
    val note: String,
    val createdAt: Long,
)

enum class PaymentMethod { CASH, UTANG }

data class Sale(
    val id: Long,
    val total: Double,
    val profit: Double,
    val payment: PaymentMethod,
    val customerName: String?,
    val createdAt: Long,
    val voided: Boolean = false,
    val voidReason: String = "",
)

data class CartLine(
    val product: Product,
    val qty: Int,
) {
    val subtotal: Double get() = product.price * qty
    val profit: Double get() = product.margin * qty
}

data class DayTotal(
    val dayStart: Long,
    val total: Double,
    val profit: Double,
    val expense: Double = 0.0,
)

data class TopProduct(
    val name: String,
    val emoji: String,
    val qty: Int,
    val revenue: Double,
)

/** Operating expense such as delivery, rent, electricity, or supplies. */
data class Expense(
    val id: Long,
    val amount: Double,
    val category: String,
    val note: String,
    val createdAt: Long,
)

/** End-of-day cash drawer reconciliation. */
data class CashClosing(
    val id: Long,
    val expectedCash: Double,
    val countedCash: Double,
    val variance: Double,
    val note: String,
    val createdAt: Long,
)

/** Snapshot of the whole database for lossless JSON backup/restore. */
data class BackupSnapshot(
    val version: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val products: List<Product> = emptyList(),
    val customers: List<Customer> = emptyList(),
    val sales: List<SaleRow> = emptyList(),
    val saleItems: List<SaleItemRow> = emptyList(),
    val creditEntries: List<CreditEntry> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val cashClosings: List<CashClosing> = emptyList(),
)

data class SaleRow(
    val id: Long,
    val total: Double,
    val profit: Double,
    val payment: PaymentMethod,
    val customerId: Long?,
    val createdAt: Long,
    val voided: Boolean = false,
    val voidReason: String = "",
)

data class SaleItemRow(
    val id: Long,
    val saleId: Long,
    val productId: Long,
    val name: String,
    val emoji: String,
    val qty: Int,
    val price: Double,
    val cost: Double,
)

enum class Lang { EN, FIL }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class TextSize { NORMAL, LARGE }

data class StoreSettings(
    val storeName: String = "My Sari-Sari Store",
    val ownerName: String = "Boss",
    val language: Lang = Lang.EN,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val textSize: TextSize = TextSize.NORMAL,
    val storeEmoji: String = "🏪",
)
