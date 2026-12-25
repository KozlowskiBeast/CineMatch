package com.example.myapplication.together

import androidx.compose.foundation.layout.*
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.model.MediaType

@Composable
internal fun FriendPicker(vm: TogetherViewModel, pick: Pick? = null) {
    val uid = vm.uid ?: return
    val candidates = vm.friends.filter { pick != null || it !in vm.round?.names.orEmpty() }
    var selecting by rememberSaveable(uid) { mutableStateOf(false) }
    var selected by rememberSaveable(uid) { mutableStateOf(arrayListOf<String>()) }
    var sending by remember { mutableStateOf(false) }
    if (candidates.isEmpty()) return
    OutlinedButton({ selecting = true }, Modifier.fillMaxWidth(), enabled = !vm.busy) {
        Text(if (pick == null) "Zaproś znajomych" else "Poleć znajomym")
    }
    if (!selecting) return
    ObservePresence(vm.social)
    val targets = selected.intersect(candidates.toSet())
    val limit = if (pick == null) 10 - vm.round?.names.orEmpty().size else 9
    AlertDialog(
        onDismissRequest = { selecting = false },
        title = { Text(if (pick == null) "Zaproś do pokoju" else "Poleć tytuł") },
        text = {
            Column {
                Text("Wybrano ${targets.size} z $limit")
                LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    items(candidates.sortedByDescending { vm.social.online(it) }, key = { it }) { id ->
                        val checked = id in selected
                        TextButton({
                            selected = ArrayList(if (checked) selected - id else selected + id)
                            sending = false
                        }, enabled = !vm.busy && (checked || targets.size < limit), modifier = Modifier.fillMaxWidth()) {
                            Checkbox(checked, null)
                            Spacer(Modifier.width(8.dp))
                            Text(vm.social.label(id) + if (vm.social.online(id)) " · online" else "",
                                Modifier.weight(1f))
                        }
                    }
                }
                if (sending) Text(if (vm.busy) "Wysyłanie…" else vm.error ?: vm.feedback.orEmpty())
            }
        },
        confirmButton = {
            TextButton({
                sending = true
                vm.send(targets, pick)
            }, enabled = !vm.busy && targets.size in 1..limit && !(sending && vm.feedback != null)) {
                Text("Wyślij")
            }
        },
        dismissButton = { TextButton({ selecting = false; sending = false; selected.clear() }) { Text("Zamknij") } }
    )
}

@Composable
internal fun Inbox(vm: TogetherViewModel, open: (Int, MediaType) -> Unit) {
    val social = vm.social
    val messages = social.notices.filter { it.sender in vm.friends }
    if (messages.isEmpty() && !social.hasOlder) return
    val scope = rememberCoroutineScope()
    Text("Zaproszenia i polecenia", style = MaterialTheme.typography.titleLarge)
    messages.forEach { notice ->
        val pick = notice.pick
        val expired = pick == null && social.now - notice.time >= 7_200_000
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text(social.label(notice.sender), style = MaterialTheme.typography.titleMedium)
                Text(when {
                    pick != null -> "Poleca · ${pick.title}"
                    expired -> "Zaproszenie wygasło"
                    else -> "Zaprasza do pokoju ${notice.code}"
                })
                Row {
                    if (!expired) TextButton({
                        if (pick != null) open(pick.id, pick.type)
                        else vm.join(notice.code, vm.nickname, notice)
                    }, enabled = !vm.busy) { Text(if (pick == null) "Dołącz" else "Zobacz") }
                    TextButton({ vm.dismiss(notice) }, enabled = !vm.busy) { Text("Usuń") }
                }
            }
        }
    }
    social.archiveError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    if (social.hasOlder) {
        TextButton(onClick = { scope.launch { social.loadOlder() } }, enabled = !social.loadingOlder) {
            Text(if (social.loadingOlder) "Pobieranie…" else "Pokaż starsze wiadomości")
        }
    }
}

@Composable
internal fun Profile(vm: TogetherViewModel) {
    val social = vm.social
    social.problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    if (social.code.isBlank()) return
    var editing by rememberSaveable { mutableStateOf(false) }
    var nick by rememberSaveable(social.alias) { mutableStateOf(social.alias) }
    Text("Moje ID · ${social.code}", style = MaterialTheme.typography.titleMedium)
    Row(verticalAlignment = Alignment.CenterVertically) {
        CopyValue("Kopiuj moje ID", social.code)
        TextButton({ editing = !editing }) { Text("Pseudonim") }
    }
    if (editing) {
        OutlinedTextField(nick, { nick = it.take(24) }, singleLine = true,
            label = { Text("Pseudonim dla znajomych") })
        Button({ vm.rename(nick); editing = false }, enabled = nick.isNotBlank() && !vm.busy) { Text("Zapisz") }
    }
}

@Composable
internal fun AddPlayers(vm: TogetherViewModel, game: GroupRound) {
    val others = game.names.filterKeys { id ->
        id != vm.uid && vm.links.none { it.other(vm.uid.orEmpty()) == id }
    }
    if (others.isEmpty()) return
    Text("Dodaj graczy do znajomych", style = MaterialTheme.typography.titleMedium)
    others.forEach { (id, name) ->
        TextButton({ vm.invite(id) }, enabled = !vm.busy) { Text("+ $name") }
    }
}
