package com.example.myapplication.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.api.TmdbApi
import com.example.myapplication.data.model.Genre
import com.example.myapplication.data.model.Movie
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SearchCategoryMode {
    POPULAR,
    NOW_PLAYING // Premiery kinowe
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val tmdbApi: TmdbApi
) : ViewModel() {

    private val _genres = MutableStateFlow<List<Genre>>(emptyList())
    val genres: StateFlow<List<Genre>> = _genres.asStateFlow()

    private val _movies = MutableStateFlow<List<Movie>>(emptyList())
    val movies: StateFlow<List<Movie>> = _movies.asStateFlow()

    private val _selectedGenreIds = MutableStateFlow<Set<Int>>(emptySet())
    val selectedGenreIds: StateFlow<Set<Int>> = _selectedGenreIds.asStateFlow()

    private val _yearRange = MutableStateFlow(1990f..2026f)
    val yearRange: StateFlow<ClosedFloatingPointRange<Float>> = _yearRange.asStateFlow()

    private val _ratingRange = MutableStateFlow(0f..10f)
    val ratingRange: StateFlow<ClosedFloatingPointRange<Float>> = _ratingRange.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearchActive = MutableStateFlow(false)
    val isSearchActive: StateFlow<Boolean> = _isSearchActive.asStateFlow()

    private val _categoryMode = MutableStateFlow(SearchCategoryMode.POPULAR)
    val categoryMode: StateFlow<SearchCategoryMode> = _categoryMode.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var searchJob: Job? = null
    private var pageOffset = 1

    init {
        fetchGenres()
        fetchMoviesForCurrentMode()
    }

    private fun fetchGenres() {
        viewModelScope.launch {
            try {
                val response = tmdbApi.getGenres()
                _genres.value = response.genres
            } catch (e: Exception) {
                _error.value = "Błąd pobierania gatunków: ${e.message}"
            }
        }
    }

    fun selectCategoryMode(mode: SearchCategoryMode) {
        if (_categoryMode.value != mode) {
            _categoryMode.value = mode
            pageOffset = 1
            fetchMoviesForCurrentMode()
        }
    }

    private fun fetchMoviesForCurrentMode() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val movieList = when (_categoryMode.value) {
                    SearchCategoryMode.POPULAR -> fetchUpTo100Movies { page ->
                        tmdbApi.getPopularMovies(page = page)
                    }
                    SearchCategoryMode.NOW_PLAYING -> fetchUpTo100Movies { page ->
                        tmdbApi.getNowPlayingMovies(page = page)
                    }
                }
                _movies.value = movieList
            } catch (e: Exception) {
                _error.value = "Błąd pobierania filmów: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            _error.value = null
            try {
                // Przy odświeżaniu (Pull-to-refresh) zmieniamy zestaw stron
                pageOffset += 5
                if (pageOffset > 20) pageOffset = 1

                val newList = if (_searchQuery.value.isNotBlank()) {
                    fetchUpTo100Movies(startPage = pageOffset) { page ->
                        tmdbApi.searchMovies(query = _searchQuery.value, page = page)
                    }
                } else if (_selectedGenreIds.value.isNotEmpty() || _yearRange.value != (1990f..2026f) || _ratingRange.value != (0f..10f)) {
                    val genreString = if (_selectedGenreIds.value.isNotEmpty()) _selectedGenreIds.value.joinToString(",") else null
                    val startYearStr = "${_yearRange.value.start.toInt()}-01-01"
                    val endYearStr = "${_yearRange.value.endInclusive.toInt()}-12-31"

                    fetchUpTo100Movies(startPage = pageOffset) { page ->
                        tmdbApi.discoverMovies(
                            genreIds = genreString,
                            releaseDateGte = startYearStr,
                            releaseDateLte = endYearStr,
                            voteAverageGte = _ratingRange.value.start,
                            voteAverageLte = _ratingRange.value.endInclusive,
                            page = page
                        )
                    }
                } else when (_categoryMode.value) {
                    SearchCategoryMode.POPULAR -> fetchUpTo100Movies(startPage = pageOffset) { page ->
                        tmdbApi.getPopularMovies(page = page)
                    }
                    SearchCategoryMode.NOW_PLAYING -> fetchUpTo100Movies(startPage = pageOffset) { page ->
                        tmdbApi.getNowPlayingMovies(page = page)
                    }
                }

                _movies.value = newList.shuffled() // Losowo tasujemy dla uczucia odświeżenia
            } catch (e: Exception) {
                _error.value = "Błąd odświeżania: ${e.message}"
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    private suspend fun fetchUpTo100Movies(
        startPage: Int = 1,
        fetchBlock: suspend (Int) -> com.example.myapplication.data.model.MovieResponse
    ): List<Movie> = coroutineScope {
        // Pobieramy 5 stron równolegle (5 * 20 = 100 filmów)
        val deferreds = (startPage until startPage + 5).map { page ->
            async {
                try {
                    fetchBlock(page).results
                } catch (_: Exception) {
                    emptyList<Movie>()
                }
            }
        }
        deferreds.awaitAll().flatten().distinctBy { it.id }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        if (query.isBlank()) {
            if (_selectedGenreIds.value.isNotEmpty() || _yearRange.value != (1990f..2026f) || _ratingRange.value != (0f..10f)) {
                applyFilters()
            } else {
                fetchMoviesForCurrentMode()
            }
        } else {
            searchJob = viewModelScope.launch {
                delay(400)
                _isLoading.value = true
                _error.value = null
                try {
                    val result = fetchUpTo100Movies { page ->
                        tmdbApi.searchMovies(query = query, page = page)
                    }
                    _movies.value = result
                } catch (e: Exception) {
                    _error.value = "Błąd wyszukiwania: ${e.message}"
                } finally {
                    _isLoading.value = false
                }
            }
        }
    }

    fun toggleSearchActive() {
        _isSearchActive.value = !_isSearchActive.value
        if (!_isSearchActive.value) {
            _searchQuery.value = ""
            if (_selectedGenreIds.value.isNotEmpty() || _yearRange.value != (1990f..2026f) || _ratingRange.value != (0f..10f)) {
                applyFilters()
            } else {
                fetchMoviesForCurrentMode()
            }
        }
    }

    fun toggleGenreSelection(genreId: Int) {
        val current = _selectedGenreIds.value.toMutableSet()
        if (current.contains(genreId)) {
            current.remove(genreId)
        } else {
            current.add(genreId)
        }
        _selectedGenreIds.value = current
    }

    fun updateYearRange(range: ClosedFloatingPointRange<Float>) {
        _yearRange.value = range
    }

    fun updateRatingRange(range: ClosedFloatingPointRange<Float>) {
        _ratingRange.value = range
    }

    fun applyFilters() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val genreString = if (_selectedGenreIds.value.isNotEmpty()) {
                    _selectedGenreIds.value.joinToString(",")
                } else null

                val startYearStr = "${_yearRange.value.start.toInt()}-01-01"
                val endYearStr = "${_yearRange.value.endInclusive.toInt()}-12-31"

                val result = fetchUpTo100Movies { page ->
                    tmdbApi.discoverMovies(
                        genreIds = genreString,
                        releaseDateGte = startYearStr,
                        releaseDateLte = endYearStr,
                        voteAverageGte = _ratingRange.value.start,
                        voteAverageLte = _ratingRange.value.endInclusive,
                        page = page
                    )
                }
                _movies.value = result
            } catch (e: Exception) {
                _error.value = "Błąd filtrowania filmów: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun resetFilters() {
        _selectedGenreIds.value = emptySet()
        _yearRange.value = 1990f..2026f
        _ratingRange.value = 0f..10f
        fetchMoviesForCurrentMode()
    }

    fun getActiveFilterCount(): Int {
        var count = 0
        if (_selectedGenreIds.value.isNotEmpty()) count += _selectedGenreIds.value.size
        if (_yearRange.value != (1990f..2026f)) count += 1
        if (_ratingRange.value != (0f..10f)) count += 1
        return count
    }
}
