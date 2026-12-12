package com.example.myapplication.ui.viewmodel

internal fun Exception.movieError(): String = when (this) {
    is kotlinx.coroutines.CancellationException -> throw this
    is java.io.IOException -> "Sprawdź połączenie z internetem."
    else -> "Nie udało się pobrać danych."
}