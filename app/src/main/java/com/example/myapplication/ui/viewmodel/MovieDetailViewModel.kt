package com.example.myapplication.ui.viewmodel

import com.example.myapplication.data.model.MediaType
import androidx.lifecycle.ViewModel
import com.example.myapplication.data.local.entity.WatchlistEntity
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.api.TmdbApi
import com.example.myapplication.data.local.dao.MovieDao
import com.example.myapplication.data.local.entity.WatchedMovieEntity
import com.example.myapplication.data.model.MovieDetails
import com.example.myapplication.data.model.WatchProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MovieDetailViewModel @Inject constructor(
    private val tmdbApi: TmdbApi,
    private val movieDao: MovieDao
) : ViewModel() {

    private val _movieDetails = MutableStateFlow<MovieDetails?>(null)
    val movieDetails: StateFlow<MovieDetails?> = _movieDetails.asStateFlow()

    private val _watchProviders = MutableStateFlow<List<WatchProvider>>(emptyList())
    val watchProviders: StateFlow<List<WatchProvider>> = _watchProviders.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun isWatched(id: Int, type: MediaType) = movieDao.isWatched(id, type)

    private val _providerError = MutableStateFlow<String?>(null)
    val providerError = _providerError.asStateFlow()

    fun loadMovieDetails(movieId: Int, type: MediaType) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                // Pobieranie szczegółów filmu
                val details = tmdbApi.getMovieDetails(movieId, type.path)
                _movieDetails.value = details

                // Pobieranie platform streamingowych (Watch Providers) dla Polski (PL)
                _providerError.value = null
                val providersResponse = tmdbApi.getWatchProviders(movieId, type.path)
                val plProviders = providersResponse.results?.get("PL")
                val combined = mutableListOf<WatchProvider>()

                plProviders?.flatrate?.let { combined.addAll(it) }
                plProviders?.rent?.let { rentList ->
                    rentList.forEach { provider ->
                        if (combined.none { it.providerId == provider.providerId }) {
                            combined.add(provider)
                        }
                    }
                }
                plProviders?.buy?.let { buyList ->
                    buyList.forEach { provider ->
                        if (combined.none { it.providerId == provider.providerId }) {
                            combined.add(provider)
                        }
                    }
                }
                _watchProviders.value = combined
            } catch (e: Exception) {
                if (_movieDetails.value?.id == movieId) _providerError.value = e.movieError()
                else _error.value = e.movieError()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun isSaved(type: MediaType, id: Int) = movieDao.isSaved(type, id)

    fun setSaved(details: MovieDetails, type: MediaType, saved: Boolean) {
        viewModelScope.launch {
            if (saved) {
                movieDao.saveForLater(
                    WatchlistEntity(type, details.id, details.title, details.posterPath, details.releaseDate?.take(4))
                )
            } else {
                movieDao.removeSaved(type, details.id)
            }
        }
    }

    fun markAsWatched(movieDetails: MovieDetails, type: MediaType) {
        viewModelScope.launch {
            movieDao.markWatched(
                WatchedMovieEntity(
                    id = movieDetails.id,
                    type = type,
                    title = movieDetails.title,
                    overview = movieDetails.overview ?: "",
                    posterPath = movieDetails.posterPath,
                    voteAverage = movieDetails.voteAverage,
                    releaseDate = movieDetails.releaseDate
                )
            )
        }
    }
}
