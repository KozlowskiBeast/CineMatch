package com.example.myapplication.together

data class GroupRound(
    val code: String,
    val owner: String,
    val names: Map<String, String>,
    val votes: Map<String, String>,
    val deck: List<Pick>,
    val started: Boolean = false,
    val number: Long = 1,
    val majority: Boolean = false
) {
    init {
        require(owner in names && names.size in 1..10 && names.keys == votes.keys)
        require(names.values.all { it.isNotBlank() && it.length <= 24 })
        require(deck.size in 1..30 && deck.distinctBy { it.type to it.id }.size == deck.size)
        require(deck.all { it.id > 0 && it.title.isNotBlank() })
        require(votes.values.all { it.length <= deck.size && it.all { c -> c == '1' || c == '0' } })
        require(started || votes.values.all { it.isEmpty() })
    }

    val completed get() = votes.values.count { it.length == deck.size }
    val finished get() = started && names.size >= 2 && completed == names.size
    val matches get() = if (!finished) emptyList() else deck.filterIndexed { i, _ ->
        votes.values.count { it[i] == '1' } >= threshold(names.size, majority)
    }
}


fun threshold(players: Int, majority: Boolean) = if (majority) (players * 7 + 9) / 10 else players
