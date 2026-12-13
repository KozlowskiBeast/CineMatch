package com.example.myapplication.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import com.example.myapplication.data.model.MediaType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.myapplication.data.model.WatchProvider
import com.example.myapplication.ui.viewmodel.MovieDetailViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MovieDetailScreen(
    movieId: Int,
    type: MediaType,
    onBackClick: () -> Unit,
    viewModel: MovieDetailViewModel = hiltViewModel(),
    social: com.example.myapplication.together.TogetherViewModel? = null
) {
    val movieDetails by viewModel.movieDetails.collectAsState()
    val watchProviders by viewModel.watchProviders.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    val isAddedToWatched by remember(movieId, type) { viewModel.isWatched(movieId, type) }.collectAsState(false)
    val saved by remember(movieId, type) { viewModel.isSaved(type, movieId) }.collectAsState(false)
    val inCinema by viewModel.inCinema.collectAsState()
    val providerError by viewModel.providerError.collectAsState()

    LaunchedEffect(movieId, type) {
        viewModel.loadMovieDetails(movieId, type)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(movieDetails?.title ?: type.label) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Cofnij"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (error != null) {
                Button(onClick = { viewModel.loadMovieDetails(movieId, type) }, modifier = Modifier.align(Alignment.Center)) {
                    Text("$error Spróbuj ponownie")
                }
            } else if (movieDetails != null) {
                val details = movieDetails!!
                val backdropUrl = details.backdropPath?.let { "https://image.tmdb.org/t/p/w780$it" }
                    ?: details.posterPath?.let { "https://image.tmdb.org/t/p/w500$it" }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    // 1. ZDJĘCIE NAGŁÓWKOWE (BACKDROP / POSTER)
                    AsyncImage(
                        model = backdropUrl,
                        contentDescription = details.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                    )

                    Column(modifier = Modifier.padding(16.dp)) {

                        // 2. TYTUŁ I INFORMACJE PODSTAWOWE
                        Text(
                            text = details.title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Ocena z gwiazdką
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Ocena",
                                    tint = Color(0xFFFFC107),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = String.format(Locale.getDefault(), "%.1f/10", details.voteAverage),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Czas trwania
                            details.runtime?.let { runtime ->
                                Text(
                                    text = "$runtime min",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Premiera
                            details.releaseDate?.let { releaseDate ->
                                Text(
                                    text = releaseDate.take(4), // Wyciągamy rok
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (type == MediaType.TV) {
                            val status = when (details.status) {
                                "Returning Series" -> "Kontynuowany"
                                "Ended" -> "Zakończony"
                                "Canceled" -> "Anulowany"
                                "In Production" -> "W produkcji"
                                "Planned" -> "Planowany"
                                "Pilot" -> "Pilot"
                                else -> null
                            }
                            val summary = listOfNotNull(
                                details.seasons?.let { "Sezony: $it" },
                                details.episodes?.let { "Odcinki: $it" },
                                details.episodeMinutes?.firstOrNull { it > 0 }?.let { "Odcinek: $it min" },
                                status
                            )
                            Text((listOf("Serial") + summary).joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        if (!isAddedToWatched) {
                            androidx.compose.material3.OutlinedButton(
                                onClick = { viewModel.setSaved(details, type, !saved) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (saved) "Usuń z listy do obejrzenia" else "+ Do obejrzenia")
                            }
                            Spacer(Modifier.height(12.dp))
                        }

                        social?.let {
                            com.example.myapplication.together.FriendPicker(
                                it, com.example.myapplication.together.Pick(movieId, type, details.title)
                            )
                        }

                        // 3. GATUNKI
                        details.genres?.let { genreList ->
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                genreList.forEach { genre ->
                                    Text(genre.name, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // 4. OPIS FABUŁY
                        Text(
                            text = "Opis fabuły",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (!details.overview.isNullOrBlank()) details.overview else "Brak opisu w języku polskim.",
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 22.sp
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        // 5. GDZIE OBEJRZEĆ (WATCH PROVIDERS)
                        Text(
                            text = "Gdzie obejrzeć (Polska)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        if (inCinema) {
                            Text("W polskich kinach", color = MaterialTheme.colorScheme.primary)
                        }
                        Text(
                            "Dostępność VOD: JustWatch · Sprawdź język na platformie",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        if (providerError != null) {
                            androidx.compose.material3.TextButton(onClick = { viewModel.loadMovieDetails(movieId, type) }) {
                                Text("$providerError Spróbuj ponownie")
                            }
                        } else if (watchProviders.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(watchProviders) { provider ->
                                    ProviderCard(provider = provider)
                                }
                            }
                        } else {
                            Text(
                                text = "Brak dostępności na znanych platformach VOD w Polsce.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(32.dp))

                        // 6. PRZYCISK OZNACZENIA JAKO OBEJRZANY
                        Button(
                            onClick = {
                                viewModel.markAsWatched(details, type)

                            },
                            enabled = !isAddedToWatched,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isAddedToWatched) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = "Obejrzano")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Oznaczono jako obejrzane")
                            } else {
                                Text("Oznacz jako obejrzane")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProviderCard(provider: WatchProvider) {
    val logoUrl = provider.logoPath?.let { "https://image.tmdb.org/t/p/w500$it" }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = Modifier.width(100.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(8.dp)
        ) {
            AsyncImage(
                model = logoUrl,
                contentDescription = provider.providerName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = provider.providerName,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}
