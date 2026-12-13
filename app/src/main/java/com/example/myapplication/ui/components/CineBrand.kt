package com.example.myapplication.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CineMark(modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.cine_mark), null, modifier)
}

@Composable
fun CineHeading(title: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        CineMark(Modifier.size(32.dp))
        Spacer(Modifier.width(10.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.6).sp)
    }
}

@Composable
fun MatchCelebration() {
    val progress = remember { Animatable(0f) }
    val colors = MaterialTheme.colorScheme
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(820)) }
    Box(Modifier.fillMaxWidth().height(116.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(116.dp)) {
            val t = progress.value
            repeat(14) { i ->
                val angle = i * Math.PI / 7
                val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                val distance = size.width * (0.25f + 0.24f * t)
                drawLine(if (i % 2 == 0) colors.primary else colors.secondary,
                    center + direction * distance,
                    center + direction * (distance + 10.dp.toPx() * (1f - t)),
                    strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round, alpha = 1f - t * t)
            }
        }
        CineMark(Modifier.size(72.dp).graphicsLayer {
            val t = progress.value
            scaleX = 1f - (1f - t) * (1f - t) * cos(t * 7f)
            scaleY = scaleX
            rotationZ = -12f * (1f - t)
        })
    }
}
