package com.example.myapplication.ui.viewmodel

import com.example.myapplication.data.repository.*
import com.example.myapplication.data.model.WatchProvider
import com.example.myapplication.data.api.Discovery
import com.example.myapplication.data.api.orderTitles
import com.example.myapplication.data.api.Browse
import com.example.myapplication.data.api.PolishCatalog
import com.example.myapplication.data.api.Shelf
import com.example.myapplication.data.api.CatalogBatch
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SearchCategoryMode {
    POPULAR,
    NOW_PLAYING // Premiery kinowe
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val library: LibraryRepository,
    private val catalog: PolishCatalog,
    private val tmdbApi: TmdbApi
) : ViewModel() {

    private val selected = MutableStateFlow(library.discovery.value.ids)
    val platforms = selected.asStateFlow()
    private val mode = MutableStateFlow(Discovery.entries.firstOrNull {
        it.name == library.discovery.value.mode
    } ?: Discovery.POPULAR)
    val discovery = mode.asStateFlow()
    private val options = MutableStateFlow<List<WatchProvider>>(emptyList())
    val platformOptions = options.asStateFlow()
    private val optionsError = MutableStateFlow<String?>(null)
    val platformError = optionsError.asStateFlow()
    private var platformJob: Job? = null

    fun fetchPlatforms() {
        if (platformJob?.isActive == true || options.value.isNotEmpty()) return
        platformJob = viewModelScope.launch {
            optionsError.value = null
            try {
                val movies = tmdbApi.platforms("movie").results
                val series = tmdbApi.platforms("tv").results
                options.value = (movies + series).distinctBy { it.providerId }
                    .sortedBy { it.providerName.lowercase() }
                if (options.value.isEmpty()) optionsError.value = "Brak platform dla Polski."
            } catch (e: Exception) {
                optionsError.value = e.movieError()
            }
        }
    }

    fun personalize(ids: Set<Int>, category: Discovery) {
        library.select(DiscoveryPrefs(ids,category.name))
        selected.value = ids
        mode.value = category
        _categoryMode.value = SearchCategoryMode.POPULAR
        load()
    }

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


    private val _selectedGenreIds = MutableStateFlow<Set<Int>>(emptySet())
    val selectedGenreIds: StateFlow<Set<Int>> = _selectedGenreIds.asStateFlow()

    val years = 1990f..java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toFloat()
    private val _yearRange = MutableStateFlow(years)
    val yearRange: StateFlow<ClosedFloatingPointRange<Float>> = _yearRange.asStateFlow()

    private val _ratingRange = MutableStateFlow(0f..10f)
    val ratingRange: StateFlow<ClosedFloatingPointRange<Float>> = _ratingRange.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    private val hidden = combine(library.getWatchedMovies(), library.getMatchedMovies()) { watched, decisions ->
        buildSet {
            watched.forEach { add("${it.type.path}/${it.id}") }
            decisions.filter { it.matchType == "REJECT" }.forEach { add("${it.type.path}/${it.id}") }
        }
    }.distinctUntilChanged()
    val movies = combine(_movies, _searchQuery, hidden) { items, query, excluded ->
        if (query.isBlank()) items.filterNot { it.key in excluded } else items
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()


    private val _categoryMode = MutableStateFlow(SearchCategoryMode.POPULAR)
    val categoryMode: StateFlow<SearchCategoryMode> = _categoryMode.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var searchJob: Job? = null
    private var batch: CatalogBatch? = null
    private val _hasMore = MutableStateFlow(false)
    val hasMore = _hasMore.asStateFlow()
    private val _appending = MutableStateFlow(false)
    val appending = _appending.asStateFlow()

    init {
        viewModelScope.launch {
            library.discovery.collect { value ->
                val next = Discovery.entries.firstOrNull { it.name == value.mode } ?: Discovery.POPULAR
                if (selected.value != value.ids || mode.value != next) {
                    if (value.ids.isNotEmpty() && _mediaType.value == MediaType.MOVIE) {
                        _categoryMode.value = SearchCategoryMode.POPULAR
                    }
                    selected.value = value.ids
                    mode.value = next
                    load()
                }
            }
        }
        load()
    }

    private fun load(append: Boolean = false, refreshing: Boolean = false) {
        if (append && (searchJob?.isActive == true || !_hasMore.value)) return
        searchJob?.cancel()
        val query = _searchQuery.value.trim()
        _error.value = null
        _isLoading.value = !append && !refreshing
        _isRefreshing.value = refreshing
        _appending.value = append
        if (!append && !refreshing) {
            _movies.value = emptyList()
            batch = null
            _hasMore.value = false
        }
        val request = Browse(
            query = query,
            type = _mediaType.value,
            genres = _selectedGenreIds.value,
            years = _yearRange.value.takeUnless { it == years },
            ratings = _ratingRange.value,
            platforms = selected.value,
            discovery = mode.value,
            current = query.isEmpty() && _categoryMode.value == SearchCategoryMode.NOW_PLAYING
        )
        searchJob = viewModelScope.launch {
            try {
                if (query.isNotEmpty() && !append && !refreshing) delay(400)
                val previous = _movies.value
                val next = catalog.load(request, Shelf.DISCOVER, previous, if (append) batch else null)
                batch = next
                _hasMore.value = next.hasMore
                val combined = if (append) previous + next.items else next.items
                _movies.value = if (query.isBlank() && !request.current && request.discovery != Discovery.POPULAR) {
                    request.discovery.orderTitles(combined)
                } else combined
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                failedAppend = append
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

    private var failedAppend = false

    fun retry() = load(append = failedAppend, refreshing = !failedAppend)
    fun loadMore() = load(append = true)
    fun refresh() {
        if (!_isRefreshing.value) load(refreshing = true)
    }

    fun selectCategoryMode(mode: SearchCategoryMode) {
        _categoryMode.value = mode
        _searchQuery.value = ""
        resetFilters()
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        load()
    }


    private val _genreError = MutableStateFlow<String?>(null)
    val genreError = _genreError.asStateFlow()
    private var savedGenres = emptySet<Int>()
    private val _filterType = MutableStateFlow<MediaType?>(null)
    val filterType = _filterType.asStateFlow()

    fun selectFilterType(type: MediaType?) {
        if (_filterType.value == type) return
        genreJob?.cancel()
        _filterType.value = type
        _genres.value = emptyList()
        _genreError.value = null
        _selectedGenreIds.value = emptySet()
        fetchGenres()
    }
    private var savedYears: ClosedFloatingPointRange<Float> = years
    private var savedRatings: ClosedFloatingPointRange<Float> = 0f..10f

    fun openFilters() {
        selectFilterType(_mediaType.value)
        savedGenres = _selectedGenreIds.value
        savedYears = _yearRange.value
        savedRatings = _ratingRange.value
        fetchGenres()
    }

    fun dismissFilters() {
        selectFilterType(_mediaType.value)
        _selectedGenreIds.value = savedGenres
        _yearRange.value = savedYears
        _ratingRange.value = savedRatings
    }

    fun fetchGenres() {
        val type = _filterType.value ?: return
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
        _mediaType.value = _filterType.value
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
