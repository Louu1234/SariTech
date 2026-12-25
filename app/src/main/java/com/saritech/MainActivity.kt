package com.saritech

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import com.saritech.data.ThemeMode
import com.saritech.ui.AppViewModel
import com.saritech.ui.SariTechApp
import com.saritech.ui.theme.SariTechTheme

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by lazy {
        ViewModelProvider(
            this,
            ViewModelProvider.AndroidViewModelFactory.getInstance(application),
        ).get(AppViewModel::class.java)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.state.collectAsState()
            val darkTheme = when (state.settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            SariTechTheme(
                darkTheme = darkTheme,
                largeText = state.settings.textSize == com.saritech.data.TextSize.LARGE,
            ) {
                SariTechApp(viewModel, state)
            }
        }
    }
}
