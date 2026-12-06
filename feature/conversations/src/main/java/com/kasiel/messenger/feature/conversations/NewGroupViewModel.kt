package com.kasiel.messenger.feature.conversations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kasiel.messenger.core.data.contacts.ContactsRepository
import com.kasiel.messenger.core.data.conversations.ConversationsRepository
import com.kasiel.messenger.core.data.model.User
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NewGroupUiState(
    val name: String = "",
    val contacts: List<User> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val loading: Boolean = true,
    val creating: Boolean = false,
    val error: String? = null,
    val createdId: String? = null,
) {
    val canCreate: Boolean
        get() = name.isNotBlank() && selectedIds.isNotEmpty() && !creating
}

@HiltViewModel
class NewGroupViewModel @Inject constructor(
    private val contactsRepository: ContactsRepository,
    private val conversationsRepository: ConversationsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NewGroupUiState())
    val uiState: StateFlow<NewGroupUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val result = contactsRepository.contacts()
            _uiState.update {
                it.copy(
                    contacts = result.getOrDefault(emptyList()),
                    loading = false,
                    error = result.exceptionOrNull()?.message,
                )
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value) }
    }

    fun toggle(id: String) {
        _uiState.update { state ->
            val selected = if (id in state.selectedIds) {
                state.selectedIds - id
            } else {
                state.selectedIds + id
            }
            state.copy(selectedIds = selected)
        }
    }

    fun create() {
        val state = _uiState.value
        if (!state.canCreate) return
        _uiState.update { it.copy(creating = true, error = null) }
        viewModelScope.launch {
            val result = conversationsRepository.createGroup(
                title = state.name,
                participantIds = state.selectedIds.toList(),
            )
            _uiState.update { current ->
                result.fold(
                    onSuccess = { current.copy(creating = false, createdId = it.id) },
                    onFailure = { current.copy(creating = false, error = it.message) },
                )
            }
        }
    }
}
