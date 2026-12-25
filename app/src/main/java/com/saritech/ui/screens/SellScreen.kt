package com.saritech.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saritech.R
import com.saritech.data.CartLine
import com.saritech.data.PaymentMethod
import com.saritech.data.Product
import com.saritech.ui.AppState
import com.saritech.ui.AppViewModel
import com.saritech.ui.Receipt
import com.saritech.ui.Strings
import com.saritech.ui.components.AmountField
import com.saritech.ui.components.AppHeader
import com.saritech.ui.components.AppIcon
import com.saritech.ui.components.ChipIcon
import com.saritech.ui.components.EmptyState
import com.saritech.ui.components.IconLabel
import com.saritech.ui.components.PaymentBadge
import com.saritech.ui.components.PrimaryButton
import com.saritech.ui.components.QtyStepper
import com.saritech.ui.components.SearchField
import com.saritech.ui.components.StockBadge
import com.saritech.ui.components.StockBar
import com.saritech.ui.components.pressable
import com.saritech.ui.fill
import com.saritech.ui.peso
import com.saritech.ui.pesoShort
import com.saritech.ui.theme.StockLow
import com.saritech.ui.theme.StockOk
import com.saritech.ui.theme.StockOut
import com.saritech.ui.theme.categoryStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellScreen(vm: AppViewModel, state: AppState, strings: Strings) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    var showCheckout by rememberSaveable { mutableStateOf(false) }

    val categories = remember(state.products) { state.products.map { it.category }.distinct().sorted() }
    val filtered = state.products.filter {
        (category.isEmpty() || it.category == category) &&
            (query.isBlank() || it.name.contains(query, ignoreCase = true) ||
                it.sku.contains(query, ignoreCase = true))
    }

    Column(Modifier.fillMaxSize()) {
        AppHeader(strings.sellTitle, subtitle = state.settings.storeName)

        SearchField(query, { query = it }, strings.searchProducts, Modifier.padding(horizontal = 20.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = category.isEmpty(),
                    onClick = { category = "" },
                    label = { Text(strings.all) },
                )
            }
            items(categories) { cat ->
                val style = categoryStyle(cat)
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(strings.categoryLabel(cat)) },
                    leadingIcon = { ChipIcon(style.icon) },
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(filtered, key = { it.id }) { product ->
                ProductCard(product, strings) { vm.addToCart(product) }
            }
            if (filtered.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(if (state.products.isEmpty()) strings.emptyStock else strings.nothingFound)
                }
            }
        }

        CartBar(state, strings, onCheckout = { showCheckout = true })
    }

    if (showCheckout) {
        CheckoutSheet(vm, state, strings, onDismiss = { showCheckout = false })
    }
    state.receipt?.let { receipt ->
        ReceiptDialog(vm, receipt, strings) { vm.clearReceipt() }
    }
}

@Composable
private fun ProductCard(product: Product, strings: Strings, onClick: () -> Unit) {
    val enabled = product.stock > 0
    val style = categoryStyle(product.category)
    val statusColor = when (product.stockStatus) {
        com.saritech.data.StockStatus.OK -> StockOk
        com.saritech.data.StockStatus.LOW -> StockLow
        com.saritech.data.StockStatus.OUT -> StockOut
    }
    val ratio = if (product.lowStockAt > 0) {
        product.stock.toFloat() / (product.lowStockAt * 3f).coerceAtLeast(1f)
    } else {
        1f
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.55f)
            .pressable(onClick = onClick, enabled = enabled),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(style.container, style.container.copy(alpha = 0.35f)),
                        ),
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(product.emoji, fontSize = 32.sp)
                    Spacer(Modifier.weight(1f))
                    StockBadge(product.stockStatus, strings, stock = product.stock)
                }
            }
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(
                    product.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.height(44.dp),
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        product.price.pesoShort(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    if (product.sku.isNotBlank()) {
                        Text(
                            "#${product.sku}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                StockBar(ratio, statusColor)
            }
        }
    }
}

@Composable
private fun CartBar(state: AppState, strings: Strings, onCheckout: () -> Unit) {
    Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    strings.itemsCount.fill("n" to state.cartCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    state.cartTotal.peso(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    "${strings.profitThisSale}: ${state.cartProfit.peso()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = onCheckout,
                enabled = state.cart.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
            ) { IconLabel(R.drawable.ic_shopping_cart, strings.checkout) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutSheet(
    vm: AppViewModel,
    state: AppState,
    strings: Strings,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var payment by rememberSaveable { mutableStateOf(PaymentMethod.CASH) }
    var customerId by rememberSaveable { mutableStateOf(-1L) }
    var cashText by rememberSaveable { mutableStateOf("") }
    val cash = cashText.toDoubleOrNull()
    val change = (cash ?: state.cartTotal) - state.cartTotal
    val isShort = change < -0.005
    val selectedCustomerId = customerId.takeIf { it > 0 }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .imePadding()
                .padding(bottom = 28.dp),
        ) {
            Text(strings.checkout, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            state.cart.forEach { line -> CartLineRow(line, vm) }
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Row {
                Text(strings.total, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                Text(
                    state.cartTotal.peso(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(strings.payment, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = payment == PaymentMethod.CASH,
                    onClick = { payment = PaymentMethod.CASH },
                    label = { Text(strings.cash) },
                    leadingIcon = { ChipIcon(R.drawable.ic_payments) },
                )
                FilterChip(
                    selected = payment == PaymentMethod.UTANG,
                    onClick = { payment = PaymentMethod.UTANG },
                    label = { Text(strings.utang) },
                    leadingIcon = { ChipIcon(R.drawable.ic_menu_book) },
                    enabled = state.customers.isNotEmpty(),
                )
            }

            if (state.customers.isEmpty()) {
                Text(
                    strings.noCustomersHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (payment == PaymentMethod.UTANG) {
                Spacer(Modifier.height(8.dp))
                if (state.customers.isNotEmpty()) {
                    Text(strings.chooseCustomer, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.customers, key = { it.customer.id }) { c ->
                            FilterChip(
                                selected = customerId == c.customer.id,
                                onClick = { customerId = c.customer.id },
                                label = { Text(c.customer.name) },
                            )
                        }
                    }
                    if (selectedCustomerId == null) {
                        Text(
                            strings.selectCustomerFirst,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(8.dp))
                AmountField(cashText, { cashText = it }, strings.cashReceived)
                LazyRow(
                    contentPadding = PaddingValues(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = cash != null && cash == state.cartTotal,
                            onClick = { cashText = String.format(Locale.US, "%.2f", state.cartTotal) },
                            label = { Text(strings.exact) },
                        )
                    }
                    items(listOf(20, 50, 100, 200, 500, 1000)) { amount ->
                        FilterChip(
                            selected = cash == amount.toDouble(),
                            onClick = { cashText = amount.toString() },
                            label = { Text("₱$amount") },
                        )
                    }
                }
                Row {
                    Text(
                        strings.change,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        if (!isShort) change.coerceAtLeast(0.0).peso() else "${strings.shortAmount} ${(-change).peso()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (!isShort) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                text = strings.completeSale,
                onClick = {
                    vm.checkout(payment, selectedCustomerId, cash)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.cart.isNotEmpty() &&
                    (if (payment == PaymentMethod.CASH) !isShort else selectedCustomerId != null),
            )
        }
    }
}

@Composable
private fun CartLineRow(line: CartLine, vm: AppViewModel) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(line.product.emoji, fontSize = 22.sp)
        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            Text(
                line.product.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${line.product.price.pesoShort()} × ${line.qty}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        QtyStepper(
            qty = line.qty,
            onMinus = { vm.decreaseCart(line.product.id) },
            onPlus = { vm.addToCart(line.product) },
        )
        Text(
            line.subtotal.peso(),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun ReceiptDialog(vm: AppViewModel, receipt: Receipt, strings: Strings, onDone: () -> Unit) {
    val context = LocalContext.current
    val celebration = remember { MutableTransitionState(false).apply { targetState = true } }
    AlertDialog(
        onDismissRequest = onDone,
        confirmButton = { TextButton(onClick = onDone) { Text(strings.done) } },
        dismissButton = {
            TextButton(onClick = { vm.sendReceipt(context, receipt) }) {
                IconLabel(R.drawable.ic_share, strings.shareReceipt)
            }
        },
        title = { Text(strings.saleComplete) },
        text = {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedVisibility(celebration, enter = scaleIn(spring(dampingRatio = 0.4f)) + fadeIn()) {
                    AppIcon(R.drawable.ic_check_circle, size = 64.dp, tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    receipt.total.peso(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PaymentBadge(receipt.payment, strings)
                    if (receipt.customerName != null) {
                        Text(receipt.customerName, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "${strings.profitThisSale}: ${receipt.profit.peso()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (receipt.change != null) {
                    Text(
                        "${strings.change}: ${receipt.change.peso()}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
    )
}
