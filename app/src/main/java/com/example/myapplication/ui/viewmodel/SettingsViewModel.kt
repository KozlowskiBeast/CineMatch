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
    private val library: LibraryRepository
) : ViewModel() {
    val stats = library.libraryStats()
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun clearMatches() {
        viewModelScope.launch { library.clearMatches() }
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

    private val _username = MutableStateFlow(prefs.getString("username", "Kinoman").orEmpty())
    val username: StateFlow<String> = _username.asStateFlow()

    private val _avatarUri = MutableStateFlow(prefs.getString("avatarUri", null))
    val avatarUri: StateFlow<String?> = _avatarUri.asStateFlow()

    fun setDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean("isDarkTheme", enabled).apply()
        _isDarkTheme.value = enabled
    }

    fun setUsername(name: String) {
        prefs.edit().putString("username", name).apply()
        _username.value = name
    }
    fun setAvatarUri(uri: String?) {
        prefs.edit().putString("avatarUri", uri).apply()
        _avatarUri.value = uri
    }
}
