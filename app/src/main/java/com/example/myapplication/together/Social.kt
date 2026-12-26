package com.example.myapplication.together

import androidx.compose.runtime.*
import com.example.myapplication.data.model.MediaType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.*
import kotlinx.coroutines.*
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

data class Notice(val id: String, val sender: String, val code: String, val pick: Pick?, val time: Long)

internal fun mergeInbox(page: List<Notice>, current: List<Notice>): List<Notice> {
    val boundary = page.lastOrNull() ?: return emptyList()
    // Firestore breaks equal timestamps by descending document ID.
    return (page + current.filter {
        it.time < boundary.time || (it.time == boundary.time && it.id < boundary.id)
    }).distinctBy { it.id }
}

@Composable
internal fun ObservePresence(social: Social) {
    DisposableEffect(social) {
        social.showPresence(true)
        onDispose { social.showPresence(false) }
    }
}

internal const val ONLINE_MINUTES = 4

class Social {
    private val db get() = FirebaseFirestore.getInstance()
    private val profiles get() = db.collection("profiles")
    private val codes get() = db.collection("friendCodes")
    private fun inbox(id: String) = db.collection("profiles").document(id).collection("inbox")
    private fun presence(id: String) = db.collection("presence").document(id)
    private fun blocks(id: String) = db.collection("profiles").document(id).collection("blocks")
    var blocked by mutableStateOf<Map<String,String>>(emptyMap())
        private set
    var visible by mutableStateOf<Boolean?>(null)
        private set

    suspend fun block(id: String, link: Link) {
        val other = link.other(id)
        db.runBatch { batch ->
            batch.set(blocks(id).document(other), mapOf("label" to label(other).take(32)))
            batch.delete(db.collection("links").document(link.id))
        }.await()
    }

    suspend fun unblock(id: String, other: String) = blocks(id).document(other).delete().await()

    suspend fun visibility(id: String, show: Boolean) {
        val data = if (show) mapOf("seen" to FieldValue.serverTimestamp()) else mapOf("hidden" to true)
        presence(id).set(data).await()
    }

    var code by mutableStateOf("")
        private set
    var alias by mutableStateOf("")
        private set
    var notices by mutableStateOf(emptyList<Notice>())
        private set
    private var olderCursor by mutableStateOf<DocumentSnapshot?>(null)
    private var expanded = false
    val hasOlder get() = olderCursor != null
    var loadingOlder by mutableStateOf(false)
        private set
    var archiveError by mutableStateOf<String?>(null)
        private set

    private fun parseNotices(page: List<DocumentSnapshot>) = page.mapNotNull { doc ->
            val sender = doc.getString("sender") ?: return@mapNotNull null
            val time = doc.getTimestamp("sent")?.toDate()?.time ?: return@mapNotNull null
            val pick = if (doc.getString("kind") == "room") null else Pick(
                doc.getLong("item")?.toInt() ?: return@mapNotNull null,
                if (doc.getString("kind") == "tv") MediaType.TV else MediaType.MOVIE,
                doc.getString("title").orEmpty()
            )
            Notice(doc.id, sender, doc.getString("room").orEmpty(), pick, time)
        }

    suspend fun loadOlder() {
        val id = session ?: return
        val cursor = olderCursor ?: return
        if (loadingOlder) return
        loadingOlder = true
        archiveError = null
        try {
            val page = inbox(id).orderBy("sent", Query.Direction.DESCENDING)
                .startAfter(cursor).limit(50).get(Source.SERVER).await().documents
            if (session != id || olderCursor !== cursor) return
            expanded = true
            notices = (notices + parseNotices(page)).distinctBy { it.id }
            olderCursor = page.lastOrNull()?.takeIf { page.size == 50 }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (session == id && olderCursor === cursor)
                archiveError = "Nie udało się pobrać starszych wiadomości. Spróbuj ponownie."
        } finally {
            loadingOlder = false
        }
    }

    var problem by mutableStateOf<String?>(null)
        private set
    var now by mutableLongStateOf(System.currentTimeMillis())
        private set
    private val names = mutableStateMapOf<String, String>()
    private val active = mutableStateMapOf<String, Long>()
    private val watchers = mutableMapOf<String, List<ListenerRegistration>>()
    private var session: String? = null

    fun label(id: String) = names[id] ?: "Kinoman · ${id.takeLast(4)}"
    fun online(id: String) = now - (active[id] ?: 0L) < ONLINE_MINUTES * 60_000L

    private suspend fun register(id: String) {
        val ref = profiles.document(id)
        val doc = ref.get(Source.SERVER).await()
        if (doc.exists()) {
            code = requireNotNull(doc.getString("code"))
            alias = requireNotNull(doc.getString("alias"))
            return
        }
        val rng = SecureRandom()
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val token = (1..8).map { chars[rng.nextInt(chars.length)] }.joinToString("")
        val user = FirebaseAuth.getInstance().currentUser
        val nick = user?.takeIf { it.providerData.none { p -> p.providerId == "google.com" } }
            ?.displayName?.trim()?.take(24)?.takeIf { it.isNotBlank() } ?: "Kinoman ${token.takeLast(4)}"
        db.runBatch {
            it.set(codes.document(token), mapOf("owner" to id))
            it.set(ref, mapOf("code" to token, "alias" to nick))
        }.await()
        code = token
        alias = nick
    }

    suspend fun rename(id: String, name: String) {
        profiles.document(id).update("alias", name.trim()).await()
        alias = name.trim()
    }

    suspend fun resolve(token: String): String =
        requireNotNull(codes.document(token.uppercase()).get(Source.SERVER).await().getString("owner"))

    private var viewers = 0
    private var accepted = emptySet<String>()
    private val statusListeners = mutableMapOf<String, ListenerRegistration>()

    fun showPresence(show: Boolean) {
        viewers += if (show) 1 else -1
        refreshPresence()
    }

    private fun refreshPresence() {
        val wanted = if (viewers > 0) accepted else emptySet()
        for (key in statusListeners.keys - wanted) {
            statusListeners.remove(key)?.remove()
            active.remove(key)
        }
        val id = session ?: return
        for (key in wanted - statusListeners.keys) {
            statusListeners[key] = presence(key).addSnapshotListener { doc, _ ->
                if (session == id && key in statusListeners)
                    active[key] = doc?.getTimestamp("seen")?.toDate()?.time ?: 0L
            }
        }
    }

    private fun contacts(id: String, links: List<Link>) {
        val ids = links.filter { it.accepted || it.to == id }.map { it.other(id) }.toSet()
        accepted = links.filter { it.accepted }.map { it.other(id) }.toSet()
        refreshPresence()
        (watchers.keys - ids).forEach { key ->
            watchers.remove(key)?.forEach { it.remove() }
            names.remove(key)
            active.remove(key)
        }
        for (key in ids - watchers.keys) {
            val listeners = mutableListOf(profiles.document(key).addSnapshotListener { doc, _ ->
                if (session == id) doc?.getString("alias")?.let { names[key] = it }
            })
            watchers[key] = listeners
        }
    }

    suspend fun connect(id: String, cloud: Online, update: (List<Link>) -> Unit) = coroutineScope {
        session = id
        problem = null
        var nextHeartbeat = 0L
        val privacy = presence(id).addSnapshotListener { doc, err ->
            if (session != id) return@addSnapshotListener
            visible = if (err != null || doc == null || (!doc.exists() && doc.metadata.isFromCache)) null
                else doc.getBoolean("hidden") != true
            val seen = doc?.getTimestamp("seen")?.toDate()?.time
            if (seen != null) nextHeartbeat = minOf(seen, System.currentTimeMillis()) + 180_000L
        }
        val ignored = blocks(id).addSnapshotListener { docs, err ->
            if (session != id) return@addSnapshotListener
            if (err != null) problem = "Nie udało się odczytać blokad. Sprawdź reguły Firebase."
            else blocked = docs?.documents.orEmpty().associate { it.id to it.getString("label").orEmpty() }
        }
        val friends = cloud.observeLinks({ problem = "Nie udało się pobrać znajomych." }) {
            if (session == id) {
                update(it)
                contacts(id, it)
            }
        }
        val mail = inbox(id).orderBy("sent", Query.Direction.DESCENDING).limit(50)
            .addSnapshotListener { docs, error ->
                if (session != id) return@addSnapshotListener
                if (docs == null || error != null) {
                    problem = "Nie można odczytać wiadomości. Sprawdź połączenie."
                    return@addSnapshotListener
                }
                val page = docs.documents
                val head = parseNotices(page)
                if (expanded && page.size == 50) {
                    notices = mergeInbox(head, notices)
                } else if (!expanded || !docs.metadata.isFromCache) {
                    expanded = false
                    notices = head
                    olderCursor = page.lastOrNull()?.takeIf { page.size == 50 }
                    archiveError = null
                }
            }
        try {
            while (isActive) {
                now = System.currentTimeMillis()
                try {
                    if (code.isBlank()) register(id)
                    if (visible == true && now >= nextHeartbeat) {
                        // An update cannot remove a hidden flag saved on another device.
                        db.runTransaction { tx ->
                            val ref = presence(id)
                            if (tx.get(ref).getBoolean("hidden") != true)
                                tx.set(ref, mapOf("seen" to FieldValue.serverTimestamp()))
                            true
                        }.await()
                        nextHeartbeat = now + 180_000L
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    problem = "Nie udało się zsynchronizować profilu. Sprawdź połączenie i reguły Firebase."
                }
                delay(60_000)
            }
        } finally {
            session = null
            accepted = emptySet()
            refreshPresence()
            expanded = false
            privacy.remove()
            ignored.remove()
            blocked = emptyMap()
            visible = null
            friends.remove()
            mail.remove()
            watchers.values.flatten().forEach { it.remove() }
            watchers.clear()
            names.clear()
            active.clear()
            update(emptyList())
            olderCursor = null
            archiveError = null
            notices = emptyList()
            code = ""
            alias = ""
        }
    }

    suspend fun send(sender: String, recipients: Set<String>, room: String = "", pick: Pick? = null) {
        require(recipients.isNotEmpty())
        val data = mapOf("sender" to sender, "sent" to FieldValue.serverTimestamp(),
            "kind" to (pick?.type?.path ?: "room"), "room" to room,
            "item" to (pick?.id ?: 0), "title" to pick?.title.orEmpty().take(200))
        db.runBatch { batch ->
            recipients.forEach { id ->
                val key = sender + "_" + (pick?.let { it.type.path + it.id } ?: "room")
                batch.set(inbox(id).document(key), data)
            }
        }.await()
    }

    suspend fun dismiss(id: String, notice: Notice) {
        inbox(id).document(notice.id).delete().await()
        if (session == id) notices = notices.filterNot { it == notice }
    }
}

fun Link.other(me: String) = if (from == me) to else from
