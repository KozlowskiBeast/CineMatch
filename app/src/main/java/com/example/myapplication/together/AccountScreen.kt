package com.example.myapplication.together

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
internal fun OnlineStatusHint() {
    Text("Status online oznacza aktywność w ciągu ostatnich $ONLINE_MINUTES minut. Biblioteka i historia są prywatne.")
}

@Composable
internal fun Login(vm: TogetherViewModel) {
    var register by rememberSaveable { mutableStateOf(false) }
    var nickname by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val activity = LocalActivity.current
    Heading(if (register) "Załóż konto" else "Zaloguj się")
    if (register) {
        OutlinedTextField(nickname, { nickname = it.take(24) }, Modifier.fillMaxWidth(),
            label = { Text("Pseudonim") }, singleLine = true)
    }
    OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), singleLine = true,
        label = { Text("E-mail") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
    OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), singleLine = true,
        label = { Text("Hasło") }, visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
    Button(
        { vm.login(email, password, register, nickname) }, Modifier.fillMaxWidth(),
        enabled = !vm.busy && email.contains('@') && password.length >= 6 && (!register || nickname.isNotBlank())
    ) { Text(if (register) "Zarejestruj" else "Zaloguj") }
    TextButton({ register = !register; password = "" }, enabled = !vm.busy) {
        Text(if (register) "Mam już konto" else "Utwórz konto")
    }
    if (vm.googleEnabled && activity != null) {
        OutlinedButton({ vm.google(activity) }, Modifier.fillMaxWidth(), enabled = !vm.busy) {
            Text("Kontynuuj z Google")
        }
    }
    OutlinedButton(vm::guest, Modifier.fillMaxWidth(), enabled = !vm.busy) { Text("Graj jako gość") }
    Text("Po wylogowaniu nie odzyskasz konta gościa. Biblioteka gościa pozostaje na urządzeniu. Konto e-mail lub Google ma osobną bibliotekę w chmurze.",
        style = MaterialTheme.typography.bodySmall)
}

@Composable
internal fun Account(vm: TogetherViewModel, open: (Int, com.example.myapplication.data.model.MediaType) -> Unit) {
    val uid = vm.uid ?: return
    var other by rememberSaveable(uid) { mutableStateOf("") }
    Heading("Cześć, ${vm.nickname}")
    Button({ vm.go(Page.SETUP) }, Modifier.fillMaxWidth(), enabled = !vm.busy) { Text("Utwórz pokój online") }
    OutlinedButton({ vm.go(Page.JOIN) }, Modifier.fillMaxWidth(), enabled = !vm.busy) { Text("Dołącz z kodem") }
    Inbox(vm, open)
    HorizontalDivider()
    Text("Znajomi", style = MaterialTheme.typography.titleLarge)
    Profile(vm)
    var pending by remember { mutableStateOf<Link?>(null) }
    pending?.let { link ->
        AlertDialog(onDismissRequest = { pending = null },
            title = { Text("Zablokować kontakt?") },
            text = { Text("Usuniemy znajomość lub zaproszenie. Ta osoba nie będzie mogła wysyłać zaproszeń ani poleceń. Blokada nie usuwa graczy z trwającej rundy.") },
            confirmButton = { TextButton({ pending = null; vm.block(link) }) { Text("Zablokuj") } },
            dismissButton = { TextButton({ pending = null }) { Text("Anuluj") } })
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text("Pokazuj znajomym mój status online", Modifier.weight(1f))
        Switch(checked = vm.social.visible == true, onCheckedChange = vm::visibility,
            enabled = !vm.busy && vm.social.visible != null)
    }
    OnlineStatusHint()
    if (vm.social.blocked.isNotEmpty()) {
        Text("Zablokowane kontakty", style = MaterialTheme.typography.titleMedium)
        vm.social.blocked.forEach { (id,label) ->
            TextButton({ vm.unblock(id) }, enabled = !vm.busy) { Text("Odblokuj · $label") }
        }
    }
    OutlinedTextField(other, { other = it.trim().take(128) }, Modifier.fillMaxWidth(),
        label = { Text("ID znajomego") }, singleLine = true)
    Button({ vm.invite(other); other = "" }, enabled = !vm.busy && other != uid && (other.length == 8 || other.length >= 10) && !other.equals(vm.social.code, true)) {
        Text("Zaproś do znajomych")
    }
    var filter by rememberSaveable(uid) { mutableStateOf("") }
    if (vm.links.isNotEmpty()) {
        OutlinedTextField(filter, { filter = it.take(24) }, Modifier.fillMaxWidth(),
            label = { Text("Szukaj po pseudonimie") }, singleLine = true)
    }
    ObservePresence(vm.social)
    val contacts = orderedContacts(vm.links, uid, filter, vm.social::label)
    if (contacts.isEmpty() && vm.links.isNotEmpty()) Text("Brak pasujących kontaktów")
    contacts.forEach { link ->
        val incoming = link.to == uid
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text(when {
                    link.accepted -> "Znajomy"
                    incoming -> "Otrzymane zaproszenie"
                    else -> "Zaproszenie wysłane"
                }, color = MaterialTheme.colorScheme.primary)
                val id = link.other(uid)
                Text(vm.social.label(id) + if (link.accepted && vm.social.online(id)) " · online" else "")
                if (link.accepted) TextButton({ vm.history(id) }) { Text("Wspólne dopasowania") }
                TextButton({ pending = link }, enabled = !vm.busy) { Text("Zablokuj") }
                Row {
                    if (incoming && !link.accepted) {
                        TextButton({ vm.respond(link, true) }, enabled = !vm.busy) { Text("Przyjmij") }
                    }
                    TextButton({ vm.respond(link, false) }, enabled = !vm.busy) {
                        Text(if (link.accepted) "Usuń" else if (incoming) "Odrzuć" else "Anuluj")
                    }
                }
            }
        }
    }
    TextButton(vm::logout, enabled = !vm.busy) { Text("Wyloguj") }
    var erase by remember { mutableStateOf(false) }
    TextButton({ erase = true }, enabled = !vm.busy) {
        Text("Usuń konto i dane", color = MaterialTheme.colorScheme.error)
    }
    if (erase) {
        var confirmation by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { erase = false },
            title = { Text("Usunąć konto ${vm.social.alias}?") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("To działanie jest trwałe. Usuniemy konto, profil, bibliotekę w chmurze, preferencje, historię, znajomości, blokady oraz wiadomości. Aktywne pokoje z Twoim udziałem zostaną zamknięte.")
                    Text("Wyniki zapisane przez innych graczy oraz lokalna biblioteka gościa pozostaną. Usuwanie może potrwać.")
                    Text(if (vm.guestAccount) "Nie wylogowuj się przed potwierdzeniem usunięcia sesji gościa."
                        else "Usuń konto w ciągu 5 minut od zalogowania. Wyczyścimy też jego ustawienia na tym urządzeniu.")
                    OutlinedTextField(confirmation, { confirmation = it.take(4) }, singleLine = true,
                        label = { Text("Wpisz USUŃ") })
                }
            },
            confirmButton = {
                TextButton({ erase = false; vm.deleteAccount() }, enabled = confirmation == "USUŃ" && !vm.busy) {
                    Text("Usuń trwale", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton({ erase = false }) { Text("Anuluj") } })
    }
}
