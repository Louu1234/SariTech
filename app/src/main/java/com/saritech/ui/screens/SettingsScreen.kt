package com.saritech.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.net.toUri
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saritech.data.Lang
import com.saritech.data.TextSize
import com.saritech.data.ThemeMode
import com.saritech.ui.AppState
import com.saritech.ui.AppViewModel
import com.saritech.ui.Strings
import com.saritech.ui.components.BackHeader
import com.saritech.ui.components.ConfirmDialog
import com.saritech.ui.components.PrimaryButton
import com.saritech.ui.pesoShort
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val STORE_EMOJIS = listOf("🏪", "🛒", "🥤", "🍜", "☕", "🍎", "🧺", "🏠")

@Composable
fun SettingsScreen(
    vm: AppViewModel,
    state: AppState,
    strings: Strings,
    onBack: () -> Unit,
) {
    var storeName by remember(state.settings.storeName) { mutableStateOf(state.settings.storeName) }
    var ownerName by remember(state.settings.ownerName) { mutableStateOf(state.settings.ownerName) }
    var pendingAction by remember { mutableStateOf<String?>(null) } // demo | erase | restore

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri -> uri?.let(vm::exportCsv) }

    val jsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(vm::exportJson) }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            pendingAction = "restore:$uri"
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp),
    ) {
        BackHeader(strings.settings, onBack)

        SettingsCard(strings.storeInfo, Modifier.padding(horizontal = 20.dp)) {
            Text(strings.storeEmoji, style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                STORE_EMOJIS.forEach { emoji ->
                    Surface(
                        modifier = Modifier.clickable { vm.setStoreEmoji(emoji) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (state.settings.storeEmoji == emoji) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    ) {
                        Text(emoji, fontSize = 22.sp, modifier = Modifier.padding(7.dp))
                    }
                }
            }
            OutlinedTextField(
                value = storeName,
                onValueChange = { storeName = it },
                label = { Text(strings.storeNameLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
            OutlinedTextField(
                value = ownerName,
                onValueChange = { ownerName = it },
                label = { Text(strings.ownerNameLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
            PrimaryButton(strings.saveChanges, onClick = {
                vm.setStoreName(storeName.trim().ifBlank { "My Store" })
                vm.setOwnerName(ownerName.trim().ifBlank { "Boss" })
            }, modifier = Modifier.fillMaxWidth())
        }

        SettingsCard(strings.statsSection, Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatMini("📦", state.products.size.toString(), strings.navStock, Modifier.weight(1f))
                StatMini("👥", state.customers.size.toString(), strings.customers, Modifier.weight(1f))
                StatMini("🧾", state.periodSalesList.size.toString(), strings.transactions, Modifier.weight(1f))
            }
            Text(
                "${strings.stockValue}: ${state.stockCost.pesoShort()}  ·  ${strings.outstandingUtang}: ${state.totalUtang.pesoShort()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SettingsCard(strings.language, Modifier.padding(horizontal = 20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.settings.language == Lang.EN,
                    onClick = { vm.setLanguage(Lang.EN) },
                    label = { Text("🇬🇧 ${strings.english}") },
                )
                FilterChip(
                    selected = state.settings.language == Lang.FIL,
                    onClick = { vm.setLanguage(Lang.FIL) },
                    label = { Text("🇵🇭 ${strings.filipino}") },
                )
            }
        }

        SettingsCard(strings.theme, Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.settings.themeMode == ThemeMode.SYSTEM,
                    onClick = { vm.setThemeMode(ThemeMode.SYSTEM) },
                    label = { Text(strings.themeSystem) },
                )
                FilterChip(
                    selected = state.settings.themeMode == ThemeMode.LIGHT,
                    onClick = { vm.setThemeMode(ThemeMode.LIGHT) },
                    label = { Text(strings.themeLight) },
                )
                FilterChip(
                    selected = state.settings.themeMode == ThemeMode.DARK,
                    onClick = { vm.setThemeMode(ThemeMode.DARK) },
                    label = { Text(strings.themeDark) },
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(strings.textSize, style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.settings.textSize == TextSize.NORMAL,
                    onClick = { vm.setTextSize(TextSize.NORMAL) },
                    label = { Text("Aa  ${strings.textNormal}") },
                )
                FilterChip(
                    selected = state.settings.textSize == TextSize.LARGE,
                    onClick = { vm.setTextSize(TextSize.LARGE) },
                    label = { Text("Aa  ${strings.textLarge}") },
                )
            }
        }

        SettingsCard(strings.dataSection, Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
            OutlinedButton(
                onClick = { jsonLauncher.launch("saritech-backup-$stamp.json") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) { Text("💾 ${strings.exportJson}") }
            OutlinedButton(
                onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) { Text("📥 ${strings.importJson}") }
            OutlinedButton(
                onClick = { csvLauncher.launch("saritech-report-$stamp.csv") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) { Text("📤 ${strings.exportCsv}") }
            OutlinedButton(
                onClick = { pendingAction = "demo" },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) { Text("🧪 ${strings.loadDemoData}") }
            OutlinedButton(
                onClick = { pendingAction = "erase" },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("🗑 ${strings.eraseAllData}") }
        }

        SettingsCard(strings.about, Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(state.settings.storeEmoji, fontSize = 34.sp)
                Column(Modifier.padding(start = 10.dp)) {
                    Text("SariTech 2.0", style = MaterialTheme.typography.titleLarge)
                    Text(
                        strings.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                "${strings.version} 2.0 · ${strings.offlineNote}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    pendingAction?.let { action ->
        val (text, label) = when {
            action == "demo" -> strings.demoConfirm to strings.loadDemoData
            action == "erase" -> strings.eraseConfirm to strings.eraseAllData
            action.startsWith("restore:") -> strings.restoreConfirm to strings.importJson
            else -> return@let
        }
        ConfirmDialog(
            text = text,
            confirmLabel = label,
            cancelLabel = strings.cancel,
            onConfirm = {
                when {
                    action == "demo" -> vm.resetData(true)
                    action == "erase" -> vm.resetData(false)
                    action.startsWith("restore:") -> vm.importJson(action.substringAfter("restore:").toUri())
                }
                pendingAction = null
            },
            onDismiss = { pendingAction = null },
        )
    }
}

@Composable
private fun StatMini(emoji: String, value: String, label: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 18.sp)
            Text(value, style = MaterialTheme.typography.titleMedium)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            content()
        }
    }
}
