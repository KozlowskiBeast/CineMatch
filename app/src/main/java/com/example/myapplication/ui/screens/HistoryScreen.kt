package com.example.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.myapplication.data.local.entity.WatchedMovieEntity
import com.example.myapplication.ui.components.MovieCard
import com.example.myapplication.ui.viewmodel.HistoryTab
import com.example.myapplication.ui.viewmodel.HistoryViewModel

@Composable
fun HistoryScreen(
    onMovieClick: (Int) -> Unit = {},
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val watchedMovies by viewModel.watchedMovies.collectAsState()
    val recommendedMovies by viewModel.recommendedMovies.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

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

        // ZAWARTOŚĆ ZALEŻNIE OD WYBRANEJ ZAKŁADKI
        Box(modifier = Modifier.fillMaxSize()) {
            if (selectedTab == HistoryTab.WATCHED) {
                // SEKCJA 1: OBEJRZANE FILMY Z MOŻLIWOŚCIĄ USUWANIA
                if (watchedMovies.isEmpty()) {
                    Text(
                        text = "Nie obejrzałeś jeszcze żadnych filmów.\nDodaj filmy, aby otrzymać spersonalizowane polecenia!",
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
                                onClick = { onMovieClick(movie.id) },
                                onDeleteClick = { viewModel.deleteWatchedMovie(movie) }
                            )
                        }
                    }
                }
            } else {
                // SEKCJA 2: PROPONOWANE NA BAZIE HISTORII
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                } else if (error != null) {
                    Text(
                        text = error ?: "Błąd",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp)
                    )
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
                                posterPath = movie.posterPath,
                                onClick = { onMovieClick(movie.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WatchedMovieCard(
    movie: WatchedMovieEntity,
    onClick: () -> Unit,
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
                AsyncImage(
                    model = imageUrl,
                    contentDescription = movie.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                )
                Text(
                    text = movie.title,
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
