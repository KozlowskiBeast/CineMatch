package com.example.myapplication.together

// No individual choices in the Android room model.
data class GroupRound(
    val code: String,
    val owner: String,
    val names: Map<String, String>,
    val progress: Map<String, Int>,
    val deck: List<Pick>,
    val started: Boolean = false,
    val number: Long = 1,
    val majority: Boolean = false,
    val expires: Long = 0,
    val resultIndices: List<Int>? = null
) {
    init {
        require(owner in names && names.size in 1..10 && names.keys == progress.keys)
        require(names.values.all { it.isNotBlank() && it.length <= 24 })
        require(deck.size in 1..30 && deck.distinctBy { it.type to it.id }.size == deck.size)
        require(deck.all { it.id > 0 && it.title.isNotBlank() })
        require(progress.values.all { it in 0..deck.size && (started || it == 0) })
        if (resultIndices != null) {
            require(started && progress.values.all { it == deck.size })
            require(resultIndices.distinct() == resultIndices && resultIndices.all { it in deck.indices })
        }
    }
    val completed get() = progress.values.count { it == deck.size }
    val waitingFor get() = names.filterKeys { progress.getValue(it) < deck.size }.values.toList()
    val finished get() = resultIndices != null
    val matches get() = resultIndices.orEmpty().map { deck[it] }
}

fun threshold(players: Int, majority: Boolean) = if (majority) (players * 7 + 9) / 10 else players

internal fun orderedContacts(links: List<Link>, uid: String, filter: String, label: (String) -> String) =
    links.filter { label(it.other(uid)).contains(filter.trim(), ignoreCase = true) }
        .sortedWith(compareBy<Link> { if (it.accepted) 1 else if (it.to == uid) 0 else 2 }
            .thenBy { label(it.other(uid)).lowercase() })
