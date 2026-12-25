package com.example.myapplication.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.room.Room
import com.example.myapplication.data.local.MovieDatabase
import com.example.myapplication.data.local.dao.*
import com.example.myapplication.data.local.entity.*
import com.example.myapplication.data.model.MediaType
import com.example.myapplication.together.MatchRecord
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.gson.Gson
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.ActivityRetainedLifecycle
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ActivityRetainedScoped
import kotlinx.coroutines.flow.*

data class DiscoveryPrefs(val ids: Set<Int> = emptySet(), val mode: String? = null)
internal data class ImportData(val films: Map<String,Fields>, val records: List<MatchRecord>, val preferences: Fields)
private fun SharedPreferences.selection() = DiscoveryPrefs(
    getStringSet("discoveryPlatforms", emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }.toSet(),
    getString("discoveryMode",null))
private fun DiscoveryPrefs.fields() = mapOf("platforms" to ids.toList(), "mode" to mode)
private fun List<FavoriteGenreEntity>.fields() = associate { it.id.toString() to it.name }
private fun SharedPreferences.history() = runCatching {
    Gson().fromJson(getString("records","[]"),Array<MatchRecord>::class.java).toList()
}.getOrDefault(emptyList())

@Module
@InstallIn(ActivityRetainedComponent::class)
object LibraryModule {
    @Provides @ActivityRetainedScoped
    fun provide(@ApplicationContext context: Context, legacy: MovieDao, lifecycle: ActivityRetainedLifecycle): LibraryRepository {
        val auth = if (FirebaseApp.getApps(context).any { it.name == FirebaseApp.DEFAULT_APP_NAME })
            FirebaseAuth.getInstance() else null
        val guest = Room.databaseBuilder(context, MovieDatabase::class.java,"guest_library_v2").build()
        val repo = LibraryRepository(guest.movieDao(), context, auth, legacy)
        lifecycle.addOnClearedListener { repo.close(); guest.close() }
        return repo
    }
}

class LibraryRepository(
    private val local: MovieDao,
    private val context: Context? = null,
    val auth: FirebaseAuth? = null,
    private val legacy: MovieDao? = null
) {
    val sessionId = auth?.currentUser?.uid
    val owner = auth?.currentUser?.takeUnless { it.isAnonymous }?.uid
    val account = auth?.currentUser?.email ?: owner?.takeLast(8)
    private val cloud = owner?.let { CloudLibrary(it).apply { listen() } }
    val suffix = owner ?: "guest"

    fun clearAccountPreferences(id: String) {
        if (id != owner || id == "guest") return
        clearUserPreferences(requireNotNull(context), id)
    }
    private fun prefs(key: String) = requireNotNull(context).getSharedPreferences(key,Context.MODE_PRIVATE)
    private val guestSettings by lazy { prefs("settings_guest") }
    private val guestHistory by lazy { prefs("match_history_guest") }
    val status: StateFlow<LibraryStatus> = cloud?.status ?: MutableStateFlow(LibraryStatus.GUEST)
    val discovery = cloud?.discovery ?: MutableStateFlow(if (context == null) DiscoveryPrefs() else guestSettings.selection())
    val name = cloud?.name ?: MutableStateFlow(if (context == null) "Kinoman" else guestSettings.getString("username","Kinoman").orEmpty())
    val records = cloud?.records ?: MutableStateFlow(if (context == null) emptyList() else guestHistory.history())
    fun retry() { cloud?.listen() }
    fun close() { cloud?.close() }
    fun setName(value: String) {
        if (cloud != null) cloud.preference(mapOf("name" to value))
        else { guestSettings.edit().putString("username",value).apply(); name.value = value }
    }
    fun select(value: DiscoveryPrefs) {
        if (cloud != null) cloud.preference(value.fields())
        else {
            guestSettings.edit().putStringSet("discoveryPlatforms",value.ids.map { it.toString() }.toSet())
                .putString("discoveryMode",value.mode).apply()
            discovery.value = value
        }
    }
    fun append(record: MatchRecord) {
        if (cloud != null) cloud.append(record)
        else {
            records.value = (listOf(record) + records.value).take(30)
            guestHistory.edit().putString("records",Gson().toJson(records.value)).apply()
        }
    }
    suspend fun clearHistory(): Boolean {
        if (cloud != null) return cloud.clearHistory()
        else { records.value = emptyList(); guestHistory.edit().remove("records").apply() }
        return true
    }

    fun watchlist() = cloud?.items?.map { list -> list.mapNotNull { it.saved }.sortedByDescending { it.addedAt } }
        ?: local.watchlist()
    fun getWatchedMovies() = cloud?.items?.map { list -> list.mapNotNull { it.watched }.sortedByDescending { it.timestamp } }
        ?: local.getWatchedMovies()
    fun getMatchedMovies() = cloud?.items?.map { list -> list.mapNotNull { it.decision }.sortedByDescending { it.timestamp } }
        ?: local.getMatchedMovies()
    fun likedTitles() = if (cloud == null) local.likedTitles() else getMatchedMovies().map { list ->
        list.filter { it.matchType == "LIKE" || it.matchType == "SUPER_LIKE" }
    }
    fun libraryStats() = cloud?.items?.map { list ->
        LibraryStats(list.count { it.watched?.type == MediaType.MOVIE },
            list.count { it.watched?.type == MediaType.TV },
            list.count { it.decision?.matchType in listOf("LIKE","SUPER_LIKE") })
    } ?: local.libraryStats()
    fun isSaved(type: MediaType,id: Int) = if (cloud == null) local.isSaved(type,id)
        else watchlist().map { list -> list.any { it.id == id && it.type == type } }
    fun isWatched(id: Int,type: MediaType) = if (cloud == null) local.isWatched(id,type)
        else getWatchedMovies().map { list -> list.any { it.id == id && it.type == type } }
    suspend fun saveForLater(item: WatchlistEntity) = cloud?.save(key(item.type,item.id),item.fields())
        ?: local.saveForLater(item)
    suspend fun removeSaved(type: MediaType,id: Int) = cloud?.save(key(type,id),mapOf("savedAt" to null))
        ?: local.removeSaved(type,id)
    suspend fun markWatched(movie: WatchedMovieEntity) =
        cloud?.save(key(movie.type,movie.id),(movie.fields() - "rating") + ("savedAt" to null)) ?: local.markWatched(movie)
    suspend fun updateWatchedMovieRating(movieId: Int,type: MediaType,userRating: Float) =
        cloud?.save(key(type,movieId),mapOf("rating" to userRating)) ?: local.updateWatchedMovieRating(movieId,type,userRating)
    suspend fun undoWatched(movie: WatchedMovieEntity, previous: WatchlistEntity?): Boolean {
        require(previous == null || (previous.type == movie.type && previous.id == movie.id))
        return cloud?.undoWatched(key(movie.type, movie.id), movie.timestamp, previous?.addedAt)
            ?: local.undoWatched(movie, previous)
    }

    suspend fun deleteWatchedMovie(movie: WatchedMovieEntity) =
        cloud?.save(key(movie.type,movie.id),mapOf("watchedAt" to null,"rating" to null)) ?: local.deleteWatchedMovie(movie)
    suspend fun insertMatchedMovie(movie: MatchedMovieEntity) =
        cloud?.save(key(movie.type,movie.id),movie.fields()) ?: local.insertMatchedMovie(movie)
    suspend fun clearMatches(): Boolean {
        if (cloud != null) return cloud.clearReactions()
        local.clearMatches()
        return true
    }
    fun getFavoriteGenres(): Flow<List<FavoriteGenreEntity>> = cloud?.genres ?: local.getFavoriteGenres()
    suspend fun replaceFavoriteGenres(genres: List<FavoriteGenreEntity>) =
        cloud?.preference(mapOf("genres" to genres.fields())) ?: local.replaceFavoriteGenres(genres)

    internal suspend fun preview(old: Boolean): ImportData {
        check(cloud != null)
        val db = if (old) requireNotNull(legacy) else local
        val settings = if (old) prefs("settings") else guestSettings
        val archive = if (old) prefs("match_history") else guestHistory
        val genres = db.getFavoriteGenres().first()
        val values = mutableMapOf<String,Any?>()
        if (genres.isNotEmpty()) values["genres"] = genres.fields()
        if (settings.contains("discoveryPlatforms")) values.putAll(settings.selection().fields())
        settings.getString("username",null)?.trim()?.takeIf { it.isNotBlank() }?.let { values["name"] = it.take(24) }
        return ImportData(mergeLocal(db.getWatchedMovies().first(),db.getMatchedMovies().first(),db.watchlist().first()),
            archive.history(),values)
    }
    internal suspend fun importData(data: ImportData, old: Boolean) {
        requireNotNull(cloud).import(data)
        prefs("imports_v2").edit().putBoolean("${suffix}_$old",true).apply()
    }
    fun imported(old: Boolean) = prefs("imports_v2").getBoolean("${suffix}_$old",false)
}

internal fun clearUserPreferences(context: Context, id: String) {
    require(id.isNotBlank() && id != "guest")
    fun prefs(name: String) = context.getSharedPreferences(name, Context.MODE_PRIVATE)
    prefs("settings").edit().remove("avatarUri_$id").apply()
    prefs("imports_v2").edit().remove("${id}_true").remove("${id}_false").apply()
    for (name in listOf("suggestions_", "match_history_")) {
        prefs(name + id).edit().clear().apply()
    }
}
