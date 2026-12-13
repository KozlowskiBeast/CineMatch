package com.example.myapplication.ui.viewmodel

import android.content.Context
import com.example.myapplication.ui.theme.CinePalette
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.local.dao.MovieDao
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
    private val dao: MovieDao
) : ViewModel() {
    val stats = dao.libraryStats()
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun clearMatches() {
        viewModelScope.launch { dao.clearMatches() }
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

    private val _username = MutableStateFlow(prefs.getString("username", "Kacper").orEmpty())
    val username: StateFlow<String> = _username.asStateFlow()

    private val _avatarUri = MutableStateFlow(prefs.getString("avatarUri", null))
    val avatarUri: StateFlow<String?> = _avatarUri.asStateFlow()

    private val _netflixEnabled = MutableStateFlow(prefs.getBoolean("netflixEnabled", true))
    val netflixEnabled: StateFlow<Boolean> = _netflixEnabled.asStateFlow()

    private val _hboEnabled = MutableStateFlow(prefs.getBoolean("hboEnabled", false))
    val hboEnabled: StateFlow<Boolean> = _hboEnabled.asStateFlow()

    private val _disneyEnabled = MutableStateFlow(prefs.getBoolean("disneyEnabled", false))
    val disneyEnabled: StateFlow<Boolean> = _disneyEnabled.asStateFlow()

    private val _primeEnabled = MutableStateFlow(prefs.getBoolean("primeEnabled", false))
    val primeEnabled: StateFlow<Boolean> = _primeEnabled.asStateFlow()

    private val _filterViolence = MutableStateFlow(prefs.getBoolean("filterViolence", false))
    val filterViolence: StateFlow<Boolean> = _filterViolence.asStateFlow()

    private val _filterSexual = MutableStateFlow(prefs.getBoolean("filterSexual", false))
    val filterSexual: StateFlow<Boolean> = _filterSexual.asStateFlow()

    private val _filterPsychological = MutableStateFlow(prefs.getBoolean("filterPsychological", false))
    val filterPsychological: StateFlow<Boolean> = _filterPsychological.asStateFlow()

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
    fun setNetflix(enabled: Boolean) {
        prefs.edit().putBoolean("netflixEnabled", enabled).apply()
        _netflixEnabled.value = enabled
    }

    fun setHbo(enabled: Boolean) {
        prefs.edit().putBoolean("hboEnabled", enabled).apply()
        _hboEnabled.value = enabled
    }

    fun setDisney(enabled: Boolean) {
        prefs.edit().putBoolean("disneyEnabled", enabled).apply()
        _disneyEnabled.value = enabled
    }

    fun setPrime(enabled: Boolean) {
        prefs.edit().putBoolean("primeEnabled", enabled).apply()
        _primeEnabled.value = enabled
    }

    fun setFilterViolence(enabled: Boolean) {
        prefs.edit().putBoolean("filterViolence", enabled).apply()
        _filterViolence.value = enabled
    }

    fun setFilterSexual(enabled: Boolean) {
        prefs.edit().putBoolean("filterSexual", enabled).apply()
        _filterSexual.value = enabled
    }

    fun setFilterPsychological(enabled: Boolean) {
        prefs.edit().putBoolean("filterPsychological", enabled).apply()
        _filterPsychological.value = enabled
    }

}
