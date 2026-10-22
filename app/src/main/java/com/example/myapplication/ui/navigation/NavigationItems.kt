package com.example.myapplication.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.automirrored.filled.List

sealed class BottomNavItem(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    object Home : BottomNavItem("home", "Odkrywaj", Icons.Default.Home)
    object History : BottomNavItem("history", "Obejrzane", Icons.AutoMirrored.Filled.List)
    object Preferences : BottomNavItem("preferences", "Preferencje", Icons.Default.Favorite)
}
