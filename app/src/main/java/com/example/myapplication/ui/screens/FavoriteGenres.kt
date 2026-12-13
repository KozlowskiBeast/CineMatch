package com.example.myapplication.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.viewmodel.HistoryViewModel

@Composable
internal fun FavoriteGenres(vm: HistoryViewModel) {
    val favorites by vm.favorites.collectAsState()
    var show by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { show = true }) {
        Text(if (favorites.isEmpty()) "Wybierz ulubione gatunki" else "Ulubione gatunki (${favorites.size})")
    }
    if (!show) return
    val options by vm.options.collectAsState()
    val error by vm.genreError.collectAsState()
    var selected by rememberSaveable { mutableStateOf(ArrayList(favorites.map { it.id })) }
    LaunchedEffect(vm) { vm.loadGenres() }
    AlertDialog(
        onDismissRequest = { show = false },
        title = { Text("Ulubione gatunki") },
        text = {
            Column {
                Text("Wybrane gatunki częściej pojawią się w propozycjach.")
                if (error != null) {
                    TextButton(onClick = vm::loadGenres) { Text("$error Spróbuj ponownie") }
                } else if (options.isEmpty()) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                } else {
                    TextButton({ selected = arrayListOf() }) { Text("Odznacz wszystkie") }
                    LazyColumn(Modifier.heightIn(max = 350.dp)) {
                        items(options, key = { it.id }) { genre ->
                            val checked = genre.id in selected
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    .toggleable(checked, role = Role.Checkbox) {
                                        selected = ArrayList(if (it) selected + genre.id else selected - genre.id)
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked, null)
                                Spacer(Modifier.width(10.dp))
                                Text(genre.name)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton({ vm.saveGenres(selected.toSet()); show = false }, enabled = options.isNotEmpty()) {
                Text("Zapisz (${selected.size})")
            }
        },
        dismissButton = { TextButton({ show = false }) { Text("Anuluj") } }
    )
}
