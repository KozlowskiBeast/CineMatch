package com.example.myapplication.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.api.Discovery
import com.example.myapplication.ui.viewmodel.SearchViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DiscoverySheet(vm: SearchViewModel, dismiss: () -> Unit) {
    val options by vm.platformOptions.collectAsState()
    val error by vm.platformError.collectAsState()
    var ids by rememberSaveable { mutableStateOf(ArrayList(vm.platforms.value)) }
    var mode by rememberSaveable { mutableStateOf(vm.discovery.value) }
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(vm) { vm.fetchPlatforms() }
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().imePadding().padding(horizontal = 16.dp)) {
            Text("Moje odkrycia", style = MaterialTheme.typography.headlineSmall)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Discovery.entries.forEach { item ->
                    FilterChip(mode == item, { mode = item }, { Text(item.label) })
                }
            }
            Text("Platformy w Polsce", style = MaterialTheme.typography.titleMedium)
            Text("Pusty wybór obejmuje kina i całe VOD. Oferty mogą wymagać dopłaty.",
                style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("Szukaj platformy") })
            val visible = remember(options, query) {
                options.filter { it.providerName.contains(query.trim(), ignoreCase = true) }
                    .sortedByDescending { it.providerId in vm.platforms.value }
            }
            LazyColumn(Modifier.weight(1f, fill = false).heightIn(max = 360.dp)) {
                when {
                    error != null -> item { TextButton(vm::fetchPlatforms) { Text("$error Spróbuj ponownie") } }
                    options.isEmpty() -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                    visible.isEmpty() -> item { Text("Brak pasujących platform") }
                }
                items(visible, key = { it.providerId }) { platform ->
                    val id = platform.providerId
                    val checked = id in ids
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .toggleable(checked, role = Role.Checkbox) {
                            ids = ArrayList(if (it) ids + id else ids - id)
                        }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked, onCheckedChange = null)
                        Spacer(Modifier.width(12.dp))
                        Text(platform.providerName)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton({ ids = arrayListOf(); mode = Discovery.POPULAR; query = "" }) { Text("Resetuj") }
                Button({ vm.personalize(ids.toSet(), mode); dismiss() }) {
                    Text(if (ids.isEmpty()) "Zastosuj" else "Zastosuj (${ids.size})")
                }
            }
        }
    }
}
