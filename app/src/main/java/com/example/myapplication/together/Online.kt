package com.example.myapplication.together

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.gson.Gson
import kotlinx.coroutines.tasks.await

data class Link(val id: String, val from: String, val to: String, val accepted: Boolean)

class Online {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val rooms = db.collection("groupRooms")
    private val links = db.collection("links")
    private val gson = Gson()
    val uid get() = auth.currentUser?.uid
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

    fun observeLinks(onError: () -> Unit, onChange: (List<Link>) -> Unit): ListenerRegistration =
        links.whereArrayContains("members", requireNotNull(uid)).limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) onError()
                else onChange(snapshot?.documents.orEmpty().mapNotNull { doc ->
                    val members = doc.get("members") as? List<*> ?: return@mapNotNull null
                    Link(doc.id, members[0].toString(), members[1].toString(), doc.getBoolean("accepted") == true)
                })
            }

    suspend fun respond(id: String, accept: Boolean) {
        val doc = links.document(id)
        if (accept) doc.update("accepted", true).await() else doc.delete().await()
    }

    suspend fun create(round: GroupRound) {
        rooms.document(round.code).set(mapOf(
            "owner" to round.owner, "names" to round.names, "votes" to round.votes,
            "number" to 1L, "majority" to round.majority,
            "started" to false, "deck" to gson.toJson(round.deck), "count" to round.deck.size,
            "created" to FieldValue.serverTimestamp()
        )).await()
    }

    suspend fun join(code: String, name: String) {
        require(code.matches(Regex("[0-9]{6}")))
        val me = requireNotNull(uid)
        val room = rooms.document(code)
        try {
            room.update("names.$me", name, "votes.$me", "").await()
        } catch (e: com.google.firebase.firestore.FirebaseFirestoreException) {
            // An existing member can resume without resetting their ballot.
            if (e.code != com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) throw e
            require(room.get(com.google.firebase.firestore.Source.SERVER).await().exists())
        }
    }

    suspend fun replay(game: GroupRound, picks: List<Pick>) {
        require(game.finished && game.owner == uid && picks.size == game.deck.size)
        rooms.document(game.code).update(mapOf(
            "deck" to gson.toJson(picks),
            "votes" to game.names.mapValues { "" },
            "number" to game.number + 1
        )).await()
    }

    suspend fun start(code: String) {
        rooms.document(code).update("started", true).await()
    }

    fun watch(code: String, error: () -> Unit, change: (GroupRound) -> Unit): ListenerRegistration =
        rooms.document(code).addSnapshotListener(MetadataChanges.INCLUDE) { doc, failure ->
            if (failure == null && doc != null && doc.metadata.isFromCache) return@addSnapshotListener
            if (failure != null || doc == null || !doc.exists()) {
                error()
            } else if (!doc.metadata.hasPendingWrites()) {
                val round = runCatching {
                    val deck = gson.fromJson(doc.getString("deck"), Array<Pick>::class.java).toList()
                    require(deck.size.toLong() == doc.getLong("count"))
                    require(deck.all { it.type in com.example.myapplication.data.model.MediaType.entries &&
                        it.title.length <= 200 && (it.poster == null || it.poster.matches(Regex("/[a-zA-Z0-9_.-]+"))) })
                    fun fields(key: String) = (doc.get(key) as Map<*, *>).entries.associate {
                        it.key as String to (it.value as String)
                    }
                    GroupRound(code, requireNotNull(doc.getString("owner")), fields("names"),
                        fields("votes"), deck, doc.getBoolean("started") == true,
                        doc.getLong("number") ?: 1L, doc.getBoolean("majority") == true)
                }
                round.onSuccess(change).onFailure { error() }
            }
        }

    suspend fun vote(code: String, ballot: String) {
        rooms.document(code).update("votes.${requireNotNull(uid)}", ballot).await()
    }

    suspend fun leave(code: String) {
        val me = requireNotNull(uid)
        rooms.document(code).update("names.$me", FieldValue.delete(), "votes.$me", FieldValue.delete()).await()
    }

    suspend fun close(code: String) { rooms.document(code).delete().await() }
}
