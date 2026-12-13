package com.example.myapplication.together

import android.app.Activity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
internal fun Login(vm: TogetherViewModel) {
    var register by rememberSaveable { mutableStateOf(false) }
    var nickname by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val activity = LocalContext.current as? Activity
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
    Text("Po wylogowaniu nie odzyskasz konta gościa. Biblioteka jest wspólna dla tego urządzenia.",
        style = MaterialTheme.typography.bodySmall)
}

@Composable
internal fun Account(vm: TogetherViewModel) {
    val uid = vm.uid ?: return
    var other by rememberSaveable(uid) { mutableStateOf("") }
    Heading("Cześć, ${vm.nickname}")
    Button({ vm.go(Page.SETUP) }, Modifier.fillMaxWidth(), enabled = !vm.busy) { Text("Utwórz pokój online") }
    OutlinedButton({ vm.go(Page.JOIN) }, Modifier.fillMaxWidth(), enabled = !vm.busy) { Text("Dołącz z kodem") }
    HorizontalDivider()
    Text("Znajomi", style = MaterialTheme.typography.titleLarge)
    Text("Wymieńcie się ID. Przyjęcie zaproszenia nie udostępnia biblioteki ani historii.")
    Text("Twoje ID: $uid")
    CopyValue("Kopiuj moje ID", uid)
    OutlinedTextField(other, { other = it.trim().take(128) }, Modifier.fillMaxWidth(),
        label = { Text("ID znajomego") }, singleLine = true)
    Button({ vm.invite(other); other = "" }, enabled = !vm.busy && other != uid && other.length >= 10) {
        Text("Zaproś do znajomych")
    }
    vm.links.forEach { link ->
        val incoming = link.to == uid
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text(when {
                    link.accepted -> "Znajomy"
                    incoming -> "Otrzymane zaproszenie"
                    else -> "Zaproszenie wysłane"
                }, color = MaterialTheme.colorScheme.primary)
                Text(if (incoming) link.from else link.to)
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
}
