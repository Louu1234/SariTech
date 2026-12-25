package com.saritech.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.Calendar

/**
 * Offline-first storage for SariTech. Everything lives in a local SQLite
 * database - the app works with zero internet, exactly as the proposal
 * requires. Version 2 adds SKU/unit, sale voiding, expenses and cash closings
 * via non-destructive migrations (existing store data is preserved).
 */
class DbHelper(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE products (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                emoji TEXT NOT NULL DEFAULT '🛒',
                price REAL NOT NULL,
                cost REAL NOT NULL DEFAULT 0,
                stock INTEGER NOT NULL DEFAULT 0,
                low_stock INTEGER NOT NULL DEFAULT 5,
                category TEXT NOT NULL DEFAULT 'Others',
                expiry INTEGER,
                sku TEXT NOT NULL DEFAULT '',
                unit TEXT NOT NULL DEFAULT 'pc'
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE customers (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                phone TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE sales (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                total REAL NOT NULL,
                profit REAL NOT NULL,
                payment TEXT NOT NULL,
                customer_id INTEGER REFERENCES customers(id) ON DELETE SET NULL,
                created_at INTEGER NOT NULL,
                voided INTEGER NOT NULL DEFAULT 0,
                void_reason TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE sale_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                sale_id INTEGER NOT NULL REFERENCES sales(id) ON DELETE CASCADE,
                product_id INTEGER NOT NULL,
                name TEXT NOT NULL,
                emoji TEXT NOT NULL,
                qty INTEGER NOT NULL,
                price REAL NOT NULL,
                cost REAL NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE credit_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                customer_id INTEGER NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
                type TEXT NOT NULL,
                amount REAL NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                sale_id INTEGER,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE expenses (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                amount REAL NOT NULL,
                category TEXT NOT NULL DEFAULT 'Other',
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE cash_closings (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                expected_cash REAL NOT NULL,
                counted_cash REAL NOT NULL,
                variance REAL NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_sales_created ON sales(created_at)")
        db.execSQL("CREATE INDEX idx_credit_customer ON credit_entries(customer_id)")
        db.execSQL("CREATE INDEX idx_expenses_created ON expenses(created_at)")
        seedDemoData(db)
    }

    /** Upgrades v1 → v2 in place without losing any store data. */
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE products ADD COLUMN sku TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE products ADD COLUMN unit TEXT NOT NULL DEFAULT 'pc'")
            db.execSQL("ALTER TABLE sales ADD COLUMN voided INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE sales ADD COLUMN void_reason TEXT NOT NULL DEFAULT ''")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS expenses (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    amount REAL NOT NULL,
                    category TEXT NOT NULL DEFAULT 'Other',
                    note TEXT NOT NULL DEFAULT '',
                    created_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS cash_closings (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    expected_cash REAL NOT NULL,
                    counted_cash REAL NOT NULL,
                    variance REAL NOT NULL,
                    note TEXT NOT NULL DEFAULT '',
                    created_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_expenses_created ON expenses(created_at)")
        }
    }

    /** Fills the database with a realistic demo tindahan so the app is usable from first launch. */
    fun seedDemoData(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        val day = 24L * 60 * 60 * 1000
        val expirySoon = now + 6 * day

        fun at(daysAgo: Int, hour: Int, minute: Int): Long {
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -daysAgo)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }

        fun insertProduct(
            id: Long, name: String, emoji: String, price: Double, cost: Double,
            stock: Int, low: Int, category: String, expiry: Long? = null,
            sku: String = "", unit: String = "pc",
        ) {
            db.execSQL(
                "INSERT INTO products (id, name, emoji, price, cost, stock, low_stock, category, expiry, sku, unit) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                arrayOf<Any?>(id, name, emoji, price, cost, stock, low, category, expiry, sku, unit),
            )
        }

        insertProduct(1, "Kape 3-in-1", "☕", 8.0, 6.0, 24, 6, "Drinks", sku = "4800123", unit = "sachet")
        insertProduct(2, "Bigas (1kg)", "🍚", 55.0, 48.0, 15, 4, "Food", sku = "4800456", unit = "pack")
        insertProduct(3, "Softdrinks", "🥤", 20.0, 16.0, 30, 8, "Drinks", sku = "4800789", unit = "bottle")
        insertProduct(4, "Pancit Canton", "🍜", 17.0, 14.0, 20, 5, "Food", sku = "4800111", unit = "pack")
        insertProduct(5, "Sabon", "🧼", 12.0, 9.0, 18, 5, "Household", sku = "4800222", unit = "bar")
        insertProduct(6, "Itlog", "🥚", 8.0, 7.0, 40, 10, "Food", sku = "4800333", unit = "pc")
        insertProduct(7, "Mobile Load ₱50", "📱", 50.0, 47.0, 99, 10, "Load", sku = "LOAD50", unit = "pin")
        insertProduct(8, "Chichirya", "🍿", 10.0, 7.0, 25, 6, "Snacks", sku = "4800666", unit = "pack")
        insertProduct(9, "Tubig 500ml", "💧", 15.0, 10.0, 12, 6, "Drinks", sku = "4800777", unit = "bottle")
        insertProduct(10, "Sardinas", "🥫", 25.0, 21.0, 8, 5, "Food", expirySoon, "4800888", "can")
        insertProduct(11, "Biscuit", "🍪", 12.0, 9.5, 4, 5, "Snacks", sku = "4800999", unit = "pack")
        insertProduct(12, "Shampoo Sachet", "🧴", 9.0, 7.0, 32, 8, "Household", sku = "4801001", unit = "sachet")

        // Demo suki with mixed utang/payment history.
        db.execSQL("INSERT INTO customers (id, name, phone, created_at) VALUES (1, 'Aling Nena', '09171234567', ?)", arrayOf<Any?>(now - 30 * day))
        db.execSQL("INSERT INTO customers (id, name, phone, created_at) VALUES (2, 'Mang Tonyo', '09281234567', ?)", arrayOf<Any?>(now - 20 * day))
        db.execSQL("INSERT INTO customers (id, name, phone, created_at) VALUES (3, 'Kuya Jun', '09391234567', ?)", arrayOf<Any?>(now - 12 * day))
        db.execSQL(
            "INSERT INTO credit_entries (customer_id, type, amount, note, created_at) VALUES (1, 'UTANG', 120.0, 'Tubig at load', ?)",
            arrayOf<Any?>(now - 5 * day),
        )
        db.execSQL(
            "INSERT INTO credit_entries (customer_id, type, amount, note, created_at) VALUES (1, 'PAYMENT', 20.0, 'Partial bayad', ?)",
            arrayOf<Any?>(now - 2 * day),
        )
        db.execSQL(
            "INSERT INTO credit_entries (customer_id, type, amount, note, created_at) VALUES (2, 'UTANG', 65.0, 'Bigas at sardinas', ?)",
            arrayOf<Any?>(now - 3 * day),
        )

        data class SeedItem(val productId: Long, val name: String, val emoji: String, val qty: Int, val price: Double, val cost: Double)

        fun seedSale(daysAgo: Int, hour: Int, minute: Int, payment: PaymentMethod, customerId: Long?, items: List<SeedItem>) {
            val total = items.sumOf { it.price * it.qty }
            val profit = items.sumOf { (it.price - it.cost) * it.qty }
            db.insert("sales", null, ContentValues().apply {
                put("total", total)
                put("profit", profit)
                put("payment", payment.name)
                if (customerId != null) put("customer_id", customerId) else putNull("customer_id")
                put("created_at", at(daysAgo, hour, minute))
                put("voided", 0)
                put("void_reason", "")
            })
            val saleId = db.rawQuery("SELECT last_insert_rowid()", null).use {
                it.moveToFirst(); it.getLong(0)
            }
            items.forEach {
                db.insert("sale_items", null, ContentValues().apply {
                    put("sale_id", saleId)
                    put("product_id", it.productId)
                    put("name", it.name)
                    put("emoji", it.emoji)
                    put("qty", it.qty)
                    put("price", it.price)
                    put("cost", it.cost)
                })
            }
            if (payment == PaymentMethod.UTANG && customerId != null) {
                db.insert("credit_entries", null, ContentValues().apply {
                    put("customer_id", customerId)
                    put("type", CreditType.UTANG.name)
                    put("amount", total)
                    put("note", "Sale #$saleId")
                    put("sale_id", saleId)
                    put("created_at", at(daysAgo, hour, minute))
                })
            }
        }

        seedSale(0, 7, 30, PaymentMethod.CASH, null, listOf(
            SeedItem(1, "Kape 3-in-1", "☕", 3, 8.0, 6.0),
            SeedItem(8, "Chichirya", "🍿", 2, 10.0, 7.0),
        ))
        seedSale(0, 9, 15, PaymentMethod.CASH, null, listOf(
            SeedItem(1, "Kape 3-in-1", "☕", 2, 8.0, 6.0),
            SeedItem(6, "Itlog", "🥚", 3, 8.0, 7.0),
        ))
        seedSale(0, 12, 40, PaymentMethod.CASH, null, listOf(
            SeedItem(2, "Bigas (1kg)", "🍚", 1, 55.0, 48.0),
            SeedItem(3, "Softdrinks", "🥤", 2, 20.0, 16.0),
        ))
        seedSale(0, 15, 10, PaymentMethod.UTANG, 3L, listOf(
            SeedItem(7, "Mobile Load ₱50", "📱", 1, 50.0, 47.0),
            SeedItem(9, "Tubig 500ml", "💧", 2, 15.0, 10.0),
        ))
        seedSale(1, 10, 5, PaymentMethod.CASH, null, listOf(
            SeedItem(4, "Pancit Canton", "🍜", 3, 17.0, 14.0),
            SeedItem(3, "Softdrinks", "🥤", 2, 20.0, 16.0),
        ))
        seedSale(1, 16, 20, PaymentMethod.CASH, null, listOf(
            SeedItem(4, "Pancit Canton", "🍜", 3, 17.0, 14.0),
        ))
        seedSale(2, 11, 45, PaymentMethod.CASH, null, listOf(
            SeedItem(5, "Sabon", "🧼", 2, 12.0, 9.0),
            SeedItem(12, "Shampoo Sachet", "🧴", 3, 9.0, 7.0),
        ))
        seedSale(3, 10, 5, PaymentMethod.CASH, null, listOf(
            SeedItem(8, "Chichirya", "🍿", 4, 10.0, 7.0),
            SeedItem(9, "Tubig 500ml", "💧", 2, 15.0, 10.0),
        ))
        seedSale(4, 14, 0, PaymentMethod.CASH, null, listOf(
            SeedItem(2, "Bigas (1kg)", "🍚", 2, 55.0, 48.0),
        ))
        seedSale(5, 9, 0, PaymentMethod.CASH, null, listOf(
            SeedItem(1, "Kape 3-in-1", "☕", 5, 8.0, 6.0),
            SeedItem(11, "Biscuit", "🍪", 3, 12.0, 9.5),
        ))

        // Sample operating expenses so net profit is meaningful out of the box.
        db.insert("expenses", null, ContentValues().apply {
            put("amount", 35.0); put("category", "Delivery"); put("note", "Paluto ng paninda")
            put("created_at", at(0, 8, 0))
        })
        db.insert("expenses", null, ContentValues().apply {
            put("amount", 18.0); put("category", "Electricity"); put("note", "Ilaw at ref")
            put("created_at", at(1, 18, 0))
        })
        db.insert("expenses", null, ContentValues().apply {
            put("amount", 120.0); put("category", "Supplies"); put("note", "Plastic bags at labels")
            put("created_at", at(3, 10, 30))
        })
    }

    companion object {
        private const val DB_NAME = "saritech.db"
        const val DB_VERSION = 2
    }
}
