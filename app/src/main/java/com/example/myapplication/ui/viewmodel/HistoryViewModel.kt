package com.example.myapplication.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.local.dao.MovieDao
import com.example.myapplication.data.local.entity.WatchedMovieEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val movieDao: MovieDao
) : ViewModel() {

    val watchedMovies: StateFlow<List<WatchedMovieEntity>> = movieDao.getWatchedMovies()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addWatchedMovie(movie: WatchedMovieEntity) {
        viewModelScope.launch {
            movieDao.insertWatchedMovie(movie)
        }
    }
}
