package com.saritech.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saritech.R
import com.saritech.data.CashClosing
import com.saritech.data.DayTotal
import com.saritech.data.Expense
import com.saritech.data.Sale
import com.saritech.data.TopProduct
import com.saritech.ui.AppState
import com.saritech.ui.AppViewModel
import com.saritech.ui.Strings
import com.saritech.ui.components.AmountField
import com.saritech.ui.components.AppHeader
import com.saritech.ui.components.AppIcon
import com.saritech.ui.components.ChipIcon
import com.saritech.ui.components.ConfirmDialog
import com.saritech.ui.components.EmptyState
import com.saritech.ui.components.IconLabel
import com.saritech.ui.components.IconTile
import com.saritech.ui.components.PaymentBadge
import com.saritech.ui.components.PrimaryButton
import com.saritech.ui.components.SectionTitle
import com.saritech.ui.components.SegmentedChoice
import com.saritech.ui.components.StatCard
import com.saritech.ui.fill
import com.saritech.ui.formatDate
import com.saritech.ui.formatDateTime
import com.saritech.ui.formatDayOfMonth
import com.saritech.ui.formatWeekday
import com.saritech.ui.peso
import com.saritech.ui.pesoShort
import com.saritech.ui.theme.MangoYellow
import com.saritech.ui.theme.PandanBright
import com.saritech.ui.theme.PandanDeep
import com.saritech.ui.theme.StockOk
import com.saritech.ui.theme.StockOkContainer
import com.saritech.ui.theme.StockOut
import com.saritech.ui.theme.StockOutContainer
import com.saritech.ui.theme.expenseIcon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(vm: AppViewModel, state: AppState, strings: Strings) {
    var showExpense by remember { mutableStateOf(false) }
    var showClosing by remember { mutableStateOf(false) }
    var deleteExpenseFor by remember { mutableStateOf<Expense?>(null) }
    var voidFor by remember { mutableStateOf<Sale?>(null) }
    var section by remember { mutableStateOf(0) } // 0 = sales, 1 = expenses, 2 = cash
    val context = LocalContext.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp),
    ) {
        AppHeader(strings.reportsTitle, subtitle = state.settings.storeName)

        SegmentedChoice(
            options = listOf(1 to strings.today, 7 to strings.last7Days, 30 to strings.last30Days),
            selected = state.reportDays,
            onSelect = vm::setReportDays,
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(section == 0, { section = 0 }, label = { Text(strings.sales) }, leadingIcon = { ChipIcon(R.drawable.ic_bar_chart) })
            FilterChip(section == 1, { section = 1 }, label = { Text(strings.expenses) }, leadingIcon = { ChipIcon(R.drawable.ic_receipt) })
            FilterChip(section == 2, { section = 2 }, label = { Text(strings.cashClosing) }, leadingIcon = { ChipIcon(R.drawable.ic_point_of_sale) })
        }

        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatCard(
                R.drawable.ic_shopping_cart, state.periodSales.pesoShort(), strings.sales, Modifier.weight(1f),
                container = MaterialTheme.colorScheme.primaryContainer,
                content = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            StatCard(
                R.drawable.ic_trending_up, state.periodProfit.pesoShort(), strings.profit, Modifier.weight(1f),
                container = StockOkContainer,
                content = StockOk,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatCard(
                R.drawable.ic_receipt, state.periodExpenses.pesoShort(), strings.expenses, Modifier.weight(1f),
                container = StockOutContainer,
                content = StockOut,
            )
            StatCard(
                R.drawable.ic_savings, state.netPeriodProfit.pesoShort(), strings.netProfit, Modifier.weight(1f),
                container = MaterialTheme.colorScheme.secondaryContainer,
                content = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }

        Spacer(Modifier.height(12.dp))

        when (section) {
            0 -> {
                DailyBarChart(state.dailyTotals, strings, Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(12.dp))
                TopProductsCard(state.topProducts, strings, Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionTitle(strings.salesHistory, Modifier.weight(1f))
                    TextButton(
                        onClick = {
                            val summary = buildString {
                                appendLine("${state.settings.storeEmoji} ${state.settings.storeName} - ${strings.reportsTitle}")
                                appendLine("${strings.sales}: ${state.periodSales.peso()}")
                                appendLine("${strings.profit}: ${state.periodProfit.peso()}")
                                appendLine("${strings.expenses}: ${state.periodExpenses.peso()}")
                                appendLine("${strings.netProfit}: ${state.netPeriodProfit.peso()}")
                                appendLine("${strings.outstandingUtang}: ${state.totalUtang.peso()}")
                            }
                            vm.shareText(context, summary, strings.shareReport)
                        },
                    ) { IconLabel(R.drawable.ic_share, strings.shareReport) }
                }
                Spacer(Modifier.height(4.dp))
                if (state.periodSalesList.isEmpty()) {
                    EmptyState(
                        strings.noDataYet,
                        art = painterResource(R.drawable.ic_empty_chart),
                    )
                } else {
                    state.periodSalesList.forEach { sale ->
                        SaleHistoryRow(sale, strings, onVoid = { voidFor = sale })
                    }
                }
            }
            1 -> {
                Row(Modifier.padding(horizontal = 20.dp)) {
                    PrimaryButton(
                        text = strings.addExpense,
                        onClick = { showExpense = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(12.dp))
                SectionTitle(strings.expenseHistory, Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(4.dp))
                if (state.expenses.isEmpty()) {
                    EmptyState(strings.noDataYet, art = painterResource(R.drawable.ic_empty_chart))
                } else {
                    state.expenses.forEach { expense ->
                        ExpenseRow(expense, strings) { deleteExpenseFor = expense }
                    }
                }
            }
            2 -> {
                CashClosingCard(state, strings, onOpen = { showClosing = true })
                Spacer(Modifier.height(14.dp))
                SectionTitle(strings.closingHistory, Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(4.dp))
                if (state.cashClosings.isEmpty()) {
                    EmptyState(strings.noDataYet, art = painterResource(R.drawable.ic_empty_ledger))
                } else {
                    state.cashClosings.forEach { closing -> ClosingRow(closing, strings) }
                }
            }
        }
    }

    if (showExpense) {
        ExpenseDialog(
            strings = strings,
            onConfirm = { amount, category, note ->
                vm.addExpense(amount, category, note)
                showExpense = false
            },
            onDismiss = { showExpense = false },
        )
    }
    if (showClosing) {
        CashClosingDialog(
            state = state,
            strings = strings,
            onConfirm = { counted, note ->
                vm.saveCashClosing(counted, note)
                showClosing = false
            },
            onDismiss = { showClosing = false },
        )
    }
    deleteExpenseFor?.let { expense ->
        ConfirmDialog(
            text = strings.deleteExpenseConfirm.fill("amount" to expense.amount.peso()),
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                vm.deleteExpense(expense.id)
                deleteExpenseFor = null
            },
            onDismiss = { deleteExpenseFor = null },
        )
    }
    voidFor?.let { sale ->
        ConfirmDialog(
            text = strings.voidConfirm.fill("id" to sale.id, "amount" to sale.total.peso()),
            confirmLabel = strings.voidSale,
            cancelLabel = strings.cancel,
            onConfirm = {
                vm.voidSale(sale)
                voidFor = null
            },
            onDismiss = { voidFor = null },
        )
    }
}

@Composable
private fun DailyBarChart(days: List<DayTotal>, strings: Strings, modifier: Modifier = Modifier) {
    val max = days.maxOfOrNull { maxOf(it.total, it.expense) } ?: 0.0
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(strings.dailySales, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LegendDot(MaterialTheme.colorScheme.primary, strings.sales)
                    LegendDot(MangoYellow, strings.expenses)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().height(110.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                days.forEach { day ->
                    val salesFraction = if (max <= 0.0) 0f else (day.total / max).toFloat().coerceIn(0.02f, 1f)
                    val expenseFraction = if (max <= 0.0) 0f else (day.expense / max).toFloat().coerceIn(0f, 1f)
                    val salesAnim by animateFloatAsState(salesFraction, tween(500), label = "salesBar")
                    val expenseAnim by animateFloatAsState(expenseFraction, tween(500), label = "expenseBar")
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(88.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight(salesAnim)
                                    .background(
                                        if (day.total > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        RoundedCornerShape(topStart = 5.dp, topEnd = 2.dp),
                                    ),
                            )
                            if (day.expense > 0) {
                                Spacer(Modifier.padding(horizontal = 1.dp))
                                Box(
                                    Modifier
                                        .weight(0.5f)
                                        .fillMaxHeight(expenseAnim)
                                        .background(MangoYellow, RoundedCornerShape(topStart = 2.dp, topEnd = 5.dp)),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                days.forEachIndexed { index, day ->
                    Text(
                        text = when {
                            days.size <= 7 -> formatWeekday(day.dayStart)
                            index % 5 == 0 || index == days.lastIndex -> formatDayOfMonth(day.dayStart)
                            else -> ""
                        },
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(9.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TopProductsCard(items: List<TopProduct>, strings: Strings, modifier: Modifier = Modifier) {
    val max = items.maxOfOrNull { it.qty } ?: 0
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(strings.topProducts, style = MaterialTheme.typography.titleMedium)
            if (items.isEmpty()) {
                Text(
                    strings.noDataYet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(item.emoji, fontSize = 20.sp)
                    Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Row {
                            Text(item.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(
                                "${item.qty}×",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        val anim by animateFloatAsState(
                            if (max == 0) 0f else item.qty.toFloat() / max,
                            tween(450),
                            label = "topBar",
                        )
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(50)),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(anim)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50)),
                            )
                        }
                    }
                    Text(item.revenue.pesoShort(), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun SaleHistoryRow(sale: Sale, strings: Strings, onVoid: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(formatDateTime(sale.createdAt), style = MaterialTheme.typography.bodyMedium)
                    PaymentBadge(sale.payment, strings, sale.voided)
                }
                if (sale.customerName != null) {
                    Text(
                        sale.customerName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    sale.total.peso(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (sale.voided) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                )
                Text(
                    "${strings.profit} ${sale.profit.peso()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!sale.voided) {
                    TextButton(onClick = onVoid, contentPadding = PaddingValues(0.dp)) {
                        Text(strings.voidSale, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseDialog(
    strings: Strings,
    onConfirm: (Double, String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Delivery") }
    var note by remember { mutableStateOf("") }
    val amount = amountText.toDoubleOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addExpense) },
        text = {
            Column {
                AmountField(amountText, { amountText = it }, strings.amount)
                Spacer(Modifier.height(8.dp))
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("Delivery", "Electricity", "Rent", "Supplies", "Load", "Other").forEach { cat ->
                        item {
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(strings.categoryLabel(cat)) },
                                leadingIcon = { ChipIcon(expenseIcon(cat)) },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(strings.note) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(amount ?: 0.0, category, note) }, enabled = amount != null && amount > 0) {
                Text(strings.save)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

@Composable
private fun ExpenseRow(expense: Expense, strings: Strings, onDelete: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(expenseIcon(expense.category), StockOutContainer, StockOut)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(strings.categoryLabel(expense.category), style = MaterialTheme.typography.titleMedium)
                Text(
                    listOfNotNull(expense.note.ifBlank { null }, formatDate(expense.createdAt)).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                "−${expense.amount.peso()}",
                style = MaterialTheme.typography.titleMedium,
                color = StockOut,
            )
            IconButton(onClick = onDelete) {
                AppIcon(
                    R.drawable.ic_delete,
                    size = 20.dp,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    description = strings.delete,
                )
            }
        }
    }
}

private fun cashPeriodLabel(state: AppState, strings: Strings): String =
    state.expectedCashSince?.let { strings.sinceLabel.fill("label" to formatDateTime(it)) } ?: strings.allTime

@Composable
private fun CashClosingCard(state: AppState, strings: Strings, onOpen: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .background(
                Brush.linearGradient(listOf(PandanBright, PandanDeep)),
                RoundedCornerShape(22.dp),
            )
            .padding(18.dp),
    ) {
        Column {
            Text(
                cashPeriodLabel(state, strings),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${strings.expectedCash}: ${state.expectedCash.peso()}",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onOpen,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = PandanDeep),
            ) { IconLabel(R.drawable.ic_point_of_sale, strings.cashClosing) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CashClosingDialog(
    state: AppState,
    strings: Strings,
    onConfirm: (Double, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var countedText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val counted = countedText.toDoubleOrNull()
    val variance = (counted ?: state.expectedCash) - state.expectedCash

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        ) {
            Text(strings.cashClosing, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                cashPeriodLabel(state, strings),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp)) {
                    Text(strings.expectedCash, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Text(state.expectedCash.peso(), style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(Modifier.height(10.dp))
            AmountField(countedText, { countedText = it }, strings.countedCash)
            Row(
                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(strings.variance, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                val label = when {
                    kotlin.math.abs(variance) < 0.01 -> strings.balanced
                    variance > 0 -> "${strings.over} ${variance.peso()}"
                    else -> "${strings.short} ${(-variance).peso()}"
                }
                Text(
                    label,
                    style = MaterialTheme.typography.titleMedium,
                    color = when {
                        variance > -0.01 -> StockOk
                        else -> StockOut
                    },
                )
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(strings.note) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                text = strings.saveClosing,
                onClick = { onConfirm(counted ?: state.expectedCash, note) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ClosingRow(closing: CashClosing, strings: Strings) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(formatDateTime(closing.createdAt), style = MaterialTheme.typography.bodyMedium)
                Text(
                    "${strings.expectedCash}: ${closing.expectedCash.peso()}  ·  ${strings.countedCash}: ${closing.countedCash.peso()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (closing.note.isNotBlank()) {
                    Text(closing.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val label = when {
                kotlin.math.abs(closing.variance) < 0.01 -> strings.balanced
                closing.variance > 0 -> "+${closing.variance.peso()}"
                else -> closing.variance.peso()
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (closing.variance >= 0) StockOkContainer else StockOutContainer,
            ) {
                Text(
                    label,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (closing.variance >= 0) StockOk else StockOut,
                )
            }
        }
    }
}
