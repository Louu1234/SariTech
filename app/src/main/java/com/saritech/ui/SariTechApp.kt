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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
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
    val isRoot = route in TAB_ROUTES

    fun openDetail(target: String) {
        returnRoute = route
        route = target
    }

    BackHandler(enabled = !isRoot) { route = returnRoute }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (isRoot) {
                NavigationBar {
                    TAB_ROUTES.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab,
                            onClick = { route = tab },
                            icon = { Text(tabEmoji(tab), fontSize = 20.sp) },
                            label = { Text(tabLabel(tab, strings)) },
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
                )
                route == "sell" -> SellScreen(vm, state, strings)
                route == "stock" -> StockScreen(vm, state, strings)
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

private fun tabEmoji(tab: String): String = when (tab) {
    "home" -> "🏠"
    "sell" -> "🛒"
    "stock" -> "📦"
    "utang" -> "📒"
    else -> "📊"
}

private fun tabLabel(tab: String, strings: Strings): String = when (tab) {
    "home" -> strings.navHome
    "sell" -> strings.navSell
    "stock" -> strings.navStock
    "utang" -> strings.navUtang
    else -> strings.navReports
}
