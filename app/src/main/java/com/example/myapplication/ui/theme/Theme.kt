package com.example.myapplication.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

private val Night = darkColorScheme(
    primary = Color(0xFFFF8899),
    onPrimary = Color(0xFF400B1D),
    primaryContainer = Color(0xFF72233B),
    onPrimaryContainer = Color(0xFFFFD9E1),
    secondary = Color(0xFFFFC46B),
    secondaryContainer = Color(0xFF49303F),
    onSecondaryContainer = Color(0xFFFFDAE4),
    background = Color(0xFF10111D),
    surface = Color(0xFF10111D),
    surfaceContainer = Color(0xFF1C1E30),
    surfaceContainerHigh = Color(0xFF292C40),
    onSurface = Color(0xFFF9F5FA),
    onSurfaceVariant = Color(0xFFC9C2CE)
)

private val Day = lightColorScheme(
    primary = Color(0xFFB81843),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9E1),
    onPrimaryContainer = Color(0xFF550020),
    secondary = Color(0xFF805400),
    secondaryContainer = Color(0xFFFFE0E7),
    onSecondaryContainer = Color(0xFF721035),
    background = Color(0xFFF7F7FC),
    surface = Color(0xFFF7F7FC),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFEBECF5),
    onSurface = Color(0xFF17182C),
    onSurfaceVariant = Color(0xFF57596F)
)

enum class CinePalette(val label: String, val day: Color, val night: Color) {
    BERRY("Malina", Day.primary, Night.primary),
    AMBER("Karmel", Color(0xFF924600), Color(0xFFFFB962)),
    JADE("Mięta", Color(0xFF006958), Color(0xFF5BE2BE)),
    OCEAN("Ocean", Color(0xFF075CB4), Color(0xFF8FCAFF)),
    IRIS("Fiolet", Color(0xFF6934B6), Color(0xFFCBABFF)),
    GRAPHITE("Grafit", Color(0xFF414D60), Color(0xFFC1CDDE));

    fun accent(dark: Boolean) = if (dark) night else day
}

private fun colors(palette: CinePalette, dark: Boolean): androidx.compose.material3.ColorScheme {
    val base = if (dark) Night else Day
    if (palette == CinePalette.BERRY) return base
    val accent = palette.accent(dark)
    val canvas = if (dark) Color(0xFF101015) else Color.White
    val ink = lerp(Color.Black, palette.day, 0.42f)
    val tint = lerp(canvas, accent, if (dark) 0.24f else 0.14f)
    val onTint = if (dark) lerp(accent, Color.White, 0.75f) else ink
    val surface = lerp(canvas, accent, 0.045f)
    return base.copy(
        primary = accent, onPrimary = if (dark) ink else Color.White,
        primaryContainer = tint, onPrimaryContainer = onTint,
        secondary = accent, onSecondary = if (dark) ink else Color.White,
        secondaryContainer = tint, onSecondaryContainer = onTint,
        background = surface, surface = surface, surfaceTint = accent,
        surfaceContainerLowest = canvas, surfaceContainerLow = lerp(canvas, accent, 0.07f),
        surfaceContainer = if (dark) lerp(canvas, accent, 0.10f) else Color.White,
        surfaceContainerHigh = lerp(canvas, accent, 0.13f),
        surfaceContainerHighest = lerp(canvas, accent, 0.17f),
        surfaceVariant = lerp(canvas, accent, 0.14f), outline = lerp(accent, Color.Gray, 0.65f),
        outlineVariant = lerp(canvas, accent, 0.35f), inversePrimary = palette.accent(!dark)
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: CinePalette = CinePalette.BERRY,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = colors(palette, darkTheme),
        shapes = androidx.compose.material3.Shapes(
            small = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
            medium = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
            large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
        ),
        typography = Typography,
        content = content
    )
}