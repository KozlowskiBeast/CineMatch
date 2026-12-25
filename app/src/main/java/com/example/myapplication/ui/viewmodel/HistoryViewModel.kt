package com.example.myapplication.ui.viewmodel

import com.example.myapplication.data.api.ForYou
import com.example.myapplication.data.api.Suggestion
import com.example.myapplication.data.local.entity.FavoriteGenreEntity
import kotlinx.coroutines.flow.combine
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.api.TmdbApi
import com.example.myapplication.data.repository.LibraryRepository
import com.example.myapplication.data.local.entity.WatchedMovieEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class HistoryTab {
    SAVED,
    LIKED,
    WATCHED,
    RECOMMENDED
}

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val library: LibraryRepository,
    private val forYou: ForYou,
    private val tmdbApi: TmdbApi
) : ViewModel() {

    val watchedMovies: StateFlow<List<WatchedMovieEntity>> = library.getWatchedMovies()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val saved = library.watchlist()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val liked = library.likedTitles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun removeSaved(item: com.example.myapplication.data.local.entity.WatchlistEntity) {
        viewModelScope.launch { library.removeSaved(item.type, item.id) }
    }

    private val _selectedTab = MutableStateFlow(HistoryTab.SAVED)
    val selectedTab: StateFlow<HistoryTab> = _selectedTab.asStateFlow()

    private val _recommendedMovies = MutableStateFlow<List<Suggestion>>(emptyList())
    val recommendedMovies: StateFlow<List<Suggestion>> = _recommendedMovies.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    val favorites = library.getFavoriteGenres().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    private val _options = MutableStateFlow<List<FavoriteGenreEntity>>(emptyList())
    val options = _options.asStateFlow()
    private val _genreError = MutableStateFlow<String?>(null)
    val genreError = _genreError.asStateFlow()

    fun loadGenres() {
        if (_options.value.isNotEmpty()) return
        viewModelScope.launch {
            _genreError.value = null
            try {
                val genres = tmdbApi.getGenres("movie").genres + tmdbApi.getGenres("tv").genres
                _options.value = genres.distinctBy { it.id }.sortedBy { it.name }
                    .map { FavoriteGenreEntity(it.id, it.name) }
            } catch (e: Exception) {
                _genreError.value = e.movieError()
            }
        }
    }

    fun saveGenres(ids: Set<Int>) {
        viewModelScope.launch {
            library.replaceFavoriteGenres(_options.value.filter { it.id in ids })
        }
    }

    private var previousInputs: List<Any>? = null

    suspend fun observeSuggestions() {
        combine(library.getWatchedMovies(), library.getMatchedMovies(), library.getFavoriteGenres(), library.discovery) {
            watched, decisions, genres, discovery -> listOf<Any>(watched, decisions, genres, discovery.ids)
        }.collect { inputs ->
            if (previousInputs != inputs) {
                previousInputs = inputs
                fetchRecommendations()
            }
        }
    }

    fun selectTab(tab: HistoryTab) {
        _selectedTab.value = tab
    }

    fun updateUserRating(movie: WatchedMovieEntity, userRating: Float) {
        viewModelScope.launch {
            library.updateWatchedMovieRating(movie.id, movie.type, userRating)

        }
    }

    private var request: kotlinx.coroutines.Job? = null

    fun refresh() {
        if (_selectedTab.value == HistoryTab.RECOMMENDED) fetchRecommendations(refreshing = true)
    }

    private fun fetchRecommendations(refreshing: Boolean = false) {
        request?.cancel()
        _error.value = null
        _isLoading.value = !refreshing
        _isRefreshing.value = refreshing
        request = viewModelScope.launch {
            try {
                if (!refreshing) kotlinx.coroutines.delay(200)
                _recommendedMovies.value = forYou.load(_recommendedMovies.value.map { it.movie })
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.movieError()
            } finally {
                if (kotlin.coroutines.coroutineContext[kotlinx.coroutines.Job]?.isActive == true) {
                    _isLoading.value = false
                    _isRefreshing.value = false
                }
            }
        }
    }

    fun deleteWatchedMovie(movie: WatchedMovieEntity) {
        viewModelScope.launch {
            library.deleteWatchedMovie(movie)
        }
    }
}
