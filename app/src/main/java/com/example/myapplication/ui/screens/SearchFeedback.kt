package com.example.myapplication.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
internal fun SearchFeedback(
    error: String?, hasMore: Boolean, busy: Boolean,
    hasFilters: Boolean, hasQuery: Boolean, hasPlatforms: Boolean,
    retry: () -> Unit, loadMore: () -> Unit, reset: () -> Unit,
    clearQuery: () -> Unit, selectPlatforms: () -> Unit, refresh: () -> Unit
) {
    val (label, action) = when {
        error != null -> "Spróbuj ponownie" to retry
        hasMore -> "Sprawdź kolejne wyniki" to loadMore
        hasFilters -> "Wyczyść filtry" to reset
        hasPlatforms -> "Zmień platformy VOD" to selectPlatforms
        hasQuery -> "Wyczyść wyszukiwanie" to clearQuery
        else -> "Odśwież katalog" to refresh
    }
    val message = error ?: when {
        hasMore -> "Na tej stronie nie ma pasujących tytułów. Możesz sprawdzić kolejne strony katalogu."
        hasFilters -> "Rozszerz zakres lat lub ocen albo usuń wybrane gatunki."
        hasPlatforms -> "Sprawdź dostępność na innych platformach w Polsce."
        hasQuery -> "Sprawdź pisownię lub wpisz krótszy fragment tytułu."
        else -> "Nie znaleźliśmy teraz tytułów dostępnych w Polsce."
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        Icon(Icons.Default.Search, null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
        Text(
            when {
                error != null -> "Nie udało się pobrać wyników"
                hasMore -> "Brak wyników na tej stronie"
                else -> "Brak pasujących tytułów"
            },
            style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center
        )
        Text(message, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = action, enabled = !busy) {
            Text(if (busy) "Ładowanie…" else label)
        }
        if (hasFilters && hasMore && error == null) {
            TextButton(onClick = reset, enabled = !busy) { Text("Wyczyść filtry") }
        }
    }
}
