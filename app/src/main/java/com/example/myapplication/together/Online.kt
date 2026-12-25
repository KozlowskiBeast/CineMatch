package com.example.myapplication.together

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.gson.Gson
import kotlinx.coroutines.tasks.await

data class Link(val id: String, val from: String, val to: String, val accepted: Boolean)

class Online(
    private val http: okhttp3.OkHttpClient,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val rooms = db.collection("privateRooms")
    private val links = db.collection("links")
    private val gson = Gson()
    val uid get() = auth.currentUser?.uid
    val anonymous get() = auth.currentUser?.isAnonymous == true
    val nickname get() = auth.currentUser?.displayName?.take(24) ?: "Gość"

    suspend fun login(email: String, password: String, register: Boolean, name: String) {
        if (register) {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            result.user?.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build())?.await()
        } else auth.signInWithEmailAndPassword(email.trim(), password).await()
    }

    suspend fun guest() { auth.signInAnonymously().await() }

    suspend fun google(activity: Activity, clientId: String) {
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
            .build()
        val credential = CredentialManager.create(activity).getCredential(activity, request).credential
        val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
        auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
    }

    fun logout() = auth.signOut()

    suspend fun invite(other: String) {
        val me = requireNotNull(uid)
        require(other != me && other.matches(Regex("[a-zA-Z0-9]{10,128}")))
        val members = listOf(me, other)
        links.document(members.sorted().joinToString("_")).set(
            mapOf("members" to members, "accepted" to false)
        ).await()
    }

    fun observeLinks(onError: () -> Unit, onChange: (List<Link>) -> Unit): ListenerRegistration {
        val query = links.whereArrayContains("members", requireNotNull(uid))
            .orderBy(com.google.firebase.firestore.FieldPath.documentId()).limit(100)
        val listeners = mutableListOf<ListenerRegistration>()
        val pages = mutableListOf<List<Link>>()
        val ends = mutableListOf<String?>()
        fun trim(size: Int) {
            while (listeners.size > size) {
                listeners.removeAt(listeners.lastIndex).remove()
                pages.removeAt(pages.lastIndex)
                ends.removeAt(ends.lastIndex)
            }
        }
        fun watch(after: com.google.firebase.firestore.DocumentSnapshot?) {
            val index = pages.size
            pages.add(emptyList())
            ends.add(null)
            val page = after?.let { query.startAfter(it) } ?: query
            lateinit var listener: ListenerRegistration
            listener = page.addSnapshotListener { snapshot, error ->
                if (listeners.getOrNull(index) !== listener) return@addSnapshotListener
                if (error != null || snapshot == null) {
                    onError()
                    return@addSnapshotListener
                }
                val docs = snapshot.documents
                pages[index] = docs.mapNotNull { doc ->
                    val members = doc.get("members") as? List<*> ?: return@mapNotNull null
                    if (members.size != 2) return@mapNotNull null
                    Link(doc.id, members[0].toString(), members[1].toString(), doc.getBoolean("accepted") == true)
                }
                // Firestore orders this query by document ID. A changed boundary invalidates later pages.
                val end = docs.lastOrNull()?.takeIf { docs.size == 100 }
                if (ends[index] != end?.id) {
                    trim(index + 1)
                    ends[index] = end?.id
                    if (end != null) watch(end)
                }
                onChange(pages.flatten().distinctBy { it.id })
            }
            listeners.add(listener)
        }
        watch(null)
        return ListenerRegistration { trim(0) }
    }

    suspend fun respond(id: String, accept: Boolean) {
        val doc = links.document(id)
        if (accept) doc.update("accepted", true).await() else doc.delete().await()
    }

    private suspend fun send(payload: Map<String,Any>, path: String = "room") {
        val user = requireNotNull(auth.currentUser)
        val token = requireNotNull(user.getIdToken(path == "account/delete").await().token)
        require(uid == user.uid)
        val request = Request.Builder()
            .url("https://cinematch-privacy.cinematch-985c3.workers.dev/$path")
            .header("Authorization","Bearer $token")
            .post(gson.toJson(payload).toRequestBody("application/json".toMediaType())).build()
        withContext(Dispatchers.IO) {
            http.newCall(request).execute().use {
                if (path == "account/delete" && it.code == 409) throw DeletionPending()
                if (it.code == 401) throw RecentLoginNeeded()
                if (it.code == 503 || it.code == 404) throw PrivacyUnavailable()
                check(it.isSuccessful)
            }
        }
    }

    class DeletionPending : Exception()
    class RecentLoginNeeded : Exception()
    class PrivacyUnavailable : Exception()

    suspend fun deleteAccount(onConfirmed: (String) -> Unit = {}) {
        val id = requireNotNull(uid)
        send(mapOf("confirm" to id),"account/delete")
        onConfirmed(id)
        if (uid == id) auth.signOut()
    }

    suspend fun create(round: GroupRound) = send(mapOf("action" to "create","code" to round.code,
        "name" to round.names.getValue(round.owner),"deck" to round.deck,"majority" to round.majority))

    suspend fun join(code: String, name: String) {
        require(code.matches(Regex("[0-9]{6}")))
        send(mapOf("action" to "join","code" to code,"name" to name))
    }

    private fun command(game: GroupRound, action: String): Map<String,Any> =
        mapOf("action" to action,"code" to game.code,"expires" to game.expires,"number" to game.number)

    suspend fun replay(game: GroupRound, picks: List<Pick>) = send(command(game,"replay") + ("deck" to picks))
    suspend fun start(game: GroupRound) = send(command(game,"start"))
    suspend fun vote(game: GroupRound, index: Int, yes: Boolean) =
        send(command(game,"vote") + mapOf("index" to index,"yes" to yes))
    suspend fun leave(game: GroupRound) = send(command(game,"leave"))
    suspend fun close(game: GroupRound) = send(command(game,"close"))

    fun watch(code: String, error: () -> Unit, change: (GroupRound) -> Unit): ListenerRegistration =
        rooms.document(code).addSnapshotListener(MetadataChanges.INCLUDE) { doc, failure ->
            if (failure == null && doc != null && doc.metadata.isFromCache) return@addSnapshotListener
            if (failure != null || doc == null || !doc.exists()) {
                error()
            } else if (!doc.metadata.hasPendingWrites()) {
                val round = runCatching {
                    val deck = gson.fromJson(doc.getString("deck"), Array<Pick>::class.java).toList()
                    require(doc.getLong("expires") != null)
                    require(deck.all { it.type in com.example.myapplication.data.model.MediaType.entries &&
                        it.title.length <= 200 && (it.poster == null || it.poster.matches(Regex("/[a-zA-Z0-9_.-]+"))) })
                    val names = (doc.get("names") as Map<*, *>).entries.associate { it.key as String to it.value as String }
                    val progress = (doc.get("progress") as Map<*, *>).entries.associate {
                        it.key as String to (it.value as Number).toInt()
                    }
                    val result = doc.getString("result")?.let { gson.fromJson(it, IntArray::class.java).toList() }
                    GroupRound(code, requireNotNull(doc.getString("owner")), names, progress, deck,
                        doc.getBoolean("started") == true,requireNotNull(doc.getLong("number")),
                        doc.getBoolean("majority") == true,requireNotNull(doc.getLong("expires")),result)
                }
                round.onSuccess(change).onFailure { error() }
            }
        }

}
