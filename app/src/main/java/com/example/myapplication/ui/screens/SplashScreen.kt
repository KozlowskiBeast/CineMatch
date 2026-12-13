package com.example.myapplication.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.components.CineMark
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onNavigateToHome: () -> Unit) {
    val accent = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val highlight = androidx.compose.ui.graphics.lerp(accent, Color.White, 0.48f)
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(450))
        delay(700)
        onNavigateToHome()
    }
    Column(
        Modifier.fillMaxSize()
            .background(Brush.radialGradient(listOf(androidx.compose.ui.graphics.lerp(Color(0xFF10111D), accent, 0.24f), Color(0xFF10111D))))
            .clickable(onClickLabel = "Pomiń powitanie", onClick = onNavigateToHome)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CineMark(Modifier.size(88.dp).graphicsLayer {
            scaleX = 0.7f + 0.3f * progress.value
            scaleY = scaleX
        })
        Spacer(Modifier.height(16.dp))
        Text(
            buildAnnotatedString {
                append("Cine")
                withStyle(SpanStyle(color = highlight)) { append("Match") }
            },
            color = Color.White, fontWeight = FontWeight.Black, fontSize = 38.sp
        )
        Text("Co dziś oglądamy?", color = Color(0xFFE4DBEB), fontSize = 16.sp)
    }
}
