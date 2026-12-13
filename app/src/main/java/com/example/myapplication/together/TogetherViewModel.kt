package com.example.myapplication.together

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.api.TmdbApi
import com.example.myapplication.data.api.catalogPage
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.ListenerRegistration
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class Page { HOME, SOLO, SETUP, LOGIN, ACCOUNT, JOIN, PASS, PLAY }

@HiltViewModel
class TogetherViewModel @Inject constructor(
    private val api: TmdbApi,
    @ApplicationContext context: Context
) : ViewModel() {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val cloud = if (FirebaseApp.getApps(context).any { it.name == FirebaseApp.DEFAULT_APP_NAME }) Online() else null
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
    var round by mutableStateOf<Round?>(null)
        private set
    var links by mutableStateOf(emptyList<Link>())
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    val nickname get() = if (online) cloud?.nickname.orEmpty() else prefs.getString("username", "Kacper").orEmpty()
    private var roomListener: ListenerRegistration? = null
    private var socialListener: ListenerRegistration? = null

    private fun task(message: String, action: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                kotlinx.coroutines.withTimeout(45000) { action() }
            } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                error = "Brak potwierdzenia. Sprawdź połączenie i stan pokoju."
            } catch (e: CancellationException) {
                throw e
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
        page = next
        if (next == Page.HOME) {
            online = false
            socialListener?.remove()
            links = emptyList()
        }
        if (next == Page.ACCOUNT) {
            socialListener?.remove()
            socialListener = cloud?.observeLinks({ error = "Nie udało się odczytać zaproszeń." }) { links = it }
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

    fun logout() {
        socialListener?.remove()
        cloud?.logout()
        uid = null
        go(Page.HOME)
    }

    fun invite(id: String) = task("Sprawdź ID. Zaproszenie może już istnieć.") {
        requireNotNull(cloud).invite(id.trim())
    }

    fun respond(link: Link, accept: Boolean) = task("Nie udało się zmienić zaproszenia.") {
        requireNotNull(cloud).respond(link.id, accept)
    }

    fun create(name: String, choice: Choice, score: Int, demo: Boolean) =
        task("Nie udało się utworzyć pokoju. Zmień filtry lub sprawdź połączenie.") {
            val deck = if (demo) demoPicks(choice) else {
                catalogPage(choice.type) { type ->
                    api.discoverMovies(type.path, emptyMap(), voteAverageGte = score.toFloat())
                }.results.distinctBy { it.key }.take(8).map(Pick::from)
            }
            val newRoom = Round(roomCode(), name.trim(), "", deck)
            host = true
            if (online) {
                requireNotNull(cloud).create(newRoom)
                observe(newRoom.code)
            }
            round = newRoom
            page = Page.PLAY
        }

    fun join(code: String, name: String) = task("Sprawdź kod i pseudonim. Pokój może być zajęty lub wygasł.") {
        if (online) {
            requireNotNull(cloud).join(code, name.trim())
            host = false
            observe(code)
        } else {
            round = requireNotNull(round).join(code, name.trim())
        }
        page = Page.PLAY
    }

    private fun observe(code: String) {
        roomListener?.remove()
        roomListener = requireNotNull(cloud).watch(code, {
            roomListener?.remove()
            round = null
            page = Page.ACCOUNT
            error = "Pokój został zamknięty lub jest niedostępny."
        }) { updated ->
            round = updated
            if (updated.finished) roomListener?.remove()
        }
    }

    fun handOver() {
        host = false
        go(Page.PLAY)
    }

    fun vote(index: Int, yes: Boolean) {
        val current = round ?: return
        if (current.finished || current.guest.isEmpty() || page != Page.PLAY) return
        if (index != (if (host) current.first else current.second).length) return
        task("Nie zapisano decyzji. Spróbuj ponownie.") {
            val next = current.vote(host, index, yes)
            if (online) {
                requireNotNull(cloud).vote(next, host)
            } else {
                round = next
                if (host && next.first.length == next.deck.size) page = Page.PASS
            }
        }
    }

    fun finish() {
        val code = round?.code
        roomListener?.remove()
        round = null
        go(if (online) Page.ACCOUNT else Page.HOME)
        if (online && code != null) {
            task("Nie udało się usunąć pokoju na serwerze.") { requireNotNull(cloud).close(code) }
        }
    }

    override fun onCleared() {
        roomListener?.remove()
        socialListener?.remove()
    }
}
