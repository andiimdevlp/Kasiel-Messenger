package com.kasiel.messenger.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kasiel.messenger.core.data.auth.AuthRepository
import com.kasiel.messenger.core.data.auth.SessionState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val name: String = "",
    val bio: String = "",
    val phone: String = "",
    val saving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private fun initialState(): ProfileUiState {
        val user = (authRepository.session.value as? SessionState.SignedIn)?.user
        return ProfileUiState(
            name = user?.name.orEmpty(),
            bio = user?.bio.orEmpty(),
            phone = user?.phone.orEmpty(),
        )
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value.take(60), saved = false, error = null) }
    }

    fun onBioChange(value: String) {
        _uiState.update { it.copy(bio = value.take(139), saved = false, error = null) }
    }

    fun save() {
        val state = _uiState.value
        if (state.saving) return
        if (state.name.isBlank()) {
            _uiState.update { it.copy(error = "O nome não pode ficar vazio.") }
            return
        }
        _uiState.update { it.copy(saving = true, error = null, saved = false) }
        viewModelScope.launch {
            val result = authRepository.updateProfile(state.name, state.bio)
            result.fold(
                onSuccess = { user ->
                    _uiState.update {
                        it.copy(
                            name = user.name,
                            bio = user.bio.orEmpty(),
                            phone = user.phone,
                            saving = false,
                            saved = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { it.copy(saving = false, error = error.message) }
                },
            )
        }
    }
}
