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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.myapplication.data.model.MediaType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.myapplication.ui.components.posterItem
import com.example.myapplication.ui.components.MovieCard
import com.example.myapplication.ui.viewmodel.SearchCategoryMode
import com.example.myapplication.ui.viewmodel.SearchViewModel
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    onMovieClick: (Int, MediaType) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
    refreshRequested: Boolean = false,
    onRefreshHandled: () -> Unit = {}
) {
    val tips = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("discover_tips", 0)
    var showTip by remember { mutableStateOf(!tips.getBoolean("intro", false)) }
    val grid = rememberLazyGridState()
    val focus = LocalFocusManager.current
    LaunchedEffect(refreshRequested) {
        if (refreshRequested) {
            grid.requestScrollToItem(0)
            viewModel.refresh()
            onRefreshHandled()
        }
    }
    val genres by viewModel.genres.collectAsState()
    val movies by viewModel.movies.collectAsState()
    val selectedGenreIds by viewModel.selectedGenreIds.collectAsState()
    val yearRange by viewModel.yearRange.collectAsState()
    val ratingRange by viewModel.ratingRange.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val categoryMode by viewModel.categoryMode.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val error by viewModel.error.collectAsState()
    val hasMore by viewModel.hasMore.collectAsState()
    val appending by viewModel.appending.collectAsState()
    val genreError by viewModel.genreError.collectAsState()

    var showBottomSheet by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val mediaType by viewModel.mediaType.collectAsState()
    val activeFilterCount = viewModel.getActiveFilterCount()
    val platforms by viewModel.platforms.collectAsState()
    val discovery by viewModel.discovery.collectAsState()
    var customize by rememberSaveable { mutableStateOf(false) }
    if (customize) DiscoverySheet(viewModel) {
        customize = false
        grid.requestScrollToItem(0)
    }

    Column(modifier = Modifier.fillMaxSize()) {

        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            com.example.myapplication.ui.components.CineHeading("Odkrywaj", Modifier.weight(1f))
            TextButton({ customize = true }) {
                Text(if (platforms.isEmpty()) "Moje VOD" else "Moje VOD (${platforms.size})")
            }
        }
        val source = if (platforms.isEmpty()) "Kina i VOD" else "Moje VOD"
        val section = when {
            searchQuery.isNotBlank() -> "Wyniki"
            categoryMode == SearchCategoryMode.NOW_PLAYING -> "Teraz"
            else -> discovery.label
        }
        Text(
            "$section · $source w Polsce · JustWatch",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { grid.requestScrollToItem(0); viewModel.onSearchQueryChanged(it) },
            placeholder = { Text("Szukaj filmu lub serialu") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                        Icon(Icons.Default.Close, "Wyczyść wyszukiwanie")
                    }
                }
            }
        )

        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(null to "Wszystko", MediaType.MOVIE to "Filmy", MediaType.TV to "Seriale").forEach { (type, label) ->
                    item {
                        FilterChip(
                            selected = mediaType == type,
                            onClick = { viewModel.selectType(type) },
                            label = { Text(label) }
                        )
                    }
                }
                if (mediaType != null && searchQuery.isBlank() && activeFilterCount == 0 &&
                    (mediaType == MediaType.TV || platforms.isEmpty())) {
                    item {
                        val current = categoryMode == SearchCategoryMode.NOW_PLAYING
                        FilterChip(current, {
                            viewModel.selectCategoryMode(
                                if (current) SearchCategoryMode.POPULAR else SearchCategoryMode.NOW_PLAYING
                            )
                        }, { Text(if (mediaType == MediaType.TV) "W emisji" else "W kinach") })
                    }
                }
                if (activeFilterCount > 0) {
                    item { TextButton(viewModel::resetFilters) { Text("Wyczyść") } }
                }
            }
            androidx.compose.material3.FilledTonalIconButton(
                modifier = Modifier.semantics {
                    contentDescription = "Filtry"
                    stateDescription = "Liczba aktywnych filtrów: $activeFilterCount"
                },
                onClick = {
                    focus.clearFocus()
                    viewModel.openFilters()
                    showBottomSheet = true
                }
            ) {
                if (activeFilterCount > 0) Text(activeFilterCount.toString())
                else Icon(Icons.Default.FilterList, null)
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
                } else if (movies.isEmpty()) {
                    SearchFeedback(
                        error = error,
                        hasMore = hasMore,
                        busy = appending || isRefreshing,
                        hasFilters = activeFilterCount > 0,
                        hasQuery = searchQuery.isNotBlank(),
                        hasPlatforms = platforms.isNotEmpty(),
                        retry = viewModel::retry,
                        loadMore = viewModel::loadMore,
                        reset = viewModel::resetFilters,
                        clearQuery = { viewModel.onSearchQueryChanged("") },
                        selectPlatforms = { customize = true },
                        refresh = viewModel::refresh
                    )
                } else {
                    LazyVerticalGrid(
                        state = grid,
                        columns = GridCells.Adaptive(148.dp),
                        contentPadding = PaddingValues(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (showTip && searchQuery.isBlank() && activeFilterCount == 0) {
                            item(key = "intro", span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                                androidx.compose.material3.Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.padding(4.dp)
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text("Pierwszy seans", style = MaterialTheme.typography.titleMedium)
                                        Text("Oko oznacza obejrzany film, a zakładka zapisuje go na później. W Match możesz wybrać film ze znajomymi.",
                                            style = MaterialTheme.typography.bodyMedium)
                                        TextButton(onClick = {
                                            showTip = false
                                            tips.edit().putBoolean("intro", true).apply()
                                        }) { Text("Rozumiem") }
                                    }
                                }
                            }
                        }
                        items(movies, key = { it.key }) { movie ->
                            MovieCard(
                                title = movie.title,
                                posterPath = movie.posterPath,
                                posterItem = movie.posterItem(),
                                releaseDateBadge = movie.badge,
                                onClick = { onMovieClick(movie.id, movie.type) }
                            )
                        }
                        if (hasMore || error != null) {
                            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                                TextButton(
                                    enabled = !appending && !isRefreshing,
                                    onClick = { if (error != null) viewModel.retry() else if (hasMore) viewModel.loadMore() else viewModel.refresh() }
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
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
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

                    if (searchQuery.isNotBlank()) {
                        Text("Filtry zawężą wyniki dla „$searchQuery”.")
                    }
                    val filterType by viewModel.filterType.collectAsState()
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(null to "Wszystko", MediaType.MOVIE to "Filmy", MediaType.TV to "Seriale").forEach { (type, label) ->
                            FilterChip(
                                selected = filterType == type,
                                onClick = { viewModel.selectFilterType(type) },
                                label = { Text(label) }
                            )
                        }
                    }
                    Text(
                        text = when {
                            filterType == null -> "Wybierz Filmy lub Seriale powyżej, aby zobaczyć gatunki."
                            genres.isEmpty() && genreError == null -> "Ładowanie gatunków…"
                            else -> "Gatunki"
                        },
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

                }
                androidx.compose.material3.HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            if (!sheetState.isVisible) {
                                showBottomSheet = false
                            }
                        }
                        grid.requestScrollToItem(0)
                        viewModel.applyFilters()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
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
