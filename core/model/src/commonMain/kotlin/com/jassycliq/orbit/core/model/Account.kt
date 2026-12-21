package com.jassycliq.orbit.core.model

sealed interface AuthState {
    data object SignedOut : AuthState
    data class SignedIn(val username: String) : AuthState
}
