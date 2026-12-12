package com.example.myapplication.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Night = darkColorScheme(
    primary = Color(0xFFFF98AC),
    onPrimary = Color(0xFF530020),
    primaryContainer = Color(0xFF7C1738),
    onPrimaryContainer = Color(0xFFFFD9E1),
    secondary = Color(0xFFFFC46B),
    secondaryContainer = Color(0xFF49303F),
    onSecondaryContainer = Color(0xFFFFDAE4),
    background = Color(0xFF101016),
    surface = Color(0xFF101016),
    surfaceContainer = Color(0xFF1E1E28),
    surfaceContainerHigh = Color(0xFF292934),
    onSurface = Color(0xFFF9F5FA),
    onSurfaceVariant = Color(0xFFC9C2CE)
)

private val Day = lightColorScheme(
    primary = Color(0xFFB31547),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9E1),
    onPrimaryContainer = Color(0xFF550020),
    secondary = Color(0xFF805400),
    secondaryContainer = Color(0xFFFFE0E7),
    onSecondaryContainer = Color(0xFF721035),
    background = Color(0xFFFFF8FA),
    surface = Color(0xFFFFF8FA),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF2E9F0),
    onSurface = Color(0xFF211B26),
    onSurfaceVariant = Color(0xFF615561)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) Night else Day,
        typography = Typography,
        content = content
    )
}