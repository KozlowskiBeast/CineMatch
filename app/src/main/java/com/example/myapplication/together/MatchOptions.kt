package com.example.myapplication.together

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.model.Genre
import com.example.myapplication.ui.viewmodel.MatchViewModel
import kotlinx.coroutines.CancellationException

@Composable
internal fun ChoiceRow(choice: Choice, change: (Choice) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Choice.entries.forEach { item ->
            FilterChip(choice == item, { change(item) }, { Text(item.label) })
        }
    }
}

@Composable
internal fun matchOptions(vm: TogetherViewModel, choice: Choice, initial: MatchFilters, group: Boolean = false): MatchFilters {
    val saved = vm.savedPlatforms()
    var useSaved by rememberSaveable { mutableStateOf(initial.platforms.isNotEmpty()) }
    var selected by rememberSaveable(choice) { mutableStateOf(initial.genres.toList()) }
    var anyGenre by rememberSaveable(choice) { mutableStateOf(group && initial.anyGenre) }
    var genres by remember(choice) { mutableStateOf(emptyList<Genre>()) }
    var failed by remember(choice) { mutableStateOf(false) }
    val type = choice.type
    LaunchedEffect(type) {
        if (type != null) {
            try {
                genres = vm.genres(type)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failed = true
            }
        }
    }
    if (saved.isEmpty()) {
        Text("Platformy wybierzesz w Odkrywaj → Moje VOD.", style = MaterialTheme.typography.bodySmall)
    } else {
        FilterChip(useSaved, { useSaved = !useSaved }, { Text("Tylko moje VOD (${saved.size})") })
    }
    if (type == null) {
        Text("Wybierz filmy lub seriale, aby wskazać gatunki.", style = MaterialTheme.typography.bodySmall)
    } else {
        if (group && selected.size > 1) {
            FilterChip(anyGenre, { anyGenre = !anyGenre }, { Text("Wystarczy jeden z gatunków") })
        }
        Text(when {
            failed -> "Nie udało się pobrać gatunków"
            anyGenre && selected.size > 1 -> "Każdy może wybrać swój gatunek"
            else -> "Gatunki · wymagane wszystkie wybrane"
        })
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected.isEmpty(), { selected = emptyList() }, { Text("Dowolne") })
            genres.forEach { genre ->
                val on = genre.id in selected
                FilterChip(on, {
                    selected = if (on) selected - genre.id else selected + genre.id
                }, { Text(genre.name) })
            }
        }
    }
    return MatchFilters(if (type == null) emptySet() else selected.toSet(), if (useSaved) saved else emptySet(), anyGenre && selected.size > 1)
}

@Composable
internal fun Solo(vm: TogetherViewModel, back: () -> Unit, open: (Int, com.example.myapplication.data.model.MediaType) -> Unit) {
    val solo: MatchViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    var show by rememberSaveable { mutableStateOf(false) }
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(back) { Text("‹  Tryby Match") }
            TextButton({ show = true }) { Text("Filtry") }
        }
        com.example.myapplication.ui.screens.MatchScreen(open, solo)
    }
    if (show) {
        val current = solo.request
        var choice by rememberSaveable { mutableStateOf(Choice.entries.first { it.type == current.type }) }
        androidx.compose.ui.window.Dialog({ show = false }) {
            Card {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                    Text("Filtry solo", style = MaterialTheme.typography.titleLarge)
                    ChoiceRow(choice) { choice = it }
                    val filters = matchOptions(vm, choice, MatchFilters(
                        if (choice.type == current.type) current.genres else emptySet(), current.platforms
                    ))
                    Button({
                        solo.filter(filters.request(choice, 0))
                        show = false
                    }, Modifier.fillMaxWidth()) { Text("Zastosuj") }
                }
            }
        }
    }
}
