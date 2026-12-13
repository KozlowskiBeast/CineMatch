package com.example.myapplication

import com.example.myapplication.data.model.MediaType
import com.example.myapplication.together.*
import org.junit.Assert.*
import org.junit.Test

class RoundTest {
    private val movie = Pick(7, MediaType.MOVIE, "Film")
    private val series = Pick(7, MediaType.TV, "Serial")
    private val waiting = Round("123456", "Jan", "", listOf(movie, series))
    private val round = waiting.join("123456", "Ola")

    @Test fun onlyMutualLikesAreShownAfterBothFinish() {
        val early = round.vote(true, 0, true).vote(false, 0, true).vote(true, 1, true)
        assertTrue(early.matches.isEmpty())
        val done = early.vote(false, 1, false)
        assertTrue(done.finished)
        assertEquals(listOf(movie), done.matches)
    }

    @Test fun sameIdInTwoCatalogsIsNotAMatch() {
        val done = round.vote(false, 0, true).vote(false, 1, false)
            .vote(true, 0, false).vote(true, 1, true)
        assertTrue(done.finished)
        assertTrue(done.matches.isEmpty())
    }

    @Test fun invalidCodeAndThirdMemberAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { waiting.join("999999", "Ola") }
        assertThrows(IllegalArgumentException::class.java) { round.join("123456", "Adam") }
        assertThrows(IllegalArgumentException::class.java) { waiting.vote(true, 0, true) }
    }

    @Test fun staleVoteDoesNotAdvanceTheDeck() {
        val next = round.vote(true, 0, false)
        assertThrows(IllegalArgumentException::class.java) { next.vote(true, 0, true) }
        assertThrows(IllegalArgumentException::class.java) { next.vote(false, 1, false) }
    }

    @Test fun demoHonorsPreferences() {
        assertEquals(5, demoPicks(Choice.BOTH).size)
        assertTrue(demoPicks(Choice.SERIES).all { it.type == MediaType.TV })
        assertTrue(demoPicks(Choice.FILMS).all { it.type == MediaType.MOVIE })
        repeat(30) { assertTrue(roomCode().matches(Regex("[0-9]{6}"))) }
    }
}
