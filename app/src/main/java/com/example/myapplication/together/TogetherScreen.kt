package com.example.myapplication.together

import androidx.compose.runtime.collectAsState
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.myapplication.data.model.MediaType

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
            Page.HISTORY -> vm.go(if (vm.historyFriend != null) Page.ACCOUNT else Page.HOME)
            Page.JOIN, Page.SETUP -> vm.go(if (vm.online) Page.ACCOUNT else Page.HOME)
            else -> vm.go(Page.HOME)
        }
    }
    BackHandler(enabled = page != Page.HOME) { back() }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Zakończyć rundę?") },
            text = { Text(when {
                !vm.online -> "Wszyscy gracze zakończą grę."
                vm.round?.finished == true && !vm.host -> "Opuścisz pokój i nie zagrasz w kolejnej rundzie."
                vm.host -> "Pokój zostanie zamknięty dla wszystkich."
                else -> "Opuścisz pokój. Twoje głosy nie będą liczone."
            }) },
            confirmButton = {
                TextButton(onClick = { confirm = false; vm.finish() }) { Text("Zakończ") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Wróć") } }
        )
    }
    if (page == Page.SOLO) {
        Solo(vm, { back() }, onMovieClick)
        return
    }
    key(page, vm.local?.finished, vm.round?.number, vm.round?.finished) {
        Column(
            Modifier.fillMaxSize().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 640.dp).fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (page != Page.HOME) {
                TextButton(onClick = { back() }, enabled = !vm.busy) {
                    Text(if (page == Page.PLAY || page == Page.PASS) (if (vm.online && !vm.host) "Opuść pokój" else "Zamknij pokój") else "‹  Wstecz")
                }
            }
            if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            vm.feedback?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            when (page) {
                Page.HOME -> {
                    com.example.myapplication.ui.components.CineHeading("Match")
                    Text("Co dziś oglądacie?", style = MaterialTheme.typography.titleLarge)
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.Favorite, null, Modifier.size(36.dp))
                            Text("Razem na jednym telefonie", style = MaterialTheme.typography.titleLarge)
                            Text("Przekazujcie sobie telefon i oceniajcie te same tytuły. Wybierzcie głosowanie jednomyślne lub próg 70%.")
                            Button({ vm.go(Page.SETUP) }, Modifier.fillMaxWidth()) { Text("Utwórz pokój lokalny") }
                        }
                    }
                    OutlinedButton({ vm.go(Page.SOLO) }, Modifier.fillMaxWidth()) { Text("Odkrywaj solo") }
                    OutlinedButton({ vm.history() }, Modifier.fillMaxWidth()) { Text("Historia dopasowań") }
                    HorizontalDivider()
                    val incoming = vm.social.notices.count { it.sender in vm.friends } +
                        vm.links.count { !it.accepted && it.to == vm.uid }
                    if (incoming > 0) Text("Zaproszenia i polecenia: $incoming")
                    Text("Online · 2–10 urządzeń", style = MaterialTheme.typography.titleMedium)
                    if (vm.enabled) {
                        Button(vm::account, Modifier.fillMaxWidth()) {
                            Text(if (vm.uid == null) "Zaloguj się lub graj jako gość" else "Pokoje i znajomi")
                        }
                    } else {
                        Text("Tryb online i znajomi będą dostępni po podłączeniu Firebase.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Page.HISTORY -> MatchHistory(vm, onMovieClick)
                Page.SETUP -> Setup(vm)
                Page.LOGIN -> Login(vm)
                Page.ACCOUNT -> Account(vm, onMovieClick)
                Page.JOIN -> Join(vm)
                Page.PASS -> vm.local?.let { game ->
                    Heading("Przekaż telefon")
                    Text("Teraz ocenia ${game.settings.players[game.player]} · osoba ${game.player + 1} z ${game.settings.players.size}")
                    Text("Wybory pozostałych osób są ukryte do końca rundy.")
                    Button({ vm.go(Page.PLAY) }, Modifier.fillMaxWidth()) { Text("Zaczynam turę") }
                }
                Page.PLAY -> if (!vm.online) {
                    vm.local?.let { game ->
                        if (game.finished) {
                            Heading("Wyniki rundy")
                            Button({ vm.startLocal(game.settings) }, Modifier.fillMaxWidth(), enabled = !vm.busy) {
                                Text("Kolejna runda")
                            }
                            OutlinedButton({ vm.go(Page.SETUP) }, enabled = !vm.busy) { Text("Zmień ustawienia") }
                            Results(game.matches, game.settings.players.joinToString(), onMovieClick, vm)
                        } else {
                            Voting(game.deck, game.settings.players[game.player], game.votes[game.player].length, vm, onMovieClick)
                        }
                    }
                } else (vm.result ?: vm.round)?.let { round ->
                    Text("Runda ${round.number} · ${round.deck.size} tytułów · " +
                        if (round.majority) "próg 70%" else "jednomyślnie")
                    when {
                        !round.started -> {
                            Heading("Pokój ${round.code}")
                            Text("Gracze widzą postęp i wspólny wynik. Przy dwóch osobach wynik może ujawnić decyzję drugiej osoby.")
                            CopyValue("Kopiuj kod", round.code)
                            if (vm.host && round.names.size < 10) FriendPicker(vm)
                            if (round.names.size >= 2) {
                                Text("Do dopasowania potrzeba ${threshold(round.names.size, round.majority)} z ${round.names.size} głosów na tak.")
                            }
                            Text("Gracze: ${round.names.size}/10", style = MaterialTheme.typography.titleLarge)
                            round.names.forEach { (id, name) ->
                                Text(name + (if (id == round.owner) " · gospodarz" else "") +
                                    (if (id == vm.uid) " · Ty" else ""))
                            }
                            if (vm.host) {
                                Text("Kod umożliwia wejście do pokoju. Udostępnij go tylko uczestnikom.")
                                Button(vm::startGroup, Modifier.fillMaxWidth(),
                                    enabled = round.names.size >= 2 && !vm.busy) { Text("Rozpocznij głosowanie") }
                            } else Text("Czekamy, aż gospodarz rozpocznie głosowanie.")
                        }
                        round.finished -> {
                            if (vm.round == null) {
                                Text("Pokój zamknięty. Dopasowania znajdziesz w historii.")
                            } else if (vm.host && vm.round!!.names.size < 2) {
                                Text("Pozostali gracze wyszli. Do kolejnej gry utwórz nowy pokój.")
                            } else if (vm.host) {
                                Button(vm::replay, Modifier.fillMaxWidth(), enabled = !vm.busy) { Text("Kolejna runda") }
                            } else Text("Gospodarz może rozpocząć kolejną rundę. Zostań w pokoju, żeby zagrać.")
                            AddPlayers(vm, round)
                            Results(round.matches, round.names.values.joinToString(), onMovieClick, vm)
                        }
                        round.names.size < 2 -> Text("Wszyscy pozostali gracze wyszli. Zamknij pokój i utwórz nowy.")
                        else -> {
                            Text("Pokój ${round.code} · Ukończyło ${round.completed} z ${round.names.size}")
                            val me = vm.uid.orEmpty()
                            if (round.progress[me] == round.deck.size && round.waitingFor.isNotEmpty()) {
                                Text("Jeszcze głosują: ${round.waitingFor.joinToString()}")
                            }
                            Voting(round.deck, round.names.getValue(me), round.progress.getValue(me), vm, onMovieClick)
                        }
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
    val last = vm.local?.settings
    var choice by rememberSaveable { mutableStateOf(last?.choice ?: Choice.BOTH) }
    var score by rememberSaveable { mutableIntStateOf(last?.score ?: 0) }
    var demo by rememberSaveable { mutableStateOf(last?.demo ?: false) }
    var majority by rememberSaveable { mutableStateOf(last?.majority ?: false) }
    var count by rememberSaveable { mutableIntStateOf(last?.players?.size ?: 2) }
    var size by rememberSaveable { mutableIntStateOf(last?.size?.takeIf { it in roundSizes } ?: 10) }
    var names by rememberSaveable {
        mutableStateOf(Array(MAX_PLAYERS) { last?.players?.getOrNull(it) ?: if (it == 0) name else "" })
    }
    val players = names.take(count).mapIndexed { i, value -> value.trim().ifBlank { "Gracz ${i + 1}" } }
    val unique = players.distinctBy { it.lowercase() }.size == count
    Heading("Wspólny seans")
    if (vm.online) Alias(name) { name = it } else {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Gracze ($count)", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            OutlinedButton({ count-- }, enabled = count > 2) { Text("−") }
            Spacer(Modifier.width(8.dp))
            OutlinedButton({ count++ }, enabled = count < MAX_PLAYERS) { Text("+") }
        }
        repeat(count) { i ->
            OutlinedTextField(names[i], { value -> names = names.copyOf().also { it[i] = value.take(24) } },
                Modifier.fillMaxWidth(), singleLine = true, label = { Text("Gracz ${i + 1}") })
        }
        if (!unique) Text("Wybierzcie różne imiona.", color = MaterialTheme.colorScheme.error)
        Text("Puste pola zachowają domyślne nazwy graczy.")
    }
    if (!demo) {
            Text("Tytuły na osobę", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                roundSizes.forEach { n -> FilterChip(size == n, { size = n }, { Text(n.toString()) }) }
            }
    }
    ChoiceRow(choice) { choice = it }
    Text("Wymagane głosy", style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(!majority, { majority = false }, { Text("Wszyscy") })
        FilterChip(majority, { majority = true }, { Text("Min. 70%") })
    }
    if (majority) Text(if (vm.online) "Próg zaokrąglamy w górę, np. 7 z 10 osób."
        else "Potrzebne głosy: ${threshold(count, true)} z $count")
    if (!vm.online) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Zestaw demonstracyjny offline", Modifier.weight(1f))
            Switch(demo, { demo = it })
        }
    }
    val filters = if (demo) MatchFilters() else matchOptions(vm, choice, MatchFilters(
        if (last?.choice == choice) last.filters.genres else emptySet(),
        last?.filters?.platforms.orEmpty(), last?.filters?.anyGenre == true
    ), group = true)
    if (!demo) {
        Text(if (score == 0) "Dowolna ocena TMDB" else "Ocena TMDB od $score/10")
        Slider(score.toFloat(), { score = it.toInt() }, valueRange = 0f..9f, steps = 8)
    } else Text("Krótka runda z pięcioma tytułami. Działa bez połączenia z internetem.")
    Button({
        if (vm.online) vm.create(name, RoundOptions(choice, score, filters), size, majority)
        else vm.startLocal(LocalSettings(players, choice, score, if (demo) 5 else size, demo, filters, majority))
    }, Modifier.fillMaxWidth(), enabled = !vm.busy && (if (vm.online) name.isNotBlank() else unique)) {
        Text(if (vm.online) "Utwórz pokój" else "Rozpocznij rundę")
    }
}

@Composable
private fun Alias(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(value, { onChange(it.take(24)) }, Modifier.fillMaxWidth(),
        singleLine = true, label = { Text("Pseudonim w pokoju") })
}

@Composable
private fun Join(vm: TogetherViewModel) {
    var name by rememberSaveable { mutableStateOf(vm.nickname.take(24)) }
    var code by rememberSaveable { mutableStateOf("") }
    Heading("Dołącz do pokoju")
    Alias(name) { name = it }
    OutlinedTextField(code, { code = it.filter { c -> c in '0'..'9' }.take(6) }, Modifier.fillMaxWidth(),
        label = { Text("Kod pokoju") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
    Button({ vm.join(code, name) }, Modifier.fillMaxWidth(),
        enabled = !vm.busy && name.isNotBlank() && code.length == 6) { Text("Dołącz") }
}

@Composable
private fun Voting(deck: List<Pick>, player: String, index: Int, vm: TogetherViewModel, open: (Int, MediaType) -> Unit) {
    val title = deck.getOrNull(index)
    if (title == null) {
        Heading("Twoje głosy są zapisane")
        Text("Czekamy na pozostałych graczy. Wynik pojawi się automatycznie.")
        return
    }
    Text("Głosuje $player  ·  ${index + 1} z ${deck.size}",
        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    LinearProgressIndicator(progress = { index.toFloat() / deck.size }, modifier = Modifier.fillMaxWidth())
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
private fun Results(matches: List<Pick>, players: String, open: (Int, MediaType) -> Unit, vm: TogetherViewModel) {
    if (matches.isNotEmpty()) {
        com.example.myapplication.ui.components.MatchCelebration()
        Heading("Mamy dopasowanie!")
        Text("$players · wspólne wybory: ${matches.size}")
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
    Button(vm::finish, Modifier.fillMaxWidth(), enabled = !vm.busy) { Text(if (!vm.online) "Zakończ rundę" else if (vm.host) "Zamknij pokój" else "Opuść pokój") }
}


@Composable
private fun MatchHistory(vm: TogetherViewModel, open: (Int, MediaType) -> Unit) {
    Heading("Historia dopasowań")
    val friend = vm.historyFriend
    val records = vm.records.filter { record ->
        (record.participants == null || vm.uid in record.participants) &&
            (friend == null || friend in record.participants.orEmpty())
    }
    if (friend != null) Text("Z osobą: ${vm.social.label(friend)}")
    val clearing = vm.clearing.collectAsState().value
    if (friend == null) {
        if (clearing) Text("Usuwanie historii…")
        vm.clearResult.collectAsState().value?.let { Text(it) }
    }
    if (records.isEmpty()) {
        Text("Tutaj znajdziesz wspólne wybory z rund lokalnych i online.")
        return
    }
    var clear by remember { mutableStateOf(false) }
    Text("Widzisz do 30 ostatnich rund z dopasowaniem.")
    if (friend == null) TextButton({ clear = true }, enabled = !clearing) { Text("Wyczyść historię") }
    if (clear) AlertDialog(
        onDismissRequest = { clear = false },
        title = { Text("Usunąć całą historię dopasowań?") },
        text = { Text(if (vm.cloudHistory) "Usuniesz z konta wszystkie rundy, także starsze niż 30 widocznych. Zmiana obejmie wszystkie urządzenia." else "Usuniesz wszystkie rundy gościa na tym urządzeniu.") },
        confirmButton = { TextButton({ vm.clearHistory(); clear = false }) { Text("Usuń") } },
        dismissButton = { TextButton({ clear = false }) { Text("Anuluj") } }
    )
    val date = remember { java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT) }
    records.forEach { record ->
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text(date.format(java.util.Date(record.time)), style = MaterialTheme.typography.titleMedium)
                Text("Gracze: ${record.players} · " + if (record.majority) "min. 70%" else "jednomyślnie")
                record.matches.forEach { pick ->
                    TextButton({ open(pick.id, pick.type) }) { Text("${pick.title} · ${pick.type.label}") }
                }
            }
        }
    }
}
