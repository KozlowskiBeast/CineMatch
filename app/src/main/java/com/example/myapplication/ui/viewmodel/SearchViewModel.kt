package com.example.myapplication.ui.viewmodel

import com.example.myapplication.data.api.catalogPage
import com.example.myapplication.data.api.dateFilters
import com.example.myapplication.data.model.MediaType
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

enum class SearchCategoryMode {
    POPULAR,
    NOW_PLAYING // Premiery kinowe
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val tmdbApi: TmdbApi
) : ViewModel() {

    private val _mediaType = MutableStateFlow<MediaType?>(null)
    val mediaType = _mediaType.asStateFlow()
    private var genreJob: Job? = null

    fun selectType(type: MediaType?) {
        if (_mediaType.value == type) return
        genreJob?.cancel()
        _genres.value = emptyList()
        _genreError.value = null
        _selectedGenreIds.value = emptySet()
        _mediaType.value = type
        _categoryMode.value = SearchCategoryMode.POPULAR
        load()
    }

    private val _genres = MutableStateFlow<List<Genre>>(emptyList())
    val genres: StateFlow<List<Genre>> = _genres.asStateFlow()

    private val _movies = MutableStateFlow<List<Movie>>(emptyList())
    val movies: StateFlow<List<Movie>> = _movies.asStateFlow()

    private val _selectedGenreIds = MutableStateFlow<Set<Int>>(emptySet())
    val selectedGenreIds: StateFlow<Set<Int>> = _selectedGenreIds.asStateFlow()

    val years = 1990f..java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toFloat()
    private val _yearRange = MutableStateFlow(years)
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
    private var page = 0
    private val _hasMore = MutableStateFlow(false)
    val hasMore = _hasMore.asStateFlow()
    private val _appending = MutableStateFlow(false)
    val appending = _appending.asStateFlow()

    init {
        load()
    }

    private fun load(append: Boolean = false, refreshing: Boolean = false) {
        if (append && (searchJob?.isActive == true || !_hasMore.value)) return
        searchJob?.cancel()
        val target = if (append) page + 1 else 1
        val query = _searchQuery.value.trim()
        _error.value = null
        _isLoading.value = !append && !refreshing
        _isRefreshing.value = refreshing
        _appending.value = append
        if (!append && !refreshing) _movies.value = emptyList()
        searchJob = viewModelScope.launch {
            try {
                if (query.isNotEmpty() && !append && !refreshing) delay(400)
                val response = catalogPage(_mediaType.value) { type ->
                    when {
                        query.isNotEmpty() -> tmdbApi.searchMovies(type.path, query, page = target)
                        getActiveFilterCount() > 0 -> tmdbApi.discoverMovies(
                            type = type.path,
                            dates = type.dateFilters(_yearRange.value),
                            genreIds = _selectedGenreIds.value.takeIf { it.isNotEmpty() }?.joinToString(","),
                            voteAverageGte = _ratingRange.value.start,
                            voteAverageLte = _ratingRange.value.endInclusive,
                            page = target
                        )
                        _categoryMode.value == SearchCategoryMode.POPULAR ->
                            tmdbApi.getPopularMovies(type.path, page = target)
                        type == MediaType.TV -> tmdbApi.onTheAir(target)
                        else -> tmdbApi.getNowPlayingMovies(page = target)
                    }
                }
                page = target
                _hasMore.value = response.hasNextPage(target)
                val previous = if (append) _movies.value else emptyList()
                _movies.value = response.appendTo(previous)
            } catch (e: Exception) {
                _error.value = e.movieError()
            } finally {
                if (kotlin.coroutines.coroutineContext[Job]?.isActive == true) {
                    _isLoading.value = false
                    _isRefreshing.value = false
                    _appending.value = false
                }
            }
        }
    }

    fun loadMore() = load(append = true)
    fun refresh() = load(refreshing = true)

    fun selectCategoryMode(mode: SearchCategoryMode) {
        _categoryMode.value = mode
        _searchQuery.value = ""
        resetFilters()
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        load()
    }

    fun toggleSearchActive() {
        _isSearchActive.value = !_isSearchActive.value
        if (!_isSearchActive.value && _searchQuery.value.isNotEmpty()) onSearchQueryChanged("")
    }

    private val _genreError = MutableStateFlow<String?>(null)
    val genreError = _genreError.asStateFlow()
    private var savedGenres = emptySet<Int>()
    private var savedYears: ClosedFloatingPointRange<Float> = years
    private var savedRatings: ClosedFloatingPointRange<Float> = 0f..10f

    fun openFilters() {
        savedGenres = _selectedGenreIds.value
        savedYears = _yearRange.value
        savedRatings = _ratingRange.value
        fetchGenres()
    }

    fun dismissFilters() {
        _selectedGenreIds.value = savedGenres
        _yearRange.value = savedYears
        _ratingRange.value = savedRatings
    }

    fun fetchGenres() {
        val type = _mediaType.value ?: return
        if (_genres.value.isNotEmpty() || genreJob?.isActive == true) return
        genreJob = viewModelScope.launch {
            _genreError.value = null
            try {
                _genres.value = tmdbApi.getGenres(type.path).genres
            } catch (e: Exception) {
                _genreError.value = e.movieError()
            }
        }
    }

    fun applyFilters() {
        _searchQuery.value = ""
        _categoryMode.value = SearchCategoryMode.POPULAR
        load()
    }

    fun resetFilters() {
        clearDraft()
        load()
    }

    fun clearDraft() {
        _selectedGenreIds.value = emptySet()
        _yearRange.value = years
        _ratingRange.value = 0f..10f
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

    fun getActiveFilterCount(): Int {
        var count = 0
        if (_selectedGenreIds.value.isNotEmpty()) count += _selectedGenreIds.value.size
        if (_yearRange.value != (years)) count += 1
        if (_ratingRange.value != (0f..10f)) count += 1
        return count
    }
}
