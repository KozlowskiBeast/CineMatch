package com.example.myapplication.together

val roundSizes = listOf(10, 15, 20, 25, 30)
const val MAX_PLAYERS = 8

data class LocalSettings(
    val players: List<String>,
    val choice: Choice,
    val score: Int,
    val size: Int,
    val demo: Boolean,
    val filters: MatchFilters = MatchFilters(),
    val majority: Boolean = false
) {
    init {
        require(players.size in 2..MAX_PLAYERS && players.none { it.isBlank() })
        require(players.distinctBy { it.lowercase() }.size == players.size)
        require(if (demo) size == 5 else size in roundSizes)
    }
}

data class LocalRound(
    val settings: LocalSettings,
    val deck: List<Pick>,
    val votes: List<String> = List(settings.players.size) { "" }
) {
    init {
        require(deck.size == settings.size && deck.distinctBy { it.type to it.id }.size == deck.size)
    }

    val player = votes.indexOfFirst { it.length < deck.size }
    val finished get() = player == -1
    val matches get() = if (!finished) emptyList() else deck.filterIndexed { index, _ ->
        votes.count { it[index] == '1' } >= threshold(votes.size, settings.majority)
    }

    fun vote(index: Int, yes: Boolean): LocalRound {
        require(!finished && votes[player].length == index)
        val updated = votes.toMutableList()
        updated[player] += if (yes) "1" else "0"
        return copy(votes = updated)
    }
}
