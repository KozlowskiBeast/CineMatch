package com.example.myapplication.data.repository

import com.example.myapplication.data.local.entity.FavoriteGenreEntity
import com.example.myapplication.together.MatchRecord
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.*
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

internal class CloudLibrary(
    val uid: String,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private val root = db.collection("users").document(uid)
    private val films = root.collection("library")
    private val prefs = root.collection("preferences").document("discovery")
    private val history = root.collection("matchHistory")
    private val gson = Gson()
    private val listeners = mutableListOf<ListenerRegistration>()
    val items = MutableStateFlow<List<LibraryItem>>(emptyList())
    val genres = MutableStateFlow<List<FavoriteGenreEntity>>(emptyList())
    val discovery = MutableStateFlow(DiscoveryPrefs())
    val records = MutableStateFlow<List<MatchRecord>>(emptyList())
    val name = MutableStateFlow("Kinoman")
    val status = MutableStateFlow(LibraryStatus.CONNECTING)
    private var sync = LibrarySync()
    private var closed = false
    private fun active() = !closed && auth.currentUser?.uid == uid

    private fun error(cause: Exception? = null, fallback: LibraryStatus = LibraryStatus.DATA) {
        if (!active()) return
        val reason = when ((cause as? FirebaseFirestoreException)?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            FirebaseFirestoreException.Code.UNAUTHENTICATED -> LibraryStatus.ACCESS
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> LibraryStatus.NETWORK
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED -> LibraryStatus.LIMIT
            else -> fallback
        }
        sync.fail(reason)
        status.value = sync.status
    }

    private fun received(part: LibraryPart, meta: SnapshotMetadata) {
        sync.received(part, meta.isFromCache, meta.hasPendingWrites())
        status.value = sync.status
    }

    fun listen() {
        if (!active()) return
        listeners.forEach { it.remove() }
        listeners.clear()
        val session = LibrarySync()
        sync = session
        status.value = session.status
        val index = linkedMapOf<String, LibraryItem>()
        var initialized = false
        listeners += films.addSnapshotListener(MetadataChanges.INCLUDE) { snap, failure ->
            if (session !== sync || !active()) return@addSnapshotListener
            if (snap == null) return@addSnapshotListener error(failure, LibraryStatus.ERROR)
            if (session.replace(snap.metadata.isFromCache, snap.isEmpty, snap.metadata.hasPendingWrites())) {
                fun read(doc: DocumentSnapshot) {
                    try {
                        index[doc.id] = LibraryItem(requireNotNull(doc.data))
                    } catch (_: RuntimeException) {
                        index.remove(doc.id)
                        error()
                    }
                }
                if (!initialized) {
                    snap.documents.forEach(::read)
                    initialized = true
                    items.value = index.values.toList()
                } else if (snap.documentChanges.isNotEmpty()) {
                    for (change in snap.documentChanges) {
                        if (change.type == DocumentChange.Type.REMOVED) index.remove(change.document.id)
                        else read(change.document)
                    }
                    items.value = index.values.toList()
                }
            }
            received(LibraryPart.FILMS, snap.metadata)
        }
        listeners += prefs.addSnapshotListener(MetadataChanges.INCLUDE) { doc, failure ->
            if (session !== sync || !active()) return@addSnapshotListener
            if (doc == null) return@addSnapshotListener error(failure, LibraryStatus.ERROR)
            if (!session.replace(doc.metadata.isFromCache, !doc.exists(), doc.metadata.hasPendingWrites())) {
                return@addSnapshotListener received(LibraryPart.PREFS, doc.metadata)
            }
            val data = doc.data.orEmpty()
            genres.value = (data["genres"] as? Map<*,*>)?.mapNotNull { (k,v) ->
                val id = k.toString().toIntOrNull() ?: return@mapNotNull null
                FavoriteGenreEntity(id,v as? String ?: return@mapNotNull null)
            }.orEmpty()
            discovery.value = DiscoveryPrefs((data["platforms"] as? List<*>)?.mapNotNull {
                (it as? Number)?.toInt()
            }?.toSet().orEmpty(), data["mode"] as? String)
            name.value = (data["name"] as? String) ?: "Kinoman"
            received(LibraryPart.PREFS, doc.metadata)
        }
        listeners += history.orderBy("time",Query.Direction.DESCENDING).limit(30)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snap, failure ->
                if (session !== sync || !active()) return@addSnapshotListener
                if (snap == null) return@addSnapshotListener error(failure, LibraryStatus.ERROR)
                if (!session.replace(snap.metadata.isFromCache, snap.isEmpty, snap.metadata.hasPendingWrites())) {
                    return@addSnapshotListener received(LibraryPart.HISTORY, snap.metadata)
                }
                records.value = snap.documents.mapNotNull { doc ->
                    runCatching {
                        val record = gson.fromJson(doc.getString("record"), MatchRecord::class.java)
                        require(record.matches.size <= 30 && record.key.isNotBlank())
                        record
                    }.getOrElse { error(); null }
                }
                received(LibraryPart.HISTORY, snap.metadata)
            }
    }

    fun close() {
        closed = true
        listeners.forEach { it.remove() }
        listeners.clear()
    }

    private fun write(ref: DocumentReference, fields: Fields) {
        if (!active() || fields.isEmpty()) return
        ref.set(fields,SetOptions.mergeFields(fields.keys.toList())).addOnFailureListener { error(it, LibraryStatus.WRITE) }
    }

    suspend fun undoWatched(key: String, time: Long, savedAt: Long?): Boolean {
        if (!active()) return false
        val ref = films.document(key)
        return db.runTransaction { tx ->
            val doc = tx.get(ref)
            if (!active() || doc.getLong("watchedAt") != time ||
                doc.get("rating") != null || doc.get("savedAt") != null) return@runTransaction false
            tx.update(ref, mapOf("watchedAt" to null, "savedAt" to savedAt))
            true
        }.await()
    }

    fun save(key: String, fields: Fields) = write(films.document(key),fields)
    fun preference(fields: Fields) = write(prefs,fields)
    private fun ref(record: MatchRecord) = history.document(UUID.nameUUIDFromBytes(record.key.toByteArray()).toString())
    private fun fields(record: MatchRecord) = mapOf("time" to record.time, "record" to gson.toJson(record))
    fun append(record: MatchRecord) = write(ref(record),fields(record))

    suspend fun clearHistory(): Boolean {
        // Fetch every page so older records cannot reappear after clearing the visible 30.
        try {
            while (active()) {
                val docs = history.limit(200).get(Source.SERVER).await().documents
                if (!active()) return false
                if (docs.isEmpty()) break
                db.runBatch { batch -> docs.forEach { batch.delete(it.reference) } }.await()
                if (docs.size < 200) break
            }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: Exception) { error(e, LibraryStatus.WRITE); return false }
        return active()
    }

    suspend fun clearReactions(): Boolean {
        val reactions = films.whereIn("reaction", listOf("LIKE", "SUPER_LIKE", "REJECT")).limit(200)
        try {
            while (active()) {
                val docs = reactions.get(Source.SERVER).await().documents
                if (!active()) return false
                if (docs.isEmpty()) return true
                db.runBatch { batch ->
                    docs.forEach { batch.update(it.reference, "reaction", null, "reactedAt", null) }
                }.await()
                if (docs.size < 200) return true
            }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: Exception) { error(e, LibraryStatus.WRITE) }
        return false
    }

    suspend fun import(source: ImportData) {
        val entries = source.films.map { films.document(it.key) to it.value } +
            source.records.map { ref(it) to fields(it) } +
            listOfNotNull(source.preferences.takeIf { it.isNotEmpty() }?.let { prefs to it })
        for (page in entries.chunked(40)) {
            check(active())
            db.runTransaction { tx ->
                val changes = page.map { (ref,data) ->
                    ref to missingFields(tx.get(ref).data.orEmpty(),data)
                }
                changes.forEach { (ref,data) ->
                    if (data.isNotEmpty()) tx.set(ref,data,SetOptions.mergeFields(data.keys.toList()))
                }
                true
            }.await()
        }
        check(active())
    }
}
