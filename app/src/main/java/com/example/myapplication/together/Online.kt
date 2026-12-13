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
    private val rooms = db.collection("rooms")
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

    suspend fun create(round: Round) {
        // A collision is denied by the update rules. Never replace an active room.
        rooms.document(round.code).set(mapOf(
            "owner" to requireNotNull(uid), "host" to round.host,
            "partner" to "", "guest" to "", "deck" to gson.toJson(round.deck),
            "count" to round.deck.size, "first" to "", "second" to "",
            "created" to FieldValue.serverTimestamp()
        )).await()
    }

    suspend fun join(code: String, name: String) {
        require(code.matches(Regex("[0-9]{6}")))
        rooms.document(code).update("partner", requireNotNull(uid), "guest", name).await()
    }

    fun watch(code: String, error: () -> Unit, change: (Round) -> Unit): ListenerRegistration =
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
                    Round(code, requireNotNull(doc.getString("host")), requireNotNull(doc.getString("guest")),
                        deck, requireNotNull(doc.getString("first")), requireNotNull(doc.getString("second")))
                }
                round.onSuccess(change).onFailure { error() }
            }
        }

    suspend fun vote(round: Round, host: Boolean) {
        rooms.document(round.code).update(
            if (host) "first" else "second", if (host) round.first else round.second
        ).await()
    }

    suspend fun close(code: String) { rooms.document(code).delete().await() }
}
