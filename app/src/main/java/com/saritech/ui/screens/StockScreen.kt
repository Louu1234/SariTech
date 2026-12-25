package com.saritech.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saritech.data.Product
import com.saritech.data.StockStatus
import com.saritech.ui.AppState
import com.saritech.ui.AppViewModel
import com.saritech.ui.Strings
import com.saritech.ui.components.AmountField
import com.saritech.ui.components.AppHeader
import com.saritech.ui.components.ConfirmDialog
import com.saritech.ui.components.EmptyState
import com.saritech.ui.components.PrimaryButton
import com.saritech.ui.components.StockBadge
import com.saritech.ui.components.pressable
import com.saritech.ui.fill
import com.saritech.ui.formatDate
import com.saritech.ui.peso
import com.saritech.ui.pesoShort
import com.saritech.ui.theme.SariGreen
import com.saritech.ui.theme.SariGreenDark
import com.saritech.ui.theme.categoryStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class StockFilter { ALL, LOW, OUT, EXPIRING }

private val EMOJI_CHOICES = listOf(
    "☕", "🍚", "🥤", "🍜", "🧼", "🥚", "📱", "🍿", "💧",
    "🥫", "🍬", "🍞", "🧃", "🥛", "🍫", "🛒", "🧴", "🔋",
)

private val BASE_CATEGORIES = listOf("Snacks", "Drinks", "Food", "Household", "Load", "Others")
private val UNITS = listOf("pc", "pack", "sachet", "bottle", "can", "kg", "bar", "pin")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockScreen(vm: AppViewModel, state: AppState, strings: Strings) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(StockFilter.ALL) }
    var showNew by rememberSaveable { mutableStateOf(false) }
    var editorFor by remember { mutableStateOf<Product?>(null) }
    var restockFor by remember { mutableStateOf<Product?>(null) }
    var deleteFor by remember { mutableStateOf<Product?>(null) }

    val now = System.currentTimeMillis()
    val soon = now + 7L * 24 * 60 * 60 * 1000
    val filtered = state.products.filter { p ->
        (query.isBlank() || p.name.contains(query, ignoreCase = true) ||
            p.sku.contains(query, ignoreCase = true)) &&
            when (filter) {
                StockFilter.ALL -> true
                StockFilter.LOW -> p.stockStatus == StockStatus.LOW
                StockFilter.OUT -> p.stockStatus == StockStatus.OUT
                StockFilter.EXPIRING -> p.expiry != null && p.expiry <= soon
            }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            AppHeader(strings.navStock, subtitle = strings.itemsCount.fill("n" to state.products.size))

            ValuationBanner(state, strings, Modifier.padding(horizontal = 20.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                placeholder = { Text(strings.search) },
                leadingIcon = { Text("🔍") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { FilterChip(filter == StockFilter.ALL, { filter = StockFilter.ALL }, label = { Text(strings.all) }) }
                item { FilterChip(filter == StockFilter.LOW, { filter = StockFilter.LOW }, label = { Text(strings.filterLow) }) }
                item { FilterChip(filter == StockFilter.OUT, { filter = StockFilter.OUT }, label = { Text(strings.filterOut) }) }
                item { FilterChip(filter == StockFilter.EXPIRING, { filter = StockFilter.EXPIRING }, label = { Text("⏰ ${strings.filterExpiring}") }) }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (filtered.isEmpty()) {
                    item { EmptyState("📦", strings.emptyStock) }
                }
                items(filtered, key = { it.id }) { product ->
                    StockRow(
                        product = product,
                        strings = strings,
                        onEdit = { editorFor = product },
                        onRestock = { restockFor = product },
                    )
                }
                item { Spacer(Modifier.height(88.dp)) }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showNew = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            icon = { Text("＋", fontSize = 18.sp) },
            text = { Text(strings.newProduct) },
        )
    }

    if (showNew || editorFor != null) {
        ProductEditorSheet(
            vm = vm,
            strings = strings,
            product = editorFor,
            onDismiss = {
                showNew = false
                editorFor = null
            },
            onDelete = { product ->
                deleteFor = product
                showNew = false
                editorFor = null
            },
        )
    }

    restockFor?.let { product ->
        RestockDialog(
            product = product,
            strings = strings,
            onConfirm = { qty ->
                vm.restock(product, qty)
                restockFor = null
            },
            onDismiss = { restockFor = null },
        )
    }

    deleteFor?.let { product ->
        ConfirmDialog(
            text = strings.deleteProductConfirm.fill("name" to product.name),
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                vm.deleteProduct(product)
                deleteFor = null
            },
            onDismiss = { deleteFor = null },
        )
    }
}

@Composable
private fun ValuationBanner(state: AppState, strings: Strings, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(SariGreen, SariGreenDark)), RoundedCornerShape(20.dp))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(strings.stockValue, style = MaterialTheme.typography.labelSmall, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f))
                Text(
                    state.stockCost.pesoShort(),
                    style = MaterialTheme.typography.titleLarge,
                    color = androidx.compose.ui.graphics.Color.White,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${strings.stockRetail}: ${state.stockRetail.pesoShort()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
                )
            }
            Surface(color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), horizontalAlignment = Alignment.End) {
                    Text("💰", fontSize = 18.sp)
                    Text(
                        (state.stockRetail - state.stockCost).pesoShort(),
                        style = MaterialTheme.typography.labelLarge,
                        color = androidx.compose.ui.graphics.Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun StockRow(
    product: Product,
    strings: Strings,
    onEdit: () -> Unit,
    onRestock: () -> Unit,
) {
    val style = categoryStyle(product.category)
    Surface(
        modifier = Modifier.fillMaxWidth().pressable(onClick = onEdit),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = style.container,
            ) {
                Text(product.emoji, fontSize = 24.sp, modifier = Modifier.padding(8.dp))
            }
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(
                    product.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        product.price.pesoShort(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        "• ${product.unit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (product.sku.isNotBlank()) {
                        Text(
                            "• #${product.sku}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (product.expiry != null) {
                    Text(
                        "⏰ ${formatDate(product.expiry)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (product.expiry < System.currentTimeMillis()) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                StockBadge(product.stockStatus, strings, stock = product.stock)
                TextButton(onClick = onRestock, contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Text("＋", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorSheet(
    vm: AppViewModel,
    strings: Strings,
    product: Product?,
    onDismiss: () -> Unit,
    onDelete: (Product) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var emoji by remember { mutableStateOf(product?.emoji ?: "🛒") }
    var name by remember { mutableStateOf(product?.name ?: "") }
    var category by remember { mutableStateOf(product?.category ?: "Snacks") }
    var priceText by remember { mutableStateOf(product?.price?.toPlain() ?: "") }
    var costText by remember { mutableStateOf(product?.cost?.toPlain() ?: "") }
    var stockText by remember { mutableStateOf(product?.stock?.toString() ?: "0") }
    var lowText by remember { mutableStateOf(product?.lowStockAt?.toString() ?: "5") }
    var sku by remember { mutableStateOf(product?.sku ?: "") }
    var unit by remember { mutableStateOf(product?.unit ?: "pc") }
    var expiryText by remember {
        mutableStateOf(
            product?.expiry?.let { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(it)) } ?: "",
        )
    }
    var deleteConfirm by remember { mutableStateOf(false) }

    val categories = remember(product) { (BASE_CATEGORIES + listOfNotNull(product?.category)).distinct() }
    val price = priceText.toDoubleOrNull()
    val cost = costText.toDoubleOrNull() ?: 0.0
    val stock = stockText.toIntOrNull() ?: 0
    val low = lowText.toIntOrNull() ?: 5
    val expiry = parseExpiry(expiryText)
    val expiryValid = expiryText.isBlank() || expiry != null
    val canSave = name.isNotBlank() && price != null && price > 0 && expiryValid

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        ) {
            Text(
                if (product == null) strings.newProduct else strings.editProduct,
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(emoji, fontSize = 32.sp, modifier = Modifier.padding(10.dp))
                }
                Spacer(Modifier.padding(horizontal = 6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EMOJI_CHOICES) { choice ->
                        Surface(
                            modifier = Modifier.clickable { emoji = choice },
                            shape = RoundedCornerShape(10.dp),
                            color = if (emoji == choice) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                        ) {
                            Text(choice, fontSize = 20.sp, modifier = Modifier.padding(6.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(strings.productName) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )

            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text("${categoryStyle(cat).icon} $cat") },
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AmountField(priceText, { priceText = it }, strings.priceLabel, Modifier.weight(1f))
                AmountField(costText, { costText = it }, strings.costLabel, Modifier.weight(1f))
            }
            if (price != null) {
                val margin = price - cost
                val pct = if (price > 0) margin / price * 100 else 0.0
                Text(
                    "${strings.marginLabel}: ${margin.peso()} (${String.format(Locale.US, "%.0f", pct)}%)  " +
                        "· ${strings.suggestedLabel}: ${(cost * 1.25).pesoShort()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it.filter(Char::isDigit) },
                    label = { Text(strings.stockLabel) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    value = lowText,
                    onValueChange = { lowText = it.filter(Char::isDigit) },
                    label = { Text(strings.lowStockAt) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = sku,
                    onValueChange = { sku = it.take(24) },
                    label = { Text(strings.skuLabel) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it.take(12) },
                    label = { Text(strings.unitLabel) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(top = 6.dp)) {
                items(UNITS) { u ->
                    FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u) })
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = expiryText,
                onValueChange = { expiryText = it },
                label = { Text(strings.expiryDate) },
                placeholder = { Text(strings.expiryHint) },
                singleLine = true,
                isError = !expiryValid,
                supportingText = if (!expiryValid) {
                    { Text(strings.expiryInvalid) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = false, onClick = { expiryText = dateInDays(7) }, label = { Text("+1 wk") })
                FilterChip(selected = false, onClick = { expiryText = dateInDays(30) }, label = { Text("+1 mo") })
                if (expiryText.isNotBlank()) {
                    FilterChip(selected = false, onClick = { expiryText = "" }, label = { Text("✕") })
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (product != null) {
                    OutlinedButton(
                        onClick = { deleteConfirm = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text(strings.delete) }
                }
                PrimaryButton(
                    text = strings.save,
                    onClick = {
                        vm.saveProduct(product, name, emoji, price ?: 0.0, cost, stock, low, category, expiry, sku, unit)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    enabled = canSave,
                )
            }
        }
    }

    if (deleteConfirm && product != null) {
        ConfirmDialog(
            text = strings.deleteProductConfirm.fill("name" to product.name),
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                deleteConfirm = false
                onDelete(product)
            },
            onDismiss = { deleteConfirm = false },
        )
    }
}

@Composable
private fun RestockDialog(
    product: Product,
    strings: Strings,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var qtyText by remember { mutableStateOf("") }
    val qty = qtyText.toIntOrNull() ?: 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.restock} · ${product.emoji} ${product.name}") },
        text = {
            Column {
                Text("${strings.stockLabel}: ${product.stock}")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter(Char::isDigit) },
                    label = { Text(strings.restockQty) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(6, 12, 24).forEach { n ->
                        FilterChip(
                            selected = qty == n,
                            onClick = { qtyText = n.toString() },
                            label = { Text("+$n") },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(qty) }, enabled = qty > 0) { Text(strings.addStock) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

private fun Double.toPlain(): String = if (this % 1.0 == 0.0) toInt().toString() else toString()

private fun parseExpiry(text: String): Long? =
    if (text.isBlank()) {
        null
    } else {
        runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(text)?.time
        }.getOrNull()
    }

private fun dateInDays(days: Int): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US)
        .format(Date(System.currentTimeMillis() + days * 24L * 60 * 60 * 1000))
