package com.example.myapplication

import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapplication.data.repository.*
import com.example.myapplication.together.MatchRecord
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.*
import kotlinx.coroutines.tasks.await
import org.junit.Test
import org.junit.Assume.assumeTrue
import java.io.File
import java.util.UUID

// Run only with the paired emulator harness. Never use the default signed-in account.
class DeviceSyncTest {
    @Test fun reconnect() = runBlocking {
        val role = InstrumentationRegistry.getArguments().getString("syncRole")
        assumeTrue(role == "writer" || role == "peer")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.filesDir, "device-sync")
        val credentials = File(directory, "login")
        val (email, password) = credentials.readLines()
        credentials.delete()
        require(email.matches(Regex("sync-[a-f0-9]{32}@example[.]invalid")))
        val app = FirebaseApp.initializeApp(context, FirebaseApp.getInstance().options, UUID.randomUUID().toString())
        val auth = FirebaseAuth.getInstance(app)
        val db = FirebaseFirestore.getInstance(app)
        fun signal(step: String) { File(directory, step).writeText("ok") }
        suspend fun until(step: String, condition: () -> Boolean) {
            withTimeoutOrNull(90000L) {
                while (!condition()) delay(100)
                true
            } ?: error("Timeout at $step")
        }
        try {
            val user = auth.signInWithEmailAndPassword(email, password).await().user!!
            val cloud = CloudLibrary(user.uid, auth, db)
            fun film() = cloud.items.value.singleOrNull { it.key == "movie_7" }
            suspend fun synced() = until("server") { cloud.status.value == LibraryStatus.SYNCED }
            try {
                cloud.listen()
                synced()
                if (role == "writer") {
                    cloud.save("movie_7", mapOf("type" to "movie", "id" to 7, "title" to "Test", "savedAt" to 100L))
                    until("peer ready") { cloud.name.value == "Peer" }
                    signal("ready")
                    until("disconnect") { File(directory, "offline").exists() }
                    cloud.save("movie_7", mapOf("reaction" to "LIKE", "reactedAt" to 101L))
                    cloud.append(MatchRecord("test", 102L, 2, false, emptyList()))
                    until("queued") { cloud.status.value == LibraryStatus.PENDING && film()?.decision != null }
                    cloud.listen()
                    until("retry") { cloud.status.value == LibraryStatus.PENDING && cloud.records.value.size == 1 }
                    signal("pending")
                    until("airplane mode") { File(directory, "disconnected").exists() }
                    cloud.save("movie_7", mapOf("reaction" to "SUPER_LIKE", "reactedAt" to 104L))
                    until("offline write") {
                        cloud.status.value == LibraryStatus.PENDING && film()?.decision?.matchType == "SUPER_LIKE"
                    }
                    signal("queued")
                    until("merged on writer") { film()?.watched != null && film()?.decision != null && film()?.saved == null }
                    synced()
                    cloud.preference(mapOf("name" to "Done"))
                    db.waitForPendingWrites().await()
                } else {
                    until("saved") { film()?.saved != null }
                    cloud.preference(mapOf("name" to "Peer"))
                    until("peer write") { File(directory, "concurrent").exists() }
                    // A request sent before the disconnect can reach the server before its acknowledgement.
                    if (!File(directory, "interrupt").exists()) {
                        check(film()?.decision == null && cloud.records.value.isEmpty())
                    }
                    check(film()?.decision?.matchType != "SUPER_LIKE")
                    cloud.save("movie_7", mapOf("watchedAt" to 103L, "rating" to 8, "savedAt" to null))
                    db.waitForPendingWrites().await()
                    check(film()?.decision?.matchType != "SUPER_LIKE")
                    signal("updated")
                    until("back online") { cloud.name.value == "Done" && cloud.records.value.size == 1 }
                }
                until("consistent") {
                    film()?.data?.get("reaction") == "SUPER_LIKE" && film()?.watched?.userRating == 8f &&
                        film()?.saved == null && cloud.records.value.singleOrNull()?.key == "test"
                }
                synced()
                if (role == "writer") {
                    cloud.save("movie_9", mapOf("type" to "movie", "id" to 9, "title" to "Undo", "watchedAt" to 110L))
                    db.waitForPendingWrites().await()
                    check(!cloud.undoWatched("movie_9", 109L, 100L))
                    check(cloud.undoWatched("movie_9", 110L, 100L))
                    until("restored bookmark") {
                        cloud.items.value.any { it.key == "movie_9" && it.saved?.addedAt == 100L && it.watched == null }
                    }
                    check(!cloud.undoWatched("movie_7", 103L, null))
                }
                signal("verified")
            } finally { cloud.close() }
        } finally {
            auth.signOut()
            db.terminate().await()
            db.clearPersistence().await()
            app.delete()
        }
    }
}
