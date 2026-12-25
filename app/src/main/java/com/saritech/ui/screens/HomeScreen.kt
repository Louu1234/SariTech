package com.saritech.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saritech.R
import com.saritech.data.Sale
import com.saritech.ui.AppState
import com.saritech.ui.AppViewModel
import com.saritech.ui.Strings
import com.saritech.ui.components.ActionTile
import com.saritech.ui.components.EmptyState
import com.saritech.ui.components.PaymentBadge
import com.saritech.ui.components.Pill
import com.saritech.ui.components.Reveal
import com.saritech.ui.components.SectionTitle
import com.saritech.ui.components.StatCard
import com.saritech.ui.components.pressable
import com.saritech.ui.fill
import com.saritech.ui.formatDate
import com.saritech.ui.formatDateTime
import com.saritech.ui.peso
import com.saritech.ui.pesoShort
import com.saritech.ui.theme.Ink
import com.saritech.ui.theme.MangoYellowLight
import com.saritech.ui.theme.SariGreen
import com.saritech.ui.theme.SariGreenDark
import com.saritech.ui.theme.StockLow
import com.saritech.ui.theme.StockLowContainer
import com.saritech.ui.theme.StockOut
import com.saritech.ui.theme.StockOutContainer
import java.util.Calendar
import java.util.Locale

@Composable
fun HomeScreen(
    vm: AppViewModel,
    state: AppState,
    strings: Strings,
    onOpenSettings: () -> Unit,
    onNavigate: (String) -> Unit,
) {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour < 12 -> strings.greetingMorning
        hour < 18 -> strings.greetingAfternoon
        else -> strings.greetingEvening
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${state.settings.storeEmoji} $greeting, ${state.settings.ownerName}!",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        state.settings.storeName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    modifier = Modifier.pressable(onClick = onOpenSettings),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text("⚙️", fontSize = 20.sp, modifier = Modifier.padding(11.dp))
                }
            }
        }

        item { HeroCard(state, strings) }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    "📒", state.totalUtang.pesoShort(), strings.outstandingUtang,
                    Modifier.weight(1f), MangoYellowLight, Ink,
                    onClick = { onNavigate("utang") },
                )
                StatCard(
                    "📦", (state.lowStock.size + state.outOfStock.size).toString(), strings.lowStockLabel,
                    Modifier.weight(1f), StockLowContainer, StockLow,
                    onClick = { onNavigate("stock") },
                )
                StatCard(
                    "⏰", state.expiringSoon.size.toString(), strings.expiringSoon,
                    Modifier.weight(1f), StockOutContainer, StockOut,
                    onClick = { onNavigate("stock") },
                )
            }
        }

        item {
            InsightStrip(state, strings, onNavigate)
        }

        item {
            Reveal(visible = state.lowStock.isNotEmpty() || state.expiringSoon.isNotEmpty()) {
                AlertsCard(state, vm, strings)
            }
        }

        item { SectionTitle(strings.quickActions) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionTile(
                        "🛒", strings.newSale,
                        onClick = { onNavigate("sell") },
                        modifier = Modifier.weight(1f),
                        accent = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    ActionTile(
                        "📦", strings.addProductAction,
                        onClick = { onNavigate("stock") },
                        modifier = Modifier.weight(1f),
                        accent = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionTile(
                        "📒", strings.addUtangAction,
                        onClick = { onNavigate("utang") },
                        modifier = Modifier.weight(1f),
                        accent = MangoYellowLight,
                        content = Color(0xFF2B2118),
                    )
                    ActionTile(
                        "📊", strings.reportsAction,
                        onClick = { onNavigate("reports") },
                        modifier = Modifier.weight(1f),
                        accent = StockLowContainer,
                        content = StockLow,
                    )
                }
            }
        }

        item { SectionTitle(strings.recentSales) }
        if (state.recentSales.isEmpty()) {
            item {
                EmptyState(
                    "🧾", strings.noSalesYet,
                    art = painterResource(R.drawable.ic_empty_ledger),
                )
            }
        } else {
            items(state.recentSales.take(5), key = { it.id }) { sale -> SaleRow(sale, strings) }
        }
    }
}

@Composable
private fun HeroCard(state: AppState, strings: Strings) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    listOf(SariGreen, SariGreenDark, Color(0xFF14421A)),
                ),
                RoundedCornerShape(26.dp),
            )
            .padding(20.dp),
    ) {
        Column(Modifier.padding(end = 110.dp)) {
            Text(
                strings.todaySales,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.85f),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                state.todaySales.pesoShort(),
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                maxLines = 1,
            )
            Spacer(Modifier.height(10.dp))
            Surface(color = Color.White.copy(alpha = 0.18f), shape = RoundedCornerShape(50)) {
                Text(
                    "📈 ${strings.todayProfit}: ${state.todayProfit.pesoShort()}",
                    Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
            }
            Spacer(Modifier.height(6.dp))
            val change = if (state.yesterdaySales > 0) {
                (state.todaySales - state.yesterdaySales) / state.yesterdaySales * 100
            } else {
                0.0
            }
            val trend = if (state.yesterdaySales <= 0) {
                "✨ ${strings.today}"
            } else {
                "${if (change >= 0) "▲ +" else "▼ "}${String.format(Locale.US, "%.0f", change)}%  ${strings.vsYesterday}"
            }
            Surface(color = Color.White.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
                Text(
                    trend,
                    Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.95f),
                )
            }
        }
        Image(
            painter = painterResource(R.drawable.ic_tindahan_hero),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 4.dp, bottom = 2.dp)
                .height(96.dp),
        )
    }
}

@Composable
private fun InsightStrip(state: AppState, strings: Strings, onNavigate: (String) -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(onClick = { onNavigate("reports") }),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("💡", fontSize = 20.sp)
            Spacer(Modifier.padding(horizontal = 4.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "${strings.netProfit}: ${state.netTodayProfit.pesoShort()}",
                    style = MaterialTheme.typography.titleMedium,
                )
                val best = state.bestSeller
                Text(
                    if (best == null) {
                        strings.noSalesYet
                    } else {
                        "${strings.bestSellerToday}: ${best.emoji} ${best.name} (${best.qty}×)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text("›", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun AlertsCard(state: AppState, vm: AppViewModel, strings: Strings) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("⚠️ ${strings.alerts}", style = MaterialTheme.typography.titleMedium)
            state.lowStock.take(3).forEach { p ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(p.emoji, fontSize = 18.sp)
                    Text(
                        p.name,
                        Modifier.weight(1f).padding(horizontal = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Pill(strings.lowStockCount.fill("n" to p.stock), StockLowContainer, StockLow)
                    Text(
                        "＋12",
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .pressable(onClick = { vm.restock(p, 12) })
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            state.expiringSoon.take(2).forEach { p ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(p.emoji, fontSize = 18.sp)
                    Text(
                        p.name,
                        Modifier.weight(1f).padding(horizontal = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Pill(
                        strings.expiresOn.fill("date" to formatDate(p.expiry ?: 0L)),
                        StockOutContainer,
                        StockOut,
                    )
                }
            }
        }
    }
}

@Composable
private fun SaleRow(sale: Sale, strings: Strings) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                Text("🧾", fontSize = 16.sp, modifier = Modifier.padding(8.dp))
            }
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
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
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    strings.profit + " " + sale.profit.peso(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
