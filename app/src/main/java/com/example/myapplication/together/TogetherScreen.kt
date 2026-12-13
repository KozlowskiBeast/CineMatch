package com.example.myapplication.together

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.myapplication.data.model.MediaType
import com.example.myapplication.ui.screens.MatchScreen

@Composable
fun TogetherScreen(
    onMovieClick: (Int, MediaType) -> Unit,
    vm: TogetherViewModel = hiltViewModel()
) {
    var confirm by remember { mutableStateOf(false) }
    val page = vm.page
    fun back() {
        if (vm.busy) return
        when (page) {
            Page.PLAY, Page.PASS -> confirm = true
            Page.JOIN, Page.SETUP -> vm.go(if (vm.online) Page.ACCOUNT else Page.HOME)
            else -> vm.go(Page.HOME)
        }
    }
    BackHandler(enabled = page != Page.HOME) { back() }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Zakończyć rundę?") },
            text = { Text("Pokój zostanie zamknięty dla obu osób.") },
            confirmButton = {
                TextButton(onClick = { confirm = false; vm.finish() }) { Text("Zakończ") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Wróć") } }
        )
    }
    if (page == Page.SOLO) {
        Column {
            TextButton(onClick = { back() }) { Text("‹  Tryby Match") }
            MatchScreen(onMovieClick)
        }
        return
    }
    key(page) {
        Column(
            Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (page != Page.HOME) {
                TextButton(onClick = { back() }, enabled = !vm.busy) {
                    Text(if (page == Page.PLAY || page == Page.PASS) "Zamknij pokój" else "‹  Wstecz")
                }
            }
            if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            when (page) {
                Page.HOME -> {
                    Heading("Match")
                    Text("Co dziś oglądacie?", style = MaterialTheme.typography.titleLarge)
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.Favorite, null, Modifier.size(36.dp))
                            Text("Razem na jednym telefonie", style = MaterialTheme.typography.titleLarge)
                            Text("Każde z Was ocenia te same tytuły. Na końcu zobaczycie, co podoba się Wam obojgu.")
                            Button({ vm.go(Page.SETUP) }, Modifier.fillMaxWidth()) { Text("Utwórz pokój lokalny") }
                        }
                    }
                    OutlinedButton({ vm.go(Page.SOLO) }, Modifier.fillMaxWidth()) { Text("Odkrywaj solo") }
                    HorizontalDivider()
                    Text("Na dwóch urządzeniach", style = MaterialTheme.typography.titleMedium)
                    if (vm.enabled) {
                        Button(vm::account, Modifier.fillMaxWidth()) {
                            Text(if (vm.uid == null) "Zaloguj się lub graj jako gość" else "Pokoje i znajomi")
                        }
                    } else {
                        Text("Tryb online i znajomi będą dostępni po podłączeniu Firebase.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Page.SETUP -> Setup(vm)
                Page.LOGIN -> Login(vm)
                Page.ACCOUNT -> Account(vm)
                Page.JOIN -> Join(vm, null)
                Page.PASS -> {
                    Heading("Przekaż telefon")
                    Text("Teraz ocenia ${vm.round?.guest}. Wybory pierwszej osoby pozostaną ukryte do końca rundy.")
                    Button(vm::handOver, Modifier.fillMaxWidth()) { Text("Zaczynam drugą turę") }
                }
                Page.PLAY -> vm.round?.let { round ->
                    when {
                        round.guest.isBlank() -> {
                            Heading("Pokój ${round.code}")
                            if (vm.online) {
                                Text("Przekaż kod drugiej osobie. Pierwsza osoba z kodem może dołączyć.")
                                CopyValue("Kopiuj kod", round.code)
                            } else {
                                Text("Zapamiętajcie kod. Druga osoba dołącza tutaj, na tym telefonie.")
                                Join(vm, round)
                            }
                        }
                        round.finished -> Results(round, onMovieClick, vm::finish)
                        else -> Voting(round, vm, onMovieClick)
                    }
                } ?: Text("Łączę z pokojem…")
                Page.SOLO -> Unit
            }
        }
    }
}

@Composable
internal fun Heading(text: String) {
    Text(text, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
}

@Composable
internal fun CopyValue(label: String, value: String) {
    val clipboard = LocalClipboardManager.current
    OutlinedButton({ clipboard.setText(AnnotatedString(value)) }) { Text(label) }
}

@Composable
private fun Setup(vm: TogetherViewModel) {
    var name by rememberSaveable { mutableStateOf(vm.nickname.take(24)) }
    var choice by rememberSaveable { mutableStateOf(Choice.BOTH) }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var demo by rememberSaveable { mutableStateOf(false) }
    Heading("Wspólny seans")
    Text("Ustalcie razem, na co macie ochotę.")
    Alias(name) { name = it }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Choice.entries.forEach {
            FilterChip(choice == it, { choice = it }, { Text(it.label) })
        }
    }
    if (!vm.online) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Zestaw demonstracyjny offline", Modifier.weight(1f))
            Switch(demo, { demo = it })
        }
    }
    if (!demo) {
        Text(if (score == 0) "Dowolna ocena TMDB" else "Ocena TMDB od $score/10")
        Slider(score.toFloat(), { score = it.toInt() }, valueRange = 0f..9f, steps = 8)
    } else Text("Krótka runda z pięcioma tytułami. Działa bez połączenia z internetem.")
    Button({ vm.create(name, choice, score, demo) }, Modifier.fillMaxWidth(), enabled = name.isNotBlank() && !vm.busy) {
        Text("Utwórz pokój")
    }
}

@Composable
private fun Alias(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(value, { onChange(it.take(24)) }, Modifier.fillMaxWidth(),
        singleLine = true, label = { Text("Pseudonim w pokoju") })
}

@Composable
private fun Join(vm: TogetherViewModel, local: Round?) {
    var name by rememberSaveable { mutableStateOf(if (local == null) vm.nickname.take(24) else "") }
    var code by rememberSaveable { mutableStateOf("") }
    if (local == null) Heading("Dołącz do pokoju")
    Alias(name) { name = it }
    OutlinedTextField(code, { code = it.filter { c -> c in '0'..'9' }.take(6) }, Modifier.fillMaxWidth(),
        label = { Text("Kod pokoju") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
    val same = local != null && local.host.equals(name.trim(), true)
    if (same) Text("Wybierz inny pseudonim niż pierwsza osoba.")
    Button({ vm.join(code, name) }, Modifier.fillMaxWidth(),
        enabled = !vm.busy && !same && name.isNotBlank() && code.length == 6) { Text("Dołącz") }
}

@Composable
private fun Voting(round: Round, vm: TogetherViewModel, open: (Int, MediaType) -> Unit) {
    val host = vm.host
    val index = if (host) round.first.length else round.second.length
    val title = round.deck.getOrNull(index)
    if (title == null) {
        Heading("Twoje głosy są zapisane")
        Text("Czekamy na drugą osobę. Wynik pojawi się automatycznie.")
        return
    }
    Text("Głosuje ${if (host) round.host else round.guest}  ·  ${index + 1} z ${round.deck.size}",
        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    LinearProgressIndicator(progress = { index.toFloat() / round.deck.size }, modifier = Modifier.fillMaxWidth())
    Card(onClick = { open(title.id, title.type) }, modifier = Modifier.fillMaxWidth()) {
        if (title.poster != null) {
            AsyncImage("https://image.tmdb.org/t/p/w500${title.poster}", null,
                modifier = Modifier.fillMaxWidth().height(220.dp), contentScale = ContentScale.Fit)
        }
        Column(Modifier.padding(16.dp)) {
            Text(title.type.label + if (title.rating > 0) "  ·  ★ %.1f".format(title.rating) else "")
            Text(title.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Zobacz szczegóły", color = MaterialTheme.colorScheme.primary)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton({ vm.vote(index, false) }, Modifier.weight(1f), enabled = !vm.busy) { Text("Pomijam") }
        Button({ vm.vote(index, true) }, Modifier.weight(1f), enabled = !vm.busy) { Text("Chcę obejrzeć") }
    }
}

@Composable
private fun Results(round: Round, open: (Int, MediaType) -> Unit, finish: () -> Unit) {
    val matches = round.matches
    if (matches.isNotEmpty()) {
        val scale = remember { Animatable(0.2f) }
        LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = 0.45f)) }
        Icon(Icons.Default.Favorite, null, Modifier.size(72.dp).scale(scale.value), tint = MaterialTheme.colorScheme.primary)
        Heading("Mamy dopasowanie!")
        Text("${round.host} i ${round.guest} · wspólne wybory: ${matches.size}")
        matches.forEach { pick ->
            Card(onClick = { open(pick.id, pick.type) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text(pick.type.label, color = MaterialTheme.colorScheme.primary)
                    Text(pick.title, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    } else {
        Heading("Brak wspólnych wyborów")
        Text("Spróbujcie ponownie z innymi preferencjami.")
    }
    Button(finish, Modifier.fillMaxWidth()) { Text("Zakończ rundę") }
}
