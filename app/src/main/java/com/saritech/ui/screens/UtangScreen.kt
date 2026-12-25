package com.saritech.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saritech.data.CustomerWithBalance
import com.saritech.ui.AppState
import com.saritech.ui.AppViewModel
import com.saritech.ui.Strings
import com.saritech.ui.components.AppHeader
import com.saritech.ui.components.EmptyState
import com.saritech.ui.components.PrimaryButton
import com.saritech.ui.components.pressable
import com.saritech.ui.fill
import com.saritech.ui.peso
import com.saritech.ui.theme.MangoYellow
import com.saritech.ui.theme.MangoYellowLight
import com.saritech.ui.theme.SariGreen
import com.saritech.ui.theme.SariGreenDark
import androidx.core.net.toUri

@Composable
fun UtangScreen(
    vm: AppViewModel,
    state: AppState,
    strings: Strings,
    onOpenCustomer: (Long) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val filtered = state.customers.filter {
        query.isBlank() ||
            it.customer.name.contains(query, ignoreCase = true) ||
            it.customer.phone.contains(query)
    }
    val debtorsWithPhone = state.customers.filter { it.balance > 0 && it.customer.phone.isNotBlank() }

    Column(Modifier.fillMaxSize()) {
        AppHeader(
            strings.navUtang,
            subtitle = strings.customersWithUtang.fill("n" to state.customersWithUtang),
        )

        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            shape = RoundedCornerShape(22.dp),
            color = Color.Unspecified,
        ) {
            androidx.compose.foundation.layout.Box(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(listOf(MangoYellow, Color(0xFFE65100))),
                        RoundedCornerShape(22.dp),
                    )
                    .padding(18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            strings.totalOutstanding,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                        Text(
                            state.totalUtang.peso(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                        )
                    }
                    Text("📒", fontSize = 34.sp)
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            placeholder = { Text(strings.search) },
            leadingIcon = { Text("🔍") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showAdd = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    ) { Text("＋ ${strings.addCustomer}") }
                    if (debtorsWithPhone.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                openBatchSms(
                                    context,
                                    debtorsWithPhone.map { it.customer.phone },
                                    strings.smsAll(state.settings.storeName, state.totalUtang.peso()),
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        ) { Text("💬 ${strings.smsAll}") }
                    }
                }
            }
            if (filtered.isEmpty()) {
                item { EmptyState("📒", strings.noCustomersYet) }
            }
            items(filtered, key = { it.customer.id }) { data ->
                CustomerRow(data, strings) { onOpenCustomer(data.customer.id) }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showAdd) {
        AddCustomerDialog(
            strings = strings,
            onConfirm = { name, phone ->
                vm.addCustomer(name, phone)
                showAdd = false
            },
            onDismiss = { showAdd = false },
        )
    }
}

@Composable
private fun CustomerRow(data: CustomerWithBalance, strings: Strings, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().pressable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    data.customer.name.take(1).uppercase(),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(
                    data.customer.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    data.customer.phone.ifBlank { strings.noPhone },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    data.balance.peso(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (data.balance > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
                Text(
                    if (data.balance > 0) strings.balance else strings.paidUp,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AddCustomerDialog(
    strings: Strings,
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addCustomer) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.customerName) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { input ->
                        phone = input.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }
                    },
                    label = { Text(strings.phoneNumber) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name, phone) }, enabled = name.isNotBlank()) {
                Text(strings.save)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

private fun openBatchSms(context: Context, phones: List<String>, body: String) {
    val recipients = phones.distinct().joinToString(";")
    val intent = Intent(Intent.ACTION_SENDTO, "smsto:$recipients".toUri()).apply {
        putExtra("sms_body", body)
    }
    runCatching { context.startActivity(intent) }
}
