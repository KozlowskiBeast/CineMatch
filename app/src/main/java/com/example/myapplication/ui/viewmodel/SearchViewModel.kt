package com.example.myapplication.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.api.TmdbApi
import com.example.myapplication.data.model.Genre
import com.example.myapplication.data.model.Movie
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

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

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var searchJob: Job? = null

    init {
        fetchGenres()
        fetchPopularMovies() // Domyślny stan - natychmiastowe pobranie popularnych filmów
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

    fun fetchPopularMovies() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val response = tmdbApi.getPopularMovies()
                _movies.value = response.results
            } catch (e: Exception) {
                _error.value = "Błąd pobierania filmów: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        if (query.isBlank()) {
            if (_selectedGenreIds.value.isNotEmpty() || _yearRange.value != (1990f..2026f) || _ratingRange.value != (0f..10f)) {
                applyFilters()
            } else {
                fetchPopularMovies()
            }
        } else {
            searchJob = viewModelScope.launch {
                delay(400) // Debounce dla płynnego wpisywania
                _isLoading.value = true
                _error.value = null
                try {
                    val response = tmdbApi.searchMovies(query)
                    _movies.value = response.results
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
                fetchPopularMovies()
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

                val minRating = _ratingRange.value.start
                val maxRating = _ratingRange.value.endInclusive

                val response = tmdbApi.discoverMovies(
                    genreIds = genreString,
                    releaseDateGte = startYearStr,
                    releaseDateLte = endYearStr,
                    voteAverageGte = minRating,
                    voteAverageLte = maxRating
                )
                _movies.value = response.results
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
        fetchPopularMovies()
    }

    fun getActiveFilterCount(): Int {
        var count = 0
        if (_selectedGenreIds.value.isNotEmpty()) count += _selectedGenreIds.value.size
        if (_yearRange.value != (1990f..2026f)) count += 1
        if (_ratingRange.value != (0f..10f)) count += 1
        return count
    }
}
