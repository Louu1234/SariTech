package com.saritech.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.saritech.R
import com.saritech.ui.components.AppIcon
import com.saritech.ui.screens.CustomerDetailScreen
import com.saritech.ui.screens.HomeScreen
import com.saritech.ui.screens.ReportsScreen
import com.saritech.ui.screens.SellScreen
import com.saritech.ui.screens.SettingsScreen
import com.saritech.ui.screens.StockScreen
import com.saritech.ui.screens.UtangScreen

private val TAB_ROUTES = listOf("home", "sell", "stock", "utang", "reports")

@Composable
fun SariTechApp(vm: AppViewModel, state: AppState) {
    val strings = stringsFor(state.settings.language)
    val snackbar = remember { SnackbarHostState() }
    val message = state.message

    LaunchedEffect(message) {
        if (message != null) {
            snackbar.showSnackbar(message)
            vm.clearMessage()
        }
    }

    var route by rememberSaveable { mutableStateOf("home") }
    var returnRoute by rememberSaveable { mutableStateOf("home") }
    var openNewProduct by rememberSaveable { mutableStateOf(false) }
    val isRoot = route in TAB_ROUTES

    fun openDetail(target: String) {
        returnRoute = route
        route = target
    }

    BackHandler(enabled = route != "home") { route = if (isRoot) "home" else returnRoute }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (isRoot) {
                NavigationBar {
                    TAB_ROUTES.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab,
                            onClick = { route = tab },
                            icon = { AppIcon(tabIcon(tab, selected = route == tab)) },
                            label = { Text(tabLabel(tab, strings), maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                route == "home" -> HomeScreen(
                    vm = vm,
                    state = state,
                    strings = strings,
                    onOpenSettings = { openDetail("settings") },
                    onNavigate = { route = it },
                    onAddProduct = {
                        openNewProduct = true
                        route = "stock"
                    },
                )
                route == "sell" -> SellScreen(vm, state, strings)
                route == "stock" -> StockScreen(
                    vm = vm,
                    state = state,
                    strings = strings,
                    openNewProduct = openNewProduct,
                    onNewProductOpened = { openNewProduct = false },
                )
                route == "utang" -> UtangScreen(vm, state, strings) { id -> openDetail("customer:$id") }
                route == "reports" -> ReportsScreen(vm, state, strings)
                route == "settings" -> SettingsScreen(vm, state, strings, onBack = { route = returnRoute })
                route.startsWith("customer:") -> {
                    val id = route.substringAfter(':').toLongOrNull() ?: -1L
                    CustomerDetailScreen(vm, state, strings, id, onBack = { route = returnRoute })
                }
            }
        }
    }
}

private fun tabIcon(tab: String, selected: Boolean): Int = when (tab) {
    "home" -> if (selected) R.drawable.ic_home else R.drawable.ic_home_outline
    "sell" -> if (selected) R.drawable.ic_shopping_cart else R.drawable.ic_shopping_cart_outline
    "stock" -> if (selected) R.drawable.ic_inventory_2 else R.drawable.ic_inventory_2_outline
    "utang" -> if (selected) R.drawable.ic_menu_book else R.drawable.ic_menu_book_outline
    else -> if (selected) R.drawable.ic_bar_chart else R.drawable.ic_bar_chart_outline
}

private fun tabLabel(tab: String, strings: Strings): String = when (tab) {
    "home" -> strings.navHome
    "sell" -> strings.navSell
    "stock" -> strings.navStock
    "utang" -> strings.navUtang
    else -> strings.navReports
}
