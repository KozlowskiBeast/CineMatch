package com.example.myapplication.data.repository

import com.example.myapplication.data.local.entity.FavoriteGenreEntity
import com.example.myapplication.together.MatchRecord
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.*
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

internal class CloudLibrary(val uid: String) {
    private val db = FirebaseFirestore.getInstance()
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
    val status = MutableStateFlow("Łączenie z chmurą…")
    private val states = mutableMapOf<String,SnapshotMetadata>()
    private var failed = false
    private var closed = false
    private fun active() = !closed && FirebaseAuth.getInstance().currentUser?.uid == uid

    private fun error() {
        failed = true
        status.value = "Błąd synchronizacji. Sprawdź dostęp do Firebase i ponów próbę."
    }

    private fun received(part: String, meta: SnapshotMetadata) {
        states[part] = meta
        if (!failed) status.value = when {
            states.values.any { it.hasPendingWrites() } -> "Oczekiwanie na zapis w chmurze"
            states.values.any { it.isFromCache } -> "Dane z pamięci podręcznej • czekam na serwer"
            states.size < 3 -> "Łączenie z chmurą…"
            else -> "Zsynchronizowano z chmurą"
        }
    }

    fun listen() {
        if (!active()) return
        listeners.forEach { it.remove() }
        listeners.clear()
        states.clear()
        status.value = "Łączenie z chmurą…"
        failed = false
        listeners += films.addSnapshotListener(MetadataChanges.INCLUDE) { snap, _ ->
            if (!active()) return@addSnapshotListener
            if (snap == null) return@addSnapshotListener error()
            if (!snap.metadata.isFromCache || !snap.isEmpty) {
                items.value = snap.documents.mapNotNull { doc ->
                    runCatching { LibraryItem(requireNotNull(doc.data)) }.getOrElse { error(); null }
                }
            }
            received("films",snap.metadata)
        }
        listeners += prefs.addSnapshotListener(MetadataChanges.INCLUDE) { doc, _ ->
            if (!active()) return@addSnapshotListener
            if (doc == null) return@addSnapshotListener error()
            val data = doc.data.orEmpty()
            genres.value = (data["genres"] as? Map<*,*>)?.mapNotNull { (k,v) ->
                val id = k.toString().toIntOrNull() ?: return@mapNotNull null
                FavoriteGenreEntity(id,v as? String ?: return@mapNotNull null)
            }.orEmpty()
            discovery.value = DiscoveryPrefs((data["platforms"] as? List<*>)?.mapNotNull {
                (it as? Number)?.toInt()
            }?.toSet().orEmpty(), data["mode"] as? String)
            name.value = doc.getString("name") ?: "Kinoman"
            received("prefs",doc.metadata)
        }
        listeners += history.orderBy("time",Query.Direction.DESCENDING).limit(30)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snap, _ ->
                if (!active()) return@addSnapshotListener
                if (snap == null) return@addSnapshotListener error()
                records.value = snap.documents.mapNotNull { doc ->
                    runCatching {
                        val record = gson.fromJson(doc.getString("record"), MatchRecord::class.java)
                        require(record.matches.size <= 30 && record.key.isNotBlank())
                        record
                    }.getOrElse { error(); null }
                }
                received("history",snap.metadata)
            }
    }

    fun close() {
        closed = true
        listeners.forEach { it.remove() }
        listeners.clear()
    }

    private fun write(ref: DocumentReference, fields: Fields) {
        if (!active() || fields.isEmpty()) return
        ref.set(fields,SetOptions.mergeFields(fields.keys.toList())).addOnFailureListener { error() }
    }

    fun save(key: String, fields: Fields) = write(films.document(key),fields)
    fun preference(fields: Fields) = write(prefs,fields)
    private fun ref(record: MatchRecord) = history.document(UUID.nameUUIDFromBytes(record.key.toByteArray()).toString())
    private fun fields(record: MatchRecord) = mapOf("time" to record.time, "record" to gson.toJson(record))
    fun append(record: MatchRecord) = write(ref(record),fields(record))

    suspend fun clearHistory() {
        // Fetch every page so older records cannot reappear after clearing the visible 30.
        try {
            while (active()) {
                val docs = history.limit(200).get(Source.SERVER).await().documents
                if (docs.isEmpty() || !active()) break
                db.runBatch { batch -> docs.forEach { batch.delete(it.reference) } }.await()
                if (docs.size < 200) break
            }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { error() }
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
