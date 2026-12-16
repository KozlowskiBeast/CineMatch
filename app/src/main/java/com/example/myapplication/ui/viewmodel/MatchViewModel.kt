package com.example.myapplication.ui.viewmodel

import com.example.myapplication.data.api.Browse
import com.example.myapplication.data.api.PolishCatalog
import com.example.myapplication.data.api.Shelf
import com.example.myapplication.data.api.CatalogBatch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.repository.LibraryRepository
import com.example.myapplication.data.local.entity.MatchedMovieEntity
import com.example.myapplication.data.model.Movie
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MatchViewModel @Inject constructor(
    private val catalog: PolishCatalog,
    private val library: LibraryRepository
) : ViewModel() {

    private val _movies = MutableStateFlow<List<Movie>>(emptyList())
    val movies: StateFlow<List<Movie>> = _movies.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private var batch: CatalogBatch? = null
    private var excluded = emptySet<String>()
    private var superLikes = 0
    private var loading: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            combine(library.getMatchedMovies(), library.getWatchedMovies()) { decisions, watched ->
                decisions to watched
            }.collect { (decisions, watched) ->
                val keys = decisions.map { "${it.type.path}/${it.id}" }.toSet() +
                    watched.map { "${it.type.path}/${it.id}" }
                if (!keys.containsAll(excluded)) batch = null
                excluded = keys
                superLikes = decisions.count { it.matchType == "SUPER_LIKE" }
                _movies.value = _movies.value.filterNot { it.key in excluded }
                if (_movies.value.isEmpty()) loadMovies()
            }
        }
    }

    var request by androidx.compose.runtime.mutableStateOf(Browse())
        private set

    fun filter(next: Browse) {
        if (next == request) return
        request = next
        loading?.cancel()
        loading = null
        batch = null
        _movies.value = emptyList()
        loadMovies()
    }

    fun loadMovies() {
        if (loading?.isActive == true) return
        loading = viewModelScope.launch {
            _error.value = null
            _isLoading.value = true
            try {
                val next = catalog.load(request, Shelf.SOLO, cursor = batch, excluded = excluded)
                batch = next.takeIf { it.hasMore }
                _movies.value = next.items.filterNot { it.key in excluded }
            } catch (e: Exception) {
                _error.value = e.movieError()
            } finally {
                if (kotlin.coroutines.coroutineContext[kotlinx.coroutines.Job]?.isActive == true) {
                    _isLoading.value = false
                }
            }
        }
    }

    fun onSwipeLeft(movie: Movie) = saveMatch(movie, "REJECT")
    fun onSwipeRight(movie: Movie) = saveMatch(movie, "LIKE")

    fun onSuperLike(movie: Movie): Boolean {
        if (superLikes >= 3) return false
        saveMatch(movie, "SUPER_LIKE")
        return true
    }

    private fun saveMatch(movie: Movie, matchType: String) {
        if (_movies.value.firstOrNull()?.key != movie.key) return
        _movies.value = _movies.value.drop(1)
        if (matchType == "SUPER_LIKE") superLikes++
        viewModelScope.launch {
            library.insertMatchedMovie(
                MatchedMovieEntity(movie.id, movie.title, movie.posterPath, movie.voteAverage, matchType, type = movie.type)
            )
        }
    }
}