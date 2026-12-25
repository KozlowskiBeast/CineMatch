package com.example.myapplication.together

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.example.myapplication.data.api.PolishCatalog
import com.example.myapplication.data.api.Shelf
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.ListenerRegistration
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class Page { HOME, HISTORY, SOLO, SETUP, LOGIN, ACCOUNT, JOIN, PASS, PLAY }

@HiltViewModel
class TogetherViewModel @Inject constructor(
    http: okhttp3.OkHttpClient,
    private val library: com.example.myapplication.data.repository.LibraryRepository,
    private val api: com.example.myapplication.data.api.TmdbApi,
    private val catalog: PolishCatalog,
    @ApplicationContext context: Context
) : ViewModel() {
    suspend fun genres(type: com.example.myapplication.data.model.MediaType) = api.getGenres(type.path).genres

    fun savedPlatforms() = library.discovery.value.ids

    private val gson = Gson()
    private val archive = context.getSharedPreferences("match_history_${library.suffix}", Context.MODE_PRIVATE)
    var records by mutableStateOf(library.records.value)
        private set
    init { viewModelScope.launch { library.records.collect { records = it } } }

    private fun saveResult(key: String, players: Int, majority: Boolean, picks: List<Pick>, participants: List<String>? = null) {
        if (picks.isEmpty() || records.any { it.key == key }) return
        val record = MatchRecord(key, System.currentTimeMillis(), players, majority, picks, participants)
        library.append(record)
    }

    val cloudHistory = library.owner != null
    val clearing = kotlinx.coroutines.flow.MutableStateFlow(false)
    val clearResult = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    fun clearHistory() {
        if (!clearing.compareAndSet(false, true)) return
        clearResult.value = null
        viewModelScope.launch {
            try {
                clearResult.value = if (library.clearHistory()) "Usunięto historię dopasowań."
                    else "Nie udało się usunąć wszystkich danych. Sprawdź połączenie i spróbuj ponownie."
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { clearResult.value = "Nie udało się zakończyć usuwania." }
            finally { clearing.value = false }
        }
    }

    private val cloud = if (FirebaseApp.getApps(context).any { it.name == FirebaseApp.DEFAULT_APP_NAME }) Online(http) else null
    val enabled = cloud != null
    private val clientId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        .takeIf { it != 0 }?.let { context.getString(it) }
    val googleEnabled = clientId != null
    var uid by mutableStateOf(cloud?.uid)
        private set
    var page by mutableStateOf(Page.HOME)
        private set
    var online by mutableStateOf(false)
        private set
    var host by mutableStateOf(true)
        private set
    var local by mutableStateOf<LocalRound?>(null)
        private set
    var result by mutableStateOf<GroupRound?>(null)
        private set
    var round by mutableStateOf<GroupRound?>(null)
        private set
    var links by mutableStateOf(emptyList<Link>())
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    val nickname get() = if (online) social.alias.ifBlank { "Gość" } else library.name.value
    private var roomListener: ListenerRegistration? = null
    val social = Social()
    val friends get() = links.filter { it.accepted }.map { it.other(uid.orEmpty()) }
    var historyFriend by mutableStateOf<String?>(null)
        private set
    var feedback by mutableStateOf<String?>(null)
        private set

    suspend fun connect(id: String) {
        social.connect(id, requireNotNull(cloud)) { links = it }
    }

    fun history(id: String? = null) {
        historyFriend = id
        go(Page.HISTORY)
    }

    fun rename(alias: String) = task("Nie udało się zmienić pseudonimu.") {
        social.rename(requireNotNull(uid), alias)
    }

    fun send(ids: Set<String>, pick: Pick? = null) = task("Wysyłanie nie powiodło się. Sprawdź połączenie lub skład pokoju.") {
        require(ids.all { it in friends })
        social.send(requireNotNull(uid), ids, if (pick == null) requireNotNull(round).code else "", pick)
        feedback = if (pick == null) "Wysłano zaproszenia: ${ids.size}" else "Wysłano polecenie"
    }

    fun dismiss(notice: Notice) = task("Nie udało się usunąć wiadomości.") {
        social.dismiss(requireNotNull(uid), notice)
    }

    val guestAccount get() = cloud?.anonymous == true

    private fun task(message: String, deleting: Boolean = false, action: suspend () -> Unit) {
        if (busy) return
        feedback = null
        busy = true
        error = null
        viewModelScope.launch {
            try {
                kotlinx.coroutines.withTimeout(45000) { action() }
            } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                error = if (deleting) message else "Brak potwierdzenia. Sprawdź połączenie i stan pokoju."
            } catch (e: CancellationException) {
                throw e
            } catch (_: androidx.credentials.exceptions.GetCredentialCancellationException) {
                error = null
            } catch (_: androidx.credentials.exceptions.NoCredentialException) {
                error = "Brak dostępnego konta Google. Dodaj konto na urządzeniu lub użyj e-maila."
            } catch (_: androidx.credentials.exceptions.GetCredentialProviderConfigurationException) {
                error = "Sprawdź usługi Google Play lub zaloguj się e-mailem."
            } catch (_: Online.DeletionPending) {
                error = "Usuwanie jest w toku. Jeśli konto nadal istnieje, ponów próbę po dwóch minutach."
            } catch (_: Online.RecentLoginNeeded) {
                error = if (guestAccount) "Nie udało się potwierdzić sesji gościa. Nie wylogowuj się. Spróbuj ponownie później."
                    else "Zaloguj się ponownie i spróbuj od razu po zalogowaniu."
            } catch (_: Online.PrivacyUnavailable) {
                error = if (deleting) message else "Usługa prywatności jest niedostępna. Spróbuj później."
            } catch (_: java.io.IOException) {
                error = if (deleting) message else "Brak połączenia z usługą. Sprawdź sieć i stan konta."
            } catch (_: Exception) {
                error = message
            } finally {
                busy = false
            }
        }
    }

    fun go(next: Page) {
        if (busy) return
        error = null
        feedback = null
        page = next
        if (next == Page.HOME) {
            local = null
            online = false
        }
    }

    fun account() {
        online = true
        uid = cloud?.uid
        go(if (uid == null) Page.LOGIN else Page.ACCOUNT)
    }

    fun login(email: String, password: String, register: Boolean, alias: String) =
        authenticate { login(email, password, register, alias) }

    fun google(activity: Activity) = authenticate { google(activity, requireNotNull(clientId)) }
    fun guest() = authenticate { guest() }

    private fun authenticate(action: suspend Online.() -> Unit) = task("Nie udało się zalogować. Sprawdź dane i połączenie.") {
        val session = requireNotNull(cloud)
        session.action()
        uid = requireNotNull(session.uid)
        busy = false
        go(Page.ACCOUNT)
    }

    fun deleteAccount() = task(
        "Brak potwierdzenia usunięcia. Sprawdź połączenie. Jeśli konto nadal istnieje, spróbuj ponownie po dwóch minutach. Nie wylogowuj gościa.",
        deleting = true
    ) {
        requireNotNull(cloud).deleteAccount(library::clearAccountPreferences)
    }

    fun logout() {
        links = emptyList()
        cloud?.logout()
        uid = null
        go(Page.HOME)
    }

    fun invite(id: String) = task("Sprawdź ID. Zaproszenie może już istnieć.") {
        val other = if (id.length == 8) social.resolve(id) else id
        requireNotNull(cloud).invite(other)
        feedback = "Zaproszenie wysłane"
    }

    fun block(link: Link) = task("Nie udało się zablokować kontaktu.") {
        social.block(requireNotNull(uid), link)
        feedback = "Kontakt zablokowany."
    }
    fun unblock(other: String) = task("Nie udało się odblokować kontaktu.") {
        social.unblock(requireNotNull(uid), other)
        feedback = "Kontakt odblokowany. Znajomość wymaga nowego zaproszenia."
    }
    fun visibility(show: Boolean) = task("Nie udało się zmienić widoczności.") {
        social.visibility(requireNotNull(uid), show)
    }

    fun respond(link: Link, accept: Boolean) = task("Nie udało się zmienić zaproszenia.") {
        requireNotNull(cloud).respond(link.id, accept)
    }

    fun startLocal(settings: LocalSettings) = task("Nie udało się pobrać tytułów. Sprawdź połączenie.") {
        val previous = local?.deck.orEmpty()
        val deck = if (settings.demo) demoPicks(settings.choice, previous) else {
            val request = settings.filters.request(settings.choice, settings.score)
            val excluded = previous.map { "${it.type.path}/${it.id}" }.toSet()
            catalog.load(request, Shelf.ROOM, excluded = excluded, size = settings.size).items.map(Pick::from)
        }
        if (deck.size < settings.size) {
            error = "Za mało nowych tytułów. Zmniejsz liczbę tytułów lub obniż minimalną ocenę."
            return@task
        }
        local = LocalRound(settings, deck)
        page = Page.PLAY
    }

    fun create(name: String, options: RoundOptions, size: Int, majority: Boolean) =
        task("Nie udało się utworzyć pokoju. Zmień filtry lub sprawdź połączenie.") {
            require(size in roundSizes)
            val deck = draw(options, size, emptyList()) ?: return@task
            val me = requireNotNull(uid)
            val newRoom = GroupRound(roomCode(), me, mapOf(me to name.trim()), mapOf(me to 0), deck, majority = majority)
            host = true
            requireNotNull(cloud).create(newRoom)
            archive.edit().putString("options_${newRoom.code}", gson.toJson(options)).apply()
            observe(newRoom.code)
            page = Page.PLAY
        }

    private suspend fun draw(options: RoundOptions, size: Int, previous: List<Pick>): List<Pick>? {
        val excluded = previous.map { "${it.type.path}/${it.id}" }.toSet()
        val request = options.filters.request(options.choice, options.score)
        val items = catalog.load(request, Shelf.ROOM, excluded = excluded, size = size).items
        if (items.size < size) {
            error = "Za mało nowych tytułów. Spróbuj ponownie lub wybierz mniej filtrów."
            return null
        }
        return items.map(Pick::from)
    }

    fun replay() = task("Nie udało się rozpocząć kolejnej rundy. Sprawdź skład pokoju i połączenie.") {
        val game = requireNotNull(round)
        require(host && game.finished)
        val options = gson.fromJson(archive.getString("options_${game.code}", null), RoundOptions::class.java)
            ?: RoundOptions(Choice.BOTH, 0, MatchFilters())
        val picks = draw(options, game.deck.size, game.deck) ?: return@task
        requireNotNull(cloud).replay(game, picks)
    }

    fun join(code: String, name: String, notice: Notice? = null) = task("Sprawdź kod i pseudonim. Pokój może być pełny, rozpoczęty lub nieaktywny.") {
        requireNotNull(cloud).join(code, name.trim())
        if (notice != null) viewModelScope.launch {
            try { social.dismiss(requireNotNull(uid), notice) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { /* The invitation can still be dismissed manually. */ }
        }
        host = false
        observe(code)
        page = Page.PLAY
    }

    private fun observe(code: String) {
        roomListener?.remove()
        roomListener = requireNotNull(cloud).watch(code, {
            roomListener?.remove()
            round = null
            if (result == null) page = Page.ACCOUNT
            error = "Pokój został zamknięty lub jest niedostępny."
        }) { updated ->
            host = updated.owner == uid
            round = updated
            if (result?.number != updated.number) result = null
            if (updated.finished && result == null) {
                result = updated
                val key = "${updated.code}-${updated.number}-${updated.deck.map { it.type.path + it.id }.hashCode()}"
                saveResult(key, updated.names.size, updated.majority, updated.matches, updated.names.keys.toList())
            }
        }
    }

    fun startGroup() = task("Nie udało się rozpocząć rundy.") {
        val game = requireNotNull(round)
        require(host && !game.started && game.names.size >= 2)
        requireNotNull(cloud).start(game)
    }

    fun vote(index: Int, yes: Boolean) {
        if (page != Page.PLAY || busy) return
        local?.let { current ->
            if (current.finished || current.votes[current.player].length != index) return
            val next = current.vote(index, yes)
            local = next
            if (next.finished && !next.settings.demo) {
                saveResult(java.util.UUID.randomUUID().toString(), next.votes.size, next.settings.majority, next.matches)
            }
            if (!next.finished && next.player != current.player) page = Page.PASS
            return
        }
        val current = round ?: return
        val position = current.progress[uid] ?: return
        if (!current.started || current.finished || index != position || index !in current.deck.indices) return
        task("Nie zapisano decyzji. Spróbuj ponownie.") {
            requireNotNull(cloud).vote(current, index, yes)
        }
    }

    fun finish() {
        val game = round
        result = null
        roomListener?.remove()
        round = null
        go(if (online) Page.ACCOUNT else Page.HOME)
        if (online && game != null) {
            task("Nie udało się opuścić pokoju.") {
                val session = requireNotNull(cloud)
                if (game.owner == uid) {
                    session.close(game)
                    archive.edit().remove("options_${game.code}").apply()
                } else session.leave(game)
            }
        }
    }

    override fun onCleared() {
        roomListener?.remove()
    }
}
