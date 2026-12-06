package com.kasiel.messenger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kasiel.messenger.core.data.auth.AuthRepository
import com.kasiel.messenger.core.data.auth.SessionState
import com.kasiel.messenger.core.data.settings.NotificationPreferences
import com.kasiel.messenger.core.designsystem.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    val appInfo: AppInfo,
    private val authRepository: AuthRepository,
    private val notificationPreferences: NotificationPreferences,
) : ViewModel() {

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    val session: StateFlow<SessionState> = authRepository.session

    val notificationsEnabled: StateFlow<Boolean> = notificationPreferences.enabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = true,
    )

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            notificationPreferences.setEnabled(enabled)
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
        }
    }
}
