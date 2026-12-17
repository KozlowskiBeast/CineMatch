package com.example.myapplication.ui.viewmodel

import android.content.Context
import com.example.myapplication.ui.theme.CinePalette
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.repository.LibraryRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext context: Context,
    val library: LibraryRepository
) : ViewModel() {
    val stats = library.libraryStats()
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    val clearing = kotlinx.coroutines.flow.MutableStateFlow(false)
    val clearResult = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    fun clearMatches() {
        if (!clearing.compareAndSet(false, true)) return
        clearResult.value = null
        viewModelScope.launch {
            try {
                clearResult.value = if (library.clearMatches()) "Usunięto decyzje Match."
                    else "Nie udało się usunąć wszystkich danych. Sprawdź połączenie i spróbuj ponownie."
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { clearResult.value = "Nie udało się zakończyć usuwania." }
            finally { clearing.value = false }
        }
    }

    private val _palette = MutableStateFlow(
        CinePalette.entries.firstOrNull { it.name == prefs.getString("cinePalette", null) } ?: CinePalette.BERRY
    )
    val palette = _palette.asStateFlow()

    fun setPalette(value: CinePalette) {
        _palette.value = value
        prefs.edit().putString("cinePalette", value.name).apply()
    }

    private val _isDarkTheme = MutableStateFlow(prefs.getBoolean("isDarkTheme", false)) // Jasny domyslnie
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    val username: StateFlow<String> = library.name
    internal val preview = MutableStateFlow<com.example.myapplication.data.repository.ImportData?>(null)
    val importMessage = MutableStateFlow("")
    val importing = MutableStateFlow(false)
    private var old = false
    fun prepareImport(legacy: Boolean) = importAction {
        old = legacy
        val data = library.preview(old)
        if (data.films.isEmpty() && data.records.isEmpty() && data.preferences.isEmpty())
            importMessage.value = "Brak danych do przeniesienia."
        else preview.value = data
    }
    fun confirmImport() = importAction {
        val data = requireNotNull(preview.value)
        preview.value = null
        library.importData(data,old)
        importMessage.value = "Import potwierdzony przez serwer."
    }
    private fun importAction(block: suspend () -> Unit) {
        if (importing.value) return
        importing.value = true
        importMessage.value = ""
        viewModelScope.launch {
            try { block() }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { importMessage.value = "Nie ukończono importu. Sprawdź połączenie i ponów próbę." }
            finally { importing.value = false }
        }
    }

    private val _avatarUri = MutableStateFlow(prefs.getString("avatarUri_${library.suffix}", null))
    val avatarUri: StateFlow<String?> = _avatarUri.asStateFlow()

    fun setDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean("isDarkTheme", enabled).apply()
        _isDarkTheme.value = enabled
    }

    fun setUsername(name: String) {
        library.setName(name)
    }
    fun setAvatarUri(uri: String?) {
        prefs.edit().putString("avatarUri_${library.suffix}", uri).apply()
        _avatarUri.value = uri
    }
}
