package com.saritech.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.saritech.data.CartLine
import com.saritech.data.CashClosing
import com.saritech.data.CreditEntry
import com.saritech.data.CustomerWithBalance
import com.saritech.data.DayTotal
import com.saritech.data.Expense
import com.saritech.data.Lang
import com.saritech.data.PaymentMethod
import com.saritech.data.Product
import com.saritech.data.Sale
import com.saritech.data.SariTechRepository
import com.saritech.data.StockStatus
import com.saritech.data.StoreSettings
import com.saritech.data.TextSize
import com.saritech.data.ThemeMode
import com.saritech.data.TopProduct
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class Receipt(
    val id: Long,
    val total: Double,
    val profit: Double,
    val payment: PaymentMethod,
    val change: Double?,
    val customerName: String?,
    val items: List<CartLine>,
)

data class AppState(
    val ready: Boolean = false,
    val products: List<Product> = emptyList(),
    val customers: List<CustomerWithBalance> = emptyList(),
    val creditEntries: Map<Long, List<CreditEntry>> = emptyMap(),
    val todaySales: Double = 0.0,
    val todayProfit: Double = 0.0,
    val todayExpenses: Double = 0.0,
    val yesterdaySales: Double = 0.0,
    val bestSeller: TopProduct? = null,
    val recentSales: List<Sale> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val periodExpenses: Double = 0.0,
    val cashClosings: List<CashClosing> = emptyList(),
    val expectedCash: Double = 0.0,
    val expectedCashSince: String = "",
    val stockCost: Double = 0.0,
    val stockRetail: Double = 0.0,
    val cart: List<CartLine> = emptyList(),
    val settings: StoreSettings = StoreSettings(),
    val reportDays: Int = 7,
    val periodSales: Double = 0.0,
    val periodProfit: Double = 0.0,
    val dailyTotals: List<DayTotal> = emptyList(),
    val topProducts: List<TopProduct> = emptyList(),
    val periodSalesList: List<Sale> = emptyList(),
    val receipt: Receipt? = null,
    val message: String? = null,
) {
    val totalUtang: Double get() = customers.sumOf { it.balance }
    val customersWithUtang: Int get() = customers.count { it.balance > 0.0 }
    val netTodayProfit: Double get() = todayProfit - todayExpenses
    val netPeriodProfit: Double get() = periodProfit - periodExpenses
    val lowStock: List<Product> get() = products.filter { it.stockStatus == StockStatus.LOW }
    val outOfStock: List<Product> get() = products.filter { it.stockStatus == StockStatus.OUT }
    val expiringSoon: List<Product> get() = products.filter {
        it.expiry != null && it.expiry <= System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000
    }
    val cartTotal: Double get() = cart.sumOf { it.subtotal }
    val cartProfit: Double get() = cart.sumOf { it.profit }
    val cartCount: Int get() = cart.sumOf { it.qty }

    fun customerFor(id: Long): CustomerWithBalance? = customers.find { it.customer.id == id }
    fun entriesFor(id: Long): List<CreditEntry> = creditEntries[id].orEmpty()
}

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = SariTechRepository(application)
    private val prefs = application.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(AppState(settings = loadSettings()))
    val state: StateFlow<AppState> = _state.asStateFlow()

    private var refreshJob: Job? = null

    val strings: Strings get() = stringsFor(_state.value.settings.language)

    init {
        refresh()
    }

    // ---------------------------------------------------------------- loading

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val current = _state.value
            val products = repo.products()
            val customers = repo.customersWithBalance()
            val entries = repo.allCreditEntries().groupBy { it.customerId }
            val (todaySales, todayProfit) = repo.todayTotals()
            val (yesterdaySales, _) = repo.yesterdayTotals()
            val todayExpenses = repo.expensesTotal(SariTechRepository.dayStart(System.currentTimeMillis()))
            val best = repo.bestSellerToday()
            val recent = repo.salesSince(SariTechRepository.sinceDays(14))
            val since = SariTechRepository.sinceDays(current.reportDays)
            val (periodSales, periodProfit) = repo.periodTotals(since)
            val periodExpenses = repo.expensesTotal(since)
            val daily = repo.dailyTotals(since)
            val top = repo.topProducts(since)
            val periodList = repo.salesSince(since)
            val expenses = repo.expensesSince(SariTechRepository.sinceDays(30))
            val closings = repo.cashClosings()
            val (expectedCash, sinceLabel) = repo.expectedCash()
            val (stockCost, stockRetail, _) = repo.stockValuation()

            _state.update { s ->
                s.copy(
                    ready = true,
                    products = products,
                    customers = customers,
                    creditEntries = entries,
                    todaySales = todaySales,
                    todayProfit = todayProfit,
                    todayExpenses = todayExpenses,
                    yesterdaySales = yesterdaySales,
                    bestSeller = best,
                    recentSales = recent,
                    expenses = expenses,
                    periodExpenses = periodExpenses,
                    cashClosings = closings,
                    expectedCash = expectedCash,
                    expectedCashSince = sinceLabel,
                    stockCost = stockCost,
                    stockRetail = stockRetail,
                    periodSales = periodSales,
                    periodProfit = periodProfit,
                    dailyTotals = daily,
                    topProducts = top,
                    periodSalesList = periodList,
                    cart = s.cart.mapNotNull { line ->
                        val fresh = products.find { it.id == line.product.id }
                        when {
                            fresh == null || fresh.stock <= 0 -> null
                            else -> line.copy(product = fresh, qty = line.qty.coerceAtMost(fresh.stock))
                        }
                    },
                )
            }
        }
    }

    fun setReportDays(days: Int) {
        _state.update { it.copy(reportDays = days) }
        refresh()
    }

    // ------------------------------------------------------------------- cart

    fun addToCart(product: Product) {
        if (product.stock <= 0) return
        _state.update { s ->
            val existing = s.cart.find { it.product.id == product.id }
            val cart = if (existing == null) {
                s.cart + CartLine(product, 1)
            } else {
                s.cart.map {
                    if (it.product.id == product.id) it.copy(qty = (it.qty + 1).coerceAtMost(product.stock)) else it
                }
            }
            s.copy(cart = cart)
        }
    }

    fun decreaseCart(productId: Long) {
        _state.update { s ->
            s.copy(
                cart = s.cart.mapNotNull { line ->
                    when {
                        line.product.id != productId -> line
                        line.qty <= 1 -> null
                        else -> line.copy(qty = line.qty - 1)
                    }
                },
            )
        }
    }

    fun removeFromCart(productId: Long) {
        _state.update { s -> s.copy(cart = s.cart.filterNot { it.product.id == productId }) }
    }

    fun clearCart() {
        _state.update { it.copy(cart = emptyList()) }
    }

    fun checkout(payment: PaymentMethod, customerId: Long?, cashReceived: Double?) {
        val cart = _state.value.cart
        if (cart.isEmpty()) return
        if (payment == PaymentMethod.UTANG && customerId == null) return
        viewModelScope.launch {
            val saleId = repo.recordSale(cart, payment, customerId)
            val total = cart.sumOf { it.subtotal }
            val profit = cart.sumOf { it.profit }
            val customerName = _state.value.customers.find { it.customer.id == customerId }?.customer?.name
            _state.update {
                it.copy(
                    cart = emptyList(),
                    receipt = Receipt(
                        id = saleId,
                        total = total,
                        profit = profit,
                        payment = payment,
                        change = if (payment == PaymentMethod.CASH) (cashReceived ?: total) - total else null,
                        customerName = customerName,
                        items = cart,
                    ),
                )
            }
            refresh()
        }
    }

    fun clearReceipt() {
        _state.update { it.copy(receipt = null) }
    }

    fun receiptText(receipt: Receipt): String {
        val s = strings
        val lines = buildList {
            add("${_state.value.settings.storeEmoji} ${_state.value.settings.storeName}")
            add("────────────────────")
            receipt.items.forEach { line ->
                add("${line.product.emoji} ${line.product.name} ×${line.qty}  ${(line.product.price * line.qty).peso()}")
            }
            add("────────────────────")
            add("${s.total}: ${receipt.total.peso()}")
            add("${s.payment}: ${if (receipt.payment == PaymentMethod.CASH) s.cash else s.utang}")
            if (receipt.change != null) add("${s.change}: ${receipt.change.peso()}")
            if (receipt.customerName != null) add("${s.customerLabel}: ${receipt.customerName}")
            add("${s.profitThisSale}: ${receipt.profit.peso()}")
            add("SariTech · ${s.offlineNote}")
        }
        return lines.joinToString("\n")
    }

    // --------------------------------------------------------------- products

    fun saveProduct(
        existing: Product?,
        name: String, emoji: String, price: Double, cost: Double, stock: Int,
        lowStockAt: Int, category: String, expiry: Long?, sku: String, unit: String,
    ) {
        viewModelScope.launch {
            if (existing == null) {
                repo.addProduct(name.trim(), emoji, price, cost, stock, lowStockAt, category, expiry, sku.trim(), unit.trim().ifBlank { "pc" })
            } else {
                repo.updateProduct(
                    existing.copy(
                        name = name.trim(), emoji = emoji, price = price, cost = cost,
                        stock = stock, lowStockAt = lowStockAt, category = category, expiry = expiry,
                        sku = sku.trim(), unit = unit.trim().ifBlank { "pc" },
                    ),
                )
            }
            _state.update { it.copy(message = strings.productSaved) }
            refresh()
        }
    }

    fun restock(product: Product, qty: Int) {
        if (qty <= 0) return
        viewModelScope.launch {
            repo.restock(product.id, qty)
            _state.update { it.copy(message = strings.restocked) }
            refresh()
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repo.deleteProduct(product.id)
            refresh()
        }
    }

    // -------------------------------------------------------------- customers

    fun addCustomer(name: String, phone: String) {
        viewModelScope.launch {
            repo.addCustomer(name.trim(), phone.trim())
            _state.update { it.copy(message = strings.customerAdded) }
            refresh()
        }
    }

    fun deleteCustomer(customerId: Long) {
        viewModelScope.launch {
            repo.deleteCustomer(customerId)
            refresh()
        }
    }

    fun recordUtang(customerId: Long, amount: Double, note: String) {
        if (amount <= 0) return
        viewModelScope.launch {
            repo.recordUtang(customerId, amount, note.trim())
            _state.update { it.copy(message = strings.utangAdded) }
            refresh()
        }
    }

    fun recordPayment(customerId: Long, amount: Double, note: String) {
        if (amount <= 0) return
        viewModelScope.launch {
            repo.recordPayment(customerId, amount, note.trim())
            _state.update { it.copy(message = strings.paymentReceived) }
            refresh()
        }
    }

    // -------------------------------------------------------------- expenses

    fun addExpense(amount: Double, category: String, note: String) {
        if (amount <= 0) return
        viewModelScope.launch {
            repo.addExpense(amount, category, note.trim())
            _state.update { it.copy(message = strings.expenseSaved) }
            refresh()
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            repo.deleteExpense(id)
            refresh()
        }
    }

    // ---------------------------------------------------------- cash closings

    fun saveCashClosing(countedCash: Double, note: String) {
        viewModelScope.launch {
            repo.addCashClosing(countedCash, note.trim())
            _state.update { it.copy(message = strings.closingSaved) }
            refresh()
        }
    }

    // ----------------------------------------------------------- void / share

    fun voidSale(sale: Sale) {
        viewModelScope.launch {
            repo.voidSale(sale.id, "Voided by owner")
            refresh()
        }
    }

    fun sendReceipt(context: Context, receipt: Receipt) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, receiptText(receipt))
        }
        runCatching { context.startActivity(Intent.createChooser(intent, strings.shareReceipt)) }
    }

    fun copyText(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("SariTech", text))
    }

    // ---------------------------------------------------------------- settings

    private fun loadSettings() = StoreSettings(
        storeName = prefs.getString(KEY_STORE, null) ?: "SariTech Store",
        ownerName = prefs.getString(KEY_OWNER, null) ?: "Boss",
        language = runCatching { Lang.valueOf(prefs.getString(KEY_LANG, Lang.EN.name)!!) }.getOrDefault(Lang.EN),
        themeMode = runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)!!) }
            .getOrDefault(ThemeMode.SYSTEM),
        textSize = runCatching { TextSize.valueOf(prefs.getString(KEY_TEXT, TextSize.NORMAL.name)!!) }
            .getOrDefault(TextSize.NORMAL),
        storeEmoji = prefs.getString(KEY_EMOJI, null) ?: "🏪",
    )

    fun setStoreName(name: String) {
        prefs.edit { putString(KEY_STORE, name) }
        _state.update { it.copy(settings = it.settings.copy(storeName = name)) }
    }

    fun setOwnerName(name: String) {
        prefs.edit { putString(KEY_OWNER, name) }
        _state.update { it.copy(settings = it.settings.copy(ownerName = name)) }
    }

    fun setLanguage(lang: Lang) {
        prefs.edit { putString(KEY_LANG, lang.name) }
        _state.update { it.copy(settings = it.settings.copy(language = lang)) }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME, mode.name) }
        _state.update { it.copy(settings = it.settings.copy(themeMode = mode)) }
    }

    fun setTextSize(size: TextSize) {
        prefs.edit { putString(KEY_TEXT, size.name) }
        _state.update { it.copy(settings = it.settings.copy(textSize = size)) }
    }

    fun setStoreEmoji(emoji: String) {
        prefs.edit { putString(KEY_EMOJI, emoji) }
        _state.update { it.copy(settings = it.settings.copy(storeEmoji = emoji)) }
    }

    // ------------------------------------------------------------ backup/reset

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            val ok = runCatching {
                val csv = repo.exportCsv()
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use {
                        it.write(csv.toByteArray())
                    } ?: error("Cannot open output stream")
                }
            }.isSuccess
            _state.update { it.copy(message = if (ok) strings.exported else strings.exportFailed) }
        }
    }

    fun exportJson(uri: Uri) {
        viewModelScope.launch {
            val ok = runCatching {
                val json = repo.exportJson()
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use {
                        it.write(json.toByteArray())
                    } ?: error("Cannot open output stream")
                }
            }.isSuccess
            _state.update { it.copy(message = if (ok) strings.exported else strings.exportFailed) }
        }
    }

    fun importJson(uri: Uri) {
        viewModelScope.launch {
            val ok = runCatching {
                val text = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                        it.bufferedReader().readText()
                    } ?: error("Cannot open input stream")
                }
                repo.restoreFromJson(text)
            }.isSuccess
            _state.update { it.copy(message = if (ok) strings.restored else strings.restoreFailed, cart = emptyList()) }
            refresh()
        }
    }

    fun resetData(seedDemo: Boolean) {
        viewModelScope.launch {
            repo.resetData(seedDemo)
            _state.update { it.copy(message = strings.dataReset, cart = emptyList()) }
            refresh()
        }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    companion object {
        private const val PREFS = "saritech_settings"
        private const val KEY_STORE = "store_name"
        private const val KEY_OWNER = "owner_name"
        private const val KEY_LANG = "language"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_TEXT = "text_size"
        private const val KEY_EMOJI = "store_emoji"
    }
}
