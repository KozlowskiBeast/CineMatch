package com.example.myapplication

import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapplication.data.model.MediaType
import com.example.myapplication.together.*
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.tasks.await
import okhttp3.OkHttpClient
import org.junit.Test

class OnlineRoundTest {
    private suspend fun Online.snapshot(code: String): GroupRound = withTimeout(20000L) {
        val result = CompletableDeferred<GroupRound>()
        val registration = watch(code, { result.completeExceptionally(IllegalStateException("Room unavailable")) },
            { result.complete(it) })
        try { result.await() } finally { registration.remove() }
    }

    @Test fun privateRound() = runBlocking {
        org.junit.Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("liveRooms") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val apps = List(2) { FirebaseApp.initializeApp(context, FirebaseApp.getInstance().options, UUID.randomUUID().toString()) }
        val http = OkHttpClient()
        val clients = apps.map { Online(http, FirebaseAuth.getInstance(it), FirebaseFirestore.getInstance(it)) }
        val (host, guest) = clients
        val code = roomCode()
        try {
            clients.forEach { it.guest() }
            val uid = requireNotNull(host.uid)
            check(uid != guest.uid)
            val card = Pick(7, MediaType.MOVIE, "Test", rating = 7.5)
            host.create(GroupRound(code, uid, mapOf(uid to "Host"), mapOf(uid to 0), listOf(card)))
            guest.join(code, "Guest")
            host.start(host.snapshot(code))
            val round = guest.snapshot(code)
            check(round.started && round.names.size == 2)
            guest.vote(round, 0, true)
            check(!host.snapshot(code).finished)
            host.vote(round, 0, true)
            check(guest.snapshot(code).matches == listOf(card))
            host.close(round)
        } finally {
            val errors = clients.mapIndexedNotNull { i, client ->
                val user = FirebaseAuth.getInstance(apps[i]).currentUser
                val failure = runCatching {
                    if (user?.isAnonymous == true) {
                        try { client.deleteAccount() } catch (e: Exception) {
                            user.delete().await()
                            throw e
                        }
                    }
                }.exceptionOrNull()
                apps[i].delete()
                failure
            }
            errors.firstOrNull()?.let { throw it }
        }
    }
}
