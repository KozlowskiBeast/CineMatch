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

internal val LocalPosterHost = staticCompositionLocalOf<SnackbarHostState?> { null }

@HiltViewModel
class PosterViewModel @Inject constructor(private val library: LibraryRepository) : ViewModel() {
    val saved = library.watchlist().map { rows -> rows.map { it.type to it.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    val watched = library.getWatchedMovies().map { rows -> rows.map { it.type to it.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun change(item: WatchedMovieEntity, mark: Boolean, host: SnackbarHostState?) {
        viewModelScope.launch {
            val key = item.type to item.id
            suspend fun queued() = library.watchlist().first().find { (it.type to it.id) == key }
            suspend fun seen() = library.getWatchedMovies().first().find { (it.type to it.id) == key }
            try {
                val before = queued()
                val time = System.currentTimeMillis()
                val message = when {
                    mark -> {
                        if (seen() != null) return@launch
                        library.markWatched(item.copy(timestamp = time))
                        "Oznaczono jako obejrzane"
                    }
                    before != null -> {
                        library.removeSaved(item.type, item.id)
                        "Usunięto z listy do obejrzenia"
                    }
                    else -> {
                        library.saveForLater(WatchlistEntity(item.type, item.id, item.title,
                            item.posterPath, item.releaseDate?.take(4), time))
                        "Dodano do obejrzenia"
                    }
                }
                if (host == null) return@launch
                host.currentSnackbarData?.dismiss()
                if (host.showSnackbar(message, "Cofnij", duration = SnackbarDuration.Short) !=
                    SnackbarResult.ActionPerformed) return@launch

                val current = queued()
                if (mark) {
                    val watchedItem = seen()
                    if (watchedItem?.timestamp != time || watchedItem.userRating != null || current != null) {
                        host.showSnackbar("Film został już zmieniony. Sprawdź bibliotekę.")
                        return@launch
                    }
                    if (!library.undoWatched(watchedItem, before)) {
                        host.showSnackbar("Film został już zmieniony. Sprawdź bibliotekę.")
                    } else if (library.owner != null) {
                        host.showSnackbar("Cofnięto i zsynchronizowano z chmurą.")
                    }
                } else if (before == null && current?.addedAt == time) {
                    library.removeSaved(item.type, item.id)
                } else if (before != null && current == null && seen() == null) {
                    library.saveForLater(before)
                } else {
                    host.showSnackbar("Film został już zmieniony. Sprawdź bibliotekę.")
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: com.google.firebase.firestore.FirebaseFirestoreException) {
                host?.showSnackbar("Brak potwierdzenia z chmury. Sprawdź połączenie i bibliotekę.")
            } catch (_: Exception) {
                host?.showSnackbar("Nie udało się zmienić filmu. Sprawdź bibliotekę.")
            }
        }
    }
}

@Composable
internal fun PosterActions(item: WatchedMovieEntity, modifier: Modifier, vm: PosterViewModel = hiltViewModel()) {
    val key = item.type to item.id
    val saved = key in vm.saved.collectAsState().value
    val watched = key in vm.watched.collectAsState().value
    val host = LocalPosterHost.current
    PosterButtons(item.title, saved, watched, { vm.change(item, true, host) },
        { vm.change(item, false, host) }, modifier)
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
