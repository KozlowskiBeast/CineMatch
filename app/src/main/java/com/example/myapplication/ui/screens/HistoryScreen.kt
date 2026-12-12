package com.example.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import com.example.myapplication.data.model.MediaType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.myapplication.data.local.entity.WatchedMovieEntity
import com.example.myapplication.ui.components.MovieCard
import com.example.myapplication.ui.viewmodel.HistoryTab
import com.example.myapplication.ui.viewmodel.HistoryViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    onMovieClick: (Int, MediaType) -> Unit,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val watchedMovies by viewModel.watchedMovies.collectAsState()
    val recommendedMovies by viewModel.recommendedMovies.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val error by viewModel.error.collectAsState()

    var movieToRate by remember { mutableStateOf<WatchedMovieEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {

        // NAGŁÓWEK EKRANU
        Text(
            text = "Ostatnie & Rekomendacje",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp)
        )

        // CHIPY PRZEŁĄCZANIA KATEGORII ("Obejrzane" vs "Proponowane")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            FilterChip(
                selected = selectedTab == HistoryTab.WATCHED,
                onClick = { viewModel.selectTab(HistoryTab.WATCHED) },
                label = { Text("Obejrzane (${watchedMovies.size})") },
                modifier = Modifier.padding(end = 8.dp)
            )

            FilterChip(
                selected = selectedTab == HistoryTab.RECOMMENDED,
                onClick = { viewModel.selectTab(HistoryTab.RECOMMENDED) },
                label = { Text("Proponowane") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Proponowane",
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }

        // PULL-TO-REFRESH WIZUALIZACJA ODŚWIEŻANIA ZAWARTOSCI
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (selectedTab == HistoryTab.WATCHED) {
                    // SEKCJA 1: OBEJRZANE FILMY Z MOŻLIWOŚCIĄ USUWANIA I OCENIANIA
                    if (watchedMovies.isEmpty()) {
                        Text(
                            text = "Historia jest pusta. Dodaj film lub serial, żeby otrzymać rekomendacje.",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp)
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(watchedMovies) { movie ->
                                WatchedMovieCard(
                                    movie = movie,
                                    onClick = { onMovieClick(movie.id, movie.type) },
                                    onRateClick = { movieToRate = movie },
                                    onDeleteClick = { viewModel.deleteWatchedMovie(movie) }
                                )
                            }
                        }
                    }
                } else {
                    // SEKCJA 2: PROPONOWANE NA BAZIE NAJWYŻEJ OCENIONYCH FILMÓW
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    } else if (error != null) {
                        Button(onClick = viewModel::refresh, modifier = Modifier.align(Alignment.Center)) {
                            Text("$error Spróbuj ponownie")
                        }
                    } else if (recommendedMovies.isEmpty()) {
                        Text(
                            text = "Brak propozycji w tej chwili.",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(recommendedMovies) { movie ->
                                MovieCard(
                                    title = movie.title,
                                    releaseDateBadge = movie.badge,
                                    posterPath = movie.posterPath,
                                    onClick = { onMovieClick(movie.id, movie.type) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // DIALOG DO WYSTAWIANIA / ZMIANY OCENY
    movieToRate?.let { movie ->
        RatingDialog(
            movieTitle = movie.title,
            currentRating = movie.userRating ?: 7.0f,
            onDismiss = { movieToRate = null },
            onRatingConfirmed = { newRating ->
                viewModel.updateUserRating(movie, newRating)
                movieToRate = null
            }
        )
    }
}

@Composable
fun WatchedMovieCard(
    movie: WatchedMovieEntity,
    onClick: () -> Unit,
    onRateClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val imageUrl = movie.posterPath?.let { "https://image.tmdb.org/t/p/w500$it" }

    Card(
        modifier = modifier
            .width(150.dp)
            .padding(8.dp)
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box {
            Column {
                Box {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = movie.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                    )

                    // BANNEREK WŁASNEJ OCENY U DOŁU PLAKATU
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.75f))
                            .clickable { onRateClick() }
                            .padding(vertical = 4.dp, horizontal = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Moja ocena",
                                tint = Color(0xFFFFC107),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (movie.userRating != null) "Moja: ${movie.userRating.roundToInt()}/10" else "Oceń tytuł",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Text(
                    text = "${movie.type.label} · ${movie.title}",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(8.dp)
                )
            }

            // Przycisk ikony kosza w prawym górnym rogu
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(32.dp)
                    .background(Color.Black.copy(alpha = 0.65f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Usuń z obejrzanych",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun RatingDialog(
    movieTitle: String,
    currentRating: Float,
    onDismiss: () -> Unit,
    onRatingConfirmed: (Float) -> Unit
) {
    var selectedRating by remember { mutableFloatStateOf(currentRating) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Oceń tytuł",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = movieTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Liczba wybranej oceny
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Star",
                        tint = Color(0xFFFFC107),
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${selectedRating.roundToInt()} / 10",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Wizualizacja 10 gwiazdek
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (i in 1..10) {
                        val isFilled = i <= selectedRating.roundToInt()
                        Icon(
                            imageVector = if (isFilled) Icons.Default.Star else Icons.Outlined.Star,
                            contentDescription = "Star $i",
                            tint = if (isFilled) Color(0xFFFFC107) else Color.Gray,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable { selectedRating = i.toFloat() }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Suwak precyzyjny
                Slider(
                    value = selectedRating,
                    onValueChange = { selectedRating = it },
                    valueRange = 1f..10f,
                    steps = 8
                )
            }
        },
        confirmButton = {
            Button(onClick = { onRatingConfirmed(selectedRating) }) {
                Text("Zapisz ocenę")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj")
            }
        }
    )
}
