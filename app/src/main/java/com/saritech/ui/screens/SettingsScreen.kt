package com.saritech.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saritech.BuildConfig
import com.saritech.R
import com.saritech.data.Lang
import com.saritech.data.TextSize
import com.saritech.data.ThemeMode
import com.saritech.ui.AppState
import com.saritech.ui.AppViewModel
import com.saritech.ui.Strings
import com.saritech.ui.components.AppIcon
import com.saritech.ui.components.BackHeader
import com.saritech.ui.components.ConfirmDialog
import com.saritech.ui.components.IconLabel
import com.saritech.ui.components.PrimaryButton
import com.saritech.ui.components.SegmentedChoice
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
        BackHeader(strings.settings, strings.back, onBack)

        SettingsCard(strings.storeInfo, Modifier.padding(horizontal = 20.dp)) {
            Text(strings.storeEmoji, style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                StatMini(R.drawable.ic_inventory_2, state.products.size.toString(), strings.navStock, Modifier.weight(1f))
                StatMini(R.drawable.ic_group, state.customers.size.toString(), strings.customers, Modifier.weight(1f))
                StatMini(R.drawable.ic_receipt_long, state.periodSalesList.size.toString(), strings.transactions, Modifier.weight(1f))
            }
            Text(
                "${strings.stockValue}: ${state.stockCost.pesoShort()}  ·  ${strings.outstandingUtang}: ${state.totalUtang.pesoShort()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SettingsCard(strings.language, Modifier.padding(horizontal = 20.dp)) {
            SegmentedChoice(
                options = listOf(Lang.EN to strings.english, Lang.FIL to strings.filipino),
                selected = state.settings.language,
                onSelect = vm::setLanguage,
            )
        }

        SettingsCard(strings.theme, Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            SegmentedChoice(
                options = listOf(
                    ThemeMode.SYSTEM to strings.themeSystem,
                    ThemeMode.LIGHT to strings.themeLight,
                    ThemeMode.DARK to strings.themeDark,
                ),
                selected = state.settings.themeMode,
                onSelect = vm::setThemeMode,
            )
            Spacer(Modifier.height(4.dp))
            Text(strings.textSize, style = MaterialTheme.typography.labelLarge)
            SegmentedChoice(
                options = listOf(TextSize.NORMAL to strings.textNormal, TextSize.LARGE to strings.textLarge),
                selected = state.settings.textSize,
                onSelect = vm::setTextSize,
            )
        }

        SettingsCard(strings.dataSection, Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
            OutlinedButton(
                onClick = { jsonLauncher.launch("tindako-backup-$stamp.json") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) { IconLabel(R.drawable.ic_save, strings.exportJson) }
            OutlinedButton(
                onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) { IconLabel(R.drawable.ic_settings_backup_restore, strings.importJson) }
            OutlinedButton(
                onClick = { csvLauncher.launch("tindako-report-$stamp.csv") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) { IconLabel(R.drawable.ic_table_view, strings.exportCsv) }
            OutlinedButton(
                onClick = { pendingAction = "demo" },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) { IconLabel(R.drawable.ic_science, strings.loadDemoData) }
            OutlinedButton(
                onClick = { pendingAction = "erase" },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { IconLabel(R.drawable.ic_delete, strings.eraseAllData) }
        }

        SettingsCard(strings.about, Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(R.drawable.ic_storefront, size = 40.dp, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.padding(start = 10.dp)) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                    Text(
                        strings.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                "${strings.version} ${BuildConfig.VERSION_NAME} · ${strings.offlineNote}",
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
private fun StatMini(@DrawableRes icon: Int, value: String, label: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AppIcon(icon, size = 20.dp, tint = MaterialTheme.colorScheme.primary)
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
