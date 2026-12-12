package com.example.myapplication.ui.viewmodel

import com.example.myapplication.data.api.catalogPage
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.api.TmdbApi
import com.example.myapplication.data.local.dao.MovieDao
import com.example.myapplication.data.local.entity.WatchedMovieEntity
import com.example.myapplication.data.model.Movie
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
    private val movieDao: MovieDao,
    private val tmdbApi: TmdbApi
) : ViewModel() {

    val watchedMovies: StateFlow<List<WatchedMovieEntity>> = movieDao.getWatchedMovies()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val saved = movieDao.watchlist()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val liked = movieDao.likedTitles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun removeSaved(item: com.example.myapplication.data.local.entity.WatchlistEntity) {
        viewModelScope.launch { movieDao.removeSaved(item.type, item.id) }
    }

    private val _selectedTab = MutableStateFlow(HistoryTab.SAVED)
    val selectedTab: StateFlow<HistoryTab> = _selectedTab.asStateFlow()

    private val _recommendedMovies = MutableStateFlow<List<Movie>>(emptyList())
    val recommendedMovies: StateFlow<List<Movie>> = _recommendedMovies.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        viewModelScope.launch {
            watchedMovies.collect { watched ->
                if (_selectedTab.value == HistoryTab.RECOMMENDED) {
                    fetchRecommendations(watched)
                }
            }
        }
    }

    fun selectTab(tab: HistoryTab) {
        _selectedTab.value = tab
        if (tab == HistoryTab.RECOMMENDED) {
            fetchRecommendations(watchedMovies.value)
        }
    }

    fun updateUserRating(movie: WatchedMovieEntity, userRating: Float) {
        viewModelScope.launch {
            movieDao.updateWatchedMovieRating(movie.id, movie.type, userRating)

        }
    }

    private var request: kotlinx.coroutines.Job? = null

    fun refresh() {
        if (_selectedTab.value == HistoryTab.RECOMMENDED) {
            fetchRecommendations(watchedMovies.value, refreshing = true)
        }
    }

    private fun fetchRecommendations(watched: List<WatchedMovieEntity>, refreshing: Boolean = false) {
        request?.cancel()
        request = viewModelScope.launch {
            _isRefreshing.value = refreshing
            _isLoading.value = !refreshing
            _error.value = null
            try {
                if (watched.isEmpty()) {
                    val response = catalogPage(null) { tmdbApi.getPopularMovies(it.path) }
                    _recommendedMovies.value = response.results
                } else {
                    val watchedIds = watched.map { "${it.type.path}/${it.id}" }.toSet()
                    val aggregatedRecommendations = mutableListOf<Movie>()

                    // ULEPSZONY ALGORYTM:
                    // 1. Dajemy absolutny priorytet filmom ocenionym najwyżej (np. 8 - 10)
                    val topRatedMovies = watched
                        .filter { it.userRating != null && it.userRating >= 8.0f }
                        .sortedByDescending { it.userRating }

                    // 2. Jeśli brak ocen >= 8.0, bierzemy pozostałe ocenione pozycje
                    val ratedMovies = if (topRatedMovies.isNotEmpty()) {
                        topRatedMovies
                    } else {
                        watched.filter { it.userRating != null }.sortedByDescending { it.userRating }
                    }

                    // 3. Wybieramy próbkę najważniejszych filmów do wygenerowania rekomendacji
                    val sampleMovies = if (ratedMovies.isNotEmpty()) {
                        ratedMovies.take(4)
                    } else {
                        watched.take(3)
                    }

                    for (movie in sampleMovies) {
                        try {
                            val recs = tmdbApi.getRecommendationsForMovie(movie.id, movie.type.path)
                            for (rec in recs.results) {
                                if (rec.key !in watchedIds && aggregatedRecommendations.none { it.key == rec.key }) {
                                    aggregatedRecommendations.add(rec)
                                }
                            }
                        } catch (e: Exception) { e.movieError() }
                    }

                    if (aggregatedRecommendations.isEmpty()) {
                        val popular = catalogPage(null) { tmdbApi.getPopularMovies(it.path) }
                        _recommendedMovies.value = popular.results.filter { it.key !in watchedIds }
                    } else {
                        _recommendedMovies.value = aggregatedRecommendations.shuffled()
                    }
                }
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
            movieDao.deleteWatchedMovie(movie)
        }
    }
}
