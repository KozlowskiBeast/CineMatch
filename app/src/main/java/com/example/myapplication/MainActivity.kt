package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.myapplication.ui.navigation.AppNavigation
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.ui.viewmodel.SettingsViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val isDarkTheme by settingsViewModel.isDarkTheme.collectAsState()

            val palette by settingsViewModel.palette.collectAsState()
            DisposableEffect(isDarkTheme) {
                val status = SystemBarStyle.auto(0, 0) { isDarkTheme }
                val navigation = SystemBarStyle.auto(0xE6FFFFFF.toInt(), 0x8010111D.toInt()) { isDarkTheme }
                enableEdgeToEdge(statusBarStyle = status, navigationBarStyle = navigation)
                onDispose { }
            }

            MyApplicationTheme(darkTheme = isDarkTheme, palette = palette) {
                AppNavigation(settingsViewModel)
            }
        }
    }
}
