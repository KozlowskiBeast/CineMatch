package com.example.myapplication.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.myapplication.data.local.dao.LibraryStats
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.myapplication.ui.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel
) {
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val palette by viewModel.palette.collectAsState()
    val netflixEnabled by viewModel.netflixEnabled.collectAsState()
    val hboEnabled by viewModel.hboEnabled.collectAsState()
    val disneyEnabled by viewModel.disneyEnabled.collectAsState()
    val primeEnabled by viewModel.primeEnabled.collectAsState()
    val filterViolence by viewModel.filterViolence.collectAsState()
    val filterSexual by viewModel.filterSexual.collectAsState()
    val filterPsychological by viewModel.filterPsychological.collectAsState()

    val username by viewModel.username.collectAsState()
    val avatarUri by viewModel.avatarUri.collectAsState()

    var showEditProfileDialog by rememberSaveable { mutableStateOf(false) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Wyczyścić historię Match?") },
            text = { Text("Usuniesz polubienia i odrzucenia z Match. Historia oglądania i oceny pozostaną bez zmian.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearMatches()
                    confirmClear = false
                }) { Text("Wyczyść") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Anuluj") }
            }
        )
    }

    if (showEditProfileDialog) {
        var pendingAvatar by rememberSaveable { mutableStateOf<Uri?>(null) }
        var tempName by rememberSaveable { mutableStateOf(username) }
        val launcher = rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                pendingAvatar = uri
            }
        }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edytuj profil") },
            text = {
                Column {
                    OutlinedTextField(
                        value = tempName,
                        onValueChange = { tempName = it },
                        label = { Text("Nazwa użytkownika") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    TextButton(onClick = { launcher.launch(arrayOf("image/*")) }) {
                        Text("Zmień zdjęcie profilowe")
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = tempName.isNotBlank(), onClick = {
                    pendingAvatar?.let { uri ->
                        try {
                            context.contentResolver.takePersistableUriPermission(
                                uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                            viewModel.setAvatarUri(uri.toString())
                        } catch (_: SecurityException) {
                            android.widget.Toast.makeText(context, "Nie można zapisać zdjęcia", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                    viewModel.setUsername(tempName.trim())
                    showEditProfileDialog = false
                }) {
                    Text("Zapisz")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Anuluj")
                }
            }
        )
    }

    val stats by viewModel.stats.collectAsState(initial = LibraryStats())
    var expanded by rememberSaveable { mutableStateOf(false) }
    Scaffold(contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            com.example.myapplication.ui.components.CineHeading("Profil", Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp))
            Spacer(modifier = Modifier.height(16.dp))
            ProfileCard(
                username = username,
                avatarUri = avatarUri,
                onEditClick = { showEditProfileDialog = true }
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly
            ) {
                listOf("Filmy" to stats.films, "Seriale" to stats.series, "Polubione" to stats.liked).forEach { (name, count) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            count.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(name, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            SettingsSectionHeader(title = "Wygląd")
            SettingsSwitchItem(
                icon = Icons.Default.Palette,
                title = "Ciemny motyw",
                checked = isDarkTheme,
                onCheckedChange = viewModel::setDarkTheme
            )
            PalettePicker(palette, isDarkTheme, viewModel::setPalette)
            SettingsSectionHeader(title = "Ustawienia")
            SettingsClickableItem(
                icon = Icons.Default.SmartDisplay,
                title = "Platformy i treści",
                subtitle = if (expanded) "Zwiń preferencje" else "Wybierz serwisy i preferencje",
                onClick = { expanded = !expanded }
            )
            if (expanded) {
                // Sekcja: Preferencje VOD
                Text(
                    "Preferencje zapisują się na urządzeniu. Na razie nie zmieniają wyników wyszukiwania.",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.bodySmall
                )
                SettingsSectionHeader(title = "Platformy streamingowe")
                SettingsSwitchItem(
                    icon = Icons.Default.SmartDisplay,
                    title = "Netflix",
                    checked = netflixEnabled,
                    onCheckedChange = { viewModel.setNetflix(it) }
                )
                SettingsSwitchItem(
                    icon = Icons.Default.SmartDisplay,
                    title = "HBO Max",
                    checked = hboEnabled,
                    onCheckedChange = { viewModel.setHbo(it) }
                )
                SettingsSwitchItem(
                    icon = Icons.Default.SmartDisplay,
                    title = "Disney+",
                    checked = disneyEnabled,
                    onCheckedChange = { viewModel.setDisney(it) }
                )
                SettingsSwitchItem(
                    icon = Icons.Default.SmartDisplay,
                    title = "Prime Video",
                    checked = primeEnabled,
                    onCheckedChange = { viewModel.setPrime(it) }
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Sekcja: Filtry
                SettingsSectionHeader(title = "Preferencje treści")
                SettingsSwitchItem(
                    icon = Icons.Default.Warning,
                    title = "Filtruj przemoc / brutalność",
                    checked = filterViolence,
                    onCheckedChange = { viewModel.setFilterViolence(it) }
                )
                SettingsSwitchItem(
                    icon = Icons.Default.VisibilityOff,
                    title = "Filtruj treści seksualne",
                    checked = filterSexual,
                    onCheckedChange = { viewModel.setFilterSexual(it) }
                )
                SettingsSwitchItem(
                    icon = Icons.Default.Psychology,
                    title = "Filtruj filmy psychologiczne / ciężkie",
                    checked = filterPsychological,
                    onCheckedChange = { viewModel.setFilterPsychological(it) }
                )

                Spacer(modifier = Modifier.height(24.dp))

            }
            SettingsClickableItem(
                icon = Icons.Default.Delete,
                title = "Wyczyść decyzje Match",
                subtitle = "Usuwa polubienia i odrzucenia",
                iconTint = MaterialTheme.colorScheme.error,
                onClick = { confirmClear = true }
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun ProfileCard(username: String, avatarUri: String?, onEditClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable { onEditClick() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                if (avatarUri != null) {
                    AsyncImage(
                        model = avatarUri,
                        contentDescription = "Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = username.take(1).uppercase(),
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Informacje tekstowe
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = username,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "Profil lokalny",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                )
            }

            IconButton(onClick = onEditClick) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edytuj profil",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
    )
}

@Composable
fun SettingsClickableItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    iconTint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if(iconTint == MaterialTheme.colorScheme.error) iconTint else MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = "Przejdź",
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SettingsSwitchItem(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = null // null, bo przechwytujemy kliknięcie na całym wierszu (Row clickable)
        )
    }
}