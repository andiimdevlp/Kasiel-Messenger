package com.kasiel.messenger.feature.contacts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kasiel.messenger.core.data.contacts.ContactsRepository
import com.kasiel.messenger.core.data.contacts.DeviceContact
import com.kasiel.messenger.core.data.contacts.SystemContactsRepository
import com.kasiel.messenger.core.data.model.User
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContactsUiState(
    val loading: Boolean = true,
    val contacts: List<User> = emptyList(),
    val error: String? = null,
    val deviceLoading: Boolean = false,
    val deviceContacts: List<DeviceContact> = emptyList(),
    val deviceError: String? = null,
)

@HiltViewModel
class ContactsViewModel @Inject constructor(
    private val repository: ContactsRepository,
    private val systemContactsRepository: SystemContactsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ContactsUiState())
    val uiState: StateFlow<ContactsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun loadDeviceContacts() {
        _uiState.update { it.copy(deviceLoading = true, deviceError = null) }
        viewModelScope.launch {
            val result = systemContactsRepository.contacts()
            _uiState.update {
                it.copy(
                    deviceLoading = false,
                    deviceContacts = result.getOrDefault(emptyList()),
                    deviceError = result.exceptionOrNull()?.message,
                )
            }
        }
    }

    fun clearDeviceContacts() {
        _uiState.update { it.copy(deviceContacts = emptyList(), deviceError = null) }
    }

    fun load() {
        if (_uiState.value.loading && _uiState.value.contacts.isNotEmpty()) return
        _uiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val result = repository.contacts()
            result.fold(
                onSuccess = { contacts ->
                    _uiState.update {
                        it.copy(loading = false, contacts = contacts, error = null)
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(loading = false, error = error.message)
                    }
                },
            )
        }
    }
}
