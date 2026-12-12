package com.example.myapplication.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocalActivity
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.myapplication.ui.components.MovieCard
import com.example.myapplication.ui.viewmodel.SearchCategoryMode
import com.example.myapplication.ui.viewmodel.SearchViewModel
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    onMovieClick: (Int) -> Unit = {},
    viewModel: SearchViewModel = hiltViewModel()
) {
    val genres by viewModel.genres.collectAsState()
    val movies by viewModel.movies.collectAsState()
    val selectedGenreIds by viewModel.selectedGenreIds.collectAsState()
    val yearRange by viewModel.yearRange.collectAsState()
    val ratingRange by viewModel.ratingRange.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isSearchActive by viewModel.isSearchActive.collectAsState()
    val categoryMode by viewModel.categoryMode.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val error by viewModel.error.collectAsState()
    val hasMore by viewModel.hasMore.collectAsState()
    val appending by viewModel.appending.collectAsState()
    val genreError by viewModel.genreError.collectAsState()

    var showBottomSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val activeFilterCount = viewModel.getActiveFilterCount()

    Column(modifier = Modifier.fillMaxSize()) {

        // GŁÓWNY NAGŁÓWEK / IKONA LUPY I POLE WYSZUKIWANIA
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (!isSearchActive) {
                Text(
                    text = if (categoryMode == SearchCategoryMode.NOW_PLAYING) "Premiery kinowe" else "Szukaj filmów",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { viewModel.toggleSearchActive() }) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Otwórz wyszukiwarkę",
                        modifier = Modifier.size(28.dp)
                    )
                }
            } else {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.onSearchQueryChanged(it) },
                    placeholder = { Text("Wpisz tytuł filmu...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    trailingIcon = {
                        IconButton(onClick = { viewModel.toggleSearchActive() }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Zamknij szukanie")
                        }
                    }
                )
            }
        }

        // PRZEŁĄCZNIK KATEGORII: POPULARNE VS PREMIERY KINOWE
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            item {
                FilterChip(
                    selected = categoryMode == SearchCategoryMode.POPULAR,
                    onClick = { viewModel.selectCategoryMode(SearchCategoryMode.POPULAR) },
                    label = { Text("Wszystkie / Popularne") },
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
            item {
                FilterChip(
                    selected = categoryMode == SearchCategoryMode.NOW_PLAYING,
                    onClick = { viewModel.selectCategoryMode(SearchCategoryMode.NOW_PLAYING) },
                    label = { Text("Premiery kinowe") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.LocalActivity,
                            contentDescription = "Kino",
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        }

        // PRZYCISK OD PANELU FILTRÓW
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(
                onClick = { viewModel.openFilters(); showBottomSheet = true },
                shape = RoundedCornerShape(12.dp)
            ) {
                BadgedBox(
                    badge = {
                        if (activeFilterCount > 0) {
                            Badge { Text(activeFilterCount.toString()) }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = "Filtry",
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text("Filtry zaawansowane")
            }

            if (activeFilterCount > 0) {
                TextButton(onClick = { viewModel.resetFilters() }) {
                    Text("Wyczyszczenie")
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else if (error != null && movies.isEmpty()) {
                    Button(onClick = viewModel::refresh, modifier = Modifier.align(Alignment.Center)) {
                        Text("$error Spróbuj ponownie")
                    }
                } else if (movies.isEmpty()) {
                    Text(
                        text = "Brak filmów spełniających kryteria.",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(movies, key = { it.id }) { movie ->
                            val cinemaBadge = if (searchQuery.isBlank() && categoryMode == SearchCategoryMode.NOW_PLAYING) {
                                "Premiera: ${movie.releaseDate ?: "Brak daty"}"
                            } else null

                            MovieCard(
                                title = movie.title,
                                posterPath = movie.posterPath,
                                releaseDateBadge = cinemaBadge,
                                onClick = { onMovieClick(movie.id) }
                            )
                        }
                        if (hasMore || error != null) {
                            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                                TextButton(
                                    enabled = !appending && !isRefreshing,
                                    onClick = { if (hasMore) viewModel.loadMore() else viewModel.refresh() }
                                ) {
                                    Text(error?.let { "$it Spróbuj ponownie" }
                                        ?: if (appending) "Ładowanie…" else "Pokaż więcej")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // MODAL BOTTOM SHEET - PANEL ZAAWANSOWANYCH FILTRÓW
    if (showBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                viewModel.dismissFilters()
                showBottomSheet = false
            },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Filtry zaawansowane",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = viewModel::clearDraft) {
                        Text("Resetuj")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 1. GATUNKI - WIELOKROTNY WYBÓR
                Text(
                    text = "Gatunki (wybór wielokrotny)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (genreError != null) {
                    TextButton(onClick = viewModel::fetchGenres) { Text("$genreError Ponów pobieranie gatunków") }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    genres.forEach { genre ->
                        val isSelected = selectedGenreIds.contains(genre.id)
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.toggleGenreSelection(genre.id) },
                            label = { Text(genre.name) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 2. SUWAK ZAKRESU ROKU PRODUKCJI
                Text(
                    text = "Rok produkcji: ${yearRange.start.toInt()} – ${yearRange.endInclusive.toInt()}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                RangeSlider(
                    value = yearRange,
                    onValueChange = { viewModel.updateYearRange(it) },
                    valueRange = viewModel.years,
                    steps = viewModel.years.endInclusive.toInt() - 1991
                )

                Spacer(modifier = Modifier.height(24.dp))

                // 3. SUWAK DLA OCENY Z WIZUALIZACJĄ GWIAZDEK
                Text(
                    text = "Ocena użytkowników: ${String.format(Locale.getDefault(), "%.1f", ratingRange.start)} – ${String.format(Locale.getDefault(), "%.1f", ratingRange.endInclusive)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                StarRatingVisualization(ratingRange = ratingRange)

                Spacer(modifier = Modifier.height(8.dp))
                RangeSlider(
                    value = ratingRange,
                    onValueChange = { viewModel.updateRatingRange(it) },
                    valueRange = 0f..10f,
                    steps = 19
                )

                Spacer(modifier = Modifier.height(24.dp))

                // PRZYCISK ZASTOSUJ
                Button(
                    onClick = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            if (!sheetState.isVisible) {
                                showBottomSheet = false
                            }
                        }
                        viewModel.applyFilters()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Zastosuj filtry", fontSize = MaterialTheme.typography.titleMedium.fontSize)
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun StarRatingVisualization(
    ratingRange: ClosedFloatingPointRange<Float>
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..10) {
            val starRating = i.toFloat()
            val isInRange = starRating >= ratingRange.start && starRating <= ratingRange.endInclusive

            Icon(
                imageVector = if (isInRange) Icons.Default.Star else Icons.Outlined.Star,
                contentDescription = "Star $i",
                tint = if (isInRange) Color(0xFFFFC107) else Color.Gray,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
