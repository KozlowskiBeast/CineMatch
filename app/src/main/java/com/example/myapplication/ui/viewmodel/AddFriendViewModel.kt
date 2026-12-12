package com.example.myapplication.ui.viewmodel

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class AddFriendViewModel @Inject constructor() : ViewModel() {

    private val _friendTag = MutableStateFlow("")
    val friendTag: StateFlow<String> = _friendTag.asStateFlow()

    fun onFriendTagChange(newTag: String) {
        _friendTag.value = newTag
    }

    fun addFriend() {
        // TODO: Wyślij zapytanie do bazy danych / backendu o dodanie znajomego
        val tag = _friendTag.value
        // np. api.addFriend(tag)
    }
}
