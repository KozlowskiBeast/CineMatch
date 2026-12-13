package com.example.myapplication

import com.example.myapplication.together.*
import com.example.myapplication.data.model.MediaType
import org.junit.Assert.*
import org.junit.Test

class LocalRoundTest {
    @Test fun onlyUnanimousPicksAfterLastPlayer() {
        for (size in listOf(10, 15, 20, 25, 30)) {
            for (count in listOf(2, 3, 8)) {
                val settings = LocalSettings(List(count) { "Gracz $it" }, Choice.BOTH, 0, size, false)
                val deck = List(size) { Pick(it + 1, MediaType.MOVIE, "Film $it") }
                var game = LocalRound(settings, deck)
                repeat(count) { player ->
                    repeat(size) { index ->
                        assertEquals(player, game.player)
                        assertTrue(game.matches.isEmpty())
                        game = game.vote(index, index == 0 || player != index % count)
                    }
                }
                assertTrue(game.finished)
                assertEquals(listOf(deck.first()), game.matches)
            }
        }
    }

    @Test fun nextDemoHasNewTitlesAndNoVotes() {
        Choice.entries.forEach { choice ->
            val previous = demoPicks(choice)
            val next = LocalRound(LocalSettings(listOf("A", "B"), choice, 0, 5, true),
                demoPicks(choice, previous))
            assertTrue(next.deck.none { it in previous })
            assertEquals(0, next.player)
            assertTrue(next.votes.all { it.isEmpty() })
        }
    }
}
