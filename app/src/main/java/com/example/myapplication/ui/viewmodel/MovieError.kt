package com.example.myapplication.ui.viewmodel

internal fun Exception.movieError(): String = when (this) {
    is kotlinx.coroutines.CancellationException -> throw this
    is retrofit2.HttpException -> when (code()) {
        404 -> "Tego tytułu nie ma już w katalogu."
        429 -> "Za dużo zapytań do katalogu. Poczekaj chwilę."
        else -> "Katalog jest chwilowo niedostępny."
    }
    is java.io.InterruptedIOException -> "Serwer nie odpowiedział na czas."
    is java.io.IOException -> "Brak połączenia z katalogiem. Sprawdź internet."
    else -> "Nie udało się pobrać danych."
}
