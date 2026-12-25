package com.saritech.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Single source of truth for SariTech data. All database work happens on
 * [Dispatchers.IO]; the UI layer only sees plain Kotlin models.
 */
class SariTechRepository(context: Context) {

    private val helper = DbHelper(context.applicationContext)
    private val io = Dispatchers.IO

    // ---------------------------------------------------------------- products

    suspend fun products(): List<Product> = withContext(io) {
        helper.readableDatabase.rawQuery(
            "SELECT * FROM products ORDER BY name COLLATE NOCASE", null,
        ).use { c -> buildList { while (c.moveToNext()) add(c.toProduct()) } }
    }

    suspend fun addProduct(
        name: String, emoji: String, price: Double, cost: Double, stock: Int,
        lowStockAt: Int, category: String, expiry: Long?, sku: String = "", unit: String = "pc",
    ): Long = withContext(io) {
        helper.writableDatabase.insertOrThrow("products", null, productValues(
            name, emoji, price, cost, stock, lowStockAt, category, expiry, sku, unit,
        ))
    }

    suspend fun updateProduct(product: Product) = withContext(io) {
        helper.writableDatabase.update("products", productValues(
            product.name, product.emoji, product.price, product.cost, product.stock,
            product.lowStockAt, product.category, product.expiry, product.sku, product.unit,
        ), "id = ?", arrayOf(product.id.toString()))
        Unit
    }

    suspend fun restock(productId: Long, qty: Int) = withContext(io) {
        helper.writableDatabase.execSQL(
            "UPDATE products SET stock = stock + ? WHERE id = ?",
            arrayOf<Any?>(qty, productId),
        )
        Unit
    }

    suspend fun deleteProduct(productId: Long) = withContext(io) {
        helper.writableDatabase.delete("products", "id = ?", arrayOf(productId.toString()))
        Unit
    }

    /** Inventory capital at cost, expected retail value, and potential gross profit. */
    suspend fun stockValuation(): Triple<Double, Double, Double> = withContext(io) {
        helper.readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(stock * cost), 0), COALESCE(SUM(stock * price), 0) FROM products",
            null,
        ).use { c ->
            if (c.moveToFirst()) {
                val atCost = c.getDouble(0)
                val atRetail = c.getDouble(1)
                Triple(atCost, atRetail, atRetail - atCost)
            } else {
                Triple(0.0, 0.0, 0.0)
            }
        }
    }

    // --------------------------------------------------------------- customers

    suspend fun customersWithBalance(): List<CustomerWithBalance> = withContext(io) {
        helper.readableDatabase.rawQuery(
            """
            SELECT c.id, c.name, c.phone, c.created_at,
                   COALESCE(SUM(CASE e.type WHEN 'UTANG' THEN e.amount ELSE -e.amount END), 0) AS balance
            FROM customers c
            LEFT JOIN credit_entries e ON e.customer_id = c.id
            GROUP BY c.id
            ORDER BY c.name COLLATE NOCASE
            """.trimIndent(), null,
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        CustomerWithBalance(
                            customer = Customer(
                                id = c.getLong(0),
                                name = c.getString(1),
                                phone = c.getString(2),
                                createdAt = c.getLong(3),
                            ),
                            balance = c.getDouble(4),
                        )
                    )
                }
            }
        }
    }

    suspend fun addCustomer(name: String, phone: String): Long = withContext(io) {
        helper.writableDatabase.insertOrThrow("customers", null, ContentValues().apply {
            put("name", name)
            put("phone", phone)
            put("created_at", System.currentTimeMillis())
        })
    }

    suspend fun deleteCustomer(customerId: Long) = withContext(io) {
        helper.writableDatabase.delete("customers", "id = ?", arrayOf(customerId.toString()))
        Unit
    }

    suspend fun allCreditEntries(): List<CreditEntry> = withContext(io) {
        helper.readableDatabase.rawQuery(
            "SELECT * FROM credit_entries ORDER BY created_at DESC", null,
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        CreditEntry(
                            id = c.getLong(c.getColumnIndexOrThrow("id")),
                            customerId = c.getLong(c.getColumnIndexOrThrow("customer_id")),
                            type = CreditType.valueOf(c.getString(c.getColumnIndexOrThrow("type"))),
                            amount = c.getDouble(c.getColumnIndexOrThrow("amount")),
                            note = c.getString(c.getColumnIndexOrThrow("note")),
                            createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
                        )
                    )
                }
            }
        }
    }

    suspend fun recordUtang(customerId: Long, amount: Double, note: String) = withContext(io) {
        if (amount > 0) insertCredit(customerId, CreditType.UTANG, amount, note, null)
    }

    suspend fun recordPayment(customerId: Long, amount: Double, note: String) = withContext(io) {
        if (amount > 0) insertCredit(customerId, CreditType.PAYMENT, amount, note, null)
    }

    private fun insertCredit(customerId: Long, type: CreditType, amount: Double, note: String, saleId: Long?) {
        helper.writableDatabase.insertOrThrow("credit_entries", null, ContentValues().apply {
            put("customer_id", customerId)
            put("type", type.name)
            put("amount", amount)
            put("note", note)
            if (saleId != null) put("sale_id", saleId) else putNull("sale_id")
            put("created_at", System.currentTimeMillis())
        })
    }

    // ------------------------------------------------------------------- sales

    /**
     * Records a sale atomically: sale header, line items, stock deduction and -
     * when paid on utang - an entry in the customer's credit ledger.
     */
    suspend fun recordSale(
        lines: List<CartLine>,
        payment: PaymentMethod,
        customerId: Long?,
    ): Long = withContext(io) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val total = lines.sumOf { it.subtotal }
            val profit = lines.sumOf { it.profit }
            val saleId = db.insertOrThrow("sales", null, ContentValues().apply {
                put("total", total)
                put("profit", profit)
                put("payment", payment.name)
                if (customerId != null) put("customer_id", customerId) else putNull("customer_id")
                put("created_at", System.currentTimeMillis())
                put("voided", 0)
                put("void_reason", "")
            })
            lines.forEach { line ->
                db.insertOrThrow("sale_items", null, ContentValues().apply {
                    put("sale_id", saleId)
                    put("product_id", line.product.id)
                    put("name", line.product.name)
                    put("emoji", line.product.emoji)
                    put("qty", line.qty)
                    put("price", line.product.price)
                    put("cost", line.product.cost)
                })
                db.execSQL(
                    "UPDATE products SET stock = MAX(0, stock - ?) WHERE id = ?",
                    arrayOf<Any?>(line.qty, line.product.id),
                )
            }
            if (payment == PaymentMethod.UTANG && customerId != null) {
                insertCredit(customerId, CreditType.UTANG, total, "Sale #$saleId", saleId)
            }
            db.setTransactionSuccessful()
            saleId
        } finally {
            db.endTransaction()
        }
    }

    /** Void/refund a sale: mark voided, restore stock, reverse any linked utang. */
    suspend fun voidSale(saleId: Long, reason: String): Boolean = withContext(io) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val cursor = db.rawQuery(
                "SELECT payment, voided FROM sales WHERE id = ?", arrayOf(saleId.toString()),
            ).use { c ->
                if (!c.moveToFirst()) return@withContext false
                val payment = c.getString(0)
                val voided = c.getInt(1) != 0
                payment to voided
            }
            val (payment, voided) = cursor
            if (voided) return@withContext false

            db.rawQuery("SELECT product_id, qty FROM sale_items WHERE sale_id = ?", arrayOf(saleId.toString())).use { c ->
                while (c.moveToNext()) {
                    val productId = c.getLong(0)
                    val qty = c.getInt(1)
                    db.execSQL(
                        "UPDATE products SET stock = stock + ? WHERE id = ?",
                        arrayOf<Any?>(qty, productId),
                    )
                }
            }
            if (payment == PaymentMethod.UTANG.name) {
                db.delete("credit_entries", "sale_id = ? AND type = ?", arrayOf(saleId.toString(), CreditType.UTANG.name))
            }
            db.update("sales", ContentValues().apply {
                put("voided", 1)
                put("void_reason", reason)
            }, "id = ?", arrayOf(saleId.toString()))
            db.setTransactionSuccessful()
            true
        } finally {
            db.endTransaction()
        }
    }

    suspend fun saleItems(saleId: Long): List<SaleItemRow> = withContext(io) {
        helper.readableDatabase.rawQuery(
            "SELECT * FROM sale_items WHERE sale_id = ? ORDER BY id", arrayOf(saleId.toString()),
        ).use { c -> buildList { while (c.moveToNext()) add(c.toSaleItemRow()) } }
    }

    suspend fun salesSince(since: Long): List<Sale> = withContext(io) {
        helper.readableDatabase.rawQuery(
            """
            SELECT s.id, s.total, s.profit, s.payment, c.name, s.created_at, s.voided, s.void_reason
            FROM sales s LEFT JOIN customers c ON c.id = s.customer_id
            WHERE s.created_at >= ?
            ORDER BY s.created_at DESC
            """.trimIndent(), arrayOf(since.toString()),
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        Sale(
                            id = c.getLong(0),
                            total = c.getDouble(1),
                            profit = c.getDouble(2),
                            payment = PaymentMethod.valueOf(c.getString(3)),
                            customerName = if (c.isNull(4)) null else c.getString(4),
                            createdAt = c.getLong(5),
                            voided = c.getInt(6) != 0,
                            voidReason = c.getString(7),
                        )
                    )
                }
            }
        }
    }

    suspend fun todayTotals(): Pair<Double, Double> = totalsSince(dayStart(System.currentTimeMillis()))

    suspend fun yesterdayTotals(): Pair<Double, Double> {
        val start = dayStart(System.currentTimeMillis()) - 24L * 60 * 60 * 1000
        return totalsSince(start, until = dayStart(System.currentTimeMillis()))
    }

    suspend fun periodTotals(since: Long): Pair<Double, Double> = totalsSince(since)

    private suspend fun totalsSince(since: Long, until: Long = Long.MAX_VALUE): Pair<Double, Double> =
        withContext(io) {
            helper.readableDatabase.rawQuery(
                "SELECT COALESCE(SUM(total), 0), COALESCE(SUM(profit), 0) FROM sales WHERE created_at >= ? AND created_at < ? AND voided = 0",
                arrayOf(since.toString(), until.toString()),
            ).use { c ->
                if (c.moveToFirst()) c.getDouble(0) to c.getDouble(1) else 0.0 to 0.0
            }
        }

    /** Day-by-day sales, profit and expenses with gaps filled in. */
    suspend fun dailyTotals(since: Long): List<DayTotal> = withContext(io) {
        val byDay = HashMap<Long, DayTotal>()
        helper.readableDatabase.rawQuery(
            "SELECT created_at, total, profit FROM sales WHERE created_at >= ? AND voided = 0 ORDER BY created_at",
            arrayOf(since.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                val key = dayStart(c.getLong(0))
                val prev = byDay[key]
                byDay[key] = if (prev == null) {
                    DayTotal(key, c.getDouble(1), c.getDouble(2))
                } else {
                    prev.copy(total = prev.total + c.getDouble(1), profit = prev.profit + c.getDouble(2))
                }
            }
        }
        helper.readableDatabase.rawQuery(
            "SELECT created_at, amount FROM expenses WHERE created_at >= ?", arrayOf(since.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                val key = dayStart(c.getLong(0))
                val prev = byDay[key]
                byDay[key] = if (prev == null) {
                    DayTotal(key, 0.0, 0.0, c.getDouble(1))
                } else {
                    prev.copy(expense = prev.expense + c.getDouble(1))
                }
            }
        }
        val result = mutableListOf<DayTotal>()
        val cal = Calendar.getInstance().apply { timeInMillis = dayStart(since) }
        val end = dayStart(System.currentTimeMillis())
        while (cal.timeInMillis <= end) {
            result.add(byDay[cal.timeInMillis] ?: DayTotal(cal.timeInMillis, 0.0, 0.0, 0.0))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        result
    }

    suspend fun topProducts(since: Long): List<TopProduct> = withContext(io) {
        helper.readableDatabase.rawQuery(
            """
            SELECT si.name, si.emoji, SUM(si.qty), SUM(si.qty * si.price)
            FROM sale_items si JOIN sales s ON s.id = si.sale_id
            WHERE s.created_at >= ? AND s.voided = 0
            GROUP BY si.name, si.emoji
            ORDER BY 3 DESC
            LIMIT 5
            """.trimIndent(), arrayOf(since.toString()),
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(TopProduct(c.getString(0), c.getString(1), c.getInt(2), c.getDouble(3)))
                }
            }
        }
    }

    suspend fun bestSellerToday(): TopProduct? = topProducts(dayStart(System.currentTimeMillis())).firstOrNull()

    // ---------------------------------------------------------------- expenses

    suspend fun expensesSince(since: Long): List<Expense> = withContext(io) {
        helper.readableDatabase.rawQuery(
            "SELECT * FROM expenses WHERE created_at >= ? ORDER BY created_at DESC",
            arrayOf(since.toString()),
        ).use { c -> buildList { while (c.moveToNext()) add(c.toExpense()) } }
    }

    suspend fun expensesTotal(since: Long): Double = withContext(io) {
        helper.readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE created_at >= ?",
            arrayOf(since.toString()),
        ).use { c -> if (c.moveToFirst()) c.getDouble(0) else 0.0 }
    }

    suspend fun addExpense(amount: Double, category: String, note: String): Long = withContext(io) {
        helper.writableDatabase.insertOrThrow("expenses", null, ContentValues().apply {
            put("amount", amount)
            put("category", category)
            put("note", note)
            put("created_at", System.currentTimeMillis())
        })
    }

    suspend fun deleteExpense(id: Long) = withContext(io) {
        helper.writableDatabase.delete("expenses", "id = ?", arrayOf(id.toString()))
        Unit
    }

    // ------------------------------------------------------------ cash closings

    /** Cash sales minus expenses since the last closing, and when that closing was (null if none). */
    suspend fun expectedCash(): Pair<Double, Long?> = withContext(io) {
        val db = helper.readableDatabase
        val lastClosing = db.rawQuery(
            "SELECT COALESCE(MAX(created_at), 0) FROM cash_closings", null,
        ).use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }

        val cashSales = db.rawQuery(
            "SELECT COALESCE(SUM(total), 0) FROM sales WHERE created_at > ? AND payment = 'CASH' AND voided = 0",
            arrayOf(lastClosing.toString()),
        ).use { c -> if (c.moveToFirst()) c.getDouble(0) else 0.0 }

        val expenses = db.rawQuery(
            "SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE created_at > ?",
            arrayOf(lastClosing.toString()),
        ).use { c -> if (c.moveToFirst()) c.getDouble(0) else 0.0 }

        (cashSales - expenses) to lastClosing.takeIf { it > 0L }
    }

    suspend fun cashClosings(): List<CashClosing> = withContext(io) {
        helper.readableDatabase.rawQuery(
            "SELECT * FROM cash_closings ORDER BY created_at DESC LIMIT 20", null,
        ).use { c -> buildList { while (c.moveToNext()) add(c.toCashClosing()) } }
    }

    suspend fun addCashClosing(countedCash: Double, note: String): CashClosing = withContext(io) {
        val (expected, _) = expectedCash()
        val variance = countedCash - expected
        val now = System.currentTimeMillis()
        val id = helper.writableDatabase.insertOrThrow("cash_closings", null, ContentValues().apply {
            put("expected_cash", expected)
            put("counted_cash", countedCash)
            put("variance", variance)
            put("note", note)
            put("created_at", now)
        })
        CashClosing(id, expected, countedCash, variance, note, now)
    }

    // ------------------------------------------------------------ backup / reset

    /** Full lossless JSON backup of all tables - restore with [restoreFromJson]. */
    suspend fun exportJson(): String = withContext(io) {
        val db = helper.readableDatabase
        val root = JSONObject()
        root.put("app", BACKUP_APP_ID)
        root.put("version", DbHelper.DB_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val products = JSONArray()
        db.rawQuery("SELECT * FROM products", null).use { c ->
            while (c.moveToNext()) {
                products.put(JSONObject().apply {
                    put("id", c.getLong(0)); put("name", c.getString(1)); put("emoji", c.getString(2))
                    put("price", c.getDouble(3)); put("cost", c.getDouble(4)); put("stock", c.getInt(5))
                    put("low_stock", c.getInt(6)); put("category", c.getString(7))
                    if (!c.isNull(8)) put("expiry", c.getLong(8))
                    put("sku", c.getString(9)); put("unit", c.getString(10))
                })
            }
        }
        root.put("products", products)

        val customers = JSONArray()
        db.rawQuery("SELECT * FROM customers", null).use { c ->
            while (c.moveToNext()) {
                customers.put(JSONObject().apply {
                    put("id", c.getLong(0)); put("name", c.getString(1))
                    put("phone", c.getString(2)); put("created_at", c.getLong(3))
                })
            }
        }
        root.put("customers", customers)

        val sales = JSONArray()
        db.rawQuery("SELECT * FROM sales", null).use { c ->
            while (c.moveToNext()) {
                sales.put(JSONObject().apply {
                    put("id", c.getLong(0)); put("total", c.getDouble(1)); put("profit", c.getDouble(2))
                    put("payment", c.getString(3))
                    if (!c.isNull(4)) put("customer_id", c.getLong(4))
                    put("created_at", c.getLong(5)); put("voided", c.getInt(6))
                    put("void_reason", c.getString(7))
                })
            }
        }
        root.put("sales", sales)

        val saleItems = JSONArray()
        db.rawQuery("SELECT * FROM sale_items", null).use { c ->
            while (c.moveToNext()) {
                saleItems.put(JSONObject().apply {
                    put("id", c.getLong(0)); put("sale_id", c.getLong(1)); put("product_id", c.getLong(2))
                    put("name", c.getString(3)); put("emoji", c.getString(4)); put("qty", c.getInt(5))
                    put("price", c.getDouble(6)); put("cost", c.getDouble(7))
                })
            }
        }
        root.put("sale_items", saleItems)

        val credits = JSONArray()
        db.rawQuery("SELECT * FROM credit_entries", null).use { c ->
            while (c.moveToNext()) {
                credits.put(JSONObject().apply {
                    put("id", c.getLong(0)); put("customer_id", c.getLong(1)); put("type", c.getString(2))
                    put("amount", c.getDouble(3)); put("note", c.getString(4))
                    if (!c.isNull(5)) put("sale_id", c.getLong(5))
                    put("created_at", c.getLong(6))
                })
            }
        }
        root.put("credit_entries", credits)

        val expenses = JSONArray()
        db.rawQuery("SELECT * FROM expenses", null).use { c ->
            while (c.moveToNext()) {
                expenses.put(JSONObject().apply {
                    put("id", c.getLong(0)); put("amount", c.getDouble(1)); put("category", c.getString(2))
                    put("note", c.getString(3)); put("created_at", c.getLong(4))
                })
            }
        }
        root.put("expenses", expenses)

        val closings = JSONArray()
        db.rawQuery("SELECT * FROM cash_closings", null).use { c ->
            while (c.moveToNext()) {
                closings.put(JSONObject().apply {
                    put("id", c.getLong(0)); put("expected_cash", c.getDouble(1))
                    put("counted_cash", c.getDouble(2)); put("variance", c.getDouble(3))
                    put("note", c.getString(4)); put("created_at", c.getLong(5))
                })
            }
        }
        root.put("cash_closings", closings)
        root.toString(2)
    }

    /** Restores a JSON backup in one transaction. Throws if the file is invalid. */
    suspend fun restoreFromJson(json: String) = withContext(io) {
        val root = JSONObject(json)
        require(root.optString("app") == BACKUP_APP_ID) { "Not a TindaKo backup" }
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val tables = listOf("sale_items", "sales", "credit_entries", "expenses", "cash_closings", "customers", "products")
            tables.forEach { db.delete(it, null, null) }
            db.execSQL("DELETE FROM sqlite_sequence")

            fun each(key: String, block: (JSONObject) -> Unit) {
                val arr = root.optJSONArray(key) ?: return
                for (i in 0 until arr.length()) block(arr.getJSONObject(i))
            }

            each("products") { o -> db.insertOrThrow("products", null, ContentValues().apply {
                put("id", o.getLong("id")); put("name", o.getString("name")); put("emoji", o.getString("emoji"))
                put("price", o.getDouble("price")); put("cost", o.getDouble("cost")); put("stock", o.getInt("stock"))
                put("low_stock", o.getInt("low_stock")); put("category", o.getString("category"))
                if (o.isNull("expiry")) putNull("expiry") else put("expiry", o.getLong("expiry"))
                put("sku", o.optString("sku")); put("unit", o.optString("unit", "pc"))
            }) }
            each("customers") { o -> db.insertOrThrow("customers", null, ContentValues().apply {
                put("id", o.getLong("id")); put("name", o.getString("name"))
                put("phone", o.optString("phone")); put("created_at", o.getLong("created_at"))
            }) }
            each("sales") { o -> db.insertOrThrow("sales", null, ContentValues().apply {
                put("id", o.getLong("id")); put("total", o.getDouble("total")); put("profit", o.getDouble("profit"))
                put("payment", o.getString("payment"))
                if (o.isNull("customer_id")) putNull("customer_id") else put("customer_id", o.getLong("customer_id"))
                put("created_at", o.getLong("created_at")); put("voided", o.optInt("voided"))
                put("void_reason", o.optString("void_reason"))
            }) }
            each("sale_items") { o -> db.insertOrThrow("sale_items", null, ContentValues().apply {
                put("id", o.getLong("id")); put("sale_id", o.getLong("sale_id"))
                put("product_id", o.getLong("product_id")); put("name", o.getString("name"))
                put("emoji", o.getString("emoji")); put("qty", o.getInt("qty"))
                put("price", o.getDouble("price")); put("cost", o.getDouble("cost"))
            }) }
            each("credit_entries") { o -> db.insertOrThrow("credit_entries", null, ContentValues().apply {
                put("id", o.getLong("id")); put("customer_id", o.getLong("customer_id"))
                put("type", o.getString("type")); put("amount", o.getDouble("amount"))
                put("note", o.optString("note"))
                if (o.isNull("sale_id")) putNull("sale_id") else put("sale_id", o.getLong("sale_id"))
                put("created_at", o.getLong("created_at"))
            }) }
            each("expenses") { o -> db.insertOrThrow("expenses", null, ContentValues().apply {
                put("id", o.getLong("id")); put("amount", o.getDouble("amount"))
                put("category", o.optString("category", "Other")); put("note", o.optString("note"))
                put("created_at", o.getLong("created_at"))
            }) }
            each("cash_closings") { o -> db.insertOrThrow("cash_closings", null, ContentValues().apply {
                put("id", o.getLong("id")); put("expected_cash", o.getDouble("expected_cash"))
                put("counted_cash", o.getDouble("counted_cash")); put("variance", o.getDouble("variance"))
                put("note", o.optString("note")); put("created_at", o.getLong("created_at"))
            }) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Full CSV backup that can be opened in a spreadsheet. */
    suspend fun exportCsv(): String = withContext(io) {
        val db = helper.readableDatabase
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val sb = StringBuilder()
        sb.appendLine("TindaKo backup,$stamp")

        sb.appendLine()
        sb.appendLine("PRODUCTS")
        sb.appendLine("name,emoji,sku,unit,price,cost,stock,low_stock,category,expiry")
        db.rawQuery("SELECT name, emoji, sku, unit, price, cost, stock, low_stock, category, expiry FROM products ORDER BY name", null).use { c ->
            while (c.moveToNext()) {
                sb.appendLine(
                    listOf(
                        csv(c.getString(0)), csv(c.getString(1)), csv(c.getString(2)), csv(c.getString(3)),
                        c.getDouble(4), c.getDouble(5), c.getInt(6), c.getInt(7), csv(c.getString(8)),
                        if (c.isNull(9)) "" else SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(c.getLong(9))),
                    ).joinToString(",")
                )
            }
        }

        sb.appendLine()
        sb.appendLine("CUSTOMERS")
        sb.appendLine("name,phone,balance")
        db.rawQuery(
            """
            SELECT c.name, c.phone, COALESCE(SUM(CASE e.type WHEN 'UTANG' THEN e.amount ELSE -e.amount END), 0)
            FROM customers c LEFT JOIN credit_entries e ON e.customer_id = c.id
            GROUP BY c.id ORDER BY c.name
            """.trimIndent(), null,
        ).use { c ->
            while (c.moveToNext()) sb.appendLine("${csv(c.getString(0))},${csv(c.getString(1))},${c.getDouble(2)}")
        }

        sb.appendLine()
        sb.appendLine("CREDIT LEDGER")
        sb.appendLine("customer,type,amount,note,date")
        db.rawQuery(
            """
            SELECT c.name, e.type, e.amount, e.note, e.created_at
            FROM credit_entries e JOIN customers c ON c.id = e.customer_id
            ORDER BY e.created_at
            """.trimIndent(), null,
        ).use { c ->
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            while (c.moveToNext()) {
                sb.appendLine("${csv(c.getString(0))},${c.getString(1)},${c.getDouble(2)},${csv(c.getString(3))},${fmt.format(Date(c.getLong(4)))}")
            }
        }

        sb.appendLine()
        sb.appendLine("SALES")
        sb.appendLine("id,total,profit,payment,customer,voided,date")
        db.rawQuery(
            "SELECT s.id, s.total, s.profit, s.payment, c.name, s.voided, s.created_at FROM sales s LEFT JOIN customers c ON c.id = s.customer_id ORDER BY s.created_at",
            null,
        ).use { c ->
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            while (c.moveToNext()) {
                sb.appendLine(
                    "${c.getLong(0)},${c.getDouble(1)},${c.getDouble(2)},${c.getString(3)},${csv(if (c.isNull(4)) "" else c.getString(4))},${c.getInt(5)},${fmt.format(Date(c.getLong(6)))}"
                )
            }
        }

        sb.appendLine()
        sb.appendLine("EXPENSES")
        sb.appendLine("amount,category,note,date")
        db.rawQuery("SELECT amount, category, note, created_at FROM expenses ORDER BY created_at", null).use { c ->
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            while (c.moveToNext()) {
                sb.appendLine("${c.getDouble(0)},${csv(c.getString(1))},${csv(c.getString(2))},${fmt.format(Date(c.getLong(3)))}")
            }
        }

        sb.appendLine()
        sb.appendLine("CASH CLOSINGS")
        sb.appendLine("expected_cash,counted_cash,variance,note,date")
        db.rawQuery("SELECT expected_cash, counted_cash, variance, note, created_at FROM cash_closings ORDER BY created_at", null).use { c ->
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            while (c.moveToNext()) {
                sb.appendLine("${c.getDouble(0)},${c.getDouble(1)},${c.getDouble(2)},${csv(c.getString(3))},${fmt.format(Date(c.getLong(4)))}")
            }
        }
        sb.toString()
    }

    /** Erases everything, optionally re-seeding the demo tindahan. */
    suspend fun resetData(seedDemo: Boolean) = withContext(io) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            listOf("sale_items", "sales", "credit_entries", "expenses", "cash_closings", "customers", "products").forEach {
                db.delete(it, null, null)
            }
            db.execSQL("DELETE FROM sqlite_sequence")
            if (seedDemo) helper.seedDemoData(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // ------------------------------------------------------------------ helpers

    private fun productValues(
        name: String, emoji: String, price: Double, cost: Double, stock: Int,
        lowStockAt: Int, category: String, expiry: Long?, sku: String, unit: String,
    ) = ContentValues().apply {
        put("name", name)
        put("emoji", emoji)
        put("price", price)
        put("cost", cost)
        put("stock", stock)
        put("low_stock", lowStockAt)
        put("category", category)
        if (expiry != null) put("expiry", expiry) else putNull("expiry")
        put("sku", sku)
        put("unit", unit)
    }

    private fun Cursor.toProduct() = Product(
        id = getLong(getColumnIndexOrThrow("id")),
        name = getString(getColumnIndexOrThrow("name")),
        emoji = getString(getColumnIndexOrThrow("emoji")),
        price = getDouble(getColumnIndexOrThrow("price")),
        cost = getDouble(getColumnIndexOrThrow("cost")),
        stock = getInt(getColumnIndexOrThrow("stock")),
        lowStockAt = getInt(getColumnIndexOrThrow("low_stock")),
        category = getString(getColumnIndexOrThrow("category")),
        expiry = if (isNull(getColumnIndexOrThrow("expiry"))) null else getLong(getColumnIndexOrThrow("expiry")),
        sku = getString(getColumnIndexOrThrow("sku")),
        unit = getString(getColumnIndexOrThrow("unit")),
    )

    private fun Cursor.toExpense() = Expense(
        id = getLong(getColumnIndexOrThrow("id")),
        amount = getDouble(getColumnIndexOrThrow("amount")),
        category = getString(getColumnIndexOrThrow("category")),
        note = getString(getColumnIndexOrThrow("note")),
        createdAt = getLong(getColumnIndexOrThrow("created_at")),
    )

    private fun Cursor.toCashClosing() = CashClosing(
        id = getLong(getColumnIndexOrThrow("id")),
        expectedCash = getDouble(getColumnIndexOrThrow("expected_cash")),
        countedCash = getDouble(getColumnIndexOrThrow("counted_cash")),
        variance = getDouble(getColumnIndexOrThrow("variance")),
        note = getString(getColumnIndexOrThrow("note")),
        createdAt = getLong(getColumnIndexOrThrow("created_at")),
    )

    private fun Cursor.toSaleItemRow() = SaleItemRow(
        id = getLong(getColumnIndexOrThrow("id")),
        saleId = getLong(getColumnIndexOrThrow("sale_id")),
        productId = getLong(getColumnIndexOrThrow("product_id")),
        name = getString(getColumnIndexOrThrow("name")),
        emoji = getString(getColumnIndexOrThrow("emoji")),
        qty = getInt(getColumnIndexOrThrow("qty")),
        price = getDouble(getColumnIndexOrThrow("price")),
        cost = getDouble(getColumnIndexOrThrow("cost")),
    )

    private fun csv(value: String): String =
        if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }

    companion object {
        /** The app's original name. Keep it, or existing backup files stop restoring. */
        private const val BACKUP_APP_ID = "SariTech"

        fun dayStart(millis: Long): Long = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        fun sinceDays(days: Int): Long = dayStart(System.currentTimeMillis()) - (days - 1).coerceAtLeast(0) * 24L * 60 * 60 * 1000
    }
}
