package com.example.myapplication.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.myapplication.ui.components.MovieCard
import com.example.myapplication.ui.viewmodel.HistoryViewModel

@Composable
fun HistoryScreen(
    onMovieClick: (Int) -> Unit = {},
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val watchedMovies by viewModel.watchedMovies.collectAsState()

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        if (watchedMovies.isEmpty()) {
            Text(
                text = "Nie obejrzałeś jeszcze żadnych filmów.",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(watchedMovies) { movie ->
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
