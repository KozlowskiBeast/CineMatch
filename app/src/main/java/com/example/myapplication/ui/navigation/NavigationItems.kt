package com.example.myapplication.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector

sealed class BottomNavItem(val route: String, val title: String, val icon: ImageVector) {
    object Search : BottomNavItem("search", "Odkrywaj", Icons.Default.Explore)
    object Match : BottomNavItem("match", "Match", Icons.Default.Favorite)
    object History : BottomNavItem("history", "Biblioteka", Icons.Default.VideoLibrary)
    object Settings : BottomNavItem("settings", "Profil", Icons.Default.Person)
}