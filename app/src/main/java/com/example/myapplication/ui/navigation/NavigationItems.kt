package com.example.myapplication.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class BottomNavItem(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    object Search : BottomNavItem("search", "Szukaj", Icons.Default.Search)
    object History : BottomNavItem("history", "Ostatnie", Icons.AutoMirrored.Filled.List)
    object Match : BottomNavItem("match", "Match", Icons.Default.Group)
    object Settings : BottomNavItem("settings", "Ustawienia", Icons.Default.Settings)
}
