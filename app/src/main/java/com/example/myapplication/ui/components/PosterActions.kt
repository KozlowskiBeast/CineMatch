package com.example.myapplication.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.local.entity.*
import com.example.myapplication.data.model.Movie
import com.example.myapplication.data.repository.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

internal fun Movie.posterItem() = WatchedMovieEntity(
    id, title, overview.orEmpty(), posterPath, voteAverage, releaseDate, type = type
)

@HiltViewModel
class PosterViewModel @Inject constructor(private val library: LibraryRepository) : ViewModel() {
    val saved = library.watchlist().map { rows -> rows.map { it.type to it.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    val watched = library.getWatchedMovies().map { rows -> rows.map { it.type to it.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun mark(item: WatchedMovieEntity) {
        viewModelScope.launch {
            if ((item.type to item.id) !in watched.value)
                library.markWatched(item.copy(timestamp = System.currentTimeMillis()))
        }
    }

    fun bookmark(item: WatchedMovieEntity, remove: Boolean) {
        viewModelScope.launch {
            if (remove) library.removeSaved(item.type, item.id)
            else library.saveForLater(WatchlistEntity(item.type, item.id, item.title,
                item.posterPath, item.releaseDate?.take(4)))
        }
    }
}

@Composable
internal fun PosterActions(item: WatchedMovieEntity, modifier: Modifier, vm: PosterViewModel = hiltViewModel()) {
    val key = item.type to item.id
    val saved = key in vm.saved.collectAsState().value
    val watched = key in vm.watched.collectAsState().value
    PosterButtons(item.title, saved, watched, { vm.mark(item) }, { vm.bookmark(item, saved) }, modifier)
}

@Composable
internal fun PosterButtons(title: String, saved: Boolean, watched: Boolean,
    mark: () -> Unit, bookmark: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.padding(4.dp).background(Color(0xDB10111D), RoundedCornerShape(24.dp))) {
        IconButton(onClick = mark, enabled = !watched, modifier = Modifier.size(48.dp)) {
            Icon(if (watched) Icons.Default.CheckCircle else Icons.Default.Visibility,
                if (watched) "Obejrzane – $title" else "Oznacz jako obejrzane – $title",
                Modifier.size(21.dp), tint = if (watched) Color(0xFF76E8B4) else Color.White)
        }
        IconButton(onClick = bookmark, modifier = Modifier.size(48.dp)) {
            Icon(if (saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                if (saved) "Usuń z listy do obejrzenia – $title" else "Dodaj do obejrzenia – $title",
                Modifier.size(21.dp), tint = if (saved) Color(0xFFFFD166) else Color.White)
        }
    }
}
