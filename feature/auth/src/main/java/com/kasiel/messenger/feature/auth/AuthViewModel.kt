package com.kasiel.messenger.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kasiel.messenger.core.data.auth.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AuthStep { Phone, Code }

data class AuthUiState(
    val step: AuthStep = AuthStep.Phone,
    val phone: String = "+55 11 98765-4321",
    val code: String = "",
    val challengeId: String? = null,
    val challengeDebugCode: String? = null,
    val loading: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun reset() {
        _uiState.value = AuthUiState()
    }

    fun onPhoneChange(value: String) {
        _uiState.update { it.copy(phone = value, error = null) }
    }

    fun onCodeChange(value: String) {
        val digits = value.filter(Char::isDigit).take(6)
        _uiState.update { it.copy(code = digits, error = null) }
    }

    fun requestCode() {
        val state = _uiState.value
        if (state.loading) return
        _uiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val result = authRepository.requestOtp(state.phone)
            result.fold(
                onSuccess = { challenge ->
                    _uiState.update {
                        it.copy(
                            step = AuthStep.Code,
                            challengeId = challenge.challengeId,
                            challengeDebugCode = challenge.debugCode,
                            code = "",
                            loading = false,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { it.copy(loading = false, error = error.message) }
                },
            )
        }
    }

    fun verifyCode() {
        val state = _uiState.value
        val challengeId = state.challengeId ?: return
        if (state.loading || state.code.length != 6) return
        _uiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val result = authRepository.verify(challengeId, state.code)
            result.onFailure { error ->
                _uiState.update { it.copy(loading = false, error = error.message) }
            }
            // Em caso de sucesso a sessão muda e a tela de autenticação sai de cena.
            if (result.isSuccess) {
                _uiState.update { it.copy(loading = false) }
            }
        }
    }

    fun resendCode() {
        if (_uiState.value.loading) return
        requestCode()
    }

    fun changePhone() {
        _uiState.update {
            it.copy(
                step = AuthStep.Phone,
                challengeId = null,
                challengeDebugCode = null,
                code = "",
                error = null,
            )
        }
    }
}
