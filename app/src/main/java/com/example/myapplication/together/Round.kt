package com.example.myapplication.together

import com.example.myapplication.data.model.MediaType
import com.example.myapplication.data.model.Movie
import java.security.SecureRandom

private val random = SecureRandom()

fun roomCode(): String = (100000 + random.nextInt(900000)).toString()

data class Pick(
    val id: Int,
    val type: MediaType,
    val title: String,
    val poster: String? = null,
    val rating: Double = 0.0
) {
    companion object {
        fun from(movie: Movie) = Pick(movie.id, movie.type, movie.title, movie.posterPath, movie.voteAverage)
    }
}

enum class Choice(val label: String, val type: MediaType?) {
    BOTH("Wszystko", null), FILMS("Filmy", MediaType.MOVIE), SERIES("Seriale", MediaType.TV)
}

data class Round(
    val code: String,
    val host: String,
    val guest: String,
    val deck: List<Pick>,
    val first: String = "",
    val second: String = ""
) {
    init {
        require(code.matches(Regex("[0-9]{6}")))
        require(host.isNotBlank() && (guest.isEmpty() || guest.isNotBlank()))
        require(deck.size in 1..10 && deck.distinctBy { it.type to it.id }.size == deck.size)
        require(deck.all { it.id > 0 && it.title.isNotBlank() })
        require(listOf(first, second).all { it.length <= deck.size && it.all { c -> c == '0' || c == '1' } })
    }

    val finished get() = first.length == deck.size && second.length == deck.size
    val matches get() = if (!finished) emptyList() else deck.filterIndexed { i, _ ->
        first[i] == '1' && second[i] == '1'
    }

    fun join(pin: String, name: String): Round {
        require(pin == code && guest.isEmpty() && name.isNotBlank() && !host.equals(name, true))
        return copy(guest = name)
    }

    fun vote(asHost: Boolean, index: Int, like: Boolean): Round {
        val votes = if (asHost) first else second
        require(guest.isNotEmpty() && index == votes.length && index in deck.indices)
        val next = votes + if (like) "1" else "0"
        return if (asHost) copy(first = next) else copy(second = next)
    }
}

fun demoPicks(choice: Choice, previous: List<Pick> = emptyList()) = listOf(
    Pick(157336, MediaType.MOVIE, "Interstellar"),
    Pick(66732, MediaType.TV, "Stranger Things"),
    Pick(129, MediaType.MOVIE, "Spirited Away"),
    Pick(1396, MediaType.TV, "Breaking Bad"),
    Pick(27205, MediaType.MOVIE, "Incepcja"),
    Pick(42009, MediaType.TV, "Czarne lustro"),
    Pick(550, MediaType.MOVIE, "Podziemny krąg"),
    Pick(87108, MediaType.TV, "Czarnobyl"),
    Pick(496243, MediaType.MOVIE, "Parasite"),
    Pick(2316, MediaType.TV, "Biuro"),
    Pick(603, MediaType.MOVIE, "Matrix"),
    Pick(680, MediaType.MOVIE, "Pulp Fiction"),
    Pick(13, MediaType.MOVIE, "Forrest Gump"),
    Pick(155, MediaType.MOVIE, "Mroczny Rycerz"),
    Pick(862, MediaType.MOVIE, "Toy Story"),
    Pick(456, MediaType.TV, "Simpsonowie"),
    Pick(1668, MediaType.TV, "Przyjaciele"),
    Pick(1399, MediaType.TV, "Gra o tron"),
    Pick(1408, MediaType.TV, "Dr House"),
    Pick(60625, MediaType.TV, "Rick i Morty")
).filter { choice.type == null || choice.type == it.type }.filterNot { it in previous }.take(5)
