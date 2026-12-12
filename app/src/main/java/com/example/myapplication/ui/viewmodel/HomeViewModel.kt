package com.example.myapplication.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.api.TmdbApi
import com.example.myapplication.data.local.dao.MovieDao
import com.example.myapplication.data.local.entity.WatchedMovieEntity
import com.example.myapplication.data.model.Movie
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val tmdbApi: TmdbApi,
    private val movieDao: MovieDao
) : ViewModel() {

    private val _movies = MutableStateFlow<List<Movie>>(emptyList())
    val movies: StateFlow<List<Movie>> = _movies.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        // Zamiast sztywnych popularnych filmów, posłuchamy bazy danych
        viewModelScope.launch {
            movieDao.getWatchedMovies().collectLatest { watched ->
                if (watched.isEmpty()) {
                    fetchPopularMovies() // Nie obejrzał nic, dajemy popularne
                } else {
                    fetchRecommendations(watched) // Obejrzał, robimy rekomendacje
                }
            }
        }
    }

    private fun fetchPopularMovies() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val response = tmdbApi.getPopularMovies()
                _movies.value = response.results
            } catch (e: Exception) {
                _error.value = "Nie udało się pobrać filmów: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun fetchRecommendations(watchedMovies: List<WatchedMovieEntity>) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                // Algorytm: weź ostatnio obejrzany film
                val latestMovie = watchedMovies.first()
                val response = tmdbApi.getRecommendationsForMovie(latestMovie.id, latestMovie.type.path)
                
                // Jeśli nie ma rekomendacji dla tego filmu (rzadkie ale możliwe)
                if (response.results.isEmpty()) {
                     fetchPopularMovies()
                } else {
                     // Filtrowanie - wykluczamy filmy, które już obejrzał
                     val watchedIds = watchedMovies.map { "${it.type.path}/${it.id}" }.toSet()
                     _movies.value = response.results.filter { it.key !in watchedIds }
                }
            } catch (e: Exception) {
                _error.value = "Nie udało się pobrać rekomendacji: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun markAsWatched(movie: Movie) {
        viewModelScope.launch {
            movieDao.insertWatchedMovie(
                WatchedMovieEntity(
                    id = movie.id,
                    type = movie.type,
                    title = movie.title,
                    overview = movie.overview,
                    posterPath = movie.posterPath,
                    voteAverage = movie.voteAverage,
                    releaseDate = movie.releaseDate
                )
            )
        }
    }
}
