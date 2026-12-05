package com.kasiel.messenger.core.data.auth

import com.kasiel.messenger.core.data.model.User

sealed interface SessionState {
    data object Loading : SessionState
    data object SignedOut : SessionState
    data class SignedIn(val user: User) : SessionState
}
