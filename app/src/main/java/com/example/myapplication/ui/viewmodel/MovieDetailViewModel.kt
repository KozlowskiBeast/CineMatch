package com.example.myapplication.ui.viewmodel

import com.example.myapplication.data.model.MediaType
import androidx.lifecycle.ViewModel
import com.example.myapplication.data.local.entity.WatchlistEntity
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.api.TmdbApi
import com.example.myapplication.data.repository.LibraryRepository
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
    private val catalog: com.example.myapplication.data.api.PolishCatalog,
    private val library: LibraryRepository
) : ViewModel() {

    private val _movieDetails = MutableStateFlow<MovieDetails?>(null)
    val movieDetails: StateFlow<MovieDetails?> = _movieDetails.asStateFlow()

    private val _watchProviders = MutableStateFlow<List<WatchProvider>>(emptyList())
    val watchProviders: StateFlow<List<WatchProvider>> = _watchProviders.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun isWatched(id: Int, type: MediaType) = library.isWatched(id, type)

    private val _inCinema = MutableStateFlow(false)
    val inCinema = _inCinema.asStateFlow()

    private val _providerError = MutableStateFlow<String?>(null)
    val providerError = _providerError.asStateFlow()

    private var lookup: kotlinx.coroutines.Job? = null
    private var activeKey: Pair<Int, MediaType>? = null

    fun loadMovieDetails(movieId: Int, type: MediaType) {
        val key = movieId to type
        if (key == activeKey && (lookup?.isActive == true ||
                (_movieDetails.value != null && _providerError.value == null))) return
        lookup?.cancel()
        if (key != activeKey) {
            _movieDetails.value = null
            _watchProviders.value = emptyList()
            _inCinema.value = false
        }
        activeKey = key
        lookup = viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                // Pobieranie szczegółów filmu
                val details = _movieDetails.value ?: tmdbApi.getMovieDetails(movieId, type.path)
                _movieDetails.value = details

                // Pobieranie platform streamingowych (Watch Providers) dla Polski (PL)
                _providerError.value = null
                _isLoading.value = false
                _inCinema.value = type == MediaType.MOVIE && catalog.inCinema(movieId)
                _watchProviders.value = catalog.providers(type, movieId)
            } catch (e: Exception) {
                if (_movieDetails.value?.id == movieId) _providerError.value = e.movieError()
                else _error.value = e.movieError()
            } finally {
                if (activeKey == key) _isLoading.value = false
            }
        }
    }

    fun isSaved(type: MediaType, id: Int) = library.isSaved(type, id)

    fun setSaved(details: MovieDetails, type: MediaType, saved: Boolean) {
        viewModelScope.launch {
            if (saved) {
                library.saveForLater(
                    WatchlistEntity(type, details.id, details.title, details.posterPath, details.releaseDate?.take(4))
                )
            } else {
                library.removeSaved(type, details.id)
            }
        }
    }

    fun markAsWatched(movieDetails: MovieDetails, type: MediaType) {
        viewModelScope.launch {
            library.markWatched(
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
