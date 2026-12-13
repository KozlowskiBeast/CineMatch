package com.example.myapplication

import com.example.myapplication.together.*
import org.junit.Assert.*
import org.junit.Test

class GroupRoundTest {
    private val deck = demoPicks(Choice.BOTH)
    private fun group(n: Int): GroupRound {
        val names = (1..n).associate { "uid$it" to "Gracz $it" }
        return GroupRound("123456", "uid1", names, names.mapValues { "11111" }, deck, true)
    }

    @Test fun onlyShowUnanimousMatchesWhenEveryoneFinishes() {
        for (n in 2..10) {
            val game = group(n)
            val waiting = game.copy(votes = game.votes + ("uid$n" to "1000"))
            assertFalse(waiting.finished)
            assertTrue(waiting.matches.isEmpty())
            assertEquals(n - 1, waiting.completed)
            assertEquals(deck.take(1), game.copy(votes = game.votes + ("uid$n" to "10000")).matches)
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun refuseEleventhPlayer() { group(11) }
}
