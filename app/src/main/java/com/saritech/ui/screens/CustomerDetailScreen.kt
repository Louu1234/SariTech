package com.saritech.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.saritech.R
import com.saritech.data.CreditEntry
import com.saritech.data.CreditType
import com.saritech.ui.AppState
import com.saritech.ui.AppViewModel
import com.saritech.ui.Strings
import com.saritech.ui.components.ActionTile
import com.saritech.ui.components.AmountField
import com.saritech.ui.components.AppIcon
import com.saritech.ui.components.BackHeader
import com.saritech.ui.components.ChipIcon
import com.saritech.ui.components.ConfirmDialog
import com.saritech.ui.components.EmptyState
import com.saritech.ui.components.IconLabel
import com.saritech.ui.components.IconTile
import com.saritech.ui.components.SectionTitle
import com.saritech.ui.fill
import com.saritech.ui.formatDate
import com.saritech.ui.formatDateTime
import com.saritech.ui.peso
import com.saritech.ui.theme.PandanBright
import com.saritech.ui.theme.PandanDeep
import com.saritech.ui.theme.StockOk
import com.saritech.ui.theme.StockOkContainer
import com.saritech.ui.theme.StockOut
import com.saritech.ui.theme.StockOutContainer
import com.saritech.ui.theme.Terracotta
import com.saritech.ui.theme.TerracottaDeep
import java.util.Locale

@Composable
fun CustomerDetailScreen(
    vm: AppViewModel,
    state: AppState,
    strings: Strings,
    customerId: Long,
    onBack: () -> Unit,
) {
    val data = state.customerFor(customerId)
    if (data == null) {
        Column {
            BackHeader(strings.customers, strings.back, onBack)
            EmptyState(strings.nothingFound)
        }
        return
    }

    val entries = state.entriesFor(customerId)
    val context = LocalContext.current
    var showUtang by remember { mutableStateOf(false) }
    var showPayment by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    val hasPhone = data.customer.phone.isNotBlank()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        BackHeader(data.customer.name, strings.back, onBack)

        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .background(
                    Brush.linearGradient(
                        if (data.balance > 0) listOf(Terracotta, TerracottaDeep) else listOf(PandanBright, PandanDeep),
                    ),
                    RoundedCornerShape(24.dp),
                )
                .padding(20.dp),
        ) {
            Column {
                Text(
                    strings.balance,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.85f),
                )
                Text(
                    data.balance.peso(),
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                )
                if (hasPhone) {
                    Text(
                        data.customer.phone,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
                Text(
                    strings.customerSince.fill("date" to formatDate(data.customer.createdAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
            AppIcon(
                if (data.balance > 0) R.drawable.ic_menu_book else R.drawable.ic_check_circle,
                Modifier.align(Alignment.TopEnd),
                size = 40.dp,
                tint = Color.White.copy(alpha = 0.7f),
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ActionTile(
                R.drawable.ic_add,
                strings.addUtangAction,
                onClick = { showUtang = true },
                modifier = Modifier.weight(1f),
                accent = MaterialTheme.colorScheme.tertiaryContainer,
                content = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            ActionTile(R.drawable.ic_payments, strings.recordPayment, onClick = { showPayment = true }, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    openSms(
                        context,
                        data.customer.phone,
                        strings.smsReminder(
                            state.settings.storeName,
                            data.customer.name,
                            data.balance.peso(),
                        ),
                    )
                },
                enabled = hasPhone && data.balance > 0,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
            ) { IconLabel(R.drawable.ic_sms, strings.smsReminder) }
            OutlinedButton(
                onClick = { openDial(context, data.customer.phone) },
                enabled = hasPhone,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
            ) { IconLabel(R.drawable.ic_call, strings.callCustomer) }
        }

        SectionTitle(
            strings.history,
            Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        if (entries.isEmpty()) {
            EmptyState(strings.historyEmpty, art = painterResource(R.drawable.ic_empty_ledger))
        } else {
            entries.forEach { entry -> CreditEntryRow(entry, strings) }
        }

        TextButton(
            onClick = { showDelete = true },
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) {
            IconLabel(R.drawable.ic_delete, "${strings.delete} ${strings.customerLabel.lowercase()}")
        }
    }

    if (showUtang) {
        AmountDialog(
            title = strings.utangDialogTitle,
            confirmLabel = strings.utang,
            strings = strings,
            onConfirm = { amount, note -> vm.recordUtang(customerId, amount, note) },
            onDismiss = { showUtang = false },
        )
    }
    if (showPayment) {
        AmountDialog(
            title = strings.paymentDialogTitle,
            confirmLabel = strings.recordPayment,
            strings = strings,
            fullBalance = data.balance,
            onConfirm = { amount, note -> vm.recordPayment(customerId, amount, note) },
            onDismiss = { showPayment = false },
        )
    }
    if (showDelete) {
        ConfirmDialog(
            text = strings.deleteCustomerConfirm.fill("name" to data.customer.name),
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                showDelete = false
                vm.deleteCustomer(customerId)
                onBack()
            },
            onDismiss = { showDelete = false },
        )
    }
}

@Composable
private fun CreditEntryRow(entry: CreditEntry, strings: Strings) {
    val isUtang = entry.type == CreditType.UTANG
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(
                if (isUtang) R.drawable.ic_menu_book else R.drawable.ic_payments,
                if (isUtang) StockOutContainer else StockOkContainer,
                if (isUtang) StockOut else StockOk,
            )
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    if (isUtang) strings.utang else strings.payment,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (entry.note.isNotBlank()) {
                    Text(
                        entry.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    formatDateTime(entry.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                (if (isUtang) "+" else "−") + entry.amount.peso(),
                style = MaterialTheme.typography.titleMedium,
                color = if (isUtang) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun AmountDialog(
    title: String,
    confirmLabel: String,
    strings: Strings,
    onConfirm: (Double, String) -> Unit,
    onDismiss: () -> Unit,
    fullBalance: Double? = null,
) {
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val amount = amountText.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                AmountField(amountText, { amountText = it }, strings.amount)
                if (fullBalance != null && fullBalance > 0) {
                    Spacer(Modifier.height(6.dp))
                    FilterChip(
                        selected = amount == fullBalance,
                        onClick = { amountText = String.format(Locale.US, "%.2f", fullBalance) },
                        label = { Text("${strings.balance}: ${fullBalance.peso()}") },
                        leadingIcon = { ChipIcon(R.drawable.ic_payments) },
                    )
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
            TextButton(
                onClick = {
                    onConfirm(amount ?: 0.0, note)
                    onDismiss()
                },
                enabled = amount != null && amount > 0,
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

private fun openSms(context: Context, phone: String, body: String) {
    if (phone.isBlank()) return
    val intent = Intent(Intent.ACTION_SENDTO, "smsto:$phone".toUri()).apply {
        putExtra("sms_body", body)
    }
    runCatching { context.startActivity(intent) }
}

private fun openDial(context: Context, phone: String) {
    if (phone.isBlank()) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_DIAL, "tel:$phone".toUri()))
    }
}
