package com.example.myapplication.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.example.myapplication.data.model.MediaType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.myapplication.data.model.Movie
import com.example.myapplication.ui.viewmodel.MatchViewModel
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun MatchScreen(
    onMovieClick: (Int, MediaType) -> Unit,
    viewModel: MatchViewModel = hiltViewModel()
) {
    val movies by viewModel.movies.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Znajdź Match!",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (isLoading) {
            Text("Pobieram filmy i seriale…")
        } else if (error != null) {
            Text(error.orEmpty())
            androidx.compose.material3.Button(onClick = viewModel::loadMovies) { Text("Spróbuj ponownie") }
        } else if (movies.isNotEmpty()) {
            // Wyświetlamy tylko pierwszą kartę na wierzchu, pod spodem ewentualnie drugą
            Box(modifier = Modifier.fillMaxSize()) {
                val topMovie = movies.first()
                androidx.compose.runtime.key(topMovie.key) {
                    SwipeableMovieCard(
                    movie = topMovie,
                    onCardClick = { onMovieClick(topMovie.id, topMovie.type) },
                    onSwipeLeft = { viewModel.onSwipeLeft(topMovie) },
                    onSwipeRight = { viewModel.onSwipeRight(topMovie) },
                    onSuperLike = {
                        val success = viewModel.onSuperLike(topMovie)
                        if (!success) {
                            Toast.makeText(context, "Limit 3 superpolubień. Możesz go odnowić, czyszcząc historię Match.", Toast.LENGTH_SHORT).show()
                        }
                        success
                    }
                    )
                }
            }
        } else {
            Text("Brak nowych tytułów do oceny.")
        }
    }
}

@Composable
fun SwipeableMovieCard(
    movie: Movie,
    onCardClick: () -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
    onSuperLike: () -> Boolean
) {
    val imageUrl = movie.posterPath?.let { "https://image.tmdb.org/t/p/w500$it" }

    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // Zresetuj pozycję przy zmianie filmu
    LaunchedEffect(movie.key) {
        offsetX.snapTo(0f)
        offsetY.snapTo(0f)
    }

    fun swipe(direction: Int, onComplete: () -> Unit) {
        scope.launch {
            offsetX.animateTo(
                targetValue = direction * 1000f,
                animationSpec = tween(300)
            )
            onComplete()
        }
    }

    fun swipeUp(onComplete: () -> Boolean) {
        scope.launch {
            val success = onComplete()
            if (success) {
                offsetY.animateTo(
                    targetValue = -1000f,
                    animationSpec = tween(300)
                )
            } else {
                // Wróć na środek jeśli brak super lajków
                offsetX.animateTo(0f)
                offsetY.animateTo(0f)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(500.dp)
                    .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                    .graphicsLayer(
                        rotationZ = offsetX.value / 60f
                    )
                    .pointerInput(movie.key) {
                        detectDragGestures(
                            onDragEnd = {
                                if (offsetX.value > 100f) {
                                    swipe(1) { onSwipeRight() }
                                } else if (offsetX.value < -100f) {
                                    swipe(-1) { onSwipeLeft() }
                                } else if (offsetY.value < -100f) {
                                    swipeUp { onSuperLike() }
                                } else {
                                    scope.launch {
                                        offsetX.animateTo(0f)
                                        offsetY.animateTo(0f)
                                    }
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                scope.launch {
                                    offsetX.snapTo(offsetX.value + dragAmount.x)
                                    offsetY.snapTo(offsetY.value + dragAmount.y)
                                }
                            }
                        )
                    }
                    .clickable { onCardClick() },
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = movie.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .align(Alignment.BottomCenter)
                            .background(Color.Black.copy(alpha = 0.5f))
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "${movie.type.label} · ${movie.title}",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Ocena: ${movie.voteAverage}/10",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                FloatingActionButton(
                    onClick = { swipe(-1) { onSwipeLeft() } },
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Odrzuć", tint = MaterialTheme.colorScheme.error)
                }

                FloatingActionButton(
                    onClick = { swipeUp { onSuperLike() } },
                    containerColor = Color(0xFF03A9F4) // Niebieski dla super like
                ) {
                    Icon(imageVector = Icons.Default.Star, contentDescription = "Super Like", tint = Color.White)
                }

                FloatingActionButton(
                    onClick = { swipe(1) { onSwipeRight() } },
                    containerColor = Color(0xFF4CAF50) // Zielony
                ) {
                    Icon(imageVector = Icons.Default.Favorite, contentDescription = "Match", tint = Color.White)
                }
            }
        }
    }
