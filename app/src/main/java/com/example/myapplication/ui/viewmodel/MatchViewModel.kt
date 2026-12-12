package com.example.myapplication.ui.viewmodel

import com.example.myapplication.data.api.catalogPage
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.api.TmdbApi
import com.example.myapplication.data.local.dao.MovieDao
import com.example.myapplication.data.local.entity.MatchedMovieEntity
import com.example.myapplication.data.model.Movie
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MatchViewModel @Inject constructor(
    private val tmdbApi: TmdbApi,
    private val movieDao: MovieDao
) : ViewModel() {

    private val _movies = MutableStateFlow<List<Movie>>(emptyList())
    val movies: StateFlow<List<Movie>> = _movies.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private var page = 1
    private var cached: com.example.myapplication.data.model.MovieResponse? = null
    private var rejectedOrLiked = emptySet<String>()
    private var superLikes = 0
    private var loading: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            movieDao.getMatchedMovies().collectLatest { decisions ->
                if (decisions.isEmpty() && rejectedOrLiked.isNotEmpty()) {
                    page = 1
                    cached = null
                }
                rejectedOrLiked = decisions.map { "${it.type.path}/${it.id}" }.toSet()
                superLikes = decisions.count { it.matchType == "SUPER_LIKE" }
                loadMovies()
            }
        }
    }

    fun loadMovies() {
        loading?.cancel()
        loading = viewModelScope.launch {
            _error.value = null
            _isLoading.value = true
            try {
                while (true) {
                    val response = cached ?: catalogPage(null) { tmdbApi.getPopularMovies(it.path, page = page) }.also { cached = it }
                    _movies.value = response.results.filterNot { it.key in rejectedOrLiked }
                    if (_movies.value.isNotEmpty() || !response.hasNextPage(page)) break
                    page++
                    cached = null
                }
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
            movieDao.insertMatchedMovie(
                MatchedMovieEntity(movie.id, movie.title, movie.posterPath, movie.voteAverage, matchType, type = movie.type)
            )
        }
    }
}