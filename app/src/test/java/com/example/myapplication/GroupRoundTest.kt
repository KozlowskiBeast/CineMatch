package com.example.myapplication

import com.example.myapplication.together.*
import org.junit.Assert.*
import org.junit.Test

class GroupRoundTest {
    private val deck = demoPicks(Choice.BOTH)
    private fun group(n: Int): GroupRound {
        val names = (1..n).associate { "uid$it" to "Gracz $it" }
        return GroupRound("123456", "uid1", names, names.mapValues { deck.size }, deck, true)
    }

    @Test fun contactsAndPendingInvites() {
        val links = listOf(Link("1","me","zoe",true), Link("2","me","adam",false),
            Link("3","ola","me",false), Link("4","me","ala",true))
        assertEquals(listOf("3","4","1","2"), orderedContacts(links,"me","") { it }.map { it.id })
        assertEquals(listOf("3","4"), orderedContacts(links,"me"," LA ") { it }.map { it.id })
    }

    @Test fun progressAloneDoesNotRevealMatches() {
        for (n in 2..10) {
            val game = group(n)
            val waiting = game.copy(progress = game.progress + ("uid$n" to 4))
            assertEquals(listOf("Gracz $n"), waiting.waitingFor)
            assertFalse(waiting.finished)
            assertTrue(waiting.matches.isEmpty())
            assertEquals(n - 1, waiting.completed)
            assertFalse(game.finished)
            assertTrue(game.copy(resultIndices = emptyList()).finished)
            assertEquals(deck.take(1), game.copy(resultIndices = listOf(0)).matches)
        }
    }
    @Test(expected = IllegalArgumentException::class)
    fun refuseEarlyResults() { group(2).copy(progress = mapOf("uid1" to 4,"uid2" to 5),resultIndices = listOf(0)) }
    @Test(expected = IllegalArgumentException::class)
    fun refuseInvalidCard() { group(2).copy(resultIndices = listOf(5)) }
    @Test(expected = IllegalArgumentException::class)
    fun refuseEleventhPlayer() { group(11) }
}
