package com.example.myapplication.ui.viewmodel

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

    private val _selectedTab = MutableStateFlow(HistoryTab.WATCHED)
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

    fun updateUserRating(movieId: Int, userRating: Float) {
        viewModelScope.launch {
            movieDao.updateWatchedMovieRating(movieId, userRating)
            // Jeśli użytkownik jest w zakładce rekomendacji lub po zmianie oceny, odświeżamy polecenia
            if (_selectedTab.value == HistoryTab.RECOMMENDED) {
                fetchRecommendations(watchedMovies.value)
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            _error.value = null
            try {
                if (_selectedTab.value == HistoryTab.RECOMMENDED) {
                    val watched = watchedMovies.value
                    if (watched.isNotEmpty()) {
                        fetchRecommendations(watched)
                    } else {
                        val response = tmdbApi.getPopularMovies(page = (1..5).random())
                        _recommendedMovies.value = response.results.shuffled()
                    }
                }
            } catch (e: Exception) {
                _error.value = "Błąd odświeżania: ${e.message}"
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun fetchRecommendations(watched: List<WatchedMovieEntity>) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                if (watched.isEmpty()) {
                    val response = tmdbApi.getPopularMovies()
                    _recommendedMovies.value = response.results
                } else {
                    val watchedIds = watched.map { it.id }.toSet()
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
                            val recs = tmdbApi.getRecommendationsForMovie(movie.id)
                            for (rec in recs.results) {
                                if (rec.id !in watchedIds && aggregatedRecommendations.none { it.id == rec.id }) {
                                    aggregatedRecommendations.add(rec)
                                }
                            }
                        } catch (_: Exception) { }
                    }

                    if (aggregatedRecommendations.isEmpty()) {
                        val popular = tmdbApi.getPopularMovies()
                        _recommendedMovies.value = popular.results.filter { it.id !in watchedIds }
                    } else {
                        _recommendedMovies.value = aggregatedRecommendations.shuffled()
                    }
                }
            } catch (e: Exception) {
                _error.value = "Nie udało się pobrać rekomendacji: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteWatchedMovie(movie: WatchedMovieEntity) {
        viewModelScope.launch {
            movieDao.deleteWatchedMovie(movie)
        }
    }
}
