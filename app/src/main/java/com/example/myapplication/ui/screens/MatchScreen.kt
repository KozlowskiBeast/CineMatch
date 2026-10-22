package com.example.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.myapplication.data.model.Movie
import com.example.myapplication.ui.viewmodel.HomeViewModel

import androidx.compose.foundation.clickable

@Composable
fun MatchScreen(
    onMovieClick: (Int) -> Unit = {},
    // Na potrzeby dema pobierzemy listę filmów z HomeViewModel
    viewModel: HomeViewModel = hiltViewModel()
) {
    val movies by viewModel.movies.collectAsState()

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

        if (movies.isNotEmpty()) {
            // Wyświetlamy pierwszy z brzegu film jako karta do matchowania
            val topMovie = movies.first()
            SwipeableMovieCard(
                movie = topMovie,
                onCardClick = { onMovieClick(topMovie.id) },
                onSwipeLeft = { /* Odrzucono */ },
                onSwipeRight = { /* Zaakceptowano */ }
            )
        } else {
            Text("Pobieram filmy do parowania...")
        }
    }
}

@Composable
fun SwipeableMovieCard(
    movie: Movie,
    onCardClick: () -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit
) {
    val imageUrl = movie.posterPath?.let { "https://image.tmdb.org/t/p/w500$it" }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(500.dp)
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
            
            // Czarny gradient dla tekstów u dołu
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
                    text = movie.title,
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
            onClick = { onSwipeLeft() },
            containerColor = MaterialTheme.colorScheme.errorContainer
        ) {
            Icon(imageVector = Icons.Default.Close, contentDescription = "Odrzuć", tint = MaterialTheme.colorScheme.error)
        }

        FloatingActionButton(
            onClick = { onSwipeRight() },
            containerColor = Color(0xFF4CAF50) // Zielony
        ) {
            Icon(imageVector = Icons.Default.Favorite, contentDescription = "Match", tint = Color.White)
        }
    }
}
