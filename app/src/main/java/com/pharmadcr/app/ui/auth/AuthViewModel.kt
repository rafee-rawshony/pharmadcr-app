package com.pharmadcr.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pharmadcr.app.data.local.UserSession
import com.pharmadcr.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Represents top-level authentication routing state
sealed interface SessionState {
    data object Loading : SessionState
    data object Unauthenticated : SessionState
    data class MustChangePassword(val session: UserSession) : SessionState
    data class Authenticated(val session: UserSession) : SessionState
}

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    // Automatically drives screen switching when session changes
    val sessionState: StateFlow<SessionState> = authRepository.userSessionFlow
        .map { session ->
            when {
                session == null -> SessionState.Unauthenticated
                session.mustChangePassword -> SessionState.MustChangePassword(session)
                else -> SessionState.Authenticated(session)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SessionState.Loading
        )

    fun login(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter both username and password") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.login(username, password)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        onSuccess: ((String) -> Unit)? = null
    ) {
        when {
            currentPassword.isBlank() || newPassword.isBlank() || confirmPassword.isBlank() -> {
                _uiState.update { it.copy(errorMessage = "All password fields are required") }
                return
            }
            newPassword.length < 6 -> {
                _uiState.update { it.copy(errorMessage = "New password must be at least 6 characters") }
                return
            }
            newPassword == currentPassword -> {
                _uiState.update { it.copy(errorMessage = "New password must differ from current password") }
                return
            }
            newPassword != confirmPassword -> {
                _uiState.update { it.copy(errorMessage = "New password and confirmation do not match") }
                return
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.changePassword(currentPassword, newPassword)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
            result.getOrNull()?.let { msg -> onSuccess?.invoke(msg) }
        }
    }

    fun logout() {
        viewModelScope.launch {
            clearError()
            authRepository.logout()
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository) as T
        }
    }
}
